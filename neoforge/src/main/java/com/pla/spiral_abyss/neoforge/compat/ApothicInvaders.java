package com.pla.spiral_abyss.neoforge.compat;

import com.pla.spiral_abyss.config.AbyssConfig;
import com.pla.spiral_abyss.config.ApotheosisConfig.Tier;
import com.pla.spiral_abyss.encounter.MobSpawnData;
import com.pla.spiral_abyss.encounter.WaveSpawner;
import com.pla.spiral_abyss.encounter.data.MobCatalog;
import com.pla.spiral_abyss.encounter.data.MobCategory;
import com.pla.spiral_abyss.world.AbyssDimension;
import dev.shadowsoffire.apotheosis.AdventureConfig;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.mobs.registries.InvaderRegistry;
import dev.shadowsoffire.apotheosis.mobs.types.Elite;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;

import java.util.Arrays;

/** Applies native invader stats to a wave mob while retaining its species, AI and equipment role. */
public final class ApothicInvaders {
    private ApothicInvaders() {}

    public static void apply(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        var data = mob.getPersistentData();
        if (!mob.level().dimension().equals(AbyssDimension.LEVEL) || !data.hasUUID(WaveSpawner.RUN_TAG)
                || data.getBoolean(Invader.BOSS_KEY) || data.contains(Elite.MINIBOSS_KEY)) return;

        var random = mob.getRandom();
        var mobId = EntityType.getKey(mob.getType());
        if (category == null) category = MobCatalog.categoryForExplicitMob(mobId);
        Tier tier = AbyssConfig.APOTHEOSIS.roll(random, mobId, category, floor);
        if (tier == null) return;
        var rarityId = ResourceLocation.fromNamespaceAndPath("apotheosis", tier.key);
        var rarity = RarityRegistry.INSTANCE.getValue(rarityId);
        if (rarity == null) return;

        var playerContext = GenContext.forPlayer(random, target);
        var worldTier = switch (tier) {
            case UNCOMMON -> WorldTier.FRONTIER;
            case RARE -> WorldTier.ASCENT;
            case EPIC -> WorldTier.SUMMIT;
            case MYTHIC -> WorldTier.PINNACLE;
        };
        // The Abyss floor supplies progression. Keep the player's luck and stage restrictions.
        var context = new GenContext(random, worldTier, playerContext.luck(), playerContext.dimension(),
                playerContext.biome(), playerContext.stages());
        Invader template = InvaderRegistry.INSTANCE.getRandomItem(context, invader -> invader.entity() == mob.getType()
                && invader.stats().containsKey(rarity) && acceptsStages(invader, context));
        if (template == null) {
            String fallback = switch (tier) {
                case UNCOMMON, RARE -> "overworld/zombie";
                case EPIC -> "the_nether/wither_skeleton";
                case MYTHIC -> "the_end/enderman";
            };
            template = InvaderRegistry.INSTANCE.getValue(ResourceLocation.fromNamespaceAndPath("apotheosis", fallback));
            if (template == null || !acceptsStages(template, context)
                    || template.weights().getWeight(context.tier(), context.luck()) <= 0) return;
        }
        var stats = template.stats().get(rarity);
        if (stats == null) return;

        int index = 0;
        for (var modifier : stats.modifiers()) {
            if (modifier.attribute() == Attributes.MAX_HEALTH && data.getBoolean(MobSpawnData.SKIP_RAISING_HEALTH)) continue;
            if (mob.getAttribute(modifier.attribute()) != null)
                modifier.apply(ResourceLocation.fromNamespaceAndPath("spiral_abyss", "invader/" + index++), random, mob);
        }
        for (var effect : stats.effects()) {
            if (random.nextFloat() < effect.chance())
                mob.addEffect(effect.create(random, mob instanceof Creeper ? 6000 : Integer.MAX_VALUE));
        }
        template.basicData().applyEntityName(random, mob);
        mob.setCustomName(mob.getName().copy().withStyle(style -> style.withColor(rarity.color())));
        var slots = Arrays.stream(EquipmentSlot.values()).filter(slot -> {
            var stack = mob.getItemBySlot(slot);
            return !stack.isEmpty() && !LootCategory.forItem(stack).isNone();
        }).toList();
        if (!slots.isEmpty()) {
            var slot = slots.get(random.nextInt(slots.size()));
            mob.setItemSlot(slot, Invader.modifyBossItem(mob.getItemBySlot(slot).copy(), mob.getName(), context, rarity,
                    stats.enchLevels().primary(), mob.level().registryAccess(), AdventureConfig.curseBossItems));
        }
        data.putBoolean(Invader.BOSS_KEY, true);
        data.putString(Invader.RARITY_KEY, rarityId.toString());
        if (AdventureConfig.bossGlowOnSpawn) mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 3600, 0, true, false));
    }

    private static boolean acceptsStages(Invader invader, GenContext context) {
        var stages = invader.constraints().gameStages();
        return stages.isEmpty() || stages.stream().anyMatch(context.stages()::contains);
    }
}
