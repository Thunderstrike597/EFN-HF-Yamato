package net.kenji.efn_hf_yamato.skill;

import com.hm.efn.gameasset.EFNSKillDataKeys;
import com.hm.efn.gameasset.animations.EFNDodgeAnimations;
import com.hm.efn.skill.dodge.WeaponDodgeRequest;
import com.hm.efn.skill.dodge.WeaponDodgeSkill;
import net.kenji.efn_hf_yamato.client.HfYamatoDodgeClient;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.gameasset.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillDataKey;
import yesman.epicfight.skill.SkillDataManager;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * HF-Yamato dodge: replaces the old MixinMurasamaDodge + HfYamatoDodge(+Client).
 *
 *  - Blade drawn:    the Murasama rolls (request type 1), same behaviour as EFN's MurasamaDodge.
 *  - Blade sheathed: Yamato steps F/B/L/R/U/D (request type 0) with your Up/Down air budget.
 *
 * Extends EFN's WeaponDodgeSkill directly, NOT MurasamaDodge. Every mixin another mod puts on MurasamaDodge
 * (ef_uchigatana_adjustments has one for the HF-Blade) is merged into MurasamaDodge's own methods, so a subclass
 * ran it through every super call and broke whenever that mixin could not apply. The roll code below is a
 * straight copy of MurasamaDodge 3.4.2 (getExecutionPacket / canExecute / isExecutableState / executeOnServer /
 * updateDodgeState), so nothing here depends on that class any more.
 *
 * Every method gets the INNATE container (EFN 3.4.2 passes the weapon-innate container to the dodge skill),
 * so the air budget lives in that container's JUMP_COUNT, which updateDodgeState resets on landing.
 *
 * JUMP_COUNT states (same as the old mod):
 *   0          nothing used this airtime
 *   bit 1      Up-step used (ground or air)
 *   bit 2      air Down-step used
 *   bit 4      Up-step started on the ground, player hasn't left the ground yet
 *  -1          a directional air step was used (blocks all further dodges until landing)
 */
public class HfYamatoDodge extends WeaponDodgeSkill {

    public static final int YAMATO_REQUEST = 0;
    /** Same request type as EFN's MurasamaDodge, used for the drawn-blade rolls. */
    public static final int ROLL_REQUEST = 1;

    public static final int F = 0, B = 1, L = 2, R = 3, U = 4, D = 5, NONE = -1;
    public static final int UP_USED = 1, DOWN_USED = 2, PENDING_LIFTOFF = 4, AIR_SPENT = -1;

    /** Upward velocity for the Up-step (ground and air). */
    public static final double UP_LIFT = 0.5D;

    public HfYamatoDodge(DodgeSkill.Builder builder) {
        super(builder);
    }

    public static SkillDataKey<Integer> jumpKey() {
        return EFNSKillDataKeys.JUMP_COUNT.get();
    }

    // ------------------------------------------------------------------ request validation

    @Override
    public boolean isValidRequest(WeaponDodgeRequest request) {
        if (request == null) return false;
        if (request.type() == YAMATO_REQUEST) {
            return request.direction() >= F && request.direction() <= D;
        }
        return super.isValidRequest(request); // type 1 (requestType), direction < 3 (the three roll animations)
    }

    @Override
    public int requestType() {
        return ROLL_REQUEST;
    }

    /** MurasamaDodge's isHoldingMurasama only accepts EFN's Murasama / HF-Blade, so check the HF-Yamato innate instead. */
    @Override
    public boolean canExecute(SkillContainer container) {
        if (!HfYamatoHelper.hasHfYamatoInnate(container.getExecutor())) return false;
        int state = container.getDataManager().getDataValue(jumpKey());
        return container.getExecutor().getOriginal().onGround() || state != AIR_SPENT;
    }

    // ------------------------------------------------------------------ client

    @Override
    @OnlyIn(Dist.CLIENT)
    public Object getExecutionPacket(SkillContainer container, FriendlyByteBuf args) {
        if (HfYamatoHelper.isSheathed(container.getExecutor().getOriginal())) {
            return HfYamatoDodgeClient.buildYamatoStepPacket(container);
        }
        return HfYamatoDodgeClient.buildRollPacket(container); // Murasama roll, request type 1
    }

    /** Copy of MurasamaDodge.isExecutableState: no climbing, riding or creative flight, and a state that can use skills. */
    @Override
    public boolean isExecutableState(PlayerPatch<?> executor) {
        Player player = executor.getOriginal();
        return !player.onClimbable() && player.getVehicle() == null && !player.getAbilities().flying
                && executor.getEntityState().canUseSkill();
    }

    // ------------------------------------------------------------------ server

    @Override
    public void executeOnServer(SkillContainer container, FriendlyByteBuf buf) {
        buf.markReaderIndex();
        WeaponDodgeRequest request = WeaponDodgeRequest.read(buf);
        buf.resetReaderIndex();

        if (request == null) return;
        if (request.type() != YAMATO_REQUEST) {
            this.executeRoll(container, request);
            return;
        }
        if (!this.isValidRequest(request) || !this.canExecute(container)) return;

        ServerPlayerPatch patch = container.getServerExecutor();
        ServerPlayer player = patch.getOriginal();

        int idx = request.direction();
        float yaw = Mth.wrapDegrees(request.yaw());
        boolean airborne = !player.onGround();
        SkillDataManager data = container.getDataManager();
        int state = data.getDataValue(jumpKey());

        // Same corrections EFN's YamatoDodge makes on the server
        if (airborne && idx == B) idx = D;
        if (!airborne && idx == D) idx = B;

        if (airborne) {
            if (state == AIR_SPENT) return;
            if (idx == U && (state & UP_USED) != 0) return;
            if (idx == D && (state & DOWN_USED) != 0) return;
        }

        // Synced to the client (it no longer guesses the budget itself, see HfYamatoDodgeClient)
        data.setDataSync(jumpKey(), consume(idx, airborne, state));
        data.setDataSync(EFNSKillDataKeys.MURASAMA_FORWARD_DODGE.get(), request.forward());

        if (idx == U) {
            player.setDeltaMovement(player.getDeltaMovement().x, UP_LIFT, player.getDeltaMovement().z);
            player.hurtMarked = true;
        }

        patch.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
        patch.playAnimationSynchronized(stepAnimation(idx), 0.0F);
        patch.setModelYRot(yaw, true);
    }

    /** Copy of MurasamaDodge.executeOnServer (drawn blade): roll forward / back on the ground, the air roll in the air. */
    private void executeRoll(SkillContainer container, WeaponDodgeRequest request) {
        if (!this.isValidRequest(request) || !this.canExecute(container)) return;

        ServerPlayerPatch patch = container.getServerExecutor();
        int idx = request.direction();
        float yaw = Mth.wrapDegrees(request.yaw());

        if (!patch.getOriginal().onGround()) {
            idx = idx == 1 ? 1 : 2;
            container.getDataManager().setDataSync(jumpKey(), AIR_SPENT);
        } else if (idx == 2) {
            idx = 0;
        }

        container.getDataManager().setDataSync(EFNSKillDataKeys.MURASAMA_FORWARD_DODGE.get(), request.forward());
        patch.playSound(EpicFightSounds.ROLL.get(), 1.0F, 1.0F);
        patch.playAnimationSynchronized(this.animations[idx], 0.0F);
        patch.setModelYRot(yaw, true);
    }

    /**
     * Same job as MurasamaDodge.updateDodgeState (called every tick, both sides, from WeaponDodgeInnateSkill.updateContainer):
     * server clears the lift-off flag once airborne, and the on-ground reset is skipped while a ground Up-step launches.
     */
    @Override
    public void updateDodgeState(SkillContainer container) {
        SkillDataManager data = container.getDataManager();
        if (!data.hasData(jumpKey())) return;

        Player player = container.getExecutor().getOriginal();
        int state = data.getDataValue(jumpKey());

        if (!container.getExecutor().isLogicalClient()) {
            int updated = afterTick(player.onGround(), state);
            if (updated != state) {
                data.setDataSync(jumpKey(), updated);
                state = updated;
            }
        }

        if (player.onGround() && state != 0 && !blockGroundReset(state)) {
            setDodgeData(container, jumpKey(), 0);
        }
    }

    // ------------------------------------------------------------------ shared step logic (from the old HfYamatoDodge)

    /** v: +1 forward / -1 back, h: +1 left / -1 right. No direction = Up, down while airborne = Down. */
    public static int chooseIndex(int v, int h, boolean airborne, int state) {
        if (airborne) {
            if (state == AIR_SPENT) return NONE;
            if (v < 0) return (state & DOWN_USED) == 0 ? D : NONE;
            if (v == 0 && h == 0) return (state & UP_USED) == 0 ? U : NONE;
        } else if (v == 0 && h == 0) {
            return U;
        }
        if (v == 0) return h > 0 ? L : R;
        return v > 0 ? F : B;
    }

    /** Budget after performing idx. A ground Up-step counts until the player lands again. */
    public static int consume(int idx, boolean airborne, int state) {
        if (!airborne) return idx == U ? (UP_USED | PENDING_LIFTOFF) : state;
        if (idx == U) return state | UP_USED;
        if (idx == D) return state | DOWN_USED;
        return AIR_SPENT;
    }

    public static int afterTick(boolean onGround, int state) {
        if (!onGround && state != AIR_SPENT && (state & PENDING_LIFTOFF) != 0) {
            return state & ~PENDING_LIFTOFF;
        }
        return state;
    }

    public static boolean blockGroundReset(int state) {
        return state != AIR_SPENT && (state & PENDING_LIFTOFF) != 0;
    }

    public static AnimationManager.AnimationAccessor<? extends StaticAnimation> stepAnimation(int idx) {
        return switch (idx) {
            case F -> EFNDodgeAnimations.YAMATO_STEP_F;
            case B -> EFNDodgeAnimations.YAMATO_STEP_B;
            case L -> EFNDodgeAnimations.YAMATO_STEP_L;
            case R -> EFNDodgeAnimations.YAMATO_STEP_R;
            case U -> EFNDodgeAnimations.YAMATO_STEP_U;
            default -> EFNDodgeAnimations.YAMATO_STEP_D;
        };
    }

    public static boolean isYamatoUpDown(Object animation) {
        return animation != null && (animation.equals(EFNDodgeAnimations.YAMATO_STEP_U) || animation.equals(EFNDodgeAnimations.YAMATO_STEP_D));
    }
}
