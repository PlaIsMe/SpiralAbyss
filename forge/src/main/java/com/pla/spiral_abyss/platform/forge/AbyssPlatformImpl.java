package com.pla.spiral_abyss.platform.forge;

import com.pla.spiral_abyss.forge.world.AbyssTeleporter;
import com.pla.spiral_abyss.forge.compat.ApothicInvaders;
import com.pla.spiral_abyss.forge.compat.ForgeLootModifierPreviews;
import net.minecraftforge.fml.ModList;

import com.pla.spiral_abyss.encounter.data.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class AbyssPlatformImpl {
    public static void applyInvader(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        if (ModList.get().isLoaded("apotheosis")) ApothicInvaders.apply(mob, target, category, floor);
    }

    public static Map<ResourceLocation, List<ResourceLocation>> lootModifierPreviewItems(ResourceManager resources) {
        return ForgeLootModifierPreviews.itemsByTable(resources);
    }

    public static CompoundTag data(Entity entity) {
        return entity.getPersistentData();
    }

    public static boolean canShieldBlock(ItemStack stack) {
        return stack.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK);
    }

    public static CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }

    public static Entity transfer(
            ServerPlayer player, ServerLevel level, Vec3 position, float yaw, float pitch) {
        return player.changeDimension(level, new AbyssTeleporter(position, yaw, pitch));
    }
}
