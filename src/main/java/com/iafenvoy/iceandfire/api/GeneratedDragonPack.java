package com.iafenvoy.iceandfire.api;

import com.google.gson.Gson;
import com.iafenvoy.iceandfire.compat.dragonlink.DragonLink;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Low priority, in memory, rebuilt on pack reload. Models point to upstream
 * textures. A resource pack or datapack can replace any generated file.
 */
public final class GeneratedDragonPack extends AbstractPackResources {
    private final PackType side;
    private final Map<ResourceLocation,IoSupplier<InputStream>> resources = new LinkedHashMap<>();
    private final Set<String> namespaces;
    private static final Gson GSON = new Gson();

    public static void add(AddPackFindersEvent event) {
        if (!DragonCatalog.frozen()) return;
        event.addRepositorySource(consumer -> {
            var info = new PackLocationInfo("iceandfire:dragon_defaults", Component.literal("Ice and Fire dragon defaults"), PackSource.BUILT_IN, Optional.empty());
            Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
                @Override public PackResources openPrimary(PackLocationInfo loc) {
                    return new GeneratedDragonPack(loc, event.getPackType(), false);
                }
                @Override public PackResources openFull(PackLocationInfo loc, Pack.Metadata meta) {
                    return new GeneratedDragonPack(loc, event.getPackType(), true);
                }
            };
            consumer.accept(Objects.requireNonNull(Pack.readMetaAndCreate(info, supplier, event.getPackType(),
                    new PackSelectionConfig(true, Pack.Position.BOTTOM, true))).hidden());
        });
    }

    private GeneratedDragonPack(PackLocationInfo info, PackType side, boolean full) {
        super(info);
        this.side = side;
        // Even the three original species supply blood, industrial forms and optional integrations.
        if (full) DragonLink.defaults(side == PackType.CLIENT_RESOURCES)
                .forEach((path, source) -> resources.put(ResourceLocation.parse(path), source::get));
        namespaces = resources.keySet().stream().map(ResourceLocation::getNamespace)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    @Override public IoSupplier<InputStream> getRootResource(String... path) {
        if (path.length != 1 || !path[0].equals(PACK_META)) return null;
        int format = SharedConstants.getCurrentVersion().getPackVersion(side);
        return () -> new ByteArrayInputStream(GSON.toJson(Map.of("pack",Map.of("pack_format",format,
                "description","Generated dragon defaults"))).getBytes(StandardCharsets.UTF_8));
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation key) {
        return type == side ? resources.get(key) : null;
    }
    @Override public void listResources(PackType type, String namespace, String prefix, ResourceOutput out) {
        if (type != side || !getNamespaces(type).contains(namespace)) return;
        String filter = prefix.isEmpty() || prefix.endsWith("/") ? prefix : prefix+"/";
        resources.forEach((id, data) -> { if (id.getNamespace().equals(namespace) && id.getPath().startsWith(filter)) out.accept(id, data); });
    }
    @Override public Set<String> getNamespaces(PackType type) { return type == side ? namespaces : Set.of(); }
    @Override public void close() {}
}
