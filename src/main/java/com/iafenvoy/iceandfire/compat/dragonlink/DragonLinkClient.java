package com.iafenvoy.iceandfire.compat.dragonlink;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The dragon blood renderer works even when no storage mod is present. */
public final class DragonLinkClient {
    private DragonLinkClient() {}

    // Pack-provided blood is already colored. Keep the archetype + tint path
    // for all species that don't ship a complete pair of sprites.
    private static volatile Set<String> distinctBlood = Set.of();
    private static void resourceListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var available = new HashSet<String>();
            for (var blood : DragonLink.BLOOD.values()) {
                if (blood.species.builtIn()) continue;
                String path = "textures/fluid/" + blood.species.bloodId();
                if (manager.getResource(DragonLink.id(path + "_still.png")).isPresent()
                        && manager.getResource(DragonLink.id(path + "_flow.png")).isPresent())
                    available.add(blood.species.id());
            }
            distinctBlood = Set.copyOf(available);
        });
    }

    public static void install(IEventBus bus) {
        bus.addListener(DragonLinkClient::fluids);
        bus.addListener(DragonLinkClient::resourceListeners);
        bus.addListener(DragonLinkClient::setup);
        if (ModList.get().isLoaded("ae2")) BreathRenderer.install(bus);
        if (LinkFeatures.detect().nest()) NestRenderer.install(bus);
    }

    public static void fluids(RegisterClientExtensionsEvent event) {
        for (var blood: DragonLink.BLOOD.values()) {
            var base = "fluid/" + blood.species.base() + "_dragon_blood";
            event.registerFluidType(new IClientFluidTypeExtensions() {
                final ResourceLocation still = DragonLink.id(base + "_still");
                final ResourceLocation flow = DragonLink.id(base + "_flow");
                final ResourceLocation ownStill = DragonLink.id("fluid/" + blood.species.bloodId() + "_still");
                final ResourceLocation ownFlow = DragonLink.id("fluid/" + blood.species.bloodId() + "_flow");
                private boolean distinct() { return distinctBlood.contains(blood.species.id()); }
                @Override public ResourceLocation getStillTexture() { return distinct() ? ownStill : still; }
                @Override public ResourceLocation getFlowingTexture() { return distinct() ? ownFlow : flow; }
                @Override public int getTintColor() {
                    return blood.species.builtIn() || distinct() ? 0xffffffff : 0xff000000 | blood.species.tint();
                }
            },blood.type.get());
        }
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> DragonLink.BLOOD.values().forEach(b -> {
            ItemBlockRenderTypes.setRenderLayer(b.still.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(b.flowing.get(), RenderType.translucent());
        }));
    }
}
