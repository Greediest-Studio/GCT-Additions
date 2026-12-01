package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityZethur.ZethurEntity;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderZethur extends RenderLiving<ZethurEntity> {
    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID, "textures/entity/zethur.png");
    private static final ResourceLocation EYES = new ResourceLocation(Tags.MOD_ID, "textures/entity/zethur_eyes.png");
    private static final float MODEL_SCALE = 5.9F;

    public RenderZethur(RenderManager manager) {
        super(manager, new StormCloudModel(), 1.9F);
        addLayer(new RedEyes());
    }

    @Override
    protected ResourceLocation getEntityTexture(ZethurEntity entity) {
        return SKIN;
    }

    @Override
    protected void preRenderCallback(ZethurEntity entity, float partialTicks) {
        float charge = MathHelper.clamp(entity.getAttackCharge(partialTicks), 0.0F, 1.0F);
        float squared = charge * charge;
        float inflation = 1.0F + 2.0F * squared * squared * charge;
        // Zephyr attack motion expands the cloud across X/Z and compresses it vertically.
        float width = MODEL_SCALE * (8.0F + inflation) / 9.0F;
        float height = MODEL_SCALE * (8.0F + 1.0F / inflation) / 9.0F;
        GlStateManager.translate(0.0F, -entity.height / 2.0F, 0.0F);
        GlStateManager.scale(width, height, width);
        GlStateManager.translate(0.0F, 1.001F, 0.0F);
    }

    private final class RedEyes implements LayerRenderer<ZethurEntity> {
        @Override
        public void doRenderLayer(ZethurEntity entity, float limbSwing, float limbSwingAmount, float partialTicks,
                float age, float yaw, float pitch, float scale) {
            if (entity.isInvisible() || renderOutlines) {
                return;
            }
            bindTexture(EYES);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            try {
                ((StormCloudModel) getMainModel()).body.render(scale);
            } finally {
                setLightmap(entity);
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    private static final class StormCloudModel extends ModelBase {
        private final ModelRenderer body;
        private final ModelRenderer leftCheek;
        private final ModelRenderer rightCheek;
        private final ModelRenderer leftFront;
        private final ModelRenderer rightFront;
        private final ModelRenderer leftRear;
        private final ModelRenderer rightRear;
        private final ModelRenderer tailRoot;
        private final ModelRenderer tailMiddle;
        private final ModelRenderer tailTip;
        private final ModelRenderer[] parts;

        private StormCloudModel() {
            textureWidth = 128;
            textureHeight = 64;
            // The Zephyr silhouette has separate cheeks, paired lobes and a three-part articulated tail.
            body = part(0, 0, 0, 8, 0, -6, -4, -7, 12, 9, 14);
            leftCheek = part(54, 0, 0, 8, 0, 3, -1, -9, 4, 6, 2);
            rightCheek = part(68, 0, 0, 8, 0, -7, -1, -9, 4, 6, 2);
            ModelRenderer mouth = part(82, 0, 0, 8, 0, -3, 1, -8, 6, 3, 1);
            ModelRenderer rump = part(98, 0, 0, 8, 7, -4, -3, 0, 8, 6, 2);
            leftFront = part(54, 10, 6, 8, -4, 0, -3, -3, 2, 6, 6);
            rightFront = part(54, 10, -6, 8, -4, -2, -3, -3, 2, 6, 6);
            leftRear = part(72, 10, 5.5F, 9, 2, 0, -3.33F, -2.5F, 2, 6, 6);
            rightRear = part(72, 10, -5.5F, 9, 2, -2, -3.33F, -2.5F, 2, 6, 6);
            tailRoot = part(90, 10, 0, 8, 12.4F, -2.5F, -2.5F, -2.5F, 5, 5, 5);
            tailMiddle = part(112, 10, 0, 0, 6, -2, -2, -1.97F, 4, 4, 4);
            tailTip = part(112, 20, 0, 0, 5, -1.5F, -1.5F, -1.5F, 3, 3, 3);
            tailRoot.addChild(tailMiddle);
            tailMiddle.addChild(tailTip);
            ModelRenderer crown = part(0, 25, -0.5F, 8, -1, -5, -7, -4, 10, 4, 9);
            ModelRenderer upperRear = part(40, 25, 1, 8, 3, -3.5F, -6, -4, 7, 3, 8);
            ModelRenderer underside = part(72, 26, 0, 8, 0, -4.5F, 4, -4.5F, 9, 3, 9);
            parts = new ModelRenderer[] {leftCheek, rightCheek, mouth, rump, leftFront, rightFront,
                    leftRear, rightRear, body, crown, upperRear, underside, tailRoot};
        }

        private ModelRenderer part(int u, int v, float pivotX, float pivotY, float pivotZ,
                float x, float y, float z, int width, int height, int depth) {
            ModelRenderer part = new ModelRenderer(this, u, v);
            part.setRotationPoint(pivotX, pivotY, pivotZ);
            part.addBox(x, y, z, width, height, depth);
            return part;
        }

        @Override
        public void setRotationAngles(float limbSwing, float amount, float age, float yaw, float pitch,
                float scale, Entity entity) {
            float motion = wave(limbSwing, 20.0F) * amount;
            leftCheek.rotationPointX = motion * 0.25F;
            rightCheek.rotationPointX = -motion * 0.25F;
            leftCheek.rotationPointY = 8.0F + motion * 0.5F;
            rightCheek.rotationPointY = 8.0F - motion * 0.5F;
            leftFront.rotationPointY = rightFront.rotationPointY = 8.0F - motion * 0.25F;
            leftRear.rotationPointY = rightRear.rotationPointY = 9.0F + motion * 0.25F;

            tailRoot.rotationPointX = motion * 0.75F;
            tailRoot.rotationPointY = 8.0F - motion * 0.5F;
            tailRoot.rotateAngleY = wave(limbSwing, 0.5F) * amount * 0.75F;
            tailMiddle.rotationPointX = wave(limbSwing, 15.0F) * amount * 0.85F;
            tailMiddle.rotationPointY = motion * 0.625F;
            tailMiddle.rotateAngleY = tailRoot.rotateAngleY + 0.25F;
            tailTip.rotationPointX = wave(limbSwing, 10.0F) * amount * 0.95F;
            tailTip.rotationPointY = -motion * 0.5F;
            tailTip.rotateAngleY = tailMiddle.rotateAngleY + 0.35F;
        }

        private float wave(float limbSwing, float speed) {
            return MathHelper.sin(limbSwing * speed * ((float) Math.PI / 180.0F));
        }

        @Override
        public void render(Entity entity, float limbSwing, float amount, float age, float yaw, float pitch,
                float scale) {
            for (ModelRenderer part : parts) {
                part.render(scale);
            }
        }
    }
}
