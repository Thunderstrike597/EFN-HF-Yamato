package net.kenji.efn_hf_yamato.mixins;

import com.hm.efn.skill.guard.MurasamaParry;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.skill.SkillContainer;

/**
 * The HF-Yamato innate inherits EFN's guard (WeaponGuardInnateSkill.getGuardSkill() = MURASAMA_PARRY), but
 * MurasamaParry.canExecute calls the private isHoldingMurasama, which only accepts EFN's Murasama / HF-Blade innate.
 * Widening that one check is the smallest way to let the HF-Yamato guard and parry.
 */
@Mixin(value = MurasamaParry.class, remap = false)
public abstract class MixinMurasamaParry {

    @Inject(method = "isHoldingMurasama", at = @At("RETURN"), cancellable = true)
    private void efnHfYamato$acceptHfYamato(SkillContainer container, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && HfYamatoHelper.hasHfYamatoInnate(container.getExecutor())) {
            cir.setReturnValue(true);
        }
    }
}
