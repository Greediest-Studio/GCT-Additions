package com.shiver.gct_additions.common.potions;

import com.shiver.gct_additions.Tags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

public class PotionZjarugothDamage extends Potion {
    public static final PotionZjarugothDamage potion = new PotionZjarugothDamage();
    public static final DamageSource ZJARUGOTH_DAMAGE = new DamageSource("zjarugoth")
            .setDamageBypassesArmor()
            .setMagicDamage();

    private PotionZjarugothDamage() {
        super(true, 0xFFFFFF);
        setRegistryName(new ResourceLocation(Tags.MOD_ID, "zjarugoth_damage"));
        setPotionName("effect.zjarugoth_damage");
    }

    @Override
    public boolean isInstant() {
        return true;
    }

    @Override
    public boolean shouldRenderInvText(PotionEffect effect) {
        return false;
    }

    @Override
    public boolean shouldRenderHUD(PotionEffect effect) {
        return false;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration >= 1;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote) {
            entity.attackEntityFrom(ZJARUGOTH_DAMAGE, 10.0F * (amplifier + 1));
        }
    }

    @Override
    public void affectEntity(Entity source, Entity indirectSource, EntityLivingBase entity, int amplifier, double health) {
        if (!entity.world.isRemote) {
            float damage = (float) Math.max(1.0D, 10.0D * (amplifier + 1) * health);
            entity.attackEntityFrom(ZJARUGOTH_DAMAGE, damage);
        }
    }
}
