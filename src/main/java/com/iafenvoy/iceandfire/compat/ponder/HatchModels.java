package com.iafenvoy.iceandfire.compat.ponder;

import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.registry.IafEntities;
import net.minecraft.world.level.Level;

/** Shared by the full storyboard and the two small live scenes. Never spawns in the player's level. */
public final class HatchModels {
    private HatchModels() {}

    public static DragonEggEntity egg(Level level, DragonColor color) {
        var egg = IafEntities.DRAGON_EGG.get().create(level);
        if (egg != null) {
            egg.setEggType(color);
            egg.setNoGravity(true);
            egg.setInvulnerable(true);
            egg.moveTo(3.5, 1, 3.5, 30, 0);
        }
        return egg;
    }

    public static DragonBaseEntity baby(Level level, DragonColor color) {
        var baby = color.getType().createEntity(level);
        if (baby != null) {
            baby.setVariant(color.getName());
            baby.setAgeInDays(1);
            baby.setGender(false);
            baby.setNoAi(true);
            baby.setNoGravity(true);
            baby.moveTo(3.5, 1, 3.5, 32, 0);
            baby.yBodyRotO = baby.yBodyRot = 32;
            baby.yHeadRotO = baby.yHeadRot = 32;
            baby.setAnimation(DragonBaseEntity.ANIMATION_SPEAK);
        }
        return baby;
    }
}
