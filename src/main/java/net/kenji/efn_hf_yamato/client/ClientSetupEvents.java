package net.kenji.efn_hf_yamato.client;

import net.kenji.efn_hf_yamato.EFNHFYamato;
import net.kenji.efn_hf_yamato.client.render.HFYamatoRender;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import yesman.epicfight.api.client.forgeevent.PatchedRenderersEvent;

/** Client-only registrations (was added to the mod bus unconditionally, which would load client classes on a server). */
@Mod.EventBusSubscriber(modid = EFNHFYamato.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetupEvents {

    /** Matches "renderer": "efn_hf_yamato:mesh_item_hf_yamato" in assets/efn_hf_yamato/item_skins/hf_yamato.json. */
    public static final ResourceLocation HF_YAMATO_RENDERER = ResourceLocation.fromNamespaceAndPath(EFNHFYamato.MODID, "mesh_item_hf_yamato");

    private ClientSetupEvents() {}

    @SubscribeEvent
    public static void registerItemRenderer(PatchedRenderersEvent.RegisterItemRenderer event) {
        event.addItemRenderer(HF_YAMATO_RENDERER, HFYamatoRender::new);
    }
}
