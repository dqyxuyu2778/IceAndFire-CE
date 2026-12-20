package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@SuppressWarnings("unused")
public final class IafSounds {
    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, IceAndFire.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> BESTIARY_PAGE = of("bestiary_page");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGG_HATCH = of("egg_hatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_BREATH = of("firedragon_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_BREATH = of("icedragon_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_CHILD_IDLE = of("firedragon_child_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_CHILD_HURT = of("firedragon_child_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_CHILD_DEATH = of("firedragon_child_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_CHILD_ROAR = of("firedragon_child_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_TEEN_ROAR = of("firedragon_teen_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_TEEN_IDLE = of("firedragon_teen_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_TEEN_DEATH = of("firedragon_teen_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_TEEN_HURT = of("firedragon_teen_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_ADULT_ROAR = of("firedragon_adult_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_ADULT_IDLE = of("firedragon_adult_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_ADULT_DEATH = of("firedragon_adult_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREDRAGON_ADULT_HURT = of("firedragon_adult_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_CHILD_IDLE = of("icedragon_child_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_CHILD_HURT = of("icedragon_child_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_CHILD_DEATH = of("icedragon_child_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_CHILD_ROAR = of("icedragon_child_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_TEEN_ROAR = of("icedragon_teen_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_TEEN_IDLE = of("icedragon_teen_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_TEEN_DEATH = of("icedragon_teen_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_TEEN_HURT = of("icedragon_teen_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_ADULT_ROAR = of("icedragon_adult_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_ADULT_IDLE = of("icedragon_adult_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_ADULT_DEATH = of("icedragon_adult_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICEDRAGON_ADULT_HURT = of("icedragon_adult_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONFLUTE = of("dragonflute");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLD_PILE_STEP = of("gold_pile_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLD_PILE_BREAK = of("gold_pile_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_FLIGHT = of("dragon_flight");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_CHILD_IDLE = of("lightningdragon_child_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_CHILD_HURT = of("lightningdragon_child_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_CHILD_DEATH = of("lightningdragon_child_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_CHILD_ROAR = of("lightningdragon_child_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_TEEN_ROAR = of("lightningdragon_teen_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_TEEN_IDLE = of("lightningdragon_teen_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_TEEN_DEATH = of("lightningdragon_teen_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_TEEN_HURT = of("lightningdragon_teen_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_ADULT_ROAR = of("lightningdragon_adult_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_ADULT_IDLE = of("lightningdragon_adult_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_ADULT_DEATH = of("lightningdragon_adult_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_ADULT_HURT = of("lightningdragon_adult_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_BREATH = of("lightningdragon_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNINGDRAGON_BREATH_CRACKLE = of("lightningdragon_breath_crackle");

    private static DeferredHolder<SoundEvent, SoundEvent> of(String soundName) {
        return REGISTRY.register(soundName, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, soundName)));
    }
}
