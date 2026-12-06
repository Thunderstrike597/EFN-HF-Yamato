package net.kenji.efn_hf_yamato.item;

import com.hm.efn.item.custom.HfBladeItem;
import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = EFNHFYamato.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModItems {
    // Own namespace (was "efn", which would have registered efn:hf_yamato inside EFN's namespace)
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EFNHFYamato.MODID);

    /**
     * HfBladeItem keeps EFN's item-level HF-Blade behaviour (no fall damage, jump boost, no knockback, ...),
     * which EFN checks with "instanceof HfBladeItem". The old mod lowered EFN's damage from 9 to 2;
     * this keeps your value of 7. Change it here if you want the old number.
     */
    public static final RegistryObject<Item> HF_YAMATO = ITEMS.register("hf_yamato",
            () -> new HfBladeItem(Tiers.NETHERITE, 2, -2.8F, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    @SubscribeEvent
    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(HF_YAMATO);
        }
    }
}
