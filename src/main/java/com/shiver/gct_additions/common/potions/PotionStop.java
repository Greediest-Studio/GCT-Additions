package com.shiver.gct_additions.common.potions;

import com.shiver.gct_additions.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class PotionStop extends Potion {
    private static final Map<EntityLivingBase, FrozenPosition> FROZEN = new WeakHashMap<>();
    private static final Map<EntityLivingBase, FrozenPosition> CLIENT_FROZEN = new WeakHashMap<>();
    public static final PotionStop potion = new PotionStop();
    public static final PotionType potionType = new PotionType(new PotionEffect(potion, 3600))
            .setRegistryName(new ResourceLocation(Tags.MOD_ID, "stop"));

    private final ResourceLocation icon = new ResourceLocation(Tags.MOD_ID, "textures/mob_effect/stop.png");

    private PotionStop() {
        super(false, 0x999999);
        setRegistryName(new ResourceLocation(Tags.MOD_ID, "stop"));
        setPotionName("effect.stop");
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote) {
            stopMotion(entity);
            return;
        }
        FrozenPosition anchor = FROZEN.get(entity);
        if (anchor == null || anchor.dimension != entity.dimension) {
            FROZEN.put(entity, new FrozenPosition(entity));
            entity.dismountRidingEntity();
            entity.velocityChanged |= entity.motionX != 0.0D || entity.motionY != 0.0D || entity.motionZ != 0.0D;
        }
        stopMotion(entity);
    }

    private static void stopMotion(EntityLivingBase entity) {
        entity.motionX = 0.0D;
        entity.motionY = 0.0D;
        entity.motionZ = 0.0D;
        entity.fallDistance = 0.0F;
    }

    private static void restorePosition(EntityLivingBase entity, FrozenPosition anchor) {
        stopMotion(entity);
        if (entity.getDistanceSq(anchor.position.x, anchor.position.y, anchor.position.z) <= 1.0E-10D) {
            return;
        }
        if (entity.world.isRemote) {
            entity.setPosition(anchor.position.x, anchor.position.y, anchor.position.z);
        } else {
            entity.setPositionAndUpdate(anchor.position.x, anchor.position.y, anchor.position.z);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Map<EntityLivingBase, FrozenPosition> anchors = event.player.world.isRemote ? CLIENT_FROZEN : FROZEN;
        if (event.player.world.isRemote && event.phase == TickEvent.Phase.START && event.player.isPotionActive(potion)) {
            // Accept server corrections between ticks; suppress local movement before sending the next position packet.
            anchors.put(event.player, new FrozenPosition(event.player));
        }
        if (event.phase == TickEvent.Phase.END) {
            FrozenPosition anchor = anchors.get(event.player);
            if (anchor != null && event.player.isPotionActive(potion) && anchor.dimension == event.player.dimension) {
                restorePosition(event.player, anchor);
            } else {
                anchors.remove(event.player);
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || FROZEN.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<EntityLivingBase, FrozenPosition>> entries = FROZEN.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<EntityLivingBase, FrozenPosition> entry = entries.next();
            EntityLivingBase entity = entry.getKey();
            if (entity.world != event.world) {
                continue;
            }
            if (!entity.isEntityAlive() || !entity.isPotionActive(potion) || entity.dimension != entry.getValue().dimension) {
                entries.remove();
            } else {
                restorePosition(entity, entry.getValue());
            }
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        Map<EntityLivingBase, FrozenPosition> anchors = event.getWorld().isRemote ? CLIENT_FROZEN : FROZEN;
        anchors.keySet().removeIf(entity -> entity.world == event.getWorld());
    }

    private static final class FrozenPosition {
        private final Vec3d position;
        private final int dimension;

        private FrozenPosition(EntityLivingBase entity) {
            position = entity.getPositionVector();
            dimension = entity.dimension;
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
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
