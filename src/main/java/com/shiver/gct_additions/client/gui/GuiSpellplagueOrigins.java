package com.shiver.gct_additions.client.gui;

import com.shiver.gct_additions.Tags;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** A read-only illustrated scroll; all interaction remains on the client. */
@SideOnly(Side.CLIENT)
public final class GuiSpellplagueOrigins extends GuiScreen {
    private static final String PREFIX = "book.gct_additions.spellplague_origins.";
    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID,
            "textures/gui/spellplague_origins.png");
    private static final int SCROLL_WIDTH = 320;
    private static final int SCROLL_HEIGHT = 256;
    private static final int TEXT_X = 38;
    private static final int TEXT_Y = 74;
    private static final int TEXT_WIDTH = 244;
    private static final int TEXT_BOTTOM = 218;
    private static final int INK = 0x18344C;
    private static final int FADED_INK = 0x36586B;
    private List<ScrollBookPagination.Page> pages = Collections.emptyList();
    private int page;
    private float scale = 1;
    private float left;
    private float top;

    @Override
    public void initGui() {
        scale = Math.min(1.0F, Math.min((width - 12) / (float) SCROLL_WIDTH,
                (height - 12) / (float) SCROLL_HEIGHT));
        scale = Math.max(0.05F, scale);
        left = (width - SCROLL_WIDTH * scale) * 0.5F;
        top = (height - SCROLL_HEIGHT * scale) * 0.5F;
        List<ScrollBookPagination.Chapter> chapters = new ArrayList<>();
        for (int chapter = 1; chapter <= 6; chapter++) {
            chapters.add(new ScrollBookPagination.Chapter(I18n.format(PREFIX + "chapter." + chapter + ".title"),
                    I18n.format(PREFIX + "chapter." + chapter + ".text")));
        }
        pages = ScrollBookPagination.paginate(chapters, Math.max(1, (TEXT_BOTTOM - TEXT_Y) / fontRenderer.FONT_HEIGHT),
                paragraph -> fontRenderer.listFormattedStringToWidth(paragraph, TEXT_WIDTH));
        page = Math.min(page, Math.max(0, pages.size() - 1));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int x = localX(mouseX);
        int y = localY(mouseY);
        GlStateManager.pushMatrix();
        GlStateManager.translate(left, top, 0);
        GlStateManager.scale(scale, scale, 1);
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawModalRectWithCustomSizedTexture(0, 0, 0, 0, SCROLL_WIDTH, SCROLL_HEIGHT, SCROLL_WIDTH, SCROLL_HEIGHT);
        GlStateManager.disableBlend();
        drawFittedCentered(I18n.format(PREFIX + "title"), 160, 39, TEXT_WIDTH, INK);
        if (!pages.isEmpty()) {
            ScrollBookPagination.Page current = pages.get(page);
            drawFittedCentered(current.title, 160, 57, TEXT_WIDTH, FADED_INK);
            int lineY = TEXT_Y;
            for (String line : current.lines) {
                fontRenderer.drawString(line, TEXT_X, lineY, INK);
                lineY += fontRenderer.FONT_HEIGHT;
            }
        }
        drawArrow(54, 231, false, page > 0, x, y);
        drawArrow(246, 231, true, page + 1 < pages.size(), x, y);
        drawFittedCentered(I18n.format(PREFIX + "page", page + 1, pages.size()), 160, 233, 148, INK);
        int closeColor = inside(x, y, 278, 35, 14, 14) ? 0x704A2B : 0x37576D;
        fontRenderer.drawString("x", 283, 39, closeColor);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
        String hover = null;
        if (page > 0 && inside(x, y, 50, 227, 28, 22)) hover = "previous";
        else if (page + 1 < pages.size() && inside(x, y, 242, 227, 28, 22)) hover = "next";
        else if (inside(x, y, 278, 35, 14, 14)) hover = "close";
        if (hover != null) drawHoveringText(Collections.singletonList(I18n.format(PREFIX + hover)), mouseX, mouseY);
    }

    private void drawFittedCentered(String text, int center, int y, int maxWidth, int color) {
        int textWidth = fontRenderer.getStringWidth(text);
        float textScale = Math.min(1.0F, maxWidth / (float) Math.max(1, textWidth));
        GlStateManager.pushMatrix();
        GlStateManager.translate(center, y, 0);
        GlStateManager.scale(textScale, textScale, 1);
        fontRenderer.drawString(text, -textWidth / 2, 0, color);
        GlStateManager.popMatrix();
    }

    private void drawArrow(int x, int y, boolean forward, boolean enabled, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x - 4, y - 4, 28, 22);
        int color = !enabled ? 0xFF7A9299 : hover ? 0xFF704A2B : 0xFF18344C;
        for (int line = 0; line < 5; line++) {
            int inset = Math.abs(2 - line);
            int first = forward ? x + 8 : x + 5 + inset;
            int last = forward ? x + 12 - inset : x + 9;
            drawRect(first, y + line + 3, last + 1, y + line + 4, color);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int x = localX(mouseX);
            int y = localY(mouseY);
            if (inside(x, y, 50, 227, 28, 22)) changePage(-1);
            else if (inside(x, y, 242, 227, 28, 22)) changePage(1);
            else if (inside(x, y, 278, 35, 14, 14)) mc.displayGuiScreen(null);
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) changePage(wheel < 0 ? 1 : -1);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == mc.gameSettings.keyBindInventory.getKeyCode()) {
            mc.displayGuiScreen(null);
        } else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_PRIOR) {
            changePage(-1);
        } else if (keyCode == Keyboard.KEY_RIGHT || keyCode == Keyboard.KEY_NEXT) {
            changePage(1);
        } else {
            super.keyTyped(typedChar, keyCode);
        }
    }

    private void changePage(int delta) {
        int next = Math.max(0, Math.min(pages.size() - 1, page + delta));
        if (next != page) {
            page = next;
            mc.getSoundHandler().playSound(PositionedSoundRecord.getRecord(SoundEvents.UI_BUTTON_CLICK, 1.35F, 0.2F));
        }
    }

    private int localX(int x) { return (int) Math.floor((x - left) / scale); }
    private int localY(int y) { return (int) Math.floor((y - top) / scale); }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
