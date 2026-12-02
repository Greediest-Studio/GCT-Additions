package com.shiver.gct_additions.common.compat;

import com.shinoow.abyssalcraft.api.AbyssalCraftAPI;
import com.shinoow.abyssalcraft.api.entity.IAntiEntity;
import com.shinoow.abyssalcraft.api.entity.ICoraliumEntity;
import com.shinoow.abyssalcraft.api.entity.IDreadEntity;
import com.shinoow.abyssalcraft.api.entity.IOmotholEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

public final class AbyssalCraftCompat {
    private AbyssalCraftCompat() {
    }

    public static boolean isAbyssalCraftApiEntity(Entity target) {
        return target instanceof IAntiEntity
                || target instanceof ICoraliumEntity
                || target instanceof IDreadEntity
                || target instanceof IOmotholEntity;
    }

    public static boolean isShadowCreature(EntityLivingBase target) {
        return target.getCreatureAttribute() == AbyssalCraftAPI.SHADOW;
    }
}
