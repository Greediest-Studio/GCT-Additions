package com.shiver.gct_additions.common.potions;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.PlagueFaction;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionBluefire extends Potion {
    private static final int DAMAGE_INTERVAL_TICKS = 20;
    public static final PotionBluefire potion = new PotionBluefire();
    public static final PotionType potionType = new PotionType(new PotionEffect(potion, 3600))
            .setRegistryName(new ResourceLocation(Tags.MOD_ID, "bluefire"));

    private final ResourceLocation icon = new ResourceLocation(Tags.MOD_ID, "textures/mob_effect/bluefire.png");
    private final Map<EntityLivingBase, Integer> lastEffectTicks = new WeakHashMap<>();

    private PotionBluefire() {
        super(true, 0x004CFF);
        setRegistryName(new ResourceLocation(Tags.MOD_ID, "bluefire"));
        setPotionName("effect.bluefire");
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote) return;
        int tick = entity.ticksExisted;
        Integer previous = lastEffectTicks.get(entity);
        if (previous != null) {
            int elapsed = tick - previous;
            if (elapsed >= 0 && elapsed < DAMAGE_INTERVAL_TICKS) return;
        }
        // Fire collisions refresh the effect duration every tick. Keep healing
        // and damage on one clock so overlapping flames cannot speed either up.
        // Count rejected hits too, preserving vanilla hurt-resistance behavior.
        lastEffectTicks.put(entity, tick);
        if (PlagueFaction.isMember(entity)) {
            entity.heal(Math.max(1.0F, entity.getHealth() * 0.2F));
        } else {
            entity.attackEntityFrom(DamageSource.MAGIC, entity.getHealth() * 0.2F);
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration > 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        if (mc.currentScreen != null) {
            mc.getTextureManager().bindTexture(icon);
            Gui.drawModalRectWithCustomSizedTexture(x + 6, y + 7, 0.0F, 0.0F, 18, 18, 18.0F, 18.0F);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        mc.getTextureManager().bindTexture(icon);
        Gui.drawModalRectWithCustomSizedTexture(x + 3, y + 3, 0.0F, 0.0F, 18, 18, 18.0F, 18.0F);
    }
}
