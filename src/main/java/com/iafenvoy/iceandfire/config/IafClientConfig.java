package com.iafenvoy.iceandfire.config;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.jupiter.config.container.FileConfigContainer;
import com.iafenvoy.jupiter.config.entry.BooleanEntry;
import net.minecraft.resources.ResourceLocation;

public class IafClientConfig extends FileConfigContainer {
    public static final IafClientConfig INSTANCE = new IafClientConfig();
    public final BooleanEntry dragonAuto3rdPerson = BooleanEntry.builder("config.iceandfire.dragonAuto3rdPerson", false).key("dragonAuto3rdPerson").build();

    public IafClientConfig() {
        super(ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "client"), "screen.iceandfire.client.title", "./config/iceandfire/iaf-client.json");
    }

    @Override
    public void init() {
        this.createTab("client", "config.iceandfire.client")
                .addEntry(this.dragonAuto3rdPerson);
    }
}
