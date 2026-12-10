package com.arbcraft.exiledminers.client;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

public final class PyramidGuardianRenderer extends HuskRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ArbCraftExiledMiners.MODID, "textures/entity/pyramid_guardian.png");

    public PyramidGuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie guardian) {
        return TEXTURE;
    }
}
