package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.api.DragonDefinition;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.*;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.*;

/** Only blood is a world fluid. A bucket uses the dynamic NeoForge vanilla-container model. */
final class Blood {
    final DragonDefinition species;
    final Supplier<FluidType> type;
    final Supplier<BaseFlowingFluid.Source> still;
    final Supplier<BaseFlowingFluid.Flowing> flowing;
    final Supplier<LiquidBlock> pool;
    final Supplier<BucketItem> bucket;

    Blood(DragonDefinition def) {
        species=def;
        String path=def.bloodId();
        type=DragonLink.TYPES.register(path, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid.iceandfire." + path)
                .canConvertToSource(false).density(1060).viscosity(2050)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
        still=DragonLink.FLUIDS.register(path, () -> new BaseFlowingFluid.Source(properties()));
        flowing=DragonLink.FLUIDS.register(path + "_flowing", () -> new BaseFlowingFluid.Flowing(properties()));
        pool=DragonLink.BLOCKS.register(path, () -> new LiquidBlock(still.get(),BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
        bucket=DragonLink.ITEMS.register(path + "_bucket", () -> new BucketItem(still.get(),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    }
    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type,still,flowing).bucket(bucket).block(pool).tickRate(10);
    }
}
