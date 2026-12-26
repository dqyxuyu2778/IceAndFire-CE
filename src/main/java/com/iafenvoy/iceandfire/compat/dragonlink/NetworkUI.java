package com.iafenvoy.iceandfire.compat.dragonlink;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.sync.SyncValue;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import java.util.function.*;
import javax.xml.parsers.DocumentBuilderFactory;

/** The ME nest has one real horn slot and server-owned rate and stage indicators. */
final class NetworkUI {
    boolean online;
    int stage, rate;
    String dragon="";
    private static UI layout() {
        String path="/assets/iceandfire/ui/dragon_nest.xml";
        try(var stream=NetworkUI.class.getResourceAsStream(path)) {
            return UI.of(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream));
        } catch(Exception e) { throw new IllegalStateException(path,e); }
    }
    private static <T> void bind(UI ui,boolean client,String key,Class<T> cls,T initial,Supplier<T> value,Consumer<T> render) {
        var sync=new SyncValue<>(key,cls,initial);
        sync.setToSync(!client);
        sync.setAcceptSync(client);
        if (!client) sync.setValueProvider(value);
        sync.addListener(render);
        render.accept(client ? initial : value.get());
        ui.rootElement.addSyncValue(sync);
    }
    static ModularUI open(BlockUIHolder holder) {
        var level=holder.player.level();
        boolean client=level.isClientSide;
        if (!(level.getBlockEntity(holder.pos) instanceof NestEntity be))
            throw new IllegalStateException("Missing ME network host");
        var ui=layout();
        var view=new NetworkUI();
        for (int i=0;i<be.slots.getSlots();++i)
            ui.selectId("slot"+i,ItemSlot.class).findFirst().orElseThrow().bind(be.slots,i)
                    .style(s -> s.background(IGuiTexture.EMPTY));
        bind(ui,client,"active",Boolean.class,false,() -> be.getMainNode().isActive(),v -> view.online=v);
        bind(ui,client,"dragon",String.class,"",() -> be.occupant==null ? "" : be.occupant.species().id(),v -> view.dragon=v);
        bind(ui,client,"stage",Integer.class,0,() -> be.occupant==null ? 0 : be.occupant.stage(),v -> view.stage=v);
        bind(ui,client,"rate",Integer.class,0,() -> be.producing,v -> view.rate=v);
        if (client) ui.rootElement.style(s -> s.background(new NetworkPanel(view)));
        return ModularUI.of(ui,holder.player);
    }
}
