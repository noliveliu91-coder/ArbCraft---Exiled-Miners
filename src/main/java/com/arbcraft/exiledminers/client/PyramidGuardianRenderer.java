package com.arbcraft.exiledminers.client;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

public final class PyramidGuardianRenderer extends HuskRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ArbCraftExiledMiners.MODID, "textures/entity/pyramid_guardian.png");
    public static final ModelLayerLocation HEADDRESS = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(
            ArbCraftExiledMiners.MODID, "pyramid_guardian"), "headdress");

    public PyramidGuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new HeaddressLayer(context.bakeLayer(HEADDRESS)));
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie guardian) {
        return TEXTURE;
    }

    @Override
    protected void scale(Zombie guardian, PoseStack poseStack, float partialTick) {
        super.scale(guardian, poseStack, partialTick);
        poseStack.scale(1.13F, 1.13F, 1.13F);
    }

    public static LayerDefinition headdressLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("headdress", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-4.75F, -9.5F, -4.75F, 9.5F, 1.5F, 9.5F)
                .texOffs(0, 51).addBox(-4.25F, -12, -4.25F, 8.5F, 2.5F, 8.5F)
                .texOffs(41, 40).addBox(-1.25F, -14, -5, 2.5F, 5, 2)
                .texOffs(44, 51).addBox(-5.3F, -8, -4.5F, 2.1F, 9, 2.25F)
                .texOffs(44, 51).addBox(3.2F, -8, -4.5F, 2.1F, 9, 2.25F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private final class HeaddressLayer extends RenderLayer<Zombie, ZombieModel<Zombie>> {
        private final ModelPart headdress;

        private HeaddressLayer(ModelPart root) {
            super(PyramidGuardianRenderer.this);
            headdress = root.getChild("headdress");
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, Zombie guardian,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (guardian.isInvisible()) {
                return;
            }
            poseStack.pushPose();
            getParentModel().head.translateAndRotate(poseStack);
            headdress.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                    LivingEntityRenderer.getOverlayCoords(guardian, 0));
            poseStack.popPose();
        }
    }
}
