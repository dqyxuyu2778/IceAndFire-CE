package com.iafenvoy.iceandfire.compat.dragonlink;

import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Only loaded when Astral Sorcery supplies its lumen registry. */
final class AstralLink {
    private AstralLink() {}

    static final DeferredRegister<Lumen> LUMINA = DeferredRegister.create(RegistriesAS.KEY_LUMEN, DragonLink.ID);

    static void install(IEventBus bus) {
        LUMINA.register("dragon_lumen", DragonLumen::new);
        LUMINA.register(bus);
    }
}
