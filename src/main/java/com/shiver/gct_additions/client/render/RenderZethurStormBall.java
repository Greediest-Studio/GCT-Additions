package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityZethurStormBall;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public final class RenderZethurStormBall extends Render<EntityZethurStormBall> {
    private static final ResourceLocation WIND = new ResourceLocation(Tags.MOD_ID, "textures/entity/zethur_wind_ball.png");
    private static final ResourceLocation THUNDER = new ResourceLocation(Tags.MOD_ID, "textures/entity/zethur_thunder_ball.png");

    public RenderZethurStormBall(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityZethurStormBall ball, double x, double y, double z, float yaw, float partialTicks) {
        GlStateManager.pushMatrix();
        bindEntityTexture(ball);
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        float cameraPitch = this.renderManager.options.thirdPersonView == 2
                ? this.renderManager.playerViewX : -this.renderManager.playerViewX;
        GlStateManager.rotate(cameraPitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate((ball.ticksExisted + partialTicks) * 12.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        if (this.renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(ball));
        }

        double radius = ball.isExplosive() ? 0.65D : 0.47D;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder vertices = tessellator.getBuffer();
        vertices.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_NORMAL);
        vertices.pos(-radius, -radius, 0.0D).tex(0.0D, 1.0D).normal(0.0F, 1.0F, 0.0F).endVertex();
        vertices.pos(radius, -radius, 0.0D).tex(1.0D, 1.0D).normal(0.0F, 1.0F, 0.0F).endVertex();
        vertices.pos(radius, radius, 0.0D).tex(1.0D, 0.0D).normal(0.0F, 1.0F, 0.0F).endVertex();
        vertices.pos(-radius, radius, 0.0D).tex(0.0D, 0.0D).normal(0.0F, 1.0F, 0.0F).endVertex();
        tessellator.draw();

        if (this.renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.popMatrix();
        super.doRender(ball, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityZethurStormBall ball) {
        return ball.isExplosive() ? THUNDER : WIND;
    }
}
