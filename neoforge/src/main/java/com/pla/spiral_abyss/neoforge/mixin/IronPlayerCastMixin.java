package com.pla.spiral_abyss.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pla.spiral_abyss.neoforge.event.IronPlayerSpells;
import com.pla.spiral_abyss.world.AbyssDimension;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.AbstractSpell", remap = false)
public abstract class IronPlayerCastMixin {
    // Player /cast commands in 1.21.1 use the regular spellbook cast lifecycle.
    @WrapOperation(method = "castSpell", at = @At(value = "INVOKE", target =
            "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;onCast(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/entity/LivingEntity;Lio/redspace/ironsspellbooks/api/spells/CastSource;Lio/redspace/ironsspellbooks/api/magic/MagicData;)V"))
    private static void spiral_abyss$playerCast(@Coerce Object spell, Level level, int spellLevel, LivingEntity caster,
                                         @Coerce Object source, @Coerce Object magic, Operation<Void> original) {
        if (level.dimension().equals(AbyssDimension.LEVEL) && caster instanceof ServerPlayer player) {
            IronPlayerSpells.duringCast(player, () -> original.call(spell, level, spellLevel, caster, source, magic));
        } else {
            original.call(spell, level, spellLevel, caster, source, magic);
        }
    }
}
