package com.pla.spiral_abyss.config;

import com.pla.spiral_abyss.encounter.data.MobCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

public final class ApotheosisConfig {
    public enum Tier {
        UNCOMMON(1, List.of(3, 4, 4, 5, 5, 6)), RARE(2, List.of(0, 1, 2, 2, 3, 4)),
        EPIC(4, List.of(0, 0, 0, 1, 1.5, 2.5)), MYTHIC(6, List.of(0, 0, 0, 0, 0, 1));

        final int firstFloor;
        final List<? extends Number> defaults;
        public final String key = name().toLowerCase(Locale.ROOT);
        Tier(int firstFloor, List<? extends Number> defaults) {
            this.firstFloor = firstFloor;
            this.defaults = defaults;
        }
    }

    private final ForgeConfigSpec.BooleanValue enabled;
    private final ForgeConfigSpec.ConfigValue<List<? extends String>> tiers, categories, bossMobs, blacklist;
    private final EnumMap<Tier, ForgeConfigSpec.ConfigValue<List<? extends Number>>> chances = new EnumMap<>(Tier.class);

    ApotheosisConfig(ForgeConfigSpec.Builder builder) {
        builder.push("compatible").push("apotheosis");
        enabled = builder.comment("Roll Apothic invaders on newly spawned normal-floor wave mobs.").define("enabled", true);
        var tierKeys = Arrays.stream(Tier.values()).map(t -> t.key).toList();
        tiers = builder.defineListAllowEmpty(List.of("tiers"), () -> tierKeys, tierKeys::contains);
        var categoryKeys = Arrays.stream(MobCategory.values()).map(MobCategory::key).toList();
        categories = builder.comment("Eligible Abyss pool types. Fodder caps at uncommon, common at rare, champion at epic.")
                .defineListAllowEmpty(List.of("mob_types"), () -> categoryKeys, categoryKeys::contains);
        bossMobs = builder.comment("Eligible entity IDs in the boss pool. * allows all, an empty list allows none.")
                .defineListAllowEmpty(List.of("boss_mobs"), () -> List.of("*"), v -> "*".equals(v) || entityId(v));
        blacklist = builder.comment("Entity IDs excluded from Abyss invader rolls in every pool.")
                .defineListAllowEmpty(List.of("mob_blacklist"), List::<String>of, ApotheosisConfig::entityId);
        builder.comment("Percent chances for floors 1 through 6, in order. One roll per mob. Locked tiers are ignored.",
                "When eligible percentages total more than 100, they are proportional weights with no ordinary outcome.")
                .push("chance");
        for (Tier tier : Tier.values()) {
            chances.put(tier, builder.define(tier.key, () -> tier.defaults, ApotheosisConfig::sixPercentages));
        }
        builder.pop(3);
    }

    private static boolean entityId(Object value) {
        return value instanceof String id && ResourceLocation.tryParse(id) != null
                && id.equals(ResourceLocation.tryParse(id).toString());
    }

    private static boolean sixPercentages(Object value) {
        return value instanceof List<?> list && list.size() == 6 && list.stream().allMatch(entry ->
                entry instanceof Number n && n.doubleValue() >= 0 && n.doubleValue() <= 100);
    }

    public Tier roll(RandomSource random, ResourceLocation id, MobCategory category, int floor) {
        if (!enabled.get() || floor < 1 || floor > 6 || category == null || !categories.get().contains(category.key())
                || blacklist.get().contains(id.toString())) return null;
        if (category == MobCategory.BOSS && !bossMobs.get().contains("*") && !bossMobs.get().contains(id.toString())) return null;
        Tier cap = switch (category) {
            case FODDER_MOB -> Tier.UNCOMMON;
            case COMMON_MOB -> Tier.RARE;
            case CHAMPION_MOB -> Tier.EPIC;
            case MINI_BOSS, BOSS -> Tier.MYTHIC;
        };
        double[] weights = new double[Tier.values().length];
        double total = 0;
        for (Tier tier : Tier.values()) {
            if (tier.firstFloor > floor || tier.ordinal() > cap.ordinal() || !tiers.get().contains(tier.key)) continue;
            double weight = chances.get(tier).get().get(floor - 1).doubleValue();
            weights[tier.ordinal()] = weight;
            total += weight;
        }
        if (total == 0) return null;
        double roll = random.nextDouble() * Math.max(total, 100);
        for (Tier tier : Tier.values()) {
            roll -= weights[tier.ordinal()];
            if (roll < 0) return tier;
        }
        return null;
    }
}
