package net.kenji.efn_hf_yamato.client;

import com.hm.efn.gameasset.EFNSKillDataKeys;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.kenji.efn_hf_yamato.HFYamatoConfig;
import net.kenji.efn_hf_yamato.skill.HfYamatoPassive;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.util.Objects;

/** Client half of "keep the HF-Yamato sheathed across weapon swaps" (port of the old ClientSheathSync HF-Blade entry). */
@Mod.EventBusSubscriber(modid = EFNHFYamato.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HfYamatoClientSheathSync {

    private static boolean wasOn;
    private static boolean armed;
    private static Object sheathAnim;

    private HfYamatoClientSheathSync() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!HFYamatoConfig.get(HFYamatoConfig.KEEP_SHEATHED)) return;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        PlayerPatch<?> patch = EpicFightCapabilities.getPlayerPatch(player);
        if (patch == null) return;

        SkillContainer container = patch.getSkill(SkillSlots.WEAPON_PASSIVE);
        if (container == null || !(container.getSkill() instanceof HfYamatoPassive)) return;
        if (patch.getEntityState().inaction()) return; // don't hide the blade mid-attack

        boolean on = Boolean.TRUE.equals(container.getDataManager().getDataValue(EFNSKillDataKeys.MURASAMA_SHEATH.get()));
        if (!on) { wasOn = false; armed = false; sheathAnim = null; return; }

        Object cur = currentAnim(patch);
        if (!wasOn) { // just became sheathed: remember the animation that did it
            wasOn = true;
            sheathAnim = cur;
        }

        CompoundTag tag = player.getMainHandItem().getOrCreateTag();
        boolean tagOn = tag.getInt(HfYamatoHelper.SHEATH_TAG) == 1;

        if (tagOn) {
            armed = true; // timed event fired (or restored)
        } else if (!armed && !Objects.equals(cur, sheathAnim) && !HFYamatoConfig.get(HFYamatoConfig.UNSHEATH_ON_INTERRUPTED_SHEATH)) {
            armed = true; // sheath animation ended or was interrupted before the event
            tag.putInt(HfYamatoHelper.SHEATH_TAG, 1);
        } else if (armed) {
            tag.putInt(HfYamatoHelper.SHEATH_TAG, 1); // cleared locally while sheathed
        }
    }

    private static Object currentAnim(PlayerPatch<?> patch) {
        AnimationPlayer p = patch.getAnimator().getPlayerFor(null);
        return p == null || p.getAnimation() == null || p.getAnimation().get() == null ? null : p.getAnimation().get().getRealAnimation();
    }
}
