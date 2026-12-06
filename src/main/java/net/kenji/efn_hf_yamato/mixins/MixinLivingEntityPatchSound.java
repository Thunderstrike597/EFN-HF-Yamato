package net.kenji.efn_hf_yamato.mixins;

import com.hm.efn.client.sound.EFNSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import yesman.epicfight.gameasset.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

@Mixin(value = HurtableEntityPatch.class, remap = false)
public abstract class MixinLivingEntityPatchSound {

    @Unique
    private static final ResourceLocation EFNHFYAMATO$HF_YAMATO = new ResourceLocation("efn_hf_yamato", "hf_yamato");

    @ModifyVariable(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FFF)V",
                    at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private SoundEvent efUchi$swapSheathSound(SoundEvent sound) {
        if (sound != EpicFightSounds.SWORD_IN.get()) return sound;

        LivingEntityPatch<?> self = (LivingEntityPatch<?>) (Object) this;
        ItemStack main = self.getOriginal().getMainHandItem();

        if (!EFNHFYAMATO$HF_YAMATO.equals(ForgeRegistries.ITEMS.getKey(main.getItem()))) return sound;

        return EFNSounds.YAMATO_IN.get();
    }
}