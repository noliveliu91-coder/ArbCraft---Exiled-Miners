package com.arbcraft.exiledminers.pyramid;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PyramidContent {
    private static final String MOD_ID = ArbCraftExiledMiners.MODID;
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<PyramidGuardian>> GUARDIAN = ENTITIES.register(
            "pyramid_guardian", () -> EntityType.Builder.of(PyramidGuardian::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F).clientTrackingRange(8).build(MOD_ID + ":pyramid_guardian"));
    static final DeferredHolder<StructureType<?>, StructureType<GreatPyramidStructure>> STRUCTURE = STRUCTURES.register(
            "great_pyramid", () -> () -> GreatPyramidStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register(
            "great_pyramid", () -> (context, tag) -> new GreatPyramidPiece(tag));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        bus.addListener(PyramidContent::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GUARDIAN.get(), PyramidGuardian.attributes().build());
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private PyramidContent() {
    }
}
