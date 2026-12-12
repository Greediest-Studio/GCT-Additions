package com.shiver.gct_additions.client.integration.jei;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.render.FarRealmRenderState;
import com.shiver.gct_additions.common.entity.PlaguechangedConversion;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class PlagueConversionRecipe implements IRecipeWrapper {
    private final Subject before;
    private final Subject after;

    private PlagueConversionRecipe(String before, String after) {
        this.before = new Subject(before);
        this.after = new Subject(after);
    }

    public static List<PlagueConversionRecipe> all() {
        return Arrays.asList(new PlagueConversionRecipe("remnant_wandering", "plaguechanged_raider"),
                new PlagueConversionRecipe("beholder", "blue_flame_beholder"));
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        ingredients.setInput(VanillaTypes.ITEM, before.egg.copy());
        ingredients.setOutput(VanillaTypes.ITEM, after.egg.copy());
    }

    @Override
    public void drawInfo(Minecraft mc, int width, int height, int mouseX, int mouseY) {
        before.draw(mc, PlagueConversionCategory.LEFT);
        after.draw(mc, PlagueConversionCategory.RIGHT);
        FontRenderer font = mc.fontRenderer;
        int seconds = PlaguechangedConversion.EXPOSURE_TICKS / 20;
        int nextY = paragraph(font, I18n.format("jei.gct_additions.plague_conversion.bluefire", seconds), 69, width);
        paragraph(font, I18n.format("jei.gct_additions.plague_conversion.wave"), nextY + 2, width);
    }

    private static int paragraph(FontRenderer font, String text, int y, int width) {
        for (String line : font.listFormattedStringToWidth(text, width - 4)) {
            font.drawString(line, 2, y, 0x404040);
            y += font.FONT_HEIGHT;
        }
        return y;
    }

    private static final class Subject {
        private final ResourceLocation id;
        private final ItemStack egg = new ItemStack(Items.SPAWN_EGG);
        private WeakReference<EntityLivingBase> preview = new WeakReference<>(null);

        private Subject(String name) {
            id = new ResourceLocation(Tags.MOD_ID, name);
            ItemMonsterPlacer.applyEntityIdToItemStack(egg, id);
        }

        private void draw(Minecraft mc, int centerX) {
            if (mc.world != null) {
                EntityLivingBase entity = preview.get();
                if (entity == null || entity.world != mc.world) {
                    Entity fresh = EntityList.createEntityByIDFromName(id, mc.world);
                    entity = fresh instanceof EntityLivingBase ? (EntityLivingBase) fresh : null;
                    preview = new WeakReference<>(entity);
                }
                if (entity != null) {
                    RenderManager manager = mc.getRenderManager();
                    float previousViewY = manager.playerViewY;
                    boolean previousShadow = manager.isRenderShadow();
                    FarRealmRenderState previousState = new FarRealmRenderState();
                    try {
                        GlStateManager.enableDepth();
                        // Eyestalks extend beyond the beholders' one-block collision boxes.
                        int scale = id.getPath().contains("beholder") ? 18 : 14;
                        GuiInventory.drawEntityOnScreen(centerX, 34, scale, -10, 0, entity);
                    } finally {
                        manager.setPlayerViewY(previousViewY);
                        manager.setRenderShadow(previousShadow);
                        previousState.restore();
                    }
                }
            }
            String name = I18n.format("entity." + id.getPath() + ".name");
            float scale = Math.min(1F, 73F / Math.max(1, mc.fontRenderer.getStringWidth(name)));
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(centerX, 37F, 0F);
                GlStateManager.scale(scale, scale, 1F);
                mc.fontRenderer.drawString(name, -mc.fontRenderer.getStringWidth(name) / 2, 0, 0x404040);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }
}
