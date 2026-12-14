package com.pla.spiral_abyss.platform.fabric;
import net.minecraft.server.level.ServerPlayer;

import com.pla.spiral_abyss.platform.PersistentEntityData;

import com.pla.spiral_abyss.encounter.data.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;

import java.util.List;
import java.util.Map;

public final class AbyssPlatformImpl {
    public static void applyInvader(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        // Apotheosis Adventure is Forge-only on 1.20.1.
    }

    public static Map<ResourceLocation, List<ResourceLocation>> lootModifierPreviewItems(ResourceManager resources) {
        return Map.of();
    }

    public static CompoundTag data(Entity entity) {
        return ((PersistentEntityData) entity).spiralAbyss$data();
    }

    public static boolean canShieldBlock(ItemStack stack) {
        return stack.getUseAnimation() == UseAnim.BLOCK;
    }

    public static CreativeModeTab.Builder creativeTab() {
        return net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder();
    }
}
