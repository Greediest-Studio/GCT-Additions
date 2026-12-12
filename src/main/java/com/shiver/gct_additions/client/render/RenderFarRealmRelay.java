package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmRelay;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** The installed transmitter models sit flush with the relay's six outer faces. */
@SideOnly(Side.CLIENT)
public final class RenderFarRealmRelay extends TileEntitySpecialRenderer<TileEntityFarRealmRelay> {
    @Override
    public void render(TileEntityFarRealmRelay tile, double x, double y, double z,
            float partial, int destroyStage, float alpha) {
        if (tile.getWorld() == null || tile.isInvalid() || destroyStage >= 0) return;
        boolean populated = false;
        for (EnumFacing face : EnumFacing.VALUES) if (!tile.getTransmitter(face).isEmpty()) { populated = true; break; }
        if (!populated) return;
        FarRealmRenderState before = new FarRealmRenderState();
        boolean polygonOffset = GL11.glIsEnabled(GL11.GL_POLYGON_OFFSET_FILL);
        float offsetFactor = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_FACTOR);
        float offsetUnits = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_UNITS);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.enableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            GlStateManager.depthMask(true);
            // Flush lenses must render cleanly over the relay base, including its bottom face.
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(-1, -1);
            GlStateManager.enableCull();
            GlStateManager.enableAlpha();
            GlStateManager.disableBlend();
            GlStateManager.color(1, 1, 1, 1);
            BlockRendererDispatcher dispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
            for (EnumFacing face : EnumFacing.VALUES) {
                if (tile.getTransmitter(face).isEmpty()) continue;
                IBlockState state = FarRealmEnergyNetwork.TRANSMITTER.getDefaultState().withProperty(BlockDirectional.FACING, face);
                Vec3d offset = mountedOffset(face);
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(offset.x, offset.y, offset.z);
                    dispatcher.getBlockModelRenderer().renderModelBrightnessColor(state,
                            dispatcher.getBlockModelShapes().getModelForState(state), 1, 1, 1, 1);
                } finally {
                    GlStateManager.popMatrix();
                }
            }
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.doPolygonOffset(offsetFactor, offsetUnits);
            if (polygonOffset) GlStateManager.enablePolygonOffset(); else GlStateManager.disablePolygonOffset();
            before.restore();
        }
    }

    static Vec3d mountedOffset(EnumFacing face) { return new Vec3d(face.getDirectionVec()).scale(0.875D); }
}
