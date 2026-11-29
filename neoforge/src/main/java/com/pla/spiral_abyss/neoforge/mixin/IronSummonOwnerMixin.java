package com.pla.spiral_abyss.neoforge.mixin;

import com.pla.spiral_abyss.encounter.PlayerSpellSummons;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.capabilities.magic.SummonManager", remap = false)
public abstract class IronSummonOwnerMixin {
    @Inject(method = "setOwner", at = @At("RETURN"))
    private static void spiral_abyss$owner(Entity summon, Entity owner, CallbackInfo ci) {
        PlayerSpellSummons.assigned(summon, owner);
    }
}
