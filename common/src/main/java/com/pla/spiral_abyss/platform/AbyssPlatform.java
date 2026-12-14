package com.pla.spiral_abyss.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;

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

public final class AbyssPlatform {
    @ExpectPlatform
    public static void applyInvader(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static Map<ResourceLocation, List<ResourceLocation>> lootModifierPreviewItems(ResourceManager resources) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static CompoundTag data(Entity entity) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean canShieldBlock(ItemStack stack) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static CreativeModeTab.Builder creativeTab() {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static Entity transfer(
            ServerPlayer player, ServerLevel level, Vec3 position, float yaw, float pitch) {
        throw new AssertionError();
    }
}
