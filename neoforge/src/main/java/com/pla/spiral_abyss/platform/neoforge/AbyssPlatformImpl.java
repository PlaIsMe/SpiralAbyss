package com.pla.spiral_abyss.platform.neoforge;

import com.pla.spiral_abyss.encounter.data.MobCategory;
import com.pla.spiral_abyss.neoforge.compat.ApothicInvaders;
import com.pla.spiral_abyss.neoforge.compat.NeoForgeLootModifierPreviews;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.*;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ItemAbilities;

import java.util.List;
import java.util.Map;

public final class AbyssPlatformImpl {
    public static void applyInvader(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        if (ModList.get().isLoaded("apotheosis")) ApothicInvaders.apply(mob, target, category, floor);
    }

    public static Map<ResourceLocation, List<ResourceLocation>> lootModifierPreviewItems(ResourceManager resources) {
        return NeoForgeLootModifierPreviews.itemsByTable(resources);
    }

    public static CompoundTag data(Entity entity) {
        return entity.getPersistentData();
    }

    public static boolean canShieldBlock(ItemStack stack) {
        return stack.canPerformAction(ItemAbilities.SHIELD_BLOCK);
    }

    public static CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }
}
