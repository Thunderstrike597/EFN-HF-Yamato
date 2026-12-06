package net.kenji.efn_hf_yamato.skill;

import com.hm.efn.animations.types.murasama.MurasamaLivingAnimation;
import com.hm.efn.animations.types.murasama.MurasamaMovementAnimation;
import com.hm.efn.gameasset.EFNSKillDataKeys;
import com.hm.efn.gameasset.EFNSkills;
import com.hm.efn.gameasset.animations.EFNDodgeAnimations;
import com.hm.efn.gameasset.animations.EFNHfBladeAnimations;
import com.hm.efn.registries.EFNMobEffectRegistry;
import com.hm.efn.skill.WeaponDodgeInnateSkill;
import com.hm.efn.skill.WeaponGuardInnateSkill;
import com.hm.efn.skill.weapon_passive.HfBladePassive;
import com.p1nero.invincible.api.skill.ComboNode;
import com.p1nero.invincible.capability.InvinciblePlayerCapabilityProvider;
import net.kenji.efn_hf_yamato.HFYamatoConfig;
import net.kenji.efn_hf_yamato.gameasset.HfYamatoAnimations;
import net.kenji.efn_hf_yamato.gameasset.HfYamatoSkills;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillDataManager;
import yesman.epicfight.skill.modules.HoldableSkill;
import yesman.epicfight.skill.passive.PassiveSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.eventlistener.AnimationBeginEvent;
import yesman.epicfight.world.entity.eventlistener.MovementInputEvent;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener;
import yesman.epicfight.world.entity.eventlistener.SkillCastEvent;

import java.util.Objects;
import java.util.UUID;

/**
 * HF-Yamato passive: EFN's HfBladePassive with the old MixinHFBladePassive changes moved into a subclass.
 *
 * EFN registers its listeners in onInitiate under fixed UUIDs, and PlayerEventListener replaces a listener
 * that is added again with the same UUID. So after super.onInitiate we re-add our versions of the four
 * listeners the old mod redirected. EFN's onRemoved removes them by the same UUIDs, so cleanup still works.
 *
 * What still needs a mixin (see MixinHfBladePassive): the private isHoldingWeapon / executeDoubleJump /
 * applySprintSpeedBoost methods, which are called from inside EFN's own updateContainer and input handler.
 */
public class HfYamatoPassive extends HfBladePassive {

    // Same UUIDs as HfBladePassive's private constants (verified against EFN 3.4.2)
    private static final UUID SWORDOUT_EVENT_GUARD_UUID = UUID.fromString("052a9bb2-7541-22ee-b962-0721ac120003");
    private static final UUID SWORDOUT_EVENT_DODGE_UUID = UUID.fromString("052a9bb2-7541-33ee-b962-0712ac120003");
    private static final UUID SHEATH_RESETEVENT_UUID = UUID.fromString("052a9bb2-7541-11ee-b962-0212ac120003");
    private static final UUID SPRINT_SHEATH_UUID = UUID.fromString("052a9bb2-7541-44ee-b962-0721ac120003");

    /** EFN's MurasamaSheathEffect counts this up to 20 to level the buff and play the orb "ding". */
    private static final String SHEATH_TICKS_TAG = "EFNMurasamaSheathTicks";

    public HfYamatoPassive(SkillBuilder<? extends PassiveSkill> builder) {
        super(builder);
    }


    @Override
    public ResourceLocation getSkillTexture() {
        return super.getSkillTexture();
    }

    @Override
    public void onInitiate(SkillContainer container) {
        super.onInitiate(container);
        PlayerEventListener listener = container.getExecutor().getEventListener();

        listener.addEventListener(PlayerEventListener.EventType.ANIMATION_BEGIN_EVENT, SHEATH_RESETEVENT_UUID,
                event -> this.onAnimationBegin(container, event));
        listener.addEventListener(PlayerEventListener.EventType.MOVEMENT_INPUT_EVENT, SPRINT_SHEATH_UUID,
                event -> this.handleYamatoSprintSheath(container, event));
        listener.addEventListener(PlayerEventListener.EventType.SKILL_CAST_EVENT, SWORDOUT_EVENT_GUARD_UUID,
                event -> this.onGuardCast(container, event));
        listener.addEventListener(PlayerEventListener.EventType.SKILL_CAST_EVENT, SWORDOUT_EVENT_DODGE_UUID,
                event -> this.onDodgeCast(container, event));
    }

    // ------------------------------------------------------------------ listeners

    /** EFN lambda$setupEventListeners$8, using the HF-Yamato sword-out animation and the "keep sheathed" option. */
    private void onAnimationBegin(SkillContainer container, AnimationBeginEvent event) {
        StaticAnimation animation = event.getAnimation();
        AssetAccessor<? extends StaticAnimation> real = animation.getRealAnimation();
        SkillDataManager data = container.getDataManager();

        if (real.equals(EFNHfBladeAnimations.HF_BLADE_KICK_Y)) {
            data.setDataSync(EFNSKillDataKeys.BACKWARD_FORWARD_WINDOW_ACTIVE.get(), false);
            data.setData(EFNSKillDataKeys.BACKWARD_FORWARD_REMAINING_TICKS.get(), 0);
        }

        if (real.equals(HfYamatoAnimations.HF_YAMATO_SWORD_OUT) || real.equals(EFNHfBladeAnimations.HF_BLADE_SWORD_OUT)) {
            data.setDataSync(EFNSKillDataKeys.MANUAL_UNSHEATH.get(), true);
        }

        if (real.equals(EFNHfBladeAnimations.HF_BLADE_GUARD_DASH) || real.equals(EFNHfBladeAnimations.HF_BLADE_TAUNT)) {
            data.setDataSync(EFNSKillDataKeys.MANUAL_UNSHEATH.get(), true);
            this.murasamaSwordOut(container);
        }

        if (!HFYamatoConfig.get(HFYamatoConfig.KEEP_SHEATHED)) {
            // Yamato Up/Down steps count as the air dodge here, like MURASAMA_ROLL_F_AIR
            if (real.equals(EFNHfBladeAnimations.HF_BLADE_JUMP_SECOND)
                    || real.equals(EFNDodgeAnimations.MURASAMA_ROLL_F_AIR)
                    || HfYamatoDodge.isYamatoUpDown(real)) {
                data.setDataSync(EFNSKillDataKeys.MANUAL_UNSHEATH.get(), true);
                this.murasamaSwordOut(container);
            }
        }

        if (animation instanceof MurasamaLivingAnimation || animation instanceof MurasamaMovementAnimation) {
            this.setMurasamaSheathMesh(container, false);
        }
    }

    /** EFN lambda$setupEventListeners$4: draw the blade on guard, unless "keep sheathed" is on. */
    private void onGuardCast(SkillContainer container, SkillCastEvent event) {
        if (HFYamatoConfig.get(HFYamatoConfig.KEEP_SHEATHED)) return;
        Skill skill = event.getSkillContainer().getSkill();
        if (skill instanceof HoldableSkill && (!(skill instanceof WeaponGuardInnateSkill) || WeaponGuardInnateSkill.isGuardCast(event))) {
            this.murasamaSwordOut(container);
        }
    }

    /** EFN lambda$setupEventListeners$6: draw the blade on dodge, unless "keep sheathed" is on. */
    private void onDodgeCast(SkillContainer container, SkillCastEvent event) {
        if (HFYamatoConfig.get(HFYamatoConfig.KEEP_SHEATHED)) return;
        if (WeaponDodgeInnateSkill.isDodgeCast(event)) {
            this.murasamaSwordOut(container);
        }
    }

    /** EFN handleSprintSheathAnimation, playing the HF-Yamato sheath-in-run, and off entirely when the option says so. */
    private void handleYamatoSprintSheath(SkillContainer container, MovementInputEvent event) {
        if (HFYamatoConfig.get(HFYamatoConfig.DISABLE_SPRINT_SHEATH)) return;

        PlayerPatch<?> patch = event.getPlayerPatch();
        Player player = patch.getOriginal();
        SkillDataManager data = container.getDataManager();

        boolean sheathed = data.getDataValue(EFNSKillDataKeys.MURASAMA_SHEATH.get());
        boolean doubleTap = data.getDataValue(EFNSKillDataKeys.IS_DOUBLE_TAP_SPRINT.get());
        boolean sprinting = player.isSprinting();
        boolean manual = data.getDataValue(EFNSKillDataKeys.MANUAL_UNSHEATH.get());

        if (!sprinting && manual) {
            data.setDataSync(EFNSKillDataKeys.MANUAL_UNSHEATH.get(), false);
        }

        if (manual || sheathed || doubleTap || !sprinting) {
            data.setData(EFNSKillDataKeys.SPRINT_SHEATH_TIMER.get(), 0);
            return;
        }

        int timer = data.getDataValue(EFNSKillDataKeys.SPRINT_SHEATH_TIMER.get()) + 1;
        data.setData(EFNSKillDataKeys.SPRINT_SHEATH_TIMER.get(), timer);

        if (timer >= 3) {
            AnimationPlayer base = patch.getAnimator().getPlayerFor(null);
            boolean alreadyPlaying = base != null && base.getAnimation() != null
                    && Objects.equals(base.getAnimation().get(), HfYamatoAnimations.HF_YAMATO_SHEATH_IN_RUN.get());
            if (!alreadyPlaying) {
                patch.playAnimationSynchronized(HfYamatoAnimations.HF_YAMATO_SHEATH_IN_RUN, 0.0F);
            }
            data.setData(EFNSKillDataKeys.SPRINT_SHEATH_TIMER.get(), 0);
        }
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void updateContainer(SkillContainer container) {
        boolean server = !container.getExecutor().isLogicalClient();
        SkillDataManager data = container.getDataManager();

        // EFN's updateDoubleTapSprintState plays HF_BLADE_RUN_COMBAT_2 (fire / flame / smoke) whenever
        // IS_DOUBLE_TAP_SPRINT changes. Remember if that is about to happen so we can play our copy instead.
        boolean doubleTapChanging = server && doubleTapChanging(data);

        super.updateContainer(container);

        if (!server) return;
        ServerPlayerPatch patch = container.getServerExecutor();
        ServerPlayer player = patch.getOriginal();

        if (doubleTapChanging && !doubleTapChanging(data)) {
            // Must follow EFN's exact order: play, THEN reset the living animations and re-apply the item's motions.
            // Playing it after EFN's reset (the previous version) left the looping run animation stuck as the base
            // action, so standing still after a double-tap sprint showed a frozen run/walk pose on the upper body.
            patch.playAnimationSynchronized(HfYamatoAnimations.HF_YAMATO_RUN_COMBAT_2, 0.0F);
            patch.getAnimator().resetLivingAnimations();
            patch.modifyLivingMotionByCurrentItem(false);
        }

        // Old MixinMurasamaSheathEffect cancelled the sheath effect's tick for the Yamato HF-Blade (no buff level-up,
        // no orb ding, no firecharge). Without touching the effect class: keep its counter at 0 so it never reaches 20.
        if (player.hasEffect(EFNMobEffectRegistry.MURASAMA_SHEATH.get())) {
            CompoundTag persistent = player.getPersistentData();
            if (persistent.getInt(SHEATH_TICKS_TAG) != 0) persistent.putInt(SHEATH_TICKS_TAG, 0);
        }

        // EFN sets HfBlade.Air_Dodge (EFN's tree) during MURASAMA_ROLL_F_AIR. Point it at our tree instead,
        // and treat the Yamato Up/Down steps the same way (old equals() redirect).
        AnimationPlayer base = patch.getAnimator().getPlayerFor(null);
        if (base != null && base.getAnimation() != null && base.getAnimation().get() != null) {
            Object current = base.getAnimation().get().getRealAnimation();
            if (Objects.equals(current, EFNDodgeAnimations.MURASAMA_ROLL_F_AIR) || HfYamatoDodge.isYamatoUpDown(current)) {
                setComboNode(player, HfYamatoSkills.Air_Dodge);

            }
        }
    }




    private static boolean doubleTapChanging(SkillDataManager data) {
        if (!data.hasData(EFNSKillDataKeys.IS_DOUBLE_TAP_SPRINT.get()) || !data.hasData(EFNSKillDataKeys.WAS_DOUBLE_TAP_SPRINT.get())) return false;
        return !Objects.equals(data.getDataValue(EFNSKillDataKeys.IS_DOUBLE_TAP_SPRINT.get()),
                data.getDataValue(EFNSKillDataKeys.WAS_DOUBLE_TAP_SPRINT.get()));
    }

    private static void setComboNode(ServerPlayer player, ComboNode node) {
        if (node == null) return;
        player.getCapability(InvinciblePlayerCapabilityProvider.INVINCIBLE_PLAYER).ifPresent(cap -> cap.setCurrentNode(node));
    }
}
