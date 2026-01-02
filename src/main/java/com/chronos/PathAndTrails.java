package com.chronos;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public class PathAndTrails implements ModInitializer {

    private static final int RADIUS = 1; // diameter 3

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register((ServerLevel level) -> {

            // Throttle a bit
            if ((level.getGameTime() % 2L) != 0L)
                return;

            for (var player : level.players()) {
                ItemStack shovel;
                EquipmentSlot slot;

                if (player.getMainHandItem().is(ItemTags.SHOVELS)) {
                    shovel = player.getMainHandItem();
                    slot = EquipmentSlot.MAINHAND;
                } else if (player.getOffhandItem().is(ItemTags.SHOVELS)) {
                    shovel = player.getOffhandItem();
                    slot = EquipmentSlot.OFFHAND;
                } else {
                    continue;
                }

                boolean placedAny = false;
                BlockPos center = player.getOnPos();

                for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                    for (int dz = -RADIUS; dz <= RADIUS; dz++) {

                        BlockPos groundPos = center.offset(dx, 0, dz);
                        BlockPos abovePos = groundPos.above();

                        var ground = level.getBlockState(groundPos);

                        // Already path? Skip
                        if (ground.is(Blocks.DIRT_PATH))
                            continue;

                        // Only allowed base blocks
                        if (!(ground.is(Blocks.GRASS_BLOCK)
                                || ground.is(Blocks.DIRT)
                                || ground.is(Blocks.COARSE_DIRT)
                                || ground.is(Blocks.PODZOL))) {
                            continue;
                        }

                        var above = level.getBlockState(abovePos);

                        if (!above.isAir()) {

                            boolean clearAbove =
                                    // Flowers
                                    above.is(BlockTags.FLOWERS)
                                    // Grass / ferns / dead bush
                                    || above.getBlock() instanceof BushBlock
                                    // Explicit cases
                                    || above.is(Blocks.LEAF_LITTER)
                                    || above.is(Blocks.TALL_GRASS)
                                    || above.is(Blocks.FERN)
                                    || above.is(Blocks.LARGE_FERN)
                                    || above.is(Blocks.DEAD_BUSH)
                                    || above.is(Blocks.SHORT_GRASS)
                                    // Snow layer
                                    || above.is(Blocks.SNOW);

                            if (clearAbove) {
                                level.destroyBlock(abovePos, true); // drop items
                            } else {
                                // Something solid (leaves, slab, carpet, etc.)
                                continue;
                            }
                        }

                        // Place dirt path
                        level.setBlock(
                                groundPos,
                                Blocks.DIRT_PATH.defaultBlockState(),
                                Block.UPDATE_ALL);
                        placedAny = true;
                    }
                }
                if (placedAny && player instanceof ServerPlayer sp) {
                    shovel.hurtAndBreak(1, sp, slot);
                }
            }
        });
    }
}
