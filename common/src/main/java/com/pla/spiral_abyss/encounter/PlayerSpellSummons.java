package com.pla.spiral_abyss.encounter;

import com.pla.spiral_abyss.platform.AbyssPlatform;
import com.pla.spiral_abyss.world.AbyssDimension;
import com.pla.spiral_abyss.world.AbyssParties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.UUID;

/** A player-created spell entity belongs to exactly one admission to an arena. */
public final class PlayerSpellSummons {
    private static final String OWNER = "spiral_abyss_spell_player";
    private static final String VISIT = "spiral_abyss_spell_visit";

    private PlayerSpellSummons() {}

    public static void assigned(Entity summon, Entity owner) {
        if (!(summon.level() instanceof ServerLevel level) || !level.dimension().equals(AbyssDimension.LEVEL)) return;
        var data = AbyssPlatform.data(summon);
        if (owner != null && owner.level() == level) {
            if (owner instanceof ServerPlayer player) {
                var session = AbyssParties.get(level.getServer()).sessionFor(player);
                if (session != null) {
                    data.putUUID(OWNER, player.getUUID());
                    data.putUUID(VISIT, session.summonVisit(player.getUUID()));
                    return;
                }
            } else if (marked(owner) && AbyssPlatform.data(owner).hasUUID(VISIT)) {
                var parent = AbyssPlatform.data(owner);
                data.putUUID(OWNER, parent.getUUID(OWNER));
                data.putUUID(VISIT, parent.getUUID(VISIT));
                return;
            }
        }
        data.remove(OWNER);
        data.remove(VISIT);
    }

    public static boolean marked(Entity entity) {
        return AbyssPlatform.data(entity).hasUUID(OWNER);
    }

    public static boolean stale(Entity entity, AbyssParties parties) {
        if (!marked(entity)) return false;
        var data = AbyssPlatform.data(entity);
        var owner = entity.getServer().getPlayerList().getPlayer(data.getUUID(OWNER));
        var session = owner == null ? null : parties.sessionFor(owner);
        return session == null || !data.hasUUID(VISIT) || !session.hasSummonVisit(owner.getUUID(), data.getUUID(VISIT));
    }

    public static void discardOwned(ServerLevel level, UUID owner) {
        var remove = new ArrayList<Entity>();
        for (Entity entity : level.getAllEntities()) {
            if (marked(entity) && (owner == null || owner.equals(AbyssPlatform.data(entity).getUUID(OWNER)))) remove.add(entity);
        }
        remove.forEach(Entity::discard);
    }
}
