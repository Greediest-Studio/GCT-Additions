package com.shiver.gct_additions.client.render;

import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The inserted item remains physically visible above the conversion altar. */
@SideOnly(Side.CLIENT)
public final class RenderFarRealmConverter extends TileEntitySpecialRenderer<TileEntityFarRealmConverter> {
    @Override
    public void render(TileEntityFarRealmConverter tile, double x, double y, double z,
            float partial, int destroyStage, float alpha) {
        if (tile.getWorld() == null || tile.isInvalid()) return;
        ItemStack item = tile.getDisplayedItem();
        if (item.isEmpty()) return;
        double time = tile.getWorld().getTotalWorldTime() + partial;
        double phase = (tile.getPos().toLong() & 31) * 0.17D;
        FarRealmRenderState before = new FarRealmRenderState();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x + 0.5D, y + 1.18D + Math.sin(time * 0.08D + phase) * 0.045D, z + 0.5D);
            GlStateManager.rotate((float) (time * 1.3D % 360), 0, 1, 0);
            GlStateManager.scale(0.85D, 0.85D, 0.85D);
            GlStateManager.enableTexture2D();
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableLighting();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1, 1, 1, 1);
            Minecraft.getMinecraft().getRenderItem().renderItem(item, ItemCameraTransforms.TransformType.GROUND);
        } finally {
            GlStateManager.popMatrix();
            before.restore();
        }
    }
}
