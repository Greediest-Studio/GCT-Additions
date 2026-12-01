package com.shiver.gct_additions.common.events;

import com.shiver.gct_additions.common.entity.EntityAncientShoggoth;
import com.shiver.gct_additions.common.tile.TileEntitySanityAltar;
import com.shiver.gct_additions.common.world.dimension.WorldDarkerRealm;
import com.shiver.gct_additions.misc.registry.GctAdditionsItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public final class SanityAltarNeighbourBlockChanges {
    public static final int CLEAR_AREA_SIZE = 31 * 30 * 31;
    private static final int CELLS_PER_TICK = 512;
    private static final Map<World, ClearBudget> BUDGETS = new WeakHashMap<>();

    private SanityAltarNeighbourBlockChanges() {
    }

    public static void run(World world, int x, int y, int z) {
        if (world.isRemote) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntitySanityAltar)) {
            return;
        }
        TileEntitySanityAltar altar = (TileEntitySanityAltar) tile;
        if (altar.isSummoning()) {
            return;
        }
        if (altar.getStackInSlot(0).getItem() != GctAdditionsItems.ANCIENT_MUD) {
            tell(world, pos, "祭坛没有被远古污泥填充！");
            return;
        }
        if (world.provider.getDimension() != WorldDarkerRealm.DIMID) {
            tell(world, pos, "你应该在深暗领域召唤远古修格斯！");
            return;
        }
        if (world.getBlockState(pos.up()).getBlock() != Blocks.OBSIDIAN) {
            tell(world, pos, "祭坛上方应该放置一块黑曜石！");
            return;
        }
        if (y > 90) {
            tell(world, pos, "祭坛的高度应该在90层以下！");
            return;
        }
        // Reserve the altar before consuming the ingredient or triggering block callbacks.
        altar.startSummoning();
        altar.decrStackSize(0, 1);
        altar.markDirty();
    }

    public static int clearNextBatch(World world, BlockPos altarPos, int cursor) {
        // Pause when neighbours unload; never skip unprocessed cells or force-load chunks.
        if (!world.isAreaLoaded(altarPos.add(-15, 1, -15), altarPos.add(15, 30, 15))) {
            return cursor;
        }
        ClearBudget budget = BUDGETS.computeIfAbsent(world, ignored -> new ClearBudget());
        long tick = world.getTotalWorldTime();
        if (budget.tick != tick) {
            budget.tick = tick;
            budget.remaining = CELLS_PER_TICK;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (cursor < CLEAR_AREA_SIZE && budget.remaining > 0) {
            int index = cursor++;
            budget.remaining--;
            pos.setPos(altarPos.getX() + index / (30 * 31) - 15,
                    altarPos.getY() + index / 31 % 30 + 1, altarPos.getZ() + index % 31 - 15);
            IBlockState state = world.getBlockState(pos);
            if (!state.getBlock().isAir(state, world, pos) && state.getBlockHardness(world, pos) >= 0.0F
                    && world.getTileEntity(pos) == null) {
                world.setBlockState(pos.toImmutable(), Blocks.AIR.getDefaultState(), 2);
            }
        }
        return cursor;
    }

    public static void finishSummoning(World world, BlockPos pos) {
        EntityAncientShoggoth.AncientShoggothEntity shoggoth = new EntityAncientShoggoth.AncientShoggothEntity(world);
        shoggoth.setLocationAndAngles(pos.getX(), pos.getY() + 5, pos.getZ(), world.rand.nextFloat() * 360.0F, 0.0F);
        world.spawnEntity(shoggoth);
        tell(world, pos, "你打扰了远古的野兽……");
    }

    private static void tell(World world, BlockPos pos, String message) {
        TextComponentString component = new TextComponentString(message);
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(pos).grow(5.0D),
                player -> player.getDistanceSq(pos) <= 25.0D)) {
            player.sendMessage(component);
        }
    }

    private static final class ClearBudget {
        private long tick = Long.MIN_VALUE;
        private int remaining;
    }
}
