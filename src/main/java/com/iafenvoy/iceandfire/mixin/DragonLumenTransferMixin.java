package com.iafenvoy.iceandfire.mixin;

import com.iafenvoy.iceandfire.compat.dragonlink.DragonLumen;
import com.iafenvoy.iceandfire.compat.dragonlink.DragonLumenFx;
import com.llamalad7.mixinextras.sugar.Local;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "hellfirepvp.astralsorcery.common.visual.type.LumenTransferEffect", remap = false)
abstract class DragonLumenTransferMixin {
    @Shadow @Final private Lumen lumen;

    // At the final return Astral has assembled the complete path in source-to-receiver order.
    @Inject(method = "playEffect(Lnet/minecraft/util/RandomSource;)V", at = @At("TAIL"))
    private void iceandfire$dragonScales(RandomSource rand, CallbackInfo ci,
            @Local List<Vector3> pointPath, @Local(ordinal = 2) int pointsPerTick) {
        if (lumen instanceof DragonLumen) DragonLumenFx.transfer(pointPath, pointsPerTick);
    }
}
