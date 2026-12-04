package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes;
import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes.Recipe;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/** A one-item pedestal that spends energy over one hundred successful work ticks. */
public final class TileEntityFarRealmConverter extends TileEntityFarRealmMachine implements ITickable {
    public static final int CAPACITY = 10000;
    public static final int PROCESS_TICKS = 100;
    private ItemStack displayed = ItemStack.EMPTY;
    private boolean outputReady;
    private int progress;
    private String recipeId = "";
    private int recipeEnergy;
    private ItemStack recipeInput = ItemStack.EMPTY;
    private ItemStack recipeOutput = ItemStack.EMPTY;
    private int ticks;
    private final IItemHandler items = new PedestalInventory();

    public TileEntityFarRealmConverter() { super(CAPACITY); }
    public ItemStack getDisplayedItem() { return displayed.copy(); }
    public int getProgress() { return progress; }
    public boolean isOutputReady() { return outputReady; }
    public int getRequiredEnergy() {
        Recipe recipe = FarRealmConversionRecipes.find(displayed);
        return recipe == null || outputReady ? 0 : recipe.energyCost;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        ticks++;
        if (displayed.isEmpty() || outputReady) {
            if (ticks % 10 == 0) sync();
            return;
        }
        Recipe recipe = FarRealmConversionRecipes.find(displayed);
        if (recipe == null) {
            if (progress > 0 || !recipeId.isEmpty()) { resetWork(); markDirty(); sync(); }
            return;
        }
        if (!sameRecipe(recipe)) {
            resetWork();
            recipeId = recipe.id;
            recipeEnergy = recipe.energyCost;
            recipeInput = displayed.copy();
            recipeOutput = recipe.getOutput();
            markDirty();
        }
        // Ceiling distributes even sub-100 costs without granting initial free work.
        int spent = (int) (((long) recipeEnergy * progress + PROCESS_TICKS - 1) / PROCESS_TICKS);
        int nextSpent = (int) (((long) recipeEnergy * (progress + 1) + PROCESS_TICKS - 1) / PROCESS_TICKS);
        if (consumeEnergy(nextSpent - spent)) {
            progress++;
            markDirty();
            if (progress >= PROCESS_TICKS) {
                displayed = recipeOutput.copy();
                outputReady = true;
                resetWork();
                markDirty();
                sync();
                return;
            }
        }
        if (ticks % 10 == 0) sync();
    }

    private boolean sameRecipe(Recipe recipe) {
        return recipe.id.equals(recipeId) && recipe.energyCost == recipeEnergy
                && ItemStack.areItemStacksEqual(recipeInput, displayed)
                && ItemStack.areItemStacksEqual(recipeOutput, recipe.getOutput());
    }

    private void resetWork() {
        progress = 0; recipeId = ""; recipeEnergy = 0;
        recipeInput = ItemStack.EMPTY; recipeOutput = ItemStack.EMPTY;
    }

    /** The returned stack belongs to the caller and the pedestal becomes empty atomically. */
    public ItemStack takeDisplayedItem() {
        ItemStack result = displayed;
        displayed = ItemStack.EMPTY;
        outputReady = false;
        resetWork();
        markDirty(); sync();
        return result;
    }

    public boolean interact(EntityPlayer player, EnumHand hand) {
        if (world == null || world.isRemote) return true;
        ItemStack held = player.getHeldItem(hand);
        if (!displayed.isEmpty()) {
            if (!held.isEmpty() && !player.isSneaking()) return false;
            ItemStack result = takeDisplayedItem();
            if (!player.inventory.addItemStackToInventory(result) && !result.isEmpty()) player.dropItem(result, false);
            return true;
        }
        if (held.isEmpty()) return false;
        displayed = held.copy(); displayed.setCount(1);
        if (!player.capabilities.isCreativeMode) held.shrink(1);
        outputReady = false; resetWork(); markDirty(); sync();
        return true;
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).expand(0, 1, 0); }

    @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY != null && capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || super.hasCapability(capability, facing);
    }
    @Override @Nullable public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (CapabilityItemHandler.ITEM_HANDLER_CAPABILITY != null && capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items);
        }
        return super.getCapability(capability, facing);
    }

    private final class PedestalInventory implements IItemHandler {
        @Override public int getSlots() { return 1; }
        private void slot(int index) { if (index != 0) throw new IndexOutOfBoundsException("Far Realm Converter has one slot"); }
        @Override public ItemStack getStackInSlot(int index) { slot(index); return displayed.copy(); }
        @Override public int getSlotLimit(int index) { slot(index); return 1; }
        @Override public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
            slot(index);
            if (stack.isEmpty() || !displayed.isEmpty() || world != null && world.isRemote) return stack;
            ItemStack remainder = stack.copy(); remainder.shrink(1);
            if (!simulate && (world == null || !world.isRemote)) {
                displayed = stack.copy(); displayed.setCount(1); outputReady = false;
                resetWork(); markDirty(); sync();
            }
            return remainder;
        }
        @Override public ItemStack extractItem(int index, int amount, boolean simulate) {
            slot(index);
            if (displayed.isEmpty() || amount <= 0 || world != null && world.isRemote) return ItemStack.EMPTY;
            int count = Math.min(amount, displayed.getCount());
            ItemStack result = displayed.copy(); result.setCount(count);
            if (!simulate && (world == null || !world.isRemote)) {
                displayed.shrink(count);
                if (displayed.isEmpty()) { displayed = ItemStack.EMPTY; outputReady = false; }
                resetWork(); markDirty(); sync();
            }
            return result;
        }
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("DisplayedItem", displayed.writeToNBT(new NBTTagCompound()));
        tag.setBoolean("OutputReady", outputReady);
        tag.setInteger("Progress", progress);
        tag.setString("Recipe", recipeId);
        tag.setInteger("RecipeEnergy", recipeEnergy);
        tag.setTag("RecipeInput", recipeInput.writeToNBT(new NBTTagCompound()));
        tag.setTag("RecipeOutput", recipeOutput.writeToNBT(new NBTTagCompound()));
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        displayed = new ItemStack(tag.getCompoundTag("DisplayedItem"));
        outputReady = tag.getBoolean("OutputReady") && !displayed.isEmpty();
        if (!displayed.isEmpty()) displayed.setCount(Math.min(displayed.getCount(), outputReady ? displayed.getMaxStackSize() : 1));
        progress = Math.max(0, Math.min(PROCESS_TICKS - 1, tag.getInteger("Progress")));
        recipeId = tag.getString("Recipe");
        recipeEnergy = Math.max(0, Math.min(FarRealmConversionRecipes.MAX_ENERGY_COST, tag.getInteger("RecipeEnergy")));
        recipeInput = new ItemStack(tag.getCompoundTag("RecipeInput"));
        recipeOutput = new ItemStack(tag.getCompoundTag("RecipeOutput"));
        if (displayed.isEmpty() || outputReady) resetWork();
    }
}
