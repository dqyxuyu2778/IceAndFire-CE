package com.iafenvoy.iceandfire.config;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.jupiter.config.container.AutoInitConfigContainer;
import com.iafenvoy.jupiter.config.entry.BooleanEntry;
import com.iafenvoy.jupiter.config.entry.DoubleEntry;
import com.iafenvoy.jupiter.config.entry.IntegerEntry;
import com.iafenvoy.jupiter.config.entry.ListIntegerEntry;
import com.iafenvoy.jupiter.config.entry.SeparatorEntry;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class IafCommonConfig extends AutoInitConfigContainer {
    public static final IafCommonConfig INSTANCE = new IafCommonConfig();

    public final DragonConfig dragon = new DragonConfig();
    public final ToolsConfig tools = new ToolsConfig();
    public final ArmorsConfig armors = new ArmorsConfig();
    public final WorldGenConfig worldGen = new WorldGenConfig();
    public final Misc misc = new Misc();

    public final SeekerConfig basicSeeker = new SeekerConfig("basic", 100, 200, 0.12, 0.8, 200, 1.5, 0.05, 0.05, 0.5, 0.8, true, true);
    public final SeekerConfig epicSeeker = new SeekerConfig("epic", 150, 225, 0.08, 0.9, 125, 1.5, 0.05, 0.4, 0.5, 0.8, true, false);
    public final SeekerConfig legendarySeeker = new SeekerConfig("legendary", 200, 250, 0.04, 0.95, 100, 2.5, 0.05, 0.7, 0.5, 0.8, false, false);
    public final SeekerConfig mythicSeeker = new SeekerConfig("mythic", 500, 500, 0, 1, 0, 3.5, 0.05, 1, 0.5, 1, false, false);

    public IafCommonConfig() {
        super(ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "common"), "screen.iceandfire.common.title", "./config/iceandfire/iaf-common.json");
    }

    @SuppressWarnings("unused")
    public static class DragonConfig extends AutoInitConfigCategoryBase {
        public final DoubleEntry maxHealth = DoubleEntry.builder("config.iceandfire.dragon.maxHealth", 500).min(1).key("maxHealth").build();
        public final IntegerEntry eggBornTime = IntegerEntry.builder("config.iceandfire.dragon.eggBornTime", 7200).min(0).key("eggBornTime").build();
        public final IntegerEntry maxPathingNodes = IntegerEntry.builder("config.iceandfire.dragon.maxPathingNodes", 5000).min(0).key("maxPathingNodes").build();
        public final BooleanEntry villagersFear = BooleanEntry.builder("config.iceandfire.dragon.villagersFear", true).key("villagersFear").build();
        public final BooleanEntry animalsFear = BooleanEntry.builder("config.iceandfire.dragon.animalsFear", true).key("animalsFear").build();
        public final SeparatorEntry s1 = SeparatorEntry.builder().build();
        public final BooleanEntry generateSkeletons = BooleanEntry.builder("config.iceandfire.dragon.generate.skeletons", true).key("generate.skeletons").build();
        public final DoubleEntry generateSkeletonChance = DoubleEntry.builder("config.iceandfire.dragon.generate.skeletonChance", 1.0 / 300).range(0, 1).key("generate.skeletonChance").build();
        public final DoubleEntry generateDenGoldChance = DoubleEntry.builder("config.iceandfire.dragon.generate.denGoldAmount", 1.0 / 4).range(0, 1).key("generate.denGoldAmount").build();
        public final DoubleEntry generateOreRatio = DoubleEntry.builder("config.iceandfire.dragon.generate.oreRatio", 1.0 / 45).range(0, 1).key("generate.oreRatio").build();
        public final SeparatorEntry s2 = SeparatorEntry.builder().build();
        public final BooleanEntry griefing = BooleanEntry.builder("config.iceandfire.dragon.griefing", true).key("griefing").build();
        public final BooleanEntry softBlockGriefing = BooleanEntry.builder("config.iceandfire.dragon.softBlockGriefing", false).key("softBlockGriefing").build();
        public final BooleanEntry tamedGriefing = BooleanEntry.builder("config.iceandfire.dragon.tamedGriefing", true).key("tamedGriefing").build();
        public final IntegerEntry flapNoiseDistance = IntegerEntry.builder("config.iceandfire.dragon.flapNoiseDistance", 4).range(0, 32).key("flapNoiseDistance").build();
        public final IntegerEntry fluteDistance = IntegerEntry.builder("config.iceandfire.dragon.fluteDistance", 8).range(0, 512).key("fluteDistance").build();
        public final IntegerEntry attackDamage = IntegerEntry.builder("config.iceandfire.dragon.attackDamage", 17).min(0).key("attackDamage").build();
        public final DoubleEntry attackDamageFire = DoubleEntry.builder("config.iceandfire.dragon.attackDamageFire", 2).min(0).key("attackDamageFire").build();
        public final DoubleEntry attackDamageIce = DoubleEntry.builder("config.iceandfire.dragon.attackDamageIce", 2.5).min(0).key("attackDamageIce").build();
        public final DoubleEntry attackDamageLightning = DoubleEntry.builder("config.iceandfire.dragon.attackDamageLightning", 3.5).min(0).key("attackDamageLightning").build();
        public final IntegerEntry maxFlight = IntegerEntry.builder("config.iceandfire.dragon.maxFlight", 256).range(-2302, 2302).key("maxFlight").build();
        public final IntegerEntry goldSearchLength = IntegerEntry.builder("config.iceandfire.dragon.goldSearchLength", 30).range(0, 256).key("goldSearchLength").build();
        public final BooleanEntry canHealFromBiting = BooleanEntry.builder("config.iceandfire.dragon.canHealFromBiting", false).key("canHealFromBiting").build();
        public final BooleanEntry canDespawn = BooleanEntry.builder("config.iceandfire.dragon.canDespawn", true).key("canDespawn").build();
        public final BooleanEntry sleep = BooleanEntry.builder("config.iceandfire.dragon.sleep", true).key("sleep").build();
        public final BooleanEntry digWhenStuck = BooleanEntry.builder("config.iceandfire.dragon.digWhenStuck", true).key("digWhenStuck").build();
        public final BooleanEntry destroyBoats = BooleanEntry.builder("config.iceandfire.dragon.destroyBoats", true).key("destroyBoats").build();
        public final IntegerEntry breakBlockCooldown = IntegerEntry.builder("config.iceandfire.dragon.breakBlockCooldown", 5).min(0).key("breakBlockCooldown").build();
        public final IntegerEntry targetSearchLength = IntegerEntry.builder("config.iceandfire.dragon.targetSearchLength", 128).range(0, 1024).key("targetSearchLength").build();
        public final IntegerEntry wanderFromHomeDistance = IntegerEntry.builder("config.iceandfire.dragon.wanderFromHomeDistance", 40).range(0, 1024).key("wanderFromHomeDistance").build();
        public final IntegerEntry hungerTickRate = IntegerEntry.builder("config.iceandfire.dragon.hungerTickRate", 3000).min(1).key("hungerTickRate").build();
        public final DoubleEntry blockBreakingDropChance = DoubleEntry.builder("config.iceandfire.dragon.blockBreakingDropChance", 0.1).range(0, 1).key("blockBreakingDropChance").build();
        public final BooleanEntry explosiveBreath = BooleanEntry.builder("config.iceandfire.dragon.explosiveBreath", false).key("explosiveBreath").build();
        public final BooleanEntry chunkLoadSummonCrystal = BooleanEntry.builder("config.iceandfire.dragon.chunkLoadSummonCrystal", true).key("chunkLoadSummonCrystal").build();
        public final DoubleEntry dragonFlightSpeedMod = DoubleEntry.builder("config.iceandfire.dragon.dragonFlightSpeedMod", 1).range(0.0001, 50).key("dragonFlightSpeedMod").build();
        public final IntegerEntry maxTamedDragonAge = IntegerEntry.builder("config.iceandfire.dragon.maxTamedDragonAge", 128).range(0, 128).key("maxTamedDragonAge").build();
        public final DoubleEntry maxBreathTimeMul = DoubleEntry.builder("config.iceandfire.dragon.maxBreathTimeMul", 2).min(0).key("maxBreathTimeMul").build();
        public final BooleanEntry neutralToPlayer = BooleanEntry.builder("config.iceandfire.dragon.neutralToPlayer", false).key("neutralToPlayer").build();
        public final BooleanEntry enableBrushDragonScales = BooleanEntry.builder("config.iceandfire.dragon.enableBrushDragonScales", true).key("enableBrushDragonScales").build();
        public final IntegerEntry maxBrushScalesDropPerTime = IntegerEntry.builder("config.iceandfire.dragon.maxBrushScalesDropPerTime", 2).min(1).key("maxBrushScalesDropPerTime").build();
        public final DoubleEntry brushTimesMul = DoubleEntry.builder("config.iceandfire.dragon.brushTimesMul", 1).min(0).key("brushTimesMul").build();
        public final BooleanEntry allowOtherPlayerInteractions = BooleanEntry.builder("config.iceandfire.dragon.allowOtherPlayerInteractions", false).key("allowOtherPlayerInteractions").build();
        public final BooleanEntry happyGhastControl = BooleanEntry.builder("config.iceandfire.dragon.happyGhastControl", true).key("happyGhastControl").build();
        public final SeparatorEntry s3 = SeparatorEntry.builder().build();
        public final BooleanEntry lootSkull = BooleanEntry.builder("config.iceandfire.dragon.loot.skull", true).key("loot.skull").build();
        public final BooleanEntry lootHeart = BooleanEntry.builder("config.iceandfire.dragon.loot.heart", true).key("loot.heart").build();
        public final BooleanEntry lootBlood = BooleanEntry.builder("config.iceandfire.dragon.loot.blood", true).key("loot.blood").build();
        public final SeparatorEntry s4 = SeparatorEntry.builder().build();
        public final IntegerEntry minStageToBreakBlocks = IntegerEntry.builder("config.iceandfire.dragon.minStageToBreakBlocks", 0).range(0, 5).key("minStageToBreakBlocks").build();
        public final BooleanEntry avoidWaterPathfinding = BooleanEntry.builder("config.iceandfire.dragon.avoidWaterPathfinding", false).key("avoidWaterPathfinding").build();
        public final SeparatorEntry s5 = SeparatorEntry.builder().build();
        public final BooleanEntry flightStamina = BooleanEntry.builder("config.iceandfire.dragon.flightStamina", false).key("flightStamina").build();
        public final DoubleEntry staminaPerStage = DoubleEntry.builder("config.iceandfire.dragon.staminaPerStage", 100).min(1).key("staminaPerStage").build();
        public final DoubleEntry staminaDrainIdlePerTick = DoubleEntry.builder("config.iceandfire.dragon.staminaDrainIdlePerTick", 0.25).min(0).key("staminaDrainIdlePerTick").build();
        public final DoubleEntry staminaDrainPerClimbUnit = DoubleEntry.builder("config.iceandfire.dragon.staminaDrainPerClimbUnit", 2).min(0).key("staminaDrainPerClimbUnit").build();
        public final DoubleEntry staminaRefundPerFallUnit = DoubleEntry.builder("config.iceandfire.dragon.staminaRefundPerFallUnit", 1).min(0).key("staminaRefundPerFallUnit").build();
        public final DoubleEntry staminaRegenGrounded = DoubleEntry.builder("config.iceandfire.dragon.staminaRegenGrounded", 4).min(0).key("staminaRegenGrounded").build();

        public DragonConfig() {
            super("dragon", "config.iceandfire.category.dragon");
        }
    }

    public static class ToolsConfig extends AutoInitConfigCategoryBase {
        public final BooleanEntry dragonFireAbility = BooleanEntry.builder("config.iceandfire.tools.dragonFireAbility", true).key("dragonFireAbility").build();
        public final BooleanEntry dragonIceAbility = BooleanEntry.builder("config.iceandfire.tools.dragonIceAbility", true).key("dragonIceAbility").build();
        public final BooleanEntry dragonLightningAbility = BooleanEntry.builder("config.iceandfire.tools.dragonLightningAbility", true).key("dragonLightningAbility").build();
        public final IntegerEntry dragonsteelFireDuration = IntegerEntry.builder("config.iceandfire.tools.dragonsteelFireDuration", 15).min(0).key("dragonsteelFireDuration").build();
        public final IntegerEntry dragonBloodFireDuration = IntegerEntry.builder("config.iceandfire.tools.dragonBloodFireDuration", 5).min(0).key("dragonBloodFireDuration").build();
        public final IntegerEntry dragonsteelFrozenDuration = IntegerEntry.builder("config.iceandfire.tools.dragonsteelFrozenDuration", 300).min(0).key("dragonsteelFrozenDuration").build();
        public final IntegerEntry dragonBloodFrozenDuration = IntegerEntry.builder("config.iceandfire.tools.dragonBloodFrozenDuration", 100).min(0).key("dragonBloodFrozenDuration").build();
        public final SeparatorEntry s1 = SeparatorEntry.builder().build();
        public final DoubleEntry dragonLightningSearchRange = DoubleEntry.builder("config.iceandfire.tools.dragonLightningSearchRange", 10).range(0, 128).key("dragonLightningSearchRange").build();
        public final DoubleEntry dragonLightningDamageReduction = DoubleEntry.builder("config.iceandfire.tools.dragonLightningDamageReduction", 0.5).range(0, 1).key("dragonLightningDamageReduction").build();
        public final IntegerEntry dragonLightningMaxSearchCount = IntegerEntry.builder("config.iceandfire.tools.dragonLightningMaxSearchCount", 10).range(0, 1024).key("dragonLightningMaxSearchCount").build();
        public final SeparatorEntry s2 = SeparatorEntry.builder().build();

        public ToolsConfig() {
            super("tools", "config.iceandfire.category.tools");
        }
    }

    @SuppressWarnings("unused")
    public static class ArmorsConfig extends AutoInitConfigCategoryBase {
        public final DoubleEntry dragonSteelBaseDamage = DoubleEntry.builder("config.iceandfire.armors.dragonSteelBaseDamage", 25).min(0).key("dragonSteelBaseDamage").build();
        public final IntegerEntry dragonSteelBaseDurability = IntegerEntry.builder("config.iceandfire.armors.dragonSteelBaseDurability", 8000).min(0).key("dragonSteelBaseDurability").build();
        public final DoubleEntry dragonsteelArmorToughness = DoubleEntry.builder("config.iceandfire.armors.dragonsteelArmorToughness", 6).min(0).key("dragonsteelArmorToughness").build();
        public final IntegerEntry dragonsteelHelmetArmor = IntegerEntry.builder("config.iceandfire.armors.dragonsteelHelmetArmor", 7).min(0).key("dragonsteelHelmetArmor").build();
        public final IntegerEntry dragonsteelHelmetDurability = IntegerEntry.builder("config.iceandfire.armors.dragonsteelHelmetDurability", 1760).min(0).key("dragonsteelHelmetDurability").build();
        public final IntegerEntry dragonsteelChestplateArmor = IntegerEntry.builder("config.iceandfire.armors.dragonsteelChestplateArmor", 12).min(0).key("dragonsteelChestplateArmor").build();
        public final IntegerEntry dragonsteelChestplateDurability = IntegerEntry.builder("config.iceandfire.armors.dragonsteelChestplateDurability", 2560).min(0).key("dragonsteelChestplateDurability").build();
        public final IntegerEntry dragonsteelLeggingsArmor = IntegerEntry.builder("config.iceandfire.armors.dragonsteelLeggingsArmor", 9).min(0).key("dragonsteelLeggingsArmor").build();
        public final IntegerEntry dragonsteelLeggingsDurability = IntegerEntry.builder("config.iceandfire.armors.dragonsteelLeggingsDurability", 2400).min(0).key("dragonsteelLeggingsDurability").build();
        public final IntegerEntry dragonsteelBootsArmor = IntegerEntry.builder("config.iceandfire.armors.dragonsteelBootsArmor", 6).min(0).key("dragonsteelBootsArmor").build();
        public final IntegerEntry dragonsteelBootsDurability = IntegerEntry.builder("config.iceandfire.armors.dragonsteelBootsDurability", 2080).min(0).key("dragonsteelBootsDurability").build();
        public final IntegerEntry dragonsteelArmorEnchantability = IntegerEntry.builder("config.iceandfire.armors.dragonsteelArmorEnchantability", 30).min(0).key("dragonsteelArmorEnchantability").build();
        public final DoubleEntry dragonsteelArmorKnockbackResistance = DoubleEntry.builder("config.iceandfire.armors.dragonsteelArmorKnockbackResistance", 0.1).range(0, 0.25).key("dragonsteelArmorKnockbackResistance").build();
        public final SeparatorEntry s1 = SeparatorEntry.builder().build();
        public final BooleanEntry dragonScaleBreathReduction = BooleanEntry.builder("config.iceandfire.armors.dragonScaleBreathReduction", true).key("dragonScaleBreathReduction").build();
        public final BooleanEntry dragonSteelBreathReduction = BooleanEntry.builder("config.iceandfire.armors.dragonSteelBreathReduction", true).key("dragonSteelBreathReduction").build();
        public final BooleanEntry cosmeticArmorUnbreakable = BooleanEntry.builder("config.iceandfire.armors.cosmeticArmorUnbreakable", false).key("cosmeticArmorUnbreakable").build();
        public final SeparatorEntry s2 = SeparatorEntry.builder().build();
        public final ListIntegerEntry dragonScaleProtection = ListIntegerEntry.builder("config.iceandfire.armors.dragonScaleProtection", List.of(5, 7, 9, 5)).key("dragonScaleProtection").build();
        public final DoubleEntry dragonScaleToughness = DoubleEntry.builder("config.iceandfire.armors.dragonScaleToughness", 2).min(0).key("dragonScaleToughness").build();

        public ArmorsConfig() {
            super("armors", "config.iceandfire.category.armors");
        }
    }

    public static class WorldGenConfig extends AutoInitConfigCategoryBase {
        public final DoubleEntry dangerousDistanceLimit = DoubleEntry.builder("config.iceandfire.worldgen.dangerousDistanceLimit", 1000).min(0).key("dangerousDistanceLimit").build();
        public final DoubleEntry generateFireDragonCaveChance = DoubleEntry.builder("config.iceandfire.worldgen.generateFireDragonCaveChance", 0.5).range(0, 1).key("generateFireDragonCaveChance").build();
        public final DoubleEntry generateFireDragonRoostChance = DoubleEntry.builder("config.iceandfire.worldgen.generateFireDragonRoostChance", 0.5).range(0, 1).key("generateFireDragonRoostChance").build();
        public final BooleanEntry preventIceDragonStructuresInEnd = BooleanEntry.builder("config.iceandfire.worldgen.preventIceDragonStructuresInEnd", true).key("preventIceDragonStructuresInEnd").build();
        public final DoubleEntry generateIceDragonCaveChance = DoubleEntry.builder("config.iceandfire.worldgen.generateIceDragonCaveChance", 0.5).range(0, 1).key("generateIceDragonCaveChance").build();
        public final DoubleEntry generateIceDragonRoostChance = DoubleEntry.builder("config.iceandfire.worldgen.generateIceDragonRoostChance", 0.5).range(0, 1).key("generateIceDragonRoostChance").build();
        public final DoubleEntry generateLightningDragonCaveChance = DoubleEntry.builder("config.iceandfire.worldgen.generateLightningDragonCaveChance", 0.5).range(0, 1).key("generateLightningDragonCaveChance").build();
        public final DoubleEntry generateLightningDragonRoostChance = DoubleEntry.builder("config.iceandfire.worldgen.generateLightningDragonRoostChance", 0.5).range(0, 1).key("generateLightningDragonRoostChance").build();
        public final IntegerEntry dragonCaveYOffset = IntegerEntry.builder("config.iceandfire.worldgen.dragonCaveYOffset", 0).range(-64, 64).key("dragonCaveYOffset").build();

        public WorldGenConfig() {
            super("worldgen", "config.iceandfire.category.worldgen");
        }
    }

    public static class SeekerConfig extends AutoInitConfigCategoryBase {
        public final IntegerEntry optimalDistance;
        public final IntegerEntry maxDistance;
        public final DoubleEntry minPingChance;
        public final DoubleEntry maxPingChance;
        public final IntegerEntry pingCapRadius;
        public final DoubleEntry sigPower;
        public final DoubleEntry minVol;
        public final DoubleEntry maxVol;
        public final DoubleEntry minPitch;
        public final DoubleEntry maxPitch;
        public final BooleanEntry detectsCorpses;
        public final BooleanEntry detectsTame;

        public SeekerConfig(String tier, int optimalDistance, int maxDistance, double minPingChance, double maxPingChance,
                            int pingCapRadius, double sigPower, double minVol, double maxVol, double minPitch,
                            double maxPitch, boolean detectsCorpses, boolean detectsTame) {
            super(tier + "_dragonseeker", "config.iceandfire.category." + tier + "Seeker");
            this.optimalDistance = IntegerEntry.builder("config.iceandfire.seeker.optimalDistance", optimalDistance).range(1, 500).key("optimalDistance").build();
            this.maxDistance = IntegerEntry.builder("config.iceandfire.seeker.maxDistance", maxDistance).range(1, 500).key("maxDistance").build();
            this.minPingChance = DoubleEntry.builder("config.iceandfire.seeker.minPingChance", minPingChance).range(0, 1).key("minPingChance").build();
            this.maxPingChance = DoubleEntry.builder("config.iceandfire.seeker.maxPingChance", maxPingChance).range(0, 1).key("maxPingChance").build();
            this.pingCapRadius = IntegerEntry.builder("config.iceandfire.seeker.pingCapRadius", pingCapRadius).range(0, 500).key("pingCapRadius").build();
            this.sigPower = DoubleEntry.builder("config.iceandfire.seeker.sigPower", sigPower).range(1, 5).key("sigPower").build();
            this.minVol = DoubleEntry.builder("config.iceandfire.seeker.minVol", minVol).range(0, 1).key("minVol").build();
            this.maxVol = DoubleEntry.builder("config.iceandfire.seeker.maxVol", maxVol).range(0, 1).key("maxVol").build();
            this.minPitch = DoubleEntry.builder("config.iceandfire.seeker.minPitch", minPitch).range(0, 1).key("minPitch").build();
            this.maxPitch = DoubleEntry.builder("config.iceandfire.seeker.maxPitch", maxPitch).range(0, 1).key("maxPitch").build();
            this.detectsCorpses = BooleanEntry.builder("config.iceandfire.seeker.detectsCorpses", detectsCorpses).key("detectsCorpses").build();
            this.detectsTame = BooleanEntry.builder("config.iceandfire.seeker.detectsTame", detectsTame).key("detectsTame").build();

        }

        public double pingChance(double distance) {
            return minPingChance.getValue() + signal(distance, optimalDistance.getValue()) * (maxPingChance.getValue() - minPingChance.getValue());
        }

        public float pingVolume(double distance) {
            double strength = Math.pow(signal(distance, pingCapRadius.getValue()), sigPower.getValue());
            return (float) (minVol.getValue() + strength * (maxVol.getValue() - minVol.getValue()));
        }

        private double signal(double distance, int cap) {
            int max = maxDistance.getValue();
            if (distance <= 0 || distance > max) return 0;
            if (distance <= cap) return 1;
            return (max - distance) / (max - cap);
        }
    }

    public static class Misc extends AutoInitConfigCategoryBase {
        public final BooleanEntry enableDragonSeeker = BooleanEntry.builder("config.iceandfire.misc.enableDragonSeeker", true).key("enableDragonSeeker").build();

        public Misc() {
            super("misc", "config.iceandfire.category.misc");
        }
    }
}
