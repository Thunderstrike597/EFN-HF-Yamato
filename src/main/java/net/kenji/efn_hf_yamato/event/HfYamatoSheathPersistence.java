package net.kenji.efn_hf_yamato.event;

import com.hm.efn.gameasset.EFNSKillDataKeys;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.kenji.efn_hf_yamato.HFYamatoConfig;
import net.kenji.efn_hf_yamato.skill.HfYamatoPassive;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Server half of "keep the HF-Yamato sheathed across weapon swaps".
 * Port of the HF-Blade entry of the old UchigatanaSheathManager, specialised to the HF-Yamato passive.
 * Client half: {@link net.kenji.efn_hf_yamato.client.HfYamatoClientSheathSync}.
 */
@Mod.EventBusSubscriber(modid = EFNHFYamato.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HfYamatoSheathPersistence {

    private static final String TAG_SHEATHED = "efn_hf_yamato_last_sheathed";
    private static final String TAG_WAS_PASSIVE = "efn_hf_yamato_was_passive";
    private static final String TAG_RENDERED = "efn_hf_yamato_tag_rendered";

    private static final class Track { boolean wasOn; Object sheathAnim; }
    private static final Map<UUID, Track> TRACK = new HashMap<>();

    private HfYamatoSheathPersistence() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!HFYamatoConfig.get(HFYamatoConfig.KEEP_SHEATHED)) return;

        PlayerPatch<?> patch = EpicFightCapabilities.getPlayerPatch(player);
        if (patch == null) return;
        SkillContainer container = patch.getSkill(SkillSlots.WEAPON_PASSIVE);
        if (container == null) return;

        CompoundTag data = player.getPersistentData();
        boolean isYamato = container.getSkill() instanceof HfYamatoPassive;
        boolean wasYamato = data.getBoolean(TAG_WAS_PASSIVE);

        if (isYamato) {
            boolean justSwappedToSheathed = !wasYamato && data.getBoolean(TAG_SHEATHED);
            if (justSwappedToSheathed) {
                restoreSheath(container);
            }

            boolean sheathed = isSheathed(container);
            data.putBoolean(TAG_SHEATHED, sheathed);

            if (sheathed) {
                Track t = TRACK.computeIfAbsent(player.getUUID(), k -> new Track());
                Object cur = currentAnim(patch);
                if (!t.wasOn) { t.wasOn = true; t.sheathAnim = cur; } // the animation that started the sheathing

                CompoundTag itemTag = player.getMainHandItem().getOrCreateTag();
                boolean tagOn = itemTag.getInt(HfYamatoHelper.SHEATH_TAG) == 1;

                if (justSwappedToSheathed) {
                    if (!tagOn) itemTag.putInt(HfYamatoHelper.SHEATH_TAG, 1);
                    data.putBoolean(TAG_RENDERED, true);
                } else if (tagOn) {
                    data.putBoolean(TAG_RENDERED, true); // EFN's timed mesh event fired
                } else if (data.getBoolean(TAG_RENDERED)) {
                    if (!patch.getEntityState().inaction()) itemTag.putInt(HfYamatoHelper.SHEATH_TAG, 1); // cleared while sheathed: restore
                } else if (HFYamatoConfig.get(HFYamatoConfig.UNSHEATH_ON_INTERRUPTED_SHEATH) && !Objects.equals(cur, t.sheathAnim)) {
                    ((HfYamatoPassive) container.getSkill()).murasamaSwordOut(container); // sheathing never reached the timed event
                    TRACK.remove(player.getUUID());
                }
            } else {
                data.putBoolean(TAG_RENDERED, false);
                TRACK.remove(player.getUUID());
            }
        }

        if (isYamato != wasYamato) {
            data.putBoolean(TAG_WAS_PASSIVE, isYamato);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACK.remove(event.getEntity().getUUID());
    }

    private static boolean isSheathed(SkillContainer container) {
        return Boolean.TRUE.equals(container.getDataManager().getDataValue(EFNSKillDataKeys.MURASAMA_SHEATH.get()));
    }

    private static void restoreSheath(SkillContainer container) {
        container.getDataManager().setDataSync(EFNSKillDataKeys.MURASAMA_SHEATH.get(), true);
        container.getServerExecutor().modifyLivingMotionByCurrentItem(false);
    }

    private static Object currentAnim(PlayerPatch<?> patch) {
        AnimationPlayer p = patch.getAnimator().getPlayerFor(null);
        return p == null || p.getAnimation() == null || p.getAnimation().get() == null ? null : p.getAnimation().get().getRealAnimation();
    }
}
