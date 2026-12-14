package com.shiver.gct_additions.common.tile;

import com.shinoow.abyssalcraft.api.energy.IEnergyCollector;
import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage;
import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage.Energy;
import com.shiver.gct_additions.common.integration.arcanebomb.ArcaneBombImpetusHooks;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Optional;
import vazkii.botania.api.mana.IManaReceiver;

@Optional.InterfaceList({
        @Optional.Interface(modid = "botania", iface = "vazkii.botania.api.mana.IManaReceiver"),
        @Optional.Interface(modid = "abyssalcraft", iface = "com.shinoow.abyssalcraft.api.energy.IEnergyCollector")
})
public final class TileEntityArcaneBomb extends TileEntity implements ITickable, IManaReceiver, IEnergyCollector {
    private final ArcaneBombEnergyStorage energies = new ArcaneBombEnergyStorage();
    private boolean pendingEnergySync;
    private boolean redstonePowered;
    private boolean pendingRedstoneCheck = true;
    private long nextEnergySync;
    private long startTime = -1L;
    @Nullable private UUID eventId;

    public void arm(UUID id, long time) {
        eventId = id;
        startTime = time;
        markDirty();
    }

    public long getStartTime() { return startTime; }
    public boolean isArmed() { return eventId != null; }
    @Nullable public UUID getEventId() { return eventId; }

    public ArcaneBombEnergyStorage getEnergies() { return energies; }

    public double receiveEnergy(Energy energy, double amount, boolean simulate) {
        if (isArmed() || isInvalid() || world != null && world.isRemote) return 0;
        double accepted = energies.receive(energy, amount, simulate);
        if (!simulate && accepted > 0) energyChanged();
        return accepted;
    }

    public void energyChanged() {
        markDirty();
        pendingEnergySync = true;
    }

    /** A continuous signal is one attempt, including after a save and chunk reload. */
    public void checkRedstonePower() {
        if (!(world instanceof WorldServer) || world.isRemote || isInvalid()) return;
        pendingRedstoneCheck = false;
        if (isArmed()) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != BlockArcaneBomb.block || state.getValue(BlockArcaneBomb.ARMED)) return;
        boolean powered = world.isBlockPowered(pos);
        if (redstonePowered == powered) return;
        redstonePowered = powered;
        markDirty();
        if (!powered) return;
        // Latch before invoking the event, whose block notifications may re-enter this method.
        if (energies.isBalanced()) {
            ArcaneDetonationData.start((WorldServer) world, pos);
        } else {
            energies.clear();
            energyChanged();
        }
    }

    @Override public void update() {
        if (world == null) return;
        if (pendingRedstoneCheck && !world.isRemote) checkRedstonePower();
        ArcaneBombImpetusHooks.tick(this);
        if (world.isRemote || !pendingEnergySync || world.getTotalWorldTime() < nextEnergySync) return;
        pendingEnergySync = false;
        nextEnergySync = world.getTotalWorldTime() + 5;
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    @Override public void onLoad() {
        super.onLoad();
        pendingRedstoneCheck = true;
        ArcaneBombImpetusHooks.onLoad(this);
    }

    @Override public void onChunkUnload() {
        ArcaneBombImpetusHooks.onChunkUnload(this);
        super.onChunkUnload();
    }

    @Override public void invalidate() {
        ArcaneBombImpetusHooks.invalidate(this);
        super.invalidate();
    }

    @Override public int getCurrentMana() { return (int) energies.getStored(Energy.MANA); }
    @Override public boolean isFull() { return isArmed() || getCurrentMana() >= ArcaneBombEnergyStorage.CAPACITY; }
    @Override public void recieveMana(int mana) { receiveEnergy(Energy.MANA, mana, false); }
    @Override public boolean canRecieveManaFromBursts() { return !isFull(); }

    @Override public float getContainedEnergy() { return (float) energies.getStored(Energy.POTENTIAL); }
    @Override public int getMaxEnergy() { return (int) ArcaneBombEnergyStorage.CAPACITY; }
    @Override public void addEnergy(float amount) { receiveEnergy(Energy.POTENTIAL, amount, false); }
    @Override public float consumeEnergy(float amount) { return 0; }
    @Override public boolean canAcceptPE() { return !isArmed() && getContainedEnergy() < getMaxEnergy(); }
    @Override public boolean canTransferPE() { return false; }
    @Override public TileEntity getContainerTile() { return this; }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setLong("StartTime", startTime);
        data.setBoolean("RedstonePowered", redstonePowered);
        if (eventId != null) data.setUniqueId("Event", eventId);
        NBTTagCompound energyData = new NBTTagCompound();
        for (Energy energy : Energy.values()) energyData.setDouble(energy.name(), energies.getStored(energy));
        data.setTag("ArcaneEnergies", energyData);
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        startTime = data.hasKey("StartTime") ? data.getLong("StartTime") : -1L;
        redstonePowered = data.getBoolean("RedstonePowered");
        pendingRedstoneCheck = true;
        eventId = data.hasUniqueId("Event") ? data.getUniqueId("Event") : null;
        NBTTagCompound energyData = data.getCompoundTag("ArcaneEnergies");
        for (Energy energy : Energy.values()) energies.setStored(energy, energyData.getDouble(energy.name()));
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager manager, SPacketUpdateTileEntity packet) { readFromNBT(packet.getNbtCompound()); }
}
