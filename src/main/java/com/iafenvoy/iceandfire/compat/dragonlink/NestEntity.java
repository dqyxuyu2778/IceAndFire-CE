package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.ItemStackHandler;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.*;
import com.iafenvoy.iceandfire.api.DragonInHorn;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

final class NestEntity extends NetworkEntity implements IGridTickable {
    final ItemStackHandler slots;
    final IActionSource source = IActionSource.ofMachine(this);
    DragonInHorn occupant;
    int producing;
    NestPortrait portrait;
    // Client instance only. This never appears in save data or update packets.
    com.iafenvoy.iceandfire.entity.DragonBaseEntity miniature;

    @Override protected void writeToStream(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        super.writeToStream(buf);
        NestPortrait.write(buf, portrait);
    }
    @Override protected boolean readFromStream(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        boolean updated = super.readFromStream(buf);
        var next = NestPortrait.read(buf);
        if (java.util.Objects.equals(next,portrait)) return updated;
        portrait = next;
        miniature = null;
        return true;
    }

    NestEntity(BlockPos pos, BlockState state) { super(DragonNest.NEST_ENTITY.get(),pos,state);
        slots = new ItemStackHandler(1) {
            @Override public boolean isItemValid(int slot, ItemStack item) { return allowed(item); }
            @Override public int getSlotLimit(int slot) { return 1; }
            @Override protected void onContentsChanged(int slot) {
                setChanged();
                inventoryChanged();
                wake();
            }
            @Override protected void onLoad() { inventoryChanged(); }
        };
        getMainNode().addService(IGridTickable.class,this);
    }
    final void wake() {
        if (level != null && !level.isClientSide && !isRemoved())
            getMainNode().ifPresent((grid,node) -> grid.getTickManager().alertDevice(node));
    }
    @Override void dropContents() {
        var item=slots.extractItem(0,1,false);
        if (!item.isEmpty()) Block.popResource(level,worldPosition,item);
    }
    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag,lookup);
        tag.put("Slots",slots.serializeNBT(lookup));
    }
    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadTag(tag,lookup);
        if (tag.contains("Slots",10)) slots.deserializeNBT(lookup,tag.getCompound("Slots"));
    }

    private boolean allowed(ItemStack item) { return DragonInHorn.inspect(item).isPresent(); }
    private void inventoryChanged() {
        occupant=DragonInHorn.inspect(slots.getStackInSlot(0)).orElse(null);
        var next = NestPortrait.inspect(slots.getStackInSlot(0), occupant);
        if (!java.util.Objects.equals(next,portrait)) {
            portrait = next;
            miniature = null;
            if (level != null && !level.isClientSide && !isRemoved()) markForClientUpdate();
        }
        producing=0;
        restoreSkin();
    }
    @Override void restoreSkin() {
        showSkin(NetworkBlock.SKIN, VisualSkin.ofBase(occupant == null ? null : occupant.species().base()));
    }

    @Override public TickingRequest getTickingRequest(IGridNode node) { return new TickingRequest(1,10,occupant==null,1); }
    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        producing=0;
        if (occupant==null) return TickRateModulation.SLEEP;
        if (!node.isActive()) return TickRateModulation.IDLE;
        BreathKey key=BreathKey.of(occupant.species().id());
        if (key==null) return TickRateModulation.IDLE;
        var grid=node.getGrid();
        var inventory=grid.getStorageService().getInventory();
        var power=grid.getEnergyService();
        // Never catch up time spent offline, with a full cell or waiting for power.
        producing=(int)ExactBatch.transfer(occupant.stage(),
                n -> inventory.insert(key,n,Actionable.SIMULATE,source),
                d -> power.extractAEPower(d,Actionable.SIMULATE,PowerMultiplier.ONE),
                d -> power.extractAEPower(d,Actionable.MODULATE,PowerMultiplier.ONE),
                n -> inventory.insert(key,n,Actionable.MODULATE,source),
                d -> power.injectPower(d,Actionable.MODULATE));
        return producing>0 ? TickRateModulation.URGENT : TickRateModulation.SLOWER;
    }
}
