package net.kenji.efn_hf_yamato.mixins;

import com.hm.efn.skill.arts.ZansetsuSkill;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.skill.SkillContainer;

/**
 * ZansetsuSkill's private isHoldingWeapon compares the held innate to HfBlade.HfBlade (the rest of the skill
 * looks the innate up with PlayerPatch.getSkill(HfBlade.HfBlade), which MixinPlayerPatch covers).
 */
@Mixin(value = ZansetsuSkill.class, remap = false)
public abstract class MixinZansetsuSkill {

    @Inject(method = "isHoldingWeapon", at = @At("RETURN"), cancellable = true)
    private void efnHfYamato$acceptHfYamato(SkillContainer container, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && HfYamatoHelper.hasHfYamatoInnate(container.getExecutor())) {
            cir.setReturnValue(true);
        }
    }
}
