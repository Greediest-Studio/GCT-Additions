package com.shiver.gct_additions.client.integration.waila;

import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import java.util.function.Function;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public final class ArcaneBombProbePlugin implements Function<ITheOneProbe, Void>, IProbeInfoProvider {
    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(this);
        return null;
    }

    @Override
    public String getID() {
        return "gct_additions:arcane_bomb";
    }

    @Override
    public void addProbeInfo(ProbeMode mode, IProbeInfo info, EntityPlayer player, World world,
                             IBlockState state, IProbeHitData hit) {
        if (!(state.getBlock() instanceof BlockArcaneBomb)) return;
        TileEntity tile = world.getTileEntity(hit.getPos());
        if (tile instanceof TileEntityArcaneBomb) {
            ArcaneBombReadout.addLines(ArcaneBombReadout.snapshot((TileEntityArcaneBomb) tile), info::text);
        }
    }
}
