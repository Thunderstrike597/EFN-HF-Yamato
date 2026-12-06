package net.kenji.efn_hf_yamato;

import com.hm.efn.registries.EFNItem;
import com.mojang.logging.LogUtils;
import net.kenji.efn_hf_yamato.gameasset.EFNHFYamatoWeaponCategories;
import net.kenji.efn_hf_yamato.gameasset.HfYamatoAnimations;
import net.kenji.efn_hf_yamato.item.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLLoader;
import org.slf4j.Logger;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/**
 * EFN HF-Yamato: adds the HF-Yamato item (Yamato + EFN HF-Blade) without changing EFN's own HF-Blade.
 *
 * Registration overview (all on the mod bus):
 *  - items:        {@link ModItems#ITEMS} (+ creative tab entry in {@link ModItems})
 *  - animations:   {@link HfYamatoAnimations#register}
 *  - skills:       {@link net.kenji.efn_hf_yamato.gameasset.HfYamatoSkills} (SkillBuildEvent subscriber)
 *  - weapon preset {@link net.kenji.efn_hf_yamato.gameasset.EFNHFYamatoWeaponCapabilityPresets} (subscriber)
 *  - item renderer {@link net.kenji.efn_hf_yamato.client.ClientSetupEvents} (client-only subscriber)
 */
@Mod(EFNHFYamato.MODID)
public class EFNHFYamato {

    public static final String MODID = "efn_hf_yamato";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static boolean isLoaded(String modid) {
        return FMLLoader.getLoadingModList().getModFileById(modid) != null;
    }

    public static final boolean EFX_LOADED =
            isLoaded("epicfightx");
    public EFNHFYamato() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        modEventBus.addListener(HfYamatoAnimations::register);

        // Kept registered so the category exists for datapacks/other mods; the preset itself uses TACHI
        // because EFN's MurasamaParry only has guard motions for TACHI (see EFNHFYamatoWeaponCapabilityPresets).
        WeaponCategory.ENUM_MANAGER.registerEnumCls(MODID, EFNHFYamatoWeaponCategories.class);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HFYamatoConfig.SPEC, MODID + "-common.toml");
    }
}
