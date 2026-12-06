package net.kenji.efn_hf_yamato.event;

import com.hm.efn.client.sound.EFNSounds;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import yesman.epicfight.gameasset.EpicFightSounds;

/**
 * Sound changes for the HF-Yamato, done with Forge's PlayLevelSoundEvent instead of mixins:
 *  - SWORD_IN (EFN's BLADE_IN event, used by every HF-Blade sheathing animation) becomes EFN's YAMATO_IN
 *    (was MixinLivingEntityPatchSound)
 *  - the respawn-anchor "deplete" sound EFN plays when the sheath buff starts is muted
 *    (was the updateSheathBuff redirect in MixinHFBladePassive)
 *
 * Epic Fight's patch.playSound plays at the entity's exact position, so the sound is matched to the player
 * standing there with an HF-Yamato in the main hand. Fires on the server and on the client.
 */
@Mod.EventBusSubscriber(modid = EFNHFYamato.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HfYamatoSoundEvents {

    private static final ResourceLocation RESPAWN_ANCHOR_DEPLETE = ResourceLocation.fromNamespaceAndPath("minecraft", "block.respawn_anchor.deplete");
    private static final double MATCH_DISTANCE_SQR = 0.25D;

    private HfYamatoSoundEvents() {}

    @SubscribeEvent
    public static void onPlaySoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        Holder<SoundEvent> holder = event.getSound();
        if (holder == null) return;
        SoundEvent sound = holder.value();

        boolean swordIn = sound == EpicFightSounds.SWORD_IN.get();
        boolean deplete = RESPAWN_ANCHOR_DEPLETE.equals(sound.getLocation());
        if (!swordIn && !deplete) return;

        if (!isHfYamatoHolderAt(event.getLevel(), event.getPosition())) return;

        if (deplete) {
            event.setCanceled(true);
        } else {
            event.setSound(EFNSounds.YAMATO_IN.getHolder().orElseGet(() -> Holder.direct(EFNSounds.YAMATO_IN.get())));
        }
    }

    private static boolean isHfYamatoHolderAt(Level level, Vec3 pos) {
        if (level == null || pos == null) return false;
        for (Player player : level.players()) {
            if (player.position().distanceToSqr(pos) <= MATCH_DISTANCE_SQR && HfYamatoHelper.isHoldingHfYamato(player)) {
                return true;
            }
        }
        return false;
    }
}
