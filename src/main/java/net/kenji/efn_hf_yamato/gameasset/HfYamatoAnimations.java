package net.kenji.efn_hf_yamato.gameasset;

import com.hm.efn.animations.types.murasama.MurasamaAnimationUtils;
import com.hm.efn.animations.types.murasama.MurasamaAttackAnimation;
import com.hm.efn.animations.types.murasama.MurasamaLivingAnimation;
import com.hm.efn.animations.types.murasama.MurasamaMovementAnimation;
import com.hm.efn.animations.types.murasama.MurasamaPhase;
import com.hm.efn.gameasset.animations.EFNHfBladeAnimations;
import com.hm.efn.gameasset.animations.EFNStunAnimations;
import com.merlin204.avalon.util.AvalonEventUtils;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationEvent.InTimeEvent;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.EpicFightSounds;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.world.damagesource.StunType;

/**
 * HF-Yamato's own copies of the EFN HF-Blade animations that the old mod changed with
 * MixinEFNHFBladeAnimations. EFN's originals are left untouched.
 *
 * Where the JSON is EFN's own (sword out, sheath in) the accessor is registered in our namespace and
 * pointed at EFN's file with setResourceLocation, so no EFN asset is copied.
 * Where you already ship a Yamato version of the JSON (sheath_in_run, run_combat_1/2, y_alt) our file is used.
 */
public final class HfYamatoAnimations {

    /** Old mod: sheath-in-run BLADE_IN + mesh both moved from 1.0F / 1.1F to this. */
    public static final float SHEATH_RUN_EVENT_TIME = 0.60F;
    /** Old mod: sheath-in BLADE_IN (0.8F) + mesh (0.9F) both moved to this. */
    public static final float SHEATH_IN_TIME = 0.665F;
    /** Old mod: sword-out mesh time moved from 0.15F to this. */
    public static final float SWORD_OUT_MESH_TIME = 0.8F;
    public static final float SWORD_OUT_RUN_MESH_TIME = 0.14F;


    public static AnimationManager.AnimationAccessor<MurasamaLivingAnimation> HF_YAMATO_SWORD_OUT;
    public static AnimationManager.AnimationAccessor<MurasamaLivingAnimation> HF_YAMATO_SWORD_OUT_RUN;
    public static AnimationManager.AnimationAccessor<MurasamaLivingAnimation> HF_YAMATO_SHEATH_IN;
    public static AnimationManager.AnimationAccessor<MurasamaLivingAnimation> HF_YAMATO_SHEATH_IN_RUN;
    public static AnimationManager.AnimationAccessor<MurasamaMovementAnimation> HF_YAMATO_RUN_COMBAT_1;
    public static AnimationManager.AnimationAccessor<MurasamaMovementAnimation> HF_YAMATO_RUN_COMBAT_2;
    public static AnimationManager.AnimationAccessor<MurasamaAttackAnimation> HF_YAMATO_Y_ALT;

    private HfYamatoAnimations() {}

    public static void register(AnimationManager.AnimationRegistryEvent event) {
        event.newBuilder(EFNHFYamato.MODID, HfYamatoAnimations::build);
    }

    private static void build(AnimationManager.AnimationBuilder builder) {

        // EFN lambda$build$23 with BLADE_IN (0.8F) and the mesh event (0.9F) at 0.665F
        HF_YAMATO_SHEATH_IN = builder.nextAccessor("biped/hf_blade/living/hf_blade_sheath_in", accessor -> {
            MurasamaLivingAnimation anim = new MurasamaLivingAnimation(0.15F, false, accessor, Armatures.BIPED);
            anim.setResourceLocation("efn", "biped/hf_blade/living/hf_blade_sheath_in");
            anim.addEvents(
                    InTimeEvent.create(SHEATH_IN_TIME, EFNHfBladeAnimations.BLADE_IN, AnimationEvent.Side.BOTH),
                    EFNHfBladeAnimations.setMurasamaSheathMesh(SHEATH_IN_TIME, true));
            anim.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(true, true));
            anim.addEvents(StaticAnimationProperty.ON_END_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(true, true));
            return anim;
        });
        // Same as the old mod's EFNCompatAnimations.HF_BLADE_Y_ALT
        HF_YAMATO_Y_ALT = builder.nextAccessor("biped/hf_blade/skill/hf_blade_y_alt", accessor ->{

            MurasamaAttackAnimation anim = (MurasamaAttackAnimation) new MurasamaAttackAnimation(0.1F, accessor, Armatures.BIPED, 1.0F, 1.0F, new MurasamaPhase[]{

                    MurasamaAnimationUtils.createCustomStunPhase(32, 46, 50, InteractionHand.MAIN_HAND, 1.0F, 1.0F,
                            ((HumanoidArmature) Armatures.BIPED.get()).toolR, (Collider) null,
                            EFNStunAnimations.BIPED_HIT_GROUND_L0, EFNStunAnimations.BIPED_HIT_GROUND_L0)})
                    .addProperty(AnimationProperty.AttackPhaseProperty.HIT_SOUND, (SoundEvent) EpicFightSounds.BLADE_RUSH_FINISHER.get())
                    .addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, (SoundEvent) EpicFightSounds.WHOOSH_SHARP.get())
                    .addProperty(AnimationProperty.AttackPhaseProperty.STUN_TYPE, StunType.HOLD)
                    .addProperty(AnimationProperty.AttackAnimationProperty.EXTRA_COLLIDERS, 2)
                    .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER,
                            (AnimationProperty.PlaybackSpeedModifier) (dynamicAnimation, livingEntityPatch, v, v1, v2) -> dynamicAnimation.isLinkAnimation() ? 1.0F : 1.05F)
                    .addEvents(new AnimationEvent[]{
                            AvalonEventUtils.simpleCameraShake(33, 5, 2.0F, 2.0F, 3.0F),
                            InTimeEvent.create(0.26F, EFNHfBladeAnimations.BLADE_IN, AnimationEvent.Side.BOTH),
                            InTimeEvent.create(0.553F, EFNHfBladeAnimations.BLADE_OUT, AnimationEvent.Side.LOCAL_CLIENT)});
            anim.setResourceLocation("efn",  "biped/hf_blade/skill/hf_blade_y");
            return anim;
        });
        // EFN lambda$build$22 with the mesh event at 0.8F instead of 0.15F
        HF_YAMATO_SWORD_OUT = builder.nextAccessor("biped/hf_yamato/living/hf_yamato_sword_out", accessor -> {
            MurasamaLivingAnimation anim = new MurasamaLivingAnimation(0.1F, false, accessor, Armatures.BIPED);
            anim.addEvents(StaticAnimationProperty.ON_END_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(false, false));
            anim.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(false, true));
            anim.addEvents(EFNHfBladeAnimations.setMurasamaSheathMesh(SWORD_OUT_MESH_TIME, false));
            return anim;
        });
        // EFN lambda$build$22 with the mesh event at 0.8F instead of 0.15F
        HF_YAMATO_SWORD_OUT_RUN = builder.nextAccessor("biped/hf_yamato/living/hf_yamato_sword_out_run", accessor -> {
            MurasamaLivingAnimation anim = new MurasamaLivingAnimation(0.1F, false, accessor, Armatures.BIPED);
            anim.addEvents(StaticAnimationProperty.ON_END_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(false, false));
            anim.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(false, true));
            anim.addEvents(EFNHfBladeAnimations.setMurasamaSheathMesh(SWORD_OUT_RUN_MESH_TIME, false));
            return anim;
        });
        // EFN lambda$build$24 with BLADE_IN (1.0F) and the mesh event (1.1F) at 0.60F; JSON is your Yamato version
        HF_YAMATO_SHEATH_IN_RUN = builder.nextAccessor("biped/hf_yamato/living/hf_yamato_sheath_in_run", accessor -> {
            MurasamaLivingAnimation anim = new MurasamaLivingAnimation(0.15F, false, accessor, Armatures.BIPED);
            anim.addEvents(
                    InTimeEvent.create(SHEATH_RUN_EVENT_TIME, EFNHfBladeAnimations.BLADE_IN, AnimationEvent.Side.BOTH),
                    EFNHfBladeAnimations.setMurasamaSheathMesh(SHEATH_RUN_EVENT_TIME, true));
            anim.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(true, true));
            anim.addEvents(StaticAnimationProperty.ON_END_EVENTS, EFNHfBladeAnimations.MurasamaSheathEvent(true, true));
            return anim;
        });

        // EFN lambda$build$36; JSON is your Yamato version
        HF_YAMATO_RUN_COMBAT_1 = builder.nextAccessor("biped/hf_yamato/living/hf_yamato_run_combat_1",
                accessor -> new MurasamaMovementAnimation(0.15F, true, accessor, Armatures.BIPED, 1.07F));

        // EFN lambda$build$38 WITHOUT the fire ambient / flame / smoke events (the old mod skipped them)
        HF_YAMATO_RUN_COMBAT_2 = builder.nextAccessor("biped/hf_yamato/living/hf_yamato_run_combat_2",
                accessor -> new MurasamaMovementAnimation(0.15F, true, accessor, Armatures.BIPED, 1.1F));

    };
}
