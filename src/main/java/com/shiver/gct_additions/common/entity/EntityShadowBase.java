package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.compat.AbyssalCraftCompat;
import com.shiver.gct_additions.common.world.biome.BiomeDarkerRealm;
import com.shiver.gct_additions.common.world.biome.BiomeDarkerRealmGrove;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityShadowBase {


  public static void init(FMLInitializationEvent event) {
    Biome[] spawnBiomes = { BiomeDarkerRealm.biome, BiomeDarkerRealmGrove.biome };
    EntityRegistry.addSpawn(ShadowBaseEntity.class, 2, 1, 1, EnumCreatureType.MONSTER, spawnBiomes);
  }

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    RenderingRegistry.registerEntityRenderingHandler(ShadowBaseEntity.class, renderManager -> new RenderLiving(renderManager, new ModelShadowbaseModel(), 0.5F) {
          protected ResourceLocation getEntityTexture(Entity entity) {
            return new ResourceLocation("gct_additions:textures/modelshadowbase.png");
          }
        });
  }

  public static class ShadowBaseEntity extends EntityCreature {
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/shadow_base");
    private static final double SHADOW_SUMMON_RADIUS = 16.0D;
    private static final int SHADOW_SUMMON_THRESHOLD = 8;
    private static final float SHADOW_SUMMON_CHANCE_ON_HIT = 0.2F;

    public ShadowBaseEntity(World world) {
      super(world);
      setSize(0.6F, 1.8F);
      this.experienceValue = 30;
      this.isImmuneToFire = false;
      setNoAI(true);
    }

    public EnumCreatureAttribute getCreatureAttribute() {
      return EnumCreatureAttribute.UNDEFINED;
    }

    @Override
    protected ResourceLocation getLootTable() {
      return LOOT_TABLE;
    }

    public SoundEvent getAmbientSound() {
      return null;
    }

    public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.shulker.hurt"));
    }

    public SoundEvent getDeathSound() {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.shulker.death"));
    }

    protected float getSoundVolume() {
      return 1.0F;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
      float healthBefore = getHealth();
      float absorptionBefore = getAbsorptionAmount();
      boolean hit = super.attackEntityFrom(source, amount);
      if (hit && !world.isRemote && isEntityAlive() && source.getTrueSource() != null
          && (getHealth() < healthBefore || getAbsorptionAmount() < absorptionBefore)
          && Loader.isModLoaded("abyssalcraft") && rand.nextFloat() < SHADOW_SUMMON_CHANCE_ON_HIT) {
        spawnAbyssalcraftShadow();
      }
      return hit;
    }

    @Override
    public boolean isPotionApplicable(net.minecraft.potion.PotionEffect potioneffectIn) {
      return false;
    }

    public void onEntityUpdate() {
      super.onEntityUpdate();
      if (!this.world.isRemote && !this.getActivePotionEffects().isEmpty()) {
        this.clearActivePotions();
      }
    }

    private void spawnAbyssalcraftShadow() {
      AxisAlignedBB nearby = getEntityBoundingBox().grow(SHADOW_SUMMON_RADIUS);
      if (this.world.getEntitiesWithinAABB(EntityLivingBase.class, nearby, candidate ->
          candidate != null && candidate.isEntityAlive()
              && this.getDistanceSq(candidate) <= SHADOW_SUMMON_RADIUS * SHADOW_SUMMON_RADIUS
              && AbyssalCraftCompat.isShadowCreature(candidate)).size() > SHADOW_SUMMON_THRESHOLD) {
        return;
      }

      String entityId;
      double roll = this.rand.nextDouble();
      if (roll < 0.7D) {
        entityId = "abyssalcraft:shadowcreature";
      } else if (roll < 0.91D) {
        entityId = "abyssalcraft:shadowmonster";
      } else {
        entityId = "abyssalcraft:shadowbeast";
      }

      Entity entity = EntityList.createEntityByIDFromName(new ResourceLocation(entityId), this.world);
      if (entity != null) {
        entity.setLocationAndAngles(this.posX, this.posY + 1.0D, this.posZ, this.rotationYaw, this.rotationPitch);
        this.world.spawnEntity(entity);
      }
    }

    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      if (getEntityAttribute(SharedMonsterAttributes.ARMOR) != null)
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0.0D);
      if (getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED) != null)
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
      if (getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH) != null)
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(150.0D);
      if (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) != null)
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3.0D);
    }
  }

  public static class ModelShadowbaseModel extends ModelBase {
    private final ModelRenderer bone;

    public ModelShadowbaseModel() {
      this.textureWidth = 128;
      this.textureHeight = 128;
      this.bone = new ModelRenderer(this);
      this.bone.setRotationPoint(0.0F, 24.0F, 0.0F);
      this.bone.cubeList.add(new ModelBox(this.bone, 0, 32, -6.0F, -2.0F, -6.0F, 12, 1, 12, 0.0F, false));
      this.bone.cubeList.add(new ModelBox(this.bone, 0, 32, -6.0F, -21.0F, -6.0F, 12, 1, 12, 0.0F, false));
      this.bone.cubeList.add(new ModelBox(this.bone, 0, 45, -5.0F, -1.0F, -5.0F, 10, 1, 10, 0.0F, false));
      this.bone.cubeList.add(new ModelBox(this.bone, 0, 0, -7.0F, -20.0F, -7.0F, 14, 18, 14, 0.0F, false));
      this.bone.cubeList.add(new ModelBox(this.bone, 0, 45, -5.0F, -22.0F, -5.0F, 10, 1, 10, 0.0F, false));
    }

    public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.bone.render(f5);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
    }

    public void setRotationAngles(float f, float f1, float f2, float f3, float f4, float f5, Entity e) {
      super.setRotationAngles(f, f1, f2, f3, f4, f5, e);
    }
  }
}

