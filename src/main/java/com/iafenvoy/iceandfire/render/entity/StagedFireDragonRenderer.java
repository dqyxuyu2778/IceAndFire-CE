package com.iafenvoy.iceandfire.render.entity;

import com.google.gson.JsonParser;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.entity.feature.DragonArmorFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonEyesFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonMaleOverlayFeatureRenderer;
import com.iafenvoy.iceandfire.render.model.DragonStageMesh;
import com.iafenvoy.iceandfire.render.model.StagedFireDragonModel;
import com.iafenvoy.iceandfire.render.model.animator.FireDragonTabulaModelAnimator;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.HashMap;

/** Opt-in age-dependent rigs for scripted fire archetypes. Vanilla types never enter this factory. */
public final class StagedFireDragonRenderer extends DragonBaseEntityRenderer<FireDragonEntity> {
    private final ResourceLocation[] skins;

    private StagedFireDragonRenderer(EntityRendererProvider.Context context, DragonStageMesh[] forms,
                                     ResourceLocation[] skins) {
        super(context, new StagedFireDragonModel(forms));
        this.skins = skins;
        this.addLayer(new AbyssCharge(this));
        // The rig includes the eyes and four armor regions in its own UV space.
        // Only prey and banners still use the Tabula sockets. Mounted players use the physical seat.
        this.layers.removeIf(layer -> layer instanceof DragonMaleOverlayFeatureRenderer<?>
                || layer instanceof DragonEyesFeatureRenderer<?> || layer instanceof DragonArmorFeatureRenderer<?>);
    }

    public static DragonBaseEntityRenderer<FireDragonEntity> create(EntityRendererProvider.Context context,
                                                                   EntityType<FireDragonEntity> type) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        String species = id.substring(0, id.length()-"_dragon".length());
        String path = "models/dragon/" + species + "/";
        var manager = context.getResourceManager();
        var descriptor = manager.getResource(IceAndFire.id(path + "stages.json"));
        if (descriptor.isPresent()) {
            try (var reader = descriptor.get().openAsReader()) {
                var list = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("stages");
                if (list.size() != 5) throw new IOException("Expected all five growth stages");
                var loaded = new HashMap<String, DragonStageMesh>();
                var forms = new DragonStageMesh[5];
                var skins = new ResourceLocation[5];
                for (int n = 0; n < list.size(); n++) {
                    String name = list.get(n).getAsString();
                    DragonDefinition.checkPath(name);
                    if (!loaded.containsKey(name)) {
                        try (var stream = manager.open(IceAndFire.id(path + name + ".rdm"))) {
                            loaded.put(name, DragonStageMesh.read(stream));
                        }
                    }
                    forms[n] = loaded.get(name);
                    skins[n] = IceAndFire.id("textures/entity/" + species + "dragon/" + name + ".png");
                    manager.getResourceOrThrow(skins[n]);
                }
                IceAndFire.LOGGER.info("Loaded {} articulated forms for {}", loaded.size(), id);
                return new StagedFireDragonRenderer(context, forms, skins);
            } catch (IOException | RuntimeException problem) {
                IceAndFire.LOGGER.error("Could not use stage models for {}, falling back to the fire rig", id, problem);
            }
        }
        return new DragonBaseEntityRenderer<>(context, TabulaModelHandlerHelper.getModel(IafRenderers.FIRE_DRAGON,
                new MemorizeSupplier<>(FireDragonTabulaModelAnimator::new)));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(DragonBaseEntity dragon) {
        if (dragon.isModelDead() && dragon.isSkeletal()) return super.getTextureLocation(dragon);
        return skins[Mth.clamp(dragon.getDragonStage(), 1, 5) - 1];
    }
}
