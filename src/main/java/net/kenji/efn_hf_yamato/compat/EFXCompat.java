package net.kenji.efn_hf_yamato.compat;

import com.asanginxst.epicfightx.gameassets.animations.AnimationsX;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;

public class EFXCompat {
    public static AnimationManager.AnimationAccessor<? extends StaticAnimation> getHFBladeSwapAnimation(LivingMotion livingMotion, AnimationManager.AnimationAccessor<? extends StaticAnimation> original){
        if(EFNHFYamato.EFX_LOADED) {
            if (livingMotion.equals(LivingMotions.RUN)) {
                return AnimationsX.BIPED_RUN_UCHIGATANA_SHEATHING;
            } else if (livingMotion.equals(LivingMotions.JUMP)) {
                return AnimationsX.BIPED_JUMP;
            } else if (livingMotion.equals(LivingMotions.FALL)) {
                return AnimationsX.BIPED_FALL;
            }
        }
        return original;
    }
}
