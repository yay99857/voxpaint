package com.voxpaint;

import com.voxpaint.data.BrushSettings;
import com.voxpaint.item.BrushItem;
import com.voxpaint.network.ChunkSurfacesClearPayload;
import com.voxpaint.network.ChunkSurfacesSyncPayload;
import com.voxpaint.network.SurfaceUpdatePayload;
import com.voxpaint.network.SyncRegistriesPayload;
import com.voxpaint.network.UpdateBrushPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(VoxPaint.MOD_ID)
public class VoxPaint {
    public static final String MOD_ID = "voxpaint";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredItem<BrushItem> BRUSH = ITEMS.registerItem("brush", BrushItem::new,
            p -> p.stacksTo(1)
                    .rarity(Rarity.RARE)
                    .fireResistant()
                    .component(ModComponents.BRUSH_SETTINGS.get(), BrushSettings.DEFAULT));

    public VoxPaint(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, VoxPaintConfig.SPEC);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        com.voxpaint.gametest.ModTests.register(modBus);

        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BRUSH.get());
            }
        });

        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToServer(UpdateBrushPayload.TYPE, UpdateBrushPayload.STREAM_CODEC, UpdateBrushPayload::handle);
            registrar.playToClient(SurfaceUpdatePayload.TYPE, SurfaceUpdatePayload.STREAM_CODEC, SurfaceUpdatePayload::handle);
            registrar.playToClient(ChunkSurfacesSyncPayload.TYPE, ChunkSurfacesSyncPayload.STREAM_CODEC, ChunkSurfacesSyncPayload::handle);
            registrar.playToClient(ChunkSurfacesClearPayload.TYPE, ChunkSurfacesClearPayload.STREAM_CODEC, ChunkSurfacesClearPayload::handle);
            registrar.playToClient(SyncRegistriesPayload.TYPE, SyncRegistriesPayload.STREAM_CODEC, SyncRegistriesPayload::handle);
        });
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
