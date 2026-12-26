package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * ME forge comms are a native pattern provider. The core is its only crafting
 * target. Both right-clicks resolve to one menu, one grid node and one inventory.
 */
final class PortEntity extends NetworkEntity implements PatternProviderLogicHost {
    private final ForgeQueue<ForgeOrder> jobs = new ForgeQueue<>();
    private final ForgeLogic logic;
    private final IActionSource source;
    private final CoreTarget target = new CoreTarget();
    private ForgeStructure.Match formed;
    private List<IPatternDetails> advertised=List.of();
    private boolean ready, dirty=true;
    private long nextCheck;
    private long lastReturns;
    private Dispatch dispatch;
    private record Dispatch(ForgeStructure.Match match, IPatternDetails pattern, KeyCounter[] inputs, ForgeRecipe recipe) {}

    PortEntity(BlockPos pos, BlockState state) {
        super(DragonAe.PORT_ENTITY.get(),pos,state);
        logic=new ForgeLogic();
        source=IActionSource.ofMachine(this);
    }
    @Override public PatternProviderLogic getLogic() { return logic; }
    @Override public BlockEntity getBlockEntity() { return this; }
    @Override public ItemStack getMainMenuIcon() { return new ItemStack(DragonAe.PORT.get()); }
    @Override public AEItemKey getTerminalIcon() { return AEItemKey.of(getMainMenuIcon()); }
    @Override public EnumSet<Direction> getTargets() {
        var match=dispatch==null ? formed : dispatch.match;
        return match==null ? EnumSet.noneOf(Direction.class) : EnumSet.of(match.toCore());
    }
    @Override public void onMainNodeStateChanged(IGridNodeListener.State reason) {
        super.onMainNodeStateChanged(reason);
        if (logic!=null) logic.onMainNodeStateChanged();
        dirty=true;
    }
    @Override void restoreSkin() {
        ready=true;
        logic.updatePatterns();
        logic.onMainNodeStateChanged();
        lastReturns=returnCount();
    }
    void shapeChanged() { dirty=true; }

    /** Publish only recipes which can actually run on this assembled dragon type. */
    private boolean refresh(ForgeStructure.Match shape) {
        boolean changed=dirty || !Objects.equals(formed,shape);
        dirty=false;
        formed=shape;
        nextCheck=level.getGameTime()+10;
        showSkin(PortBlock.FORGE_SKIN, PortBlock.FORGE_SKIN.forSpecies(shape == null ? null : shape.dragon()));
        var patterns=new LinkedHashSet<IPatternDetails>();
        if (shape!=null && !logic.getPatternInv().isEmpty()) {
            // One current recipe list per scan, never cached across reloads.
            var recipes=NativeForge.all(level.getRecipeManager());
            var inv=logic.getPatternInv();
            for (int i=0;i<inv.size();++i) {
                var pattern=BatchMatch.decode(inv.getStackInSlot(i),level);
                if (pattern!=null && BatchMatch.find(recipes,shape.dragon(),pattern,null)!=null) patterns.add(pattern);
            }
        }
        var updated=List.copyOf(patterns);
        changed |= !updated.equals(advertised);
        advertised=updated;
        return changed;
    }

    private final class ForgeLogic extends PatternProviderLogic {
        ForgeLogic() {
            super(PortEntity.this.getMainNode(),PortEntity.this,9);
            var inv=(AppEngInternalInventory)getPatternInv();
            for (int i=0;i<inv.size();i++) inv.setMaxStackSize(i,1);
            inv.setFilter(new IAEItemFilter() {
                @Override public boolean allowInsert(InternalInventory inv,int slot,ItemStack stack) {
                    return stack.isEmpty() || BatchMatch.decode(stack,level)!=null;
                }
            });
        }
        @Override public void updatePatterns() {
            if (!ready || level==null || level.isClientSide || isRemoved()) { dirty=true; return; }
            refresh(ForgeStructure.find(level,worldPosition));
            // AE also keeps its own decoded list for pattern identity and input checks.
            super.updatePatterns();
        }
        @Override public List<IPatternDetails> getAvailablePatterns() {
            return ready && getMainNode().isActive() ? advertised : List.of();
        }
        @Override public boolean isBusy() {
            return super.isBusy() || dispatch!=null || !ready || isRemoved() || formed==null
                    || !getMainNode().isActive() || !jobs.accepts(isBlocking())
                    || (jobs.current()!=null && !formed.dragon().equals(jobs.current().recipe.dragon()));
        }
        @Override public boolean pushPattern(IPatternDetails request, KeyCounter[] inputs) {
            if (!(request instanceof AEProcessingPattern) || inputs==null || isBusy()
                    || level==null || level.isClientSide) return false;
            var actual=ForgeStructure.find(level,worldPosition);
            if (actual==null || !actual.equals(formed)) { dirty=true; return false; }
            var inv=getPatternInv();
            for (int slot=0;slot<inv.size();++slot) {
                var stack=inv.getStackInSlot(slot);
                if (stack.isEmpty() || !request.getDefinition().matches(stack)) continue;
                var pattern=BatchMatch.decode(stack,level);
                if (pattern==null || !pattern.equals(request)) continue;
                var recipe=BatchMatch.find(NativeForge.all(level.getRecipeManager()),actual.dragon(),pattern,inputs);
                if (recipe==null) return false;
                // Native code checks lock/redstone, calls our ICraftingMachine and
                // arms the AE2 unlock condition only after the target accepts.
                dispatch=new Dispatch(actual,request,inputs,recipe);
                try { return super.pushPattern(request,inputs); }
                finally { dispatch=null; }
            }
            return false;
        }
    }

    ICraftingMachine coreTarget(Direction coreFace) {
        var match=dispatch==null ? formed : dispatch.match;
        return ready && !isRemoved() && match!=null && match.toCore().getOpposite()==coreFace ? target : null;
    }
    private final class CoreTarget implements ICraftingMachine {
        @Override public boolean acceptsPlans() { return true; }
        @Override public PatternContainerGroup getCraftingMachineInfo() {
            ItemStack icon=getMainMenuIcon();
            if (formed!=null) icon=new ItemStack(DragonAe.CORES.get(formed.dragon()).get());
            return new PatternContainerGroup(AEItemKey.of(icon),icon.getHoverName(),List.of());
        }
        @Override public boolean pushPattern(IPatternDetails request,KeyCounter[] inputs,Direction side) {
            var d=dispatch;
            if (d==null || d.pattern!=request || d.inputs!=inputs || coreTarget(side)!=this
                    || !getMainNode().isActive() || !d.match.equals(ForgeStructure.find(level,worldPosition))) return false;
            // Native blocking only checks ordinary external inventories. A crafting
            // machine must enforce its own occupied-input check at the commit point.
            if (!jobs.offer(new ForgeOrder(d.recipe),logic.isBlocking())) return false;
            dispatch=null;
            setChanged();
            return true;
        }
    }

    private long returnCount() {
        var out=logic.getReturnInv();
        long sum=0;
        for (int i=0;i<out.size();++i) sum+=out.getAmount(i);
        return sum;
    }
    // Snapshot the current paid batch. Never expose the staged order, inputs or mutable queue.
    record JobProgress(String dragon, int remaining, int ticks, boolean online) {}
    JobProgress currentProgress() {
        var current = jobs.current();
        if (current == null || isRemoved()) return null;
        var recipe = current.recipe;
        return new JobProgress(recipe.dragon(),current.remaining,recipe.ticks(),ready && getMainNode().isActive());
    }

    private int returnProduct(ForgeOrder order) {
        return (int)logic.getReturnInv().insert(AEItemKey.of(order.recipe.result()),order.pending,
                Actionable.MODULATE,source);
    }
    void tickForge() {
        if (!ready || level==null || level.isClientSide || isRemoved()) return;
        // Use a block ticker for forge time. The node's tick service is reserved
        // for AE2's own return queue and lock-until-primary-result callbacks.
        boolean paid=jobs.current()!=null && getMainNode().isActive();
        if (dirty || paid || level.getGameTime()>=nextCheck) {
            var actual=ForgeStructure.find(level,worldPosition);
            if ((dirty || !Objects.equals(actual,formed) || level.getGameTime()>=nextCheck) && refresh(actual))
                ICraftingProvider.requestUpdate(getMainNode());
        }
        boolean changed=paid && jobs.advance(formed!=null && formed.dragon().equals(jobs.current().recipe.dragon()),
                this::returnProduct);
        // AE2's bulk injection writes its backing array directly. Persist partial
        // drains as well, even if the grid has no room for the final unit.
        long count=returnCount();
        if (changed || lastReturns!=count) setChanged();
        lastReturns=count;
    }

    @Override void dropContents() {
        var drops=new ArrayList<ItemStack>();
        logic.addDrops(drops);
        logic.clearContent();
        for (var stack:drops) Block.popResource(level,worldPosition,stack);
    }
    private void saveOrders(CompoundTag root,HolderLookup.Provider lookup) {
        if (jobs.current()!=null) jobs.current().save(root,lookup);
        if (jobs.staged()!=null) {
            var second=new CompoundTag();
            jobs.staged().save(second,lookup);
            root.put("DragonStaged",second);
        }
    }
    private void readOrders(CompoundTag root,HolderLookup.Provider lookup) {
        jobs.restore(ForgeOrder.load(root,lookup),ForgeOrder.load(root.getCompound("DragonStaged"),lookup));
    }
    @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup) {
        super.saveAdditional(tag,lookup);
        logic.writeToNBT(tag,lookup);
        saveOrders(tag,lookup);
    }
    @Override public void loadTag(CompoundTag tag,HolderLookup.Provider lookup) {
        super.loadTag(tag,lookup);
        logic.readFromNBT(tag,lookup);
        readOrders(tag,lookup);
        dirty=true;
    }
    void saveCarriedOrder(ItemStack item) {
        if (jobs.current()!=null && level!=null)
            CustomData.update(DataComponents.CUSTOM_DATA,item,tag -> saveOrders(tag,level.registryAccess()));
    }
    void loadCarriedOrder(ItemStack item) {
        if (level==null || jobs.current()!=null) return;
        var data=item.get(DataComponents.CUSTOM_DATA);
        if (data!=null) { readOrders(data.copyTag(),level.registryAccess()); setChanged(); }
    }
}
