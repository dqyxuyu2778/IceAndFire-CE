package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.registry.IafBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Reads only loaded blocks. No tick, entity scan, POI or forced chunk ticket is required. */
final class ForgeStructure {
    private ForgeStructure() {}
    record Match(String dragon, Direction toCore) {}
    static Match find(Level level,BlockPos port) {
        if (level==null || !level.isLoaded(port) || !level.getBlockState(port).is(DragonAe.PORT.get())) return null;
        Match found=null;
        for (var side:Direction.Plane.HORIZONTAL) {
            BlockPos center=port.relative(side);
            if (!level.isLoaded(center)) continue;
            var block=level.getBlockState(center).getBlock();
            for (var e:DragonAe.CORES.entrySet()) {
                if (e.getValue().get()!=block) continue;
                if (formed(level,center,port,block,e.getKey())) {
                    if (found!=null) return null;
                    found=new Match(e.getKey(),side);
                }
                break;
            }
        }
        return found;
    }

    private static boolean formed(Level level,BlockPos center,BlockPos port,Block core,String type) {
        var wall=part(type,"brick");
        var input=part(type,"input");
        if (input==null || wall==null) return false;
        var cursor=new BlockPos.MutableBlockPos();
        return ForgeShape.valid((x,y,z) -> {
            cursor.setWithOffset(center,x,y,z);
            if (!level.isLoaded(cursor)) return ForgeShape.Part.OTHER;
            var here=level.getBlockState(cursor).getBlock();
            if (here==wall) return ForgeShape.Part.WALL;
            if (here==IafBlocks.DRAGON_BONE_BLOCK.get()) return ForgeShape.Part.CORNER;
            if (here==core) return ForgeShape.Part.CORE;
            if (here==input) return ForgeShape.Part.BREATH;
            if (here==DragonAe.PORT.get() && cursor.equals(port)) return ForgeShape.Part.INTERFACE;
            return ForgeShape.Part.OTHER;
        });
    }
    static Block part(String id,String part) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("iceandfire",
                "dragonforge_" + id + "_" + part)).orElse(null);
    }
}
