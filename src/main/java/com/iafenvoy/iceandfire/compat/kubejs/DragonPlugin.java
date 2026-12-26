package com.iafenvoy.iceandfire.compat.kubejs;

import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import dev.latvian.mods.kubejs.event.*;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.*;

public final class DragonPlugin implements KubeJSPlugin {
    private static final EventGroup GROUP = EventGroup.of("iceAndFire");
    private static final EventHandler TYPES = GROUP.startup("dragonTypes", () -> Registration.class);

    @Override public void registerEvents(EventGroupRegistry registry) { registry.register(GROUP); }
    @Override public void registerBindings(BindingRegistry registry) {
        if (registry.type() == ScriptType.STARTUP) registry.add("IceAndFireEvents", new EventGroupWrapper(registry.type(), GROUP));
    }
    @Override public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP && !DragonCatalog.frozen()) TYPES.post(ScriptType.STARTUP, new Registration());
    }
    public static final class Registration implements KubeEvent {
        public DragonBreathStyle.Builder breath(String id) { return DragonCatalog.breath(id); }
        public DragonDefinition.Builder create(String id) { return DragonCatalog.create(id); }
    }
}
