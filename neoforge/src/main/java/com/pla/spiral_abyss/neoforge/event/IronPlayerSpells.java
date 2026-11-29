package com.pla.spiral_abyss.neoforge.event;

import com.pla.spiral_abyss.encounter.PlayerSpellSummons;
import com.pla.spiral_abyss.world.AbyssDimension;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TraceableEntity;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "spiral_abyss")
public final class IronPlayerSpells {
    private static final ThreadLocal<ServerPlayer> CASTING = new ThreadLocal<>();
    private static final TagKey<EntityType<?>> SUMMONS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "summons"));
    private static final ResourceLocation FROZEN_HUMANOID = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "frozen_humanoid");
    private IronPlayerSpells() {}

    public static void duringCast(ServerPlayer player, Runnable cast) {
        ServerPlayer previous = CASTING.get();
        CASTING.set(player);
        try { cast.run(); }
        finally {
            if (previous == null) CASTING.remove(); else CASTING.set(previous);
        }
    }

    @SubscribeEvent
    public static void summonTravel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level && level.dimension().equals(AbyssDimension.LEVEL)
                && !event.getDimension().equals(AbyssDimension.LEVEL) && PlayerSpellSummons.marked(entity))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(AbyssDimension.LEVEL)
                || event.loadedFromDisk()) return;
        ServerPlayer caster = CASTING.get();
        Entity entity = event.getEntity();
        boolean spellEffect = entity.getClass().getName().startsWith("io.redspace.ironsspellbooks.entity.spells.");
        if (entity instanceof TraceableEntity traceable) {
            Entity owner = traceable.getOwner();
            if (owner != null) {
                // Clouds and volley arrows can spawn several ticks after their originating cast.
                if (owner == caster || spellEffect && owner instanceof ServerPlayer || PlayerSpellSummons.marked(owner))
                    PlayerSpellSummons.assigned(entity, owner);
                return;
            }
        }
        // Older summoned mobs, wisps, and the Frost Step decoy have no shared ownership API.
        if (caster != null && caster.level() == level && (spellEffect || entity.getType().is(SUMMONS)
                || FROZEN_HUMANOID.equals(EntityType.getKey(entity.getType()))
                || entity.getType() == EntityType.LIGHTNING_BOLT)) {
            PlayerSpellSummons.assigned(entity, caster);
        }
    }

    // Iron's SummonManager saves surviving summons for the next login at NORMAL priority.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension().equals(AbyssDimension.LEVEL))
            PlayerSpellSummons.discardOwned(player.serverLevel(), player.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void stopping(ServerStoppingEvent event) {
        ServerLevel level = event.getServer().getLevel(AbyssDimension.LEVEL);
        if (level != null) PlayerSpellSummons.discardOwned(level, null);
    }
}
