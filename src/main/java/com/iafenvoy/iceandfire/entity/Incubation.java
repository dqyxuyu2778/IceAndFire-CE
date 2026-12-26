package com.iafenvoy.iceandfire.entity;

import com.iafenvoy.iceandfire.data.DragonType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

/** Species-specific incubation. Keep the archetype for the native model and movement only. */
public final class Incubation {
    public static final ResourceLocation STARLIGHT = ResourceLocation.fromNamespaceAndPath("eternal_starlight", "starlight");
    public static final int RADIUM_MICRO_RAD = 120;
    private Incubation() {}

    public static boolean custom(String species) {
        return species.equals("stardust") || species.equals("radium");
    }

    public static boolean radioactive(double rate) {
        return Double.isFinite(rate) && rate >= RADIUM_MICRO_RAD / 1_000_000D;
    }

    static boolean matches(DragonType type, ServerLevel level, BlockPos pos) {
        return switch (type.name()) {
            case "stardust" -> STARLIGHT.equals(level.dimension().location());
            case "radium" -> ModList.get().isLoaded("nuclearcraftneohaul") && NuclearCraft.qualifies(level, pos);
            default -> false;
        };
    }

    // Resolve the optional API only when an actual radium egg ticks on a server with NC.
    private static class NuclearCraft {
        private static boolean qualifies(ServerLevel level, BlockPos pos) {
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return false;
            var source = com.nred.nuclearcraft.radiation.RadiationHelper.getRadiationSource(chunk);
            return source != null && radioactive(source.getRadiationLevel());
        }
    }
}
