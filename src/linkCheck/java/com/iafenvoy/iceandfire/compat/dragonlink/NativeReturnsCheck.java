package com.iafenvoy.iceandfire.compat.dragonlink;

import java.util.*;
import java.lang.reflect.Proxy;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.callback.BakeCallback;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;

/**
 * Exercise the actual AE2 return inventory in a separate JVM. Only the registry bootstrap,
 * grid host and destination are fixtures. No modded world or client is created.
 */
public final class NativeReturnsCheck {
    static final class Destination implements MEStorage {
        long room,received,notified;
        @Override public Component getDescription(){return Component.literal("test");}
        @Override public long insert(AEKey key,long count,Actionable mode,IActionSource source){
            long moved=Math.min(room,count);
            if(mode==Actionable.MODULATE){received+=moved;room-=moved;}
            return moved;
        }
        void returned(GenericStack stack){notified+=stack.amount();}
    }
    @SuppressWarnings("unchecked")
    static void bootstrapKeys() {
        var registry=(Registry<AEKeyType>)Proxy.newProxyInstance(NativeReturnsCheck.class.getClassLoader(),
            new Class<?>[]{Registry.class},(proxy,method,args)->{
                switch(method.getName()) {
                    case "addCallback" -> {
                        ((BakeCallback<AEKeyType>)args[0]).onBake((Registry<AEKeyType>)proxy);
                        return null;
                    }
                    case "iterator" -> {return List.of(AEKeyType.items(),AEKeyType.fluids(),BreathKey.TYPE).iterator();}
                    default -> throw new UnsupportedOperationException(method.getName());
                }
            });
        AEKeyTypesInternal.setRegistry(registry);
    }
    private static void check(boolean result){if(!result)throw new AssertionError();}
    private static PatternProviderLogic providerSettings() {
        var services=new HashSet<Class<?>>();
        int[] saved={0};
        var grid=(appeng.api.networking.IManagedGridNode) Proxy.newProxyInstance(NativeReturnsCheck.class.getClassLoader(),
                new Class<?>[]{appeng.api.networking.IManagedGridNode.class},(p,m,a)->{
                    switch(m.getName()){
                        case "addService" -> { check(services.add((Class<?>)a[0])); return p; }
                        case "setFlags" -> { return p; }
                        case "isActive", "ifPresent" -> {return false;}
                        case "getNode", "getGrid" -> {return null;}
                        default -> throw new UnsupportedOperationException(m.getName());
                    }
                });
        var host=(PatternProviderLogicHost)Proxy.newProxyInstance(
                NativeReturnsCheck.class.getClassLoader(),
                new Class<?>[]{PatternProviderLogicHost.class},(p,m,a)-> {
                    if(m.getName().equals("saveChanges")) {++saved[0];return null;}
                    throw new UnsupportedOperationException(m.getName());
                });
        var logic=new PatternProviderLogic(grid,host,9);
        check(services.contains(appeng.api.networking.crafting.ICraftingProvider.class));
        check(services.contains(appeng.api.networking.ticking.IGridTickable.class));
        check(logic.getPatternInv().size()==9 && logic.getReturnInv().size()==9 && !logic.isBlocking());
        var setting=appeng.api.config.Settings.BLOCKING_MODE;
        logic.getConfigManager().putSetting(setting,appeng.api.config.YesNo.YES);
        check(logic.isBlocking() && saved[0]>0);
        var data=new CompoundTag();
        var lookup=HolderLookup.Provider.create(java.util.stream.Stream.empty());
        logic.setPriority(17);
        logic.writeToNBT(data,lookup);
        logic.getConfigManager().putSetting(setting,appeng.api.config.YesNo.NO);
        logic.setPriority(0);
        check(!logic.isBlocking());
        logic.readFromNBT(data,lookup);
        check(logic.isBlocking() && logic.getPriority()==17);
        System.out.println("AE2 PatternProviderLogic: native grid services, 9+9 slots, blocking toggle, priority and NBT round-trip OK");
        return logic;
    }
    public static void main(String[] args) {
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        bootstrapKeys();
        var inv=providerSettings().getReturnInv();
        var key=AEItemKey.of(Items.IRON_INGOT);
        var source=IActionSource.empty();
        var dst=new Destination();
        check(inv.size()==9);
        check(inv.insert(key,600,Actionable.SIMULATE,source)==576 && inv.isEmpty());
        check(inv.insert(key,600,Actionable.MODULATE,source)==576);
        check(inv.insert(key,1,Actionable.MODULATE,source)==0);
        check(!inv.injectIntoNetwork(dst,source,dst::returned) && dst.notified==0);
        dst.room=73;
        check(inv.injectIntoNetwork(dst,source,dst::returned));
        check(dst.received==73 && dst.notified==73 && inv.getAmount(0)==0 && inv.getAmount(1)==55);
        check(inv.insert(key,24,Actionable.MODULATE,source)==24);
        dst.room=600;
        check(inv.injectIntoNetwork(dst,source,dst::returned));
        check(dst.received==600 && dst.notified==600 && inv.isEmpty());
        check(!inv.injectIntoNetwork(dst,source,dst::returned) && dst.received==600);
        System.out.println("NativeReturnsCheck: real AE2 9-slot return inventory, no room, partial 73, retry, delivered=600 notified=600 OK");
    }
}
