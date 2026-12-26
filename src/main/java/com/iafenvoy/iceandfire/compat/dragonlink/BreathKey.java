package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Canonical keys. These are neither physical fluids nor the vanilla Ender Dragon's breath item. */
public final class BreathKey extends AEKey {
    private static final Map<String, BreathKey> KEYS = new LinkedHashMap<>();
    public static final AEKeyType TYPE = new Kind();
    private static final MapCodec<BreathKey> CODEC = Codec.STRING.comapFlatMap(
        (String id) -> KEYS.containsKey(id) ? DataResult.success(KEYS.get(id))
                : DataResult.<BreathKey>error(() -> "Unknown dragon breath " + id),
        (BreathKey k) -> k.dragon.id()).fieldOf("dragon");

    final DragonDefinition dragon;
    final ResourceLocation sprite;
    private final ResourceLocation id;
    private BreathKey(DragonDefinition definition) {
        dragon = definition;
        id = DragonLink.id(definition.id() + "_dragon_breath");
        sprite = DragonLink.id("block/" + definition.id() + "_dragon_breath");
    }
    static void register(DragonDefinition def) {
        if (KEYS.putIfAbsent(def.id(), new BreathKey(def)) != null) throw new IllegalStateException(def.id());
    }
    public static BreathKey of(String dragon) { return KEYS.get(dragon); }
    public static Collection<BreathKey> all() { return Collections.unmodifiableCollection(KEYS.values()); }
    public String species() { return dragon.id(); }
    @Override public AEKeyType getType() { return TYPE; }
    @Override public BreathKey dropSecondary() { return this; }
    @Override public Object getPrimaryKey() { return this; }
    @Override public ResourceLocation getId() { return id; }
    @Override public void writeToPacket(RegistryFriendlyByteBuf buf) { buf.writeUtf(species(),48); }
    @Override public CompoundTag toTag(HolderLookup.Provider lookup) {
        var tag = new CompoundTag();
        tag.putString("dragon", species());
        return tag;
    }
    @Override public boolean hasComponents() { return false; }
    @Override protected Component computeDisplayName() {
        return Component.translatable("resource." + DragonLink.ID + "." + id.getPath());
    }
    @Override public void addDrops(long count, List<ItemStack> drops, Level level, BlockPos where) {
        // A network gas has no free-standing container. Accepted forge jobs travel with the port.
    }

    static final class Kind extends AEKeyType {
        Kind() { super(DragonLink.id("dragon_breath"), BreathKey.class, Component.translatable("type.iceandfire.dragon_breath")); }
        @Override public MapCodec<BreathKey> codec() { return BreathKey.CODEC; }
        @Override public int getAmountPerUnit() { return AEKeyType.fluids().getAmountPerUnit(); }
        @Override public int getAmountPerByte() { return AEKeyType.fluids().getAmountPerByte(); }
        @Override public int getAmountPerOperation() { return AEKeyType.fluids().getAmountPerOperation(); }
        @Override public String getUnitSymbol() { return AEKeyType.fluids().getUnitSymbol(); }
        @Override public BreathKey readFromPacket(RegistryFriendlyByteBuf buf) {
            String id = buf.readUtf(48);
            var key = of(id);
            if (key == null) throw new io.netty.handler.codec.DecoderException("Different dragon catalogs: " + id);
            return key;
        }
        @Override public BreathKey loadKeyFromTag(HolderLookup.Provider lookup, CompoundTag tag) {
            return of(tag.getString("dragon"));
        }
    }
}
