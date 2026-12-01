package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.Tags;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class GeneratedStructureData extends WorldSavedData {
    private static final String DATA_PREFIX = "gct_additions_generated_structures_";
    private static final Map<World, GeneratedStructureData> ACTIVE = new WeakHashMap<>();
    private final ArrayList<StructureBoundingBox> legacyBounds = new ArrayList<>();
    private StructureRegionStore regions;

    public GeneratedStructureData(String name) {
        super(name);
    }

    public static GeneratedStructureData get(World world) {
        GeneratedStructureData data = ACTIVE.get(world);
        if (data == null) {
            String name = DATA_PREFIX + world.provider.getDimension();
            data = (GeneratedStructureData) world.getPerWorldStorage().getOrLoadData(GeneratedStructureData.class, name);
            if (data == null) {
                data = new GeneratedStructureData(name);
                world.getPerWorldStorage().setData(name, data);
            }
            data.initialize(new File(world.getSaveHandler().getWorldDirectory(), "data/" + name));
            ACTIVE.put(world, data);
        }
        return data;
    }

    void initialize(File directory) {
        regions = new StructureRegionStore(directory.toPath());
        // Commit all migrated regions before replacing the legacy list with a format marker.
        // Replaying after an interrupted migration is safe because each region deduplicates bounds.
        for (StructureBoundingBox box : legacyBounds) {
            regions.add(box);
        }
        regions.flush();
        legacyBounds.clear();
        legacyBounds.trimToSize();
        markDirty();
    }

    public boolean intersects(StructureBoundingBox candidate) {
        return regions.intersects(candidate);
    }

    public void add(StructureBoundingBox bounds) {
        regions.add(bounds);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        legacyBounds.clear();
        NBTTagList list = compound.getTagList("bounds", 11);
        for (int i = 0; i < list.tagCount(); i++) {
            int[] values = list.getIntArrayAt(i);
            if (values.length == 6) {
                legacyBounds.add(new StructureBoundingBox(values));
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        if (regions == null) {
            compound.setTag("bounds", StructureRegionStore.writeBounds(legacyBounds));
        } else {
            regions.flush();
            compound.setInteger("regionFormat", 1);
        }
        return compound;
    }

    @SubscribeEvent
    public static void onWorldSave(WorldEvent.Save event) {
        if (!event.getWorld().isRemote) {
            GeneratedStructureData data = ACTIVE.get(event.getWorld());
            if (data != null) data.regions.flush();
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            GeneratedStructureData data = ACTIVE.get(event.getWorld());
            if (data != null) {
                data.regions.flush();
                ACTIVE.remove(event.getWorld());
            }
        }
    }
}
