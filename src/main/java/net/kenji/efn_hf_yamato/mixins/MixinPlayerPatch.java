package net.kenji.efn_hf_yamato.mixins;

import com.hm.efn.gameasset.combos.HfBlade;
import net.kenji.efn_hf_yamato.skill.HfYamatoInnate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * EFN finds "the player is using the HF-Blade" with PlayerPatch.getSkill(HfBlade.HfBlade) in:
 * ZansetsuSkill (canExecute / shouldDraw / onScreen), ExecuteSkill.canExecute, StompSkill.canExecute,
 * ZansetsuWheelInput / ZansetsuGestureInput (client tick) and both hasMurasamakill helpers.
 * getSkill(Skill) looks the container up by skill identity, so it never finds the HF-Yamato innate.
 *
 * One narrow fallback here covers all of them instead of a mixin per class: only when the requested skill is
 * EFN's HF-Blade innate and nothing was found, return the weapon-innate container if it holds the HF-Yamato
 * innate (a subclass of HfBladeInnate, so it carries the same data keys).
 */
@Mixin(value = PlayerPatch.class, remap = false)
public abstract class MixinPlayerPatch {

    @Inject(method = "getSkill(Lyesman/epicfight/skill/Skill;)Lyesman/epicfight/skill/SkillContainer;", at = @At("RETURN"), cancellable = true)
    private void efnHfYamato$hfBladeFallback(Skill skill, CallbackInfoReturnable<SkillContainer> cir) {
        if (skill == null || skill != HfBlade.HfBlade) return;
        SkillContainer found = cir.getReturnValue();
        if (found != null && !found.isEmpty()) return;

        SkillContainer innate = ((PlayerPatch<?>) (Object) this).getSkill(SkillSlots.WEAPON_INNATE);
        if (innate != null && innate.getSkill() instanceof HfYamatoInnate) {
            cir.setReturnValue(innate);
        }
    }
}
