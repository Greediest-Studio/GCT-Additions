package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.blocks.BlockAzathothiumOre;
import com.shiver.gct_additions.common.blocks.BlockAzathothiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockNyarlathotepiumOre;
import com.shiver.gct_additions.common.blocks.BlockNyralathotepiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockSeekFinder;
import com.shiver.gct_additions.common.blocks.BlockShubniggurathiumOre;
import com.shiver.gct_additions.common.blocks.BlockShubniggurathiumOreComplex;
import com.shiver.gct_additions.common.blocks.BlockSolidPotEnergy;
import com.shiver.gct_additions.common.blocks.BlockYogsothothiumOre;
import com.shiver.gct_additions.common.blocks.BlockYogsothothiumOreComplex;
import com.shiver.gct_additions.common.entity.EntityZjarugoth;
import com.shiver.gct_additions.common.potions.PotionAbyssPlague;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public final class SeekAltarUpdateTick {
    private static final int TIMER_FINISH = 40;
    private static final ResourceLocation CHANT_SOUND_ID = new ResourceLocation("gct_additions:chant_abyss");
    private static final OreRecipe[] ORE_RECIPES = {
            new OreRecipe("azathothium_ore", BlockAzathothiumOreComplex.block, BlockAzathothiumOre.block),
            new OreRecipe("nyarlathotepium_ore", BlockNyralathotepiumOreComplex.block, BlockNyarlathotepiumOre.block),
            new OreRecipe("yogsothothium_ore", BlockYogsothothiumOreComplex.block, BlockYogsothothiumOre.block),
            new OreRecipe("shubniggurathium_ore", BlockShubniggurathiumOreComplex.block, BlockShubniggurathiumOre.block)
    };

    private SeekAltarUpdateTick() {
    }

    public static void run(World world, int x, int y, int z) {
        if (world.isRemote) {
            return;
        }
        BlockPos altarPos = new BlockPos(x, y, z);
        TileEntity altar = world.getTileEntity(altarPos);
        if (altar == null) {
            return;
        }

        if (!hasSeekFinders(world, altarPos)) {
            deactivate(world, altarPos, altar);
            return;
        }

        boolean changed = false;
        if (!altar.getTileData().getBoolean("active")) {
            altar.getTileData().setBoolean("active", true);
            changed = true;
        }
        if (changed) {
            altar.markDirty();
            notify(world, altarPos);
        }

        if (world.getTotalWorldTime() % 40L < 10L) {
            spawnIdleParticles(world, x, y, z);
        }

        String recipeName = altar.getTileData().getString("recipeName");
        OreRecipe oreRecipe = findOreRecipe(recipeName);
        if (oreRecipe != null) {
            processOreRecipe(world, altarPos, altar, oreRecipe);
        } else if ("zjarugoth_summon".equals(recipeName)) {
            processZjarugothSummon(world, altarPos, altar);
        } else {
            setWorkState(world, altarPos, altar, false, 0.0D);
        }
    }

    private static void processOreRecipe(World world, BlockPos altarPos, TileEntity altar, OreRecipe recipe) {
        double timer = altar.getTileData().getDouble("timer") + 1.0D;
        if (timer == 1.0D || ((int) timer) % 10 == 0) {
            playChant(world, altarPos);
        }

        if (timer > TIMER_FINISH) {
            resetRecipe(world, altarPos, altar);
            return;
        }

        altar.getTileData().setBoolean("work", true);
        altar.getTileData().setDouble("timer", timer);
        altar.markDirty();

        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.LAVA,
                    altarPos.getX() + 0.5D, altarPos.getY() + 11.0D - timer / 4.0D, altarPos.getZ() + 0.5D,
                    15, 0.0D, 0.0D, 0.0D, 0.4D);
        }

        if (timer == TIMER_FINISH) {
            if (hasPotEnergy(world, altarPos) && world.getBlockState(altarPos.up()).getBlock() == recipe.input) {
                consumePotEnergy(world, altarPos);
                world.setBlockState(altarPos.up(), recipe.output.getDefaultState(), 3);
                resetRecipe(world, altarPos, altar);
            } else {
                failRecipe(world, altarPos, altar, recipe.input);
            }
        }
    }

    private static void processZjarugothSummon(World world, BlockPos altarPos, TileEntity altar) {
        if (hasPotEnergy(world, altarPos)) {
            consumePotEnergy(world, altarPos);
            sendMessageToNearbyPlayers(world, altarPos, 64.0D, "<Zjarugoth>Ahf' ymg' ah ah geb? llll epgoka ehye!");
            EntityZjarugoth.ZjarugothEntity zjarugoth = new EntityZjarugoth.ZjarugothEntity(world);
            zjarugoth.setLocationAndAngles(altarPos.getX(), altarPos.getY() + 16, altarPos.getZ(),
                    world.rand.nextFloat() * 360.0F, 0.0F);
            world.spawnEntity(zjarugoth);
            resetRecipe(world, altarPos, altar);
        } else {
            failRecipe(world, altarPos, altar, null);
        }
    }

    static boolean hasSeekFinders(World world, BlockPos altarPos) {
        return blockAt(world, altarPos.add(3, 6, 0)) == BlockSeekFinder.block
                && blockAt(world, altarPos.add(-3, 6, 0)) == BlockSeekFinder.block
                && blockAt(world, altarPos.add(0, 6, 3)) == BlockSeekFinder.block
                && blockAt(world, altarPos.add(0, 6, -3)) == BlockSeekFinder.block;
    }

    private static boolean hasPotEnergy(World world, BlockPos altarPos) {
        return blockAt(world, altarPos.add(3, 5, 0)) == BlockSolidPotEnergy.block
                && blockAt(world, altarPos.add(-3, 5, 0)) == BlockSolidPotEnergy.block
                && blockAt(world, altarPos.add(0, 5, 3)) == BlockSolidPotEnergy.block
                && blockAt(world, altarPos.add(0, 5, -3)) == BlockSolidPotEnergy.block;
    }

    private static void consumePotEnergy(World world, BlockPos altarPos) {
        destroyIfMatches(world, altarPos.add(3, 5, 0), BlockSolidPotEnergy.block);
        destroyIfMatches(world, altarPos.add(-3, 5, 0), BlockSolidPotEnergy.block);
        destroyIfMatches(world, altarPos.add(0, 5, 3), BlockSolidPotEnergy.block);
        destroyIfMatches(world, altarPos.add(0, 5, -3), BlockSolidPotEnergy.block);
    }

    private static void destroyIfMatches(World world, BlockPos pos, Block expected) {
        if (blockAt(world, pos) == expected) {
            world.destroyBlock(pos, false);
        }
    }

    private static void failRecipe(World world, BlockPos altarPos, TileEntity altar, Block expectedInput) {
        consumePotEnergy(world, altarPos);
        if (expectedInput != null) {
            destroyIfMatches(world, altarPos.up(), expectedInput);
        }
        world.addWeatherEffect(new EntityLightningBolt(world, altarPos.getX(), altarPos.getY(), altarPos.getZ(), false));
        EffectHelper.addEffectToPlayers(world, altarPos, 16.0D, PotionAbyssPlague.potion, 300, 0, false, false);
        resetRecipe(world, altarPos, altar);
    }

    private static void deactivate(World world, BlockPos altarPos, TileEntity altar) {
        boolean dirty = false;
        if (altar.getTileData().getBoolean("active")) {
            altar.getTileData().setBoolean("active", false);
            dirty = true;
        }
        if (!altar.getTileData().getString("recipeName").isEmpty()) {
            altar.getTileData().setString("recipeName", "");
            dirty = true;
        }
        if (altar.getTileData().getBoolean("work")) {
            altar.getTileData().setBoolean("work", false);
            dirty = true;
        }
        if (altar.getTileData().getDouble("timer") != 0.0D) {
            altar.getTileData().setDouble("timer", 0.0D);
            dirty = true;
        }
        if (dirty) {
            altar.markDirty();
            notify(world, altarPos);
        }
    }

    private static void resetRecipe(World world, BlockPos altarPos, TileEntity altar) {
        altar.getTileData().setString("recipeName", "");
        altar.getTileData().setBoolean("work", false);
        altar.getTileData().setDouble("timer", 0.0D);
        altar.markDirty();
        notify(world, altarPos);
    }

    private static void setWorkState(World world, BlockPos altarPos, TileEntity altar, boolean work, double timer) {
        if (altar.getTileData().getBoolean("work") != work || altar.getTileData().getDouble("timer") != timer) {
            altar.getTileData().setBoolean("work", work);
            altar.getTileData().setDouble("timer", timer);
            altar.markDirty();
            notify(world, altarPos);
        }
    }

    private static void spawnIdleParticles(World world, int x, int y, int z) {
        if (world instanceof WorldServer) {
            WorldServer serverWorld = (WorldServer) world;
            serverWorld.spawnParticle(EnumParticleTypes.SPELL_WITCH, x + 0.5D, y + 2, z + 0.5D, 12, 1.0D, 1.0D, 1.0D, 0.1D);
            serverWorld.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x + 3.5D, y + 4, z + 0.5D, 4, 0.5D, 1.5D, 0.5D, 0.05D);
            serverWorld.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x - 2.5D, y + 4, z + 0.5D, 4, 0.5D, 1.5D, 0.5D, 0.05D);
            serverWorld.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x + 0.5D, y + 4, z + 3.5D, 4, 0.5D, 1.5D, 0.5D, 0.05D);
            serverWorld.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x + 0.5D, y + 4, z - 2.5D, 4, 0.5D, 1.5D, 0.5D, 0.05D);
        }
    }

    private static void playChant(World world, BlockPos altarPos) {
        SoundEvent sound = SoundEvent.REGISTRY.getObject(CHANT_SOUND_ID);
        if (sound != null) {
            world.playSound((EntityPlayer) null, altarPos, sound, SoundCategory.NEUTRAL, 4.0F, 1.0F);
        }
    }

    private static OreRecipe findOreRecipe(String recipeName) {
        for (OreRecipe recipe : ORE_RECIPES) {
            if (recipe.name.equals(recipeName)) {
                return recipe;
            }
        }
        return null;
    }

    private static Block blockAt(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock();
    }

    private static void notify(World world, BlockPos pos) {
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
    }

    private static void sendMessageToNearbyPlayers(World world, BlockPos pos, double radius, String message) {
        if (world.isRemote) {
            return;
        }
        TextComponentString component = new TextComponentString(message);
        AxisAlignedBB area = new AxisAlignedBB(pos).grow(radius);
        double maxDistance = radius * radius;
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, area,
                player -> player.getDistanceSq(pos) <= maxDistance)) {
            player.sendMessage(component);
        }
    }

    private static final class OreRecipe {
        private final String name;
        private final Block input;
        private final Block output;

        private OreRecipe(String name, Block input, Block output) {
            this.name = name;
            this.input = input;
            this.output = output;
        }
    }
}
