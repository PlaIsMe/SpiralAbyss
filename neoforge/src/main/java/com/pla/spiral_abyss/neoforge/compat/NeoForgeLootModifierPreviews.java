package com.pla.spiral_abyss.neoforge.compat;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Describes known table-scoped NeoForge modifiers whose outputs are defined in Java. */
public final class NeoForgeLootModifierPreviews {
    private static final ResourceLocation GLOBAL_MODIFIERS =
            ResourceLocation.fromNamespaceAndPath("neoforge", "loot_modifiers/global_loot_modifiers.json");
    private static final ResourceLocation RITUAL_FLINT_AND_STEEL =
            ResourceLocation.fromNamespaceAndPath("herobrine_vessels", "ritual_flint_and_steel");
    private static final Map<ResourceLocation, ResourceLocation> OUTPUTS = Map.of(
            RITUAL_FLINT_AND_STEEL, RITUAL_FLINT_AND_STEEL,
            ResourceLocation.fromNamespaceAndPath("annoyinglib", "end_city_totem"),
            ResourceLocation.fromNamespaceAndPath("annoyinglib", "enchanted_totem_of_undying"));

    private NeoForgeLootModifierPreviews() {}

    public static Map<ResourceLocation, List<ResourceLocation>> itemsByTable(ResourceManager resources) {
        var serializers = NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS;
        if (OUTPUTS.keySet().stream().noneMatch(serializers::containsKey)) return Map.of();

        var enabled = enabledModifiers(resources);
        Map<ResourceLocation, List<ResourceLocation>> items = new HashMap<>();
        for (var output : OUTPUTS.entrySet()) {
            var id = output.getKey();
            if (!enabled.contains(id) || !serializers.containsKey(id)) continue;
            var source = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "loot_modifiers/" + id.getPath() + ".json");
            var resource = resources.getResource(source);
            if (resource.isEmpty()) continue;
            try (var reader = resource.get().openAsReader()) {
                var definition = GsonHelper.parse(reader);
                if (!id.toString().equals(GsonHelper.getAsString(definition, "type"))) continue;
                var table = table(definition);
                if (table != null && IGlobalLootModifier.DIRECT_CODEC.parse(JsonOps.INSTANCE, definition).result().isPresent())
                    items.computeIfAbsent(table, key -> new ArrayList<>()).add(output.getValue());
            } catch (IOException | RuntimeException | LinkageError ignored) {
                // NeoForge already reports invalid modifier definitions during reload.
            }
        }
        return items;
    }

    private static Set<ResourceLocation> enabledModifiers(ResourceManager resources) {
        Set<ResourceLocation> enabled = new HashSet<>();
        // Use NeoForge's low-to-high pack priority. Modifier execution order is irrelevant to this preview.
        for (var resource : resources.getResourceStack(GLOBAL_MODIFIERS)) {
            try (var reader = resource.openAsReader()) {
                var definition = GsonHelper.parse(reader);
                if (GsonHelper.getAsBoolean(definition, "replace")) enabled.clear();
                for (var entry : GsonHelper.getAsJsonArray(definition, "entries"))
                    enabled.add(ResourceLocation.parse(entry.getAsString()));
            } catch (IOException | RuntimeException ignored) {
                // Preserve lower-priority entries unless this list cleared them.
            }
        }
        return enabled;
    }

    private static ResourceLocation table(JsonObject definition) {
        ResourceLocation table = null;
        for (var entry : GsonHelper.getAsJsonArray(definition, "conditions")) {
            var condition = entry.getAsJsonObject();
            switch (ResourceLocation.parse(GsonHelper.getAsString(condition, "condition")).toString()) {
                case "neoforge:loot_table_id" -> {
                    var target = ResourceLocation.parse(GsonHelper.getAsString(condition, "loot_table_id"));
                    if (table != null && !table.equals(target)) return null;
                    table = target;
                }
                case "minecraft:random_chance" -> {
                    if (!(GsonHelper.getAsFloat(condition, "chance") > 0)) return null;
                }
                default -> { return null; }
            }
        }
        return table;
    }
}
