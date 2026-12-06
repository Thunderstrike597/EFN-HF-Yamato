package net.kenji.efn_hf_yamato.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import yesman.epicfight.api.animation.property.AnimationEvent;

/** Read the trigger time of an Epic Fight InTimeEvent. */
@Mixin(value = AnimationEvent.InTimeEvent.class, remap = false)
public interface AccessorInTimeEvent {
    @Accessor("time")
    float ef_uchi$getTime();
}
