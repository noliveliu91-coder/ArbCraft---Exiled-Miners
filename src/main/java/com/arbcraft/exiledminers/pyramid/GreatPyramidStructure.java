package com.arbcraft.exiledminers.pyramid;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public final class GreatPyramidStructure extends Structure {
    public static final MapCodec<GreatPyramidStructure> CODEC = simpleCodec(GreatPyramidStructure::new);
    private static final int[] SURVEY_OFFSETS = {-32, -16, 0, 16, 32};

    public GreatPyramidStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int entranceHeight = surfaceHeight(context, x, z + PyramidDungeonLayout.RAMP_END);
        int base = Math.max(entranceHeight, surfaceHeight(context, x, z)) - 1;
        if (base - PyramidDungeonLayout.FOUNDATION_DEPTH < context.heightAccessor().getMinBuildHeight()
                || base + PyramidDungeonLayout.HEIGHT >= context.heightAccessor().getMaxBuildHeight()
                || base - entranceHeight > 2 || entranceHeight <= context.chunkGenerator().getSeaLevel()) {
            return Optional.empty();
        }

        for (int dx : SURVEY_OFFSETS) {
            for (int dz : SURVEY_OFFSETS) {
                int height = surfaceHeight(context, x + dx, z + dz);
                if (height < base - PyramidDungeonLayout.FOUNDATION_DEPTH || height > base + 6) {
                    return Optional.empty();
                }
            }
        }

        BlockPos center = new BlockPos(x, base, z);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new GreatPyramidPiece(center))));
    }

    private static int surfaceHeight(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return PyramidContent.STRUCTURE.get();
    }
}
