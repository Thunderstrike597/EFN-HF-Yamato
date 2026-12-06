package net.kenji.efn_hf_yamato.mixins;

import com.hm.efn.animations.types.murasama.MurasamaAttackAnimation;
import com.hm.efn.skill.weapon_passive.HfBladePassive;
import net.kenji.efn_hf_yamato.HFYamatoConfig;
import net.kenji.efn_hf_yamato.skill.HfYamatoPassive;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.client.input.MovementDirection;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.entity.eventlistener.MovementInputEvent;

/**
 * Kept as a mixin because these are private HfBladePassive methods called from inside EFN's own
 * updateContainer / movement handler, so a subclass cannot reach them.
 * Every injection only changes behaviour when "this" is the HF-Yamato passive; EFN's HF-Blade is untouched.
 */
@Mixin(value = HfBladePassive.class, remap = false)
public abstract class MixinHfBladePassive {


    @Unique
    private static boolean isAttackAnimation(PlayerPatch<?> patch){
        AnimationPlayer player = patch.getAnimator().getPlayerFor(null);
        if (player == null || player.getAnimation() == null || player.getAnimation().get() == null) return false;

        DynamicAnimation playing = player.getAnimation().get();
        return playing.getRealAnimation().get() instanceof MurasamaAttackAnimation;
    }
    /**
     * isHoldingWeapon compares the held innate to HfBlade.HfBlade. Without this, updateSheathBuff would add the
     * sheath buff and then remove it again every tick for the HF-Yamato.
     */
    @Inject(method = "isHoldingWeapon", at = @At("RETURN"), cancellable = true)
    private void efnHfYamato$holdingHfYamato(SkillContainer container, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (Object) this instanceof HfYamatoPassive
                && HfYamatoHelper.hasHfYamatoInnate(container.getExecutor())) {
            cir.setReturnValue(true);
        }
    }

    /** Old maybeCancelSprintBoost: no sprint speed boost for the HF-Yamato when the option is on. */
    @Inject(method = "applySprintSpeedBoost", at = @At("HEAD"), cancellable = true)
    private void efnHfYamato$cancelSprintBoost(SkillContainer container, CallbackInfo ci) {
        if ((Object) this instanceof HfYamatoPassive && HFYamatoConfig.get(HFYamatoConfig.CANCEL_SPEED_BOOST)) {
            ci.cancel();
        }
    }

    /**
     * Old maybeChangeDoubleJumpAnim: Phantom Ascent flip (forward / backward by input) instead of HF_BLADE_JUMP_SECOND.
     *
     * Deliberately an @Inject at TAIL, not a @Redirect: two @Redirects on the same call cannot coexist, so a
     * redirect here crashed together with ef_uchigatana_adjustments' redirect of the same playAnimationSynchronized.
     * TAIL is the final return only (after EFN plays JUMP_SECOND), not the early return when the jump is cancelled,
     * and we simply play the flip over it in the same tick. Injects stack, so this works next to any redirect.
     */
    @Inject(method = "executeDoubleJump", at = @At("TAIL"))
    private void efnHfYamato$doubleJumpAnim(SkillContainer container, MovementInputEvent event, CallbackInfo ci) {
        if (!((Object) this instanceof HfYamatoPassive) || !HFYamatoConfig.get(HFYamatoConfig.CHANGE_DOUBLE_JUMP_ANIM)) return;

        boolean backward = MovementDirection.fromInputState(event.getInputState()).vertical() < 0;
        event.getPlayerPatch().playAnimationSynchronized(backward ? Animations.BIPED_PHANTOM_ASCENT_BACKWARD : Animations.BIPED_PHANTOM_ASCENT_FORWARD, 0.0F);
    }
}
