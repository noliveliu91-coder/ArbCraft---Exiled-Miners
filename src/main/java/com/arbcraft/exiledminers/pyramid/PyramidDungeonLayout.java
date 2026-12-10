package com.arbcraft.exiledminers.pyramid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

final class PyramidDungeonLayout {
    static final int HALF_BASE = 32;
    static final int HEIGHT = 41;
    static final int FOUNDATION_DEPTH = 10;
    static final int RAMP_END = -37;
    static final BlockPos GUARDIAN = new BlockPos(0, 12, 11);
    static final BlockPos ARENA = new BlockPos(0, 12, 9);

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState CUT = Blocks.CUT_SANDSTONE.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_SANDSTONE.defaultBlockState();
    private static final BlockState GRANITE = Blocks.POLISHED_GRANITE.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState STEPS = Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState()
            .setValue(StairBlock.FACING, Direction.SOUTH);
    private static final BlockState TRAPPED_CHEST = Blocks.TRAPPED_CHEST.defaultBlockState()
            .setValue(ChestBlock.FACING, Direction.NORTH);
    private static final BlockState CHEST = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
    private static final BlockPos EAST_TRAP = new BlockPos(16, 3, -17);
    private static final BlockPos WEST_TRAP = new BlockPos(-16, 3, -17);
    private static final BlockPos OFFERING_CHEST = new BlockPos(-13, 12, -3);
    private static final BlockPos ROYAL_CHEST = new BlockPos(0, 13, 14);
    private static final BlockPos HUSK_SPAWNER = new BlockPos(-14, 3, -10);
    private static final BlockPos SKELETON_SPAWNER = new BlockPos(14, 3, -10);

    private static final List<MobSite> GARRISON = List.of(
            new MobSite(new BlockPos(-5, 3, -21), EntityType.HUSK),
            new MobSite(new BlockPos(5, 3, -21), EntityType.HUSK),
            new MobSite(new BlockPos(-10, 3, -13), EntityType.HUSK),
            new MobSite(new BlockPos(10, 3, -13), EntityType.SKELETON),
            new MobSite(new BlockPos(17, 3, -13), EntityType.SKELETON),
            new MobSite(new BlockPos(-10, 12, -3), EntityType.HUSK));

    private record MobSite(BlockPos pos, EntityType<? extends Mob> type) {
    }

    static BlockState blockAt(int x, int y, int z) {
        int side = Math.abs(x);
        if (z < -HALF_BASE) {
            return entranceRamp(side, y, z);
        }
        if (y < 0) {
            return SANDSTONE;
        }
        if (z == -HALF_BASE && side <= 2 && y == 2) {
            return CUT;
        }
        if (z <= -23 && side <= 1 && y >= 3 && y <= 5) {
            return AIR;
        }
        int edge = HALF_BASE - y * HALF_BASE / (HEIGHT - 1);
        if (side > edge || Math.abs(z) > edge) {
            return null;
        }
        if (matches(x, y, z, WEST_TRAP) || matches(x, y, z, EAST_TRAP)) {
            return TRAPPED_CHEST;
        }
        if (side == 16 && z == -17 && y == 2) {
            return Blocks.TNT.defaultBlockState();
        }
        if (matches(x, y, z, OFFERING_CHEST) || matches(x, y, z, ROYAL_CHEST)) {
            return CHEST;
        }
        if (matches(x, y, z, HUSK_SPAWNER) || matches(x, y, z, SKELETON_SPAWNER)) {
            return Blocks.SPAWNER.defaultBlockState();
        }
        if (z >= -23 && z <= -19 && side <= 7 && y >= 2 && y <= 7) {
            return y == 2 ? CUT : side == 6 && y == 3 && z == -22 ? LANTERN : AIR;
        }
        if (side >= 8 && side <= 19 && z >= -22 && z <= -9 && y >= 2 && y <= 8) {
            if (y == 2) {
                return (side + z) % 4 == 0 ? CHISELED : CUT;
            }
            if (side == 18 && (z == -20 || z == -15)) {
                return CHISELED;
            }
            return AIR;
        }
        if (z >= -18 && z <= 1 && side <= 2) {
            int floor = 2 + (z + 18) / 2;
            if (y == floor) {
                return z > -18 && (z + 18) % 2 == 0 ? STEPS : CUT;
            }
            if (y > floor && y <= floor + 8 - 2 * side) {
                return side == 2 && y == floor + 1 && (z == -16 || z == -10 || z == -4 || z == 1) ? LANTERN : AIR;
            }
        }
        if (x >= -15 && x <= -3 && z >= -7 && z <= 1 && y >= 11 && y <= 15) {
            if (y == 11) {
                return CUT;
            }
            if (x <= -5 || z == 0 || z == 1) {
                return x == -14 && z == -5 && y == 12 ? LANTERN : AIR;
            }
        }
        if (z == 2 && side <= 2 && y >= 11 && y <= 16) {
            return y == 11 ? CUT : AIR;
        }
        if (z >= 3 && z <= 15 && side <= 11 && y >= 11 && y <= 20) {
            return kingChamber(side, y, z);
        }
        if (z <= -27 && side <= 3 && ((y == 6 && side <= 2) || (y == 5 && side == 3))) {
            return CHISELED;
        }
        return (y % 5 == 0 || (side + 2 * Math.abs(z) + y) % 13 == 0) ? CUT : SMOOTH;
    }

    private static BlockState entranceRamp(int side, int y, int z) {
        if (side > 2) {
            return null;
        }
        int step = Math.min(2, (z - RAMP_END) / 2);
        if (y < step) {
            return SANDSTONE;
        }
        if (y == step) {
            return z != RAMP_END && (z - RAMP_END) % 2 == 0 ? STEPS : CUT;
        }
        return y <= 5 && side <= 1 ? AIR : null;
    }

    private static BlockState kingChamber(int side, int y, int z) {
        if (y == 11) {
            return side == 3 || side == 9 ? Blocks.CALCITE.defaultBlockState() : GRANITE;
        }
        if (y == 12) {
            if (side <= 4 && z >= 12) {
                return z == 12 ? STEPS : GRANITE;
            }
            if (side == 9 && (z == 5 || z == 12)) {
                return LANTERN;
            }
        }
        if (side == 8 && (z == 6 || z == 12)) {
            return y <= 13 || y >= 19 ? CHISELED : CUT;
        }
        if (y == 13 && z == 13 && side <= 2) {
            return Blocks.POLISHED_GRANITE_SLAB.defaultBlockState();
        }
        return AIR;
    }

    private static boolean matches(int x, int y, int z, BlockPos pos) {
        return x == pos.getX() && y == pos.getY() && z == pos.getZ();
    }

    static void populate(WorldGenLevel level, BlockPos origin, BoundingBox chunkBox, RandomSource random) {
        setLoot(level, origin.offset(EAST_TRAP), chunkBox, random, "pyramid_crypt");
        setLoot(level, origin.offset(WEST_TRAP), chunkBox, random, "pyramid_crypt");
        setLoot(level, origin.offset(OFFERING_CHEST), chunkBox, random, "pyramid_offerings");
        setLoot(level, origin.offset(ROYAL_CHEST), chunkBox, random, "pyramid_treasury");
        setSpawner(level, origin.offset(HUSK_SPAWNER), chunkBox, random, EntityType.HUSK);
        setSpawner(level, origin.offset(SKELETON_SPAWNER), chunkBox, random, EntityType.SKELETON);
        for (MobSite site : GARRISON) {
            BlockPos pos = origin.offset(site.pos);
            if (chunkBox.isInside(pos)) {
                Mob mob = site.type.create(level.getLevel());
                if (mob != null) {
                    if (mob instanceof Skeleton) {
                        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    }
                    mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                    mob.setPersistenceRequired();
                    level.addFreshEntity(mob);
                }
            }
        }
    }

    private static void setLoot(WorldGenLevel level, BlockPos pos, BoundingBox chunkBox, RandomSource random, String path) {
        if (chunkBox.isInside(pos) && level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ResourceKey<LootTable> loot = ResourceKey.create(Registries.LOOT_TABLE, PyramidContent.id("chests/" + path));
            chest.setLootTable(loot);
            chest.setLootTableSeed(random.nextLong());
            chest.setChanged();
        }
    }

    private static void setSpawner(WorldGenLevel level, BlockPos pos, BoundingBox chunkBox, RandomSource random, EntityType<?> type) {
        if (chunkBox.isInside(pos) && level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(type, random);
        }
    }

    private PyramidDungeonLayout() {
    }
}
