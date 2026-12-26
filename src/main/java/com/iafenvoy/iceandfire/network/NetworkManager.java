package com.iafenvoy.iceandfire.network;

import com.iafenvoy.iceandfire.network.payload.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber
public final class NetworkManager {
    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(DragonCast.ID, DragonCast.CODEC, (packet,ctx) -> ctx.enqueueWork(() ->
                com.iafenvoy.iceandfire.client.spectra.DragonEffects.receive(packet)));

        registrar.playToClient(DragonSetBurnBlockS2CPayload.ID, DragonSetBurnBlockS2CPayload.CODEC, ClientNetworkHandlers::handleDragonSetBurnBlock);
        registrar.playToClient(LightningBoltS2CPayload.ID, LightningBoltS2CPayload.CODEC, ClientNetworkHandlers::handleLightningBolt);
        registrar.playToClient(UpdatePodiumS2CPayload.ID, UpdatePodiumS2CPayload.CODEC, ClientNetworkHandlers::handleUpdatePodium);

        registrar.playToServer(DragonControlC2SPayload.ID, DragonControlC2SPayload.CODEC, ServerNetworkHandlers::handleDragonControl);

        registrar.playBidirectional(StartRidingMobPayload.ID, StartRidingMobPayload.CODEC, new DirectionalPayloadHandler<>(ClientNetworkHandlers::handleStartRidingMob, ServerNetworkHandlers::handleStartRidingMob));
    }
}
