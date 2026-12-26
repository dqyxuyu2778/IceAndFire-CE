package com.iafenvoy.iceandfire.compat.jei;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.compat.ponder.HatchModels;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.item.block.entity.EggInIceBlockEntity;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.mojang.math.Axis;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import com.iafenvoy.iceandfire.compat.client.LocalClip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;

/** Live miniatures of the same Ponder scenes. No ticking of eggs, AI or client-world entities. */
final class HatchScene {
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);
    private final Level level;
    private final String species;
    private final PonderLevel stage;
    private final BlockPos[] ground = new BlockPos[9];
    private DragonColor variant;
    private DragonEggEntity egg;
    private DragonBaseEntity baby;

    HatchScene(Level level, String species) {
        this.level = level;
        this.species = species;
        stage = new PonderLevel(BlockPos.ZERO, level);
        for (int i = 0; i < 9; i++) ground[i] = CENTER.offset(i % 3 - 1, -1, i / 3 - 1);
        loadGround();
        if (species.equals("fire") || species.equals("abyss")) stage.setBlock(CENTER, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (species.equals("ice")) stage.setBlock(CENTER, IafBlocks.EGG_IN_ICE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Read just the centre 3x3 of the storyboard. It contains no entities or tile data. */
    private void loadGround() {
        var id = IceAndFire.id("ponder/incubation_" + species + ".nbt");
        try (var input = Minecraft.getInstance().getResourceManager().open(id)) {
            var data = NbtIo.readCompressed(input, NbtAccounter.create(1 << 20));
            var palette = data.getList("palette", Tag.TAG_COMPOUND);
            var cells = data.getList("blocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < cells.size(); i++) {
                var cell = cells.getCompound(i);
                var pos = cell.getList("pos", Tag.TAG_INT);
                if (pos.size() != 3 || pos.getInt(1) != 0 || Math.abs(pos.getInt(0) - 3) > 1 || Math.abs(pos.getInt(2) - 3) > 1) continue;
                var key = ResourceLocation.tryParse(palette.getCompound(cell.getInt("state")).getString("Name"));
                if (key == null) continue;
                var block = BuiltInRegistries.BLOCK.get(key);
                if (block == Blocks.SNOW) block = Blocks.SNOW_BLOCK;
                stage.setBlock(new BlockPos(pos.getInt(0), 0, pos.getInt(2)), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        } catch (IOException missing) {
            IceAndFire.LOGGER.warn("Cannot read Ponder base {}", id, missing);
        }
        for (var p : ground) if (stage.getBlockState(p).isAir())
            stage.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    boolean current(Level current) { return level == current; }

    void draw(GuiGraphics g, DragonColor selected, int ticks) {
        if (variant != selected) {
            variant = selected;
            egg = HatchModels.egg(stage, selected);
            baby = HatchModels.baby(stage, selected);
            if (stage.getBlockEntity(CENTER) instanceof EggInIceBlockEntity ice) ice.type = selected;
        }
        if (egg == null || baby == null) return;
        egg.tickCount = baby.tickCount = ticks;
        egg.setLocationValid((ticks % 60) > 12);
        baby.setAnimationTick(Math.min(19, ticks % 54));
        g.flush(); // Finish JEI backgrounds before clipping the two separate scenes.
        LocalClip.push(g, 32, 12, 68, 60);
        try {
            base(g, 50, 46, 8);
            if (species.equals("ice") && ticks % 90 > 23 && stage.getBlockEntity(CENTER) instanceof EggInIceBlockEntity ice) {
                ice.ticksExisted = ticks;
                model(g, 50, 46, 20, true);
            } else {
                if (species.equals("fire") || species.equals("abyss")) model(g, 50, 46, 17, false);
                InventoryScreen.renderEntityInInventory(g, 50, 45, 35, new Vector3f(), turn(.28F), null, egg);
            }
            specks(g, ticks);
            g.flush();
        } finally { g.disableScissor(); }

        LocalClip.push(g, 104, 12, 170, 60);
        try {
            base(g, 137, 45, 12);
            float angle = 1.59F + .14F * (float)Math.sin(ticks / 27F);
            InventoryScreen.renderEntityInInventory(g, 137, 44, 29, new Vector3f(), turn(angle), null, baby);
            g.flush();
        } finally { g.disableScissor(); }
    }

    private static Quaternionf turn(float yaw) {
        return new Quaternionf().rotateZ((float)Math.PI).rotateX(.21F).rotateY(yaw);
    }

    private void base(GuiGraphics g, int x, int y, int scale) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 90);
            pose.mulPose(Axis.XP.rotationDegrees(-18));
            pose.mulPose(Axis.YP.rotationDegrees(-26));
            for (var p : ground) {
                GuiGameElement.of(stage.getBlockState(p)).atLocal(p.getX()-3.5, 0, p.getZ()-3.5).scale(scale).render(g);
            }
        } finally { pose.popPose(); }
    }

    private void model(GuiGraphics g, int x, int y, int size, boolean ice) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 120);
            pose.mulPose(Axis.XP.rotationDegrees(-18));
            pose.mulPose(Axis.YP.rotationDegrees(-26));
            var block = stage.getBlockState(CENTER);
            (ice ? GuiGameElement.of(block, stage.getBlockEntity(CENTER)) : GuiGameElement.of(block))
                    .atLocal(-.5, -1, -.5).scale(size).render(g);
        } finally { pose.popPose(); }
    }

    private void specks(GuiGraphics g, int tick) {
        boolean rain = species.equals("lightning");
        int color = switch (species) {
            case "lightning" -> 0xc84d98e8;
            case "stardust" -> 0xff87bcff;
            case "radium" -> 0xff9fed42;
            default -> 0;
        };
        if (color == 0) return;
        g.pose().pushPose();
        try {
            g.pose().translate(0, 0, 280);
            for (int i = 0; i < (rain ? 12 : 7); i++) {
                int x = 34 + i * 13 % 32;
                int y = rain ? 12 + (tick * 2 + i * 7) % 32 : 42 - (tick / 2 + i*11) % 28;
                g.fill(x, y, x + 1, y + (rain ? 4 : 2), color);
                if (!rain && (i + tick / 8) % 3 == 0) g.fill(x - 1, y, x + 2, y + 1, color);
            }
        } finally { g.pose().popPose(); }
    }
}
