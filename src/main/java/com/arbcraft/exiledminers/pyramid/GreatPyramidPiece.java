package com.arbcraft.exiledminers.pyramid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class GreatPyramidPiece extends StructurePiece {
    private static final int FOUNDATION_DEPTH = 8;
    private static final int HEIGHT = 31;
    private static final int HALF_BASE = 24;
    private static final int RAMP_END = -28;
    private static final int CHAMBER_FLOOR = 8;
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState CUT = Blocks.CUT_SANDSTONE.defaultBlockState();
    private static final BlockState STEPS = Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState()
            .setValue(StairBlock.FACING, Direction.SOUTH);
    private static final BlockState GRANITE = Blocks.POLISHED_GRANITE.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_SANDSTONE.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final BlockPos origin;
    private final boolean expanded;

    GreatPyramidPiece(BlockPos origin) {
        super(PyramidContent.PIECE.get(), 0, new BoundingBox(
                origin.getX() - PyramidDungeonLayout.HALF_BASE, origin.getY() - PyramidDungeonLayout.FOUNDATION_DEPTH,
                origin.getZ() + PyramidDungeonLayout.RAMP_END, origin.getX() + PyramidDungeonLayout.HALF_BASE,
                origin.getY() + PyramidDungeonLayout.HEIGHT - 1, origin.getZ() + PyramidDungeonLayout.HALF_BASE));
        this.origin = origin;
        expanded = true;
    }

    GreatPyramidPiece(CompoundTag tag) {
        super(PyramidContent.PIECE.get(), tag);
        BoundingBox box = getBoundingBox();
        expanded = box.maxX() - box.minX() == PyramidDungeonLayout.HALF_BASE * 2;
        origin = expanded
                ? new BlockPos(box.minX() + PyramidDungeonLayout.HALF_BASE, box.minY() + PyramidDungeonLayout.FOUNDATION_DEPTH,
                        box.minZ() - PyramidDungeonLayout.RAMP_END)
                : new BlockPos(box.minX() + HALF_BASE, box.minY() + FOUNDATION_DEPTH, box.minZ() - RAMP_END);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        // The origin is derived from the serialized bounding box.
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        BoundingBox piece = getBoundingBox();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(piece.minX(), chunkBox.minX()); x <= Math.min(piece.maxX(), chunkBox.maxX()); x++) {
            for (int z = Math.max(piece.minZ(), chunkBox.minZ()); z <= Math.min(piece.maxZ(), chunkBox.maxZ()); z++) {
                int localX = x - origin.getX();
                int localZ = z - origin.getZ();
                for (int y = Math.max(piece.minY(), chunkBox.minY()); y <= Math.min(piece.maxY(), chunkBox.maxY()); y++) {
                    pos.set(x, y, z);
                    int localY = y - origin.getY();
                    BlockState state = expanded ? PyramidDungeonLayout.blockAt(localX, localY, localZ) : blockAt(localX, localY, localZ);
                    if (state != null && (localY >= 0 || level.getBlockState(pos).canBeReplaced())) {
                        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        if (expanded) {
            PyramidDungeonLayout.populate(level, origin, chunkBox, random);
        }
        BlockPos guardPos = expanded ? origin.offset(PyramidDungeonLayout.GUARDIAN) : origin.offset(0, CHAMBER_FLOOR + 2, 8);
        if (chunkBox.isInside(guardPos)) {
            PyramidGuardian guardian = PyramidContent.GUARDIAN.get().create(level.getLevel());
            if (guardian != null) {
                guardian.moveTo(guardPos.getX() + 0.5, guardPos.getY(), guardPos.getZ() + 0.5, 180, 0);
                guardian.prepareEncounter(expanded ? origin.offset(PyramidDungeonLayout.ARENA) : origin.offset(0, CHAMBER_FLOOR + 1, 6));
                level.addFreshEntity(guardian);
            }
        }
    }

    // A null cell leaves the surrounding terrain intact. AIR deliberately clears a passage.
    private static BlockState blockAt(int x, int y, int z) {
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
        if (z <= -15 && side <= 1 && y >= 3 && y <= 5) {
            return AIR;
        }

        int inset = y * HALF_BASE / (HEIGHT - 1);
        int edge = HALF_BASE - inset;
        if (side > edge || Math.abs(z) > edge) {
            return null;
        }
        if (z >= -15 && z <= -3 && side <= 2) {
            int floor = 2 + (z + 15) / 2;
            if (y == floor) {
                return z > -15 && (z + 15) % 2 == 0 ? STEPS : CUT;
            }
            if (y > floor && y <= floor + 7 - 2 * side) {
                return side == 2 && y == floor + 1 && (z == -12 || z == -8 || z == -4)
                        ? Blocks.LANTERN.defaultBlockState() : AIR;
            }
        }
        if (x >= -11 && x <= -3 && z >= -6 && z <= 0) {
            if (y == CHAMBER_FLOOR) {
                return CUT;
            }
            if (y > CHAMBER_FLOOR && y <= CHAMBER_FLOOR + 4 && (x <= -5 || (z >= -4 && z <= -3))) {
                return x == -10 && z == -3 && y == CHAMBER_FLOOR + 1 ? Blocks.LANTERN.defaultBlockState() : AIR;
            }
        }
        if (z >= -2 && z <= 0 && side <= 2 && y >= CHAMBER_FLOOR && y <= CHAMBER_FLOOR + 4) {
            return y == CHAMBER_FLOOR ? CUT : AIR;
        }
        if (z >= 1 && z <= 11 && side <= 8 && y >= CHAMBER_FLOOR && y <= 15) {
            return kingChamber(side, y, z);
        }
        if (z <= -18 && side <= 3 && ((y == 6 && side <= 2) || (y == 5 && side == 3))) {
            return CHISELED;
        }
        if (y == HEIGHT - 1) {
            return Blocks.CUT_SANDSTONE.defaultBlockState();
        }
        return (y % 5 == 0 || (side + 2 * Math.abs(z) + y) % 13 == 0) ? CUT : SMOOTH;
    }

    private static BlockState entranceRamp(int side, int y, int z) {
        if (side > 2) {
            return null;
        }
        int step = z - RAMP_END;
        if (y < step - 1) {
            return SANDSTONE;
        }
        if (y == step - 1 && y >= 0) {
            return STEPS;
        }
        return y >= 0 && y <= 5 && side <= 1 ? AIR : null;
    }

    private static BlockState kingChamber(int side, int y, int z) {
        if (y == CHAMBER_FLOOR) {
            return side == 2 || side == 7 ? Blocks.CALCITE.defaultBlockState() : GRANITE;
        }
        if (y == CHAMBER_FLOOR + 1) {
            if (side <= 3 && z >= 6 && z <= 10) {
                return z == 6 ? STEPS : GRANITE;
            }
            if (side == 7 && (z == 3 || z == 8)) {
                return Blocks.LANTERN.defaultBlockState();
            }
        }
        if (side == 6 && (z == 4 || z == 9)) {
            return y == CHAMBER_FLOOR + 1 || y == 15 ? CHISELED : CUT;
        }
        if (y == CHAMBER_FLOOR + 2 && z == 10 && side <= 1) {
            return Blocks.POLISHED_GRANITE_SLAB.defaultBlockState();
        }
        return AIR;
    }
}
