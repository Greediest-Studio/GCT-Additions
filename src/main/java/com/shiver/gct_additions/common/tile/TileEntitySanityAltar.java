package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.client.gui.GuiGUISanityAltar;
import com.shiver.gct_additions.common.events.SanityAltarNeighbourBlockChanges;
import net.minecraft.util.ITickable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TileEntitySanityAltar extends TileEntityLockableLoot implements ITickable {
    private NonNullList<ItemStack> stacks = NonNullList.withSize(1, ItemStack.EMPTY);
    private int summonCursor = -1;

    public boolean isSummoning() {
        return summonCursor >= 0;
    }

    public void startSummoning() {
        summonCursor = 0;
        markDirty();
    }

    @Override
    public void update() {
        if (world.isRemote || !isSummoning()) {
            return;
        }
        int next = SanityAltarNeighbourBlockChanges.clearNextBatch(world, pos, summonCursor);
        if (next != summonCursor) {
            summonCursor = next;
            markDirty();
        }
        if (summonCursor == SanityAltarNeighbourBlockChanges.CLEAR_AREA_SIZE) {
            summonCursor = -1;
            markDirty();
            SanityAltarNeighbourBlockChanges.finishSummoning(world, pos);
        }
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return stacks.get(slot);
    }

    @Override
    public String getName() {
        return "container.sanity_altar";
    }

    @Override
    public String getGuiID() {
        return "gct_additions:sanity_altar";
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        summonCursor = compound.hasKey("summonCursor") ? compound.getInteger("summonCursor") : -1;
        stacks = NonNullList.withSize(getSizeInventory(), ItemStack.EMPTY);
        if (!checkLootAndRead(compound)) {
            ItemStackHelper.loadAllItems(compound, stacks);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("summonCursor", summonCursor);
        if (!checkLootAndWrite(compound)) {
            ItemStackHelper.saveAllItems(compound, stacks);
        }
        return compound;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn) {
        return new GuiGUISanityAltar.SanityAltarContainer(getWorld(), getPos().getX(), getPos().getY(), getPos().getZ(), playerIn);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return stacks;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
