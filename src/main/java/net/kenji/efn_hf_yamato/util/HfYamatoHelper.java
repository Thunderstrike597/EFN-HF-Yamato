package net.kenji.efn_hf_yamato.util;

import net.kenji.efn_hf_yamato.item.ModItems;
import net.kenji.efn_hf_yamato.skill.HfYamatoInnate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/** Shared checks so every class decides "is this the HF-Yamato?" the same way. */
public final class HfYamatoHelper {

    /** EFN's item tag that drives the sheathed/drawn mesh (1 = sheathed). */
    public static final String SHEATH_TAG = "murasama_sheath";

    private HfYamatoHelper() {}

    public static boolean isHfYamato(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ModItems.HF_YAMATO.isPresent() && stack.is(ModItems.HF_YAMATO.get());
    }

    public static boolean isHoldingHfYamato(LivingEntity entity) {
        return entity != null && isHfYamato(entity.getMainHandItem());
    }

    /** Same test EFN uses for the HF-Blade (the main-hand item's innate skill), but for the HF-Yamato innate. */
    public static boolean hasHfYamatoInnate(PlayerPatch<?> patch) {
        if (patch == null || patch.getOriginal() == null) return false;
        Player player = patch.getOriginal();
        ItemStack stack = player.getMainHandItem();
        CapabilityItem cap = EpicFightCapabilities.getItemStackCapability(stack);
        if (cap == null) return false;
        Skill innate = cap.getInnateSkill(patch, stack);
        return innate instanceof HfYamatoInnate;
    }

    /** True when the held HF-Yamato currently renders/acts as sheathed. */
    public static boolean isSheathed(Player player) {
        if (player == null) return false;
        ItemStack stack = player.getMainHandItem();
        CompoundTag tag = stack.getTag();
        return isHfYamato(stack) && tag != null && tag.getInt(SHEATH_TAG) == 1;
    }
}
