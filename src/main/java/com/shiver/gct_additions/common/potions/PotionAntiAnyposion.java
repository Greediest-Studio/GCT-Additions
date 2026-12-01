package com.shiver.gct_additions.common.potions;

import com.shiver.gct_additions.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionAntiAnyposion extends Potion {
    public static final PotionAntiAnyposion potion = new PotionAntiAnyposion();
    public static final PotionType potionType = new PotionType(new PotionEffect(potion, 3600))
            .setRegistryName(new ResourceLocation(Tags.MOD_ID, "anti_anyposion"));

    private final ResourceLocation icon = new ResourceLocation(Tags.MOD_ID, "textures/mob_effect/anti_anyposion.png");

    private PotionAntiAnyposion() {
        super(false, 0xFFFFFF);
        setRegistryName(new ResourceLocation(Tags.MOD_ID, "anti_anyposion"));
        setPotionName("effect.anti_anyposion");
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote || !(entity.world instanceof WorldServer)) {
            return;
        }
        PotionDeferredEffects.enqueue(entity.world, () -> {
            if (!entity.isEntityAlive()) {
                return;
            }
            List<Potion> toRemove = new ArrayList<>();
            for (PotionEffect effect : entity.getActivePotionEffects()) {
                Potion active = effect.getPotion();
                if (active != PotionAntiAnyposion.potion && active.isBadEffect()) {
                    toRemove.add(active);
                }
            }
            for (Potion bad : toRemove) {
                entity.removePotionEffect(bad);
            }
        });
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 10 == 0 || duration == 1;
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
