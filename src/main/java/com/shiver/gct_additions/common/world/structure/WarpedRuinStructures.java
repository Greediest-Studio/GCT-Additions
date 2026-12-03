package com.shiver.gct_additions.common.world.structure;

import com.google.common.base.Optional;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.blocks.WarpedRuinMasonry;
import com.shiver.gct_additions.common.blocks.WarpedRuinMasonry.Family;
import com.shiver.gct_additions.common.world.structure.DeterministicRegionStructure.RegionCandidate;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.storage.loot.LootTableList;

public final class WarpedRuinStructures {
    private static final ResourceLocation VILLAGE_LOOT = new ResourceLocation(Tags.MOD_ID, "chests/warped_village");
    private static final ResourceLocation INCURSION_LOOT = new ResourceLocation(Tags.MOD_ID, "chests/warped_incursion");
    private static final ResourceLocation ARCH_INSCRIPTION = new ResourceLocation(Tags.MOD_ID, "warped_arch_inscription");
    private static final ResourceLocation WASTELAND = new ResourceLocation(Tags.MOD_ID, "warped");
    private static final ResourceLocation INCURSION = new ResourceLocation(Tags.MOD_ID, "warped_incursion");
    private static final int VILLAGE_SPACING = 11;
    private static final int VILLAGE_REACH = 3;
    private static final long VILLAGE_SALT = 72136001L;
    private static final long ARCH_SALT = 72137001L;
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();
    private static final IBlockState MASONRY = WarpedRuinMasonry.WARPED.bricks.getDefaultState();
    private static final IBlockState CRACKED = WarpedRuinMasonry.WARPED.cracked.getDefaultState();
    private static final IBlockState MOTTLED = WarpedRuinMasonry.WARPED.mossy.getDefaultState();
    private static final IBlockState CHISELED = WarpedRuinMasonry.WARPED.chiseled.getDefaultState();
    private static final Family[] MASONRY_FAMILIES = { WarpedRuinMasonry.WARPED, WarpedRuinMasonry.RIFT };

    private WarpedRuinStructures() {}

    public static void registerLoot() {
        LootTableList.register(VILLAGE_LOOT);
        LootTableList.register(INCURSION_LOOT);
    }

    /** Reserve the entire possible village footprint before terrain deformation. */
    public static boolean reservesVillageBounds(long seed, StructureBoundingBox bounds) {
        int minRegionX = Math.floorDiv(Math.floorDiv(bounds.minX - 34, 16), VILLAGE_SPACING);
        int maxRegionX = Math.floorDiv(Math.floorDiv(bounds.maxX + 34, 16), VILLAGE_SPACING);
        int minRegionZ = Math.floorDiv(Math.floorDiv(bounds.minZ - 40, 16), VILLAGE_SPACING);
        int maxRegionZ = Math.floorDiv(Math.floorDiv(bounds.maxZ + 40, 16), VILLAGE_SPACING);
        for (int rx = minRegionX; rx <= maxRegionX; rx++) for (int rz = minRegionZ; rz <= maxRegionZ; rz++) {
            RegionCandidate candidate = DeterministicRegionStructure.computeRegionCandidate(
                    seed, rx, rz, VILLAGE_SPACING, 4, VILLAGE_SALT, 1, 1);
            int x = candidate.originX + 7;
            int z = candidate.originZ + 7;
            if (new StructureBoundingBox(x - 29, 0, z - 34, x + 29, 255, z + 34).intersectsWith(bounds)) return true;
        }
        return false;
    }

    public static Map<BlockPos, ResourceLocation> generateTerrain(World world, int chunkX, int chunkZ,
            ChunkPrimer primer, IntBinaryOperator drySurface) {
        Piece piece = new Piece(chunkX, chunkZ, primer, drySurface);
        long seed = world.getSeed();
        boolean overlapsVillage = false;
        for (int rz = Math.floorDiv(chunkZ - VILLAGE_REACH, VILLAGE_SPACING);
                rz <= Math.floorDiv(chunkZ + VILLAGE_REACH, VILLAGE_SPACING); rz++) {
            for (int rx = Math.floorDiv(chunkX - VILLAGE_REACH, VILLAGE_SPACING);
                    rx <= Math.floorDiv(chunkX + VILLAGE_REACH, VILLAGE_SPACING); rx++) {
                RegionCandidate village = DeterministicRegionStructure.computeRegionCandidate(
                        seed, rx, rz, VILLAGE_SPACING, 4, VILLAGE_SALT, 1, 1);
                if (Math.abs(village.chunkX - chunkX) <= VILLAGE_REACH
                        && Math.abs(village.chunkZ - chunkZ) <= VILLAGE_REACH) {
                    overlapsVillage |= buildVillage(world, piece, village.originX + 7, village.originZ + 7);
                }
            }
        }
        RegionCandidate arch = DeterministicRegionStructure.computeRegionCandidate(
                seed, Math.floorDiv(chunkX, 3), Math.floorDiv(chunkZ, 3), 3, 0, ARCH_SALT, 1, 1);
        if (!overlapsVillage && arch.chunkX == chunkX && arch.chunkZ == chunkZ) {
            buildArch(world, piece, chunkX * 16 + 8, chunkZ * 16 + 8);
        }
        return piece.tiles;
    }

    public static void configureTiles(Chunk chunk, Map<BlockPos, ResourceLocation> tiles) {
        for (Map.Entry<BlockPos, ResourceLocation> entry : tiles.entrySet()) {
            BlockPos pos = entry.getKey();
            if (entry.getValue().equals(ARCH_INSCRIPTION)) {
                TileEntitySign sign = new TileEntitySign();
                sign.signText[1] = new TextComponentTranslation("sign.gct_additions.warped_ruin.arch1");
                sign.signText[2] = new TextComponentTranslation("sign.gct_additions.warped_ruin.arch2");
                chunk.addTileEntity(pos, sign);
            } else {
                TileEntityChest chest = new TileEntityChest();
                chest.setLootTable(entry.getValue(), pos.toLong() ^ chunk.getWorld().getSeed());
                chunk.addTileEntity(pos, chest);
            }
        }
    }

    private static boolean buildVillage(World world, Piece piece, int centerX, int centerZ) {
        long seed = world.getSeed();
        ResourceLocation centerBiome = biome(world, centerX, centerZ);
        int centerY = piece.surface.applyAsInt(centerX, centerZ);
        if (centerY < world.getSeaLevel() + 1 || centerY > 205
                || (!WASTELAND.equals(centerBiome) && !INCURSION.equals(centerBiome))
                || StructureSeekAltarStructure.reservesBounds(seed, new StructureBoundingBox(
                        centerX - 27, 0, centerZ - 32, centerX + 27, 255, centerZ + 32))) {
            return false;
        }
        boolean eroded = INCURSION.equals(centerBiome)
                || INCURSION.equals(biome(world, centerX + 22, centerZ))
                || INCURSION.equals(biome(world, centerX - 22, centerZ))
                || INCURSION.equals(biome(world, centerX, centerZ + 22))
                || INCURSION.equals(biome(world, centerX, centerZ - 22));

        // A longer main street leaves room for two rows of buildings and short side lanes.
        List<Plot> plots = new ArrayList<>(6);
        addPlot(plots, piece, Templates.CHURCH, centerX - 19, centerZ - 14, centerX, centerZ, -5, -10);
        addPlot(plots, piece, Templates.STORAGE, centerX + 7, centerZ - 17, centerX, centerZ, 6, -10);
        addPlot(plots, piece, Templates.FARMHOUSE, centerX - 4, centerZ - 31, centerX, centerZ, 0, -22);
        addPlot(plots, piece, Templates.BLACKSMITH, centerX - 5, centerZ + 20, centerX, centerZ, 0, 19);
        addPlot(plots, piece, Templates.WEST_HOUSE, centerX - 14, centerZ + 5, centerX, centerZ, -5, 9);
        addPlot(plots, piece, Templates.EAST_HOUSE, centerX + 7, centerZ + 5, centerX, centerZ, 6, 9);
        if (plots.size() < 3) {
            return false;
        }
        ResourceLocation loot = eroded ? INCURSION_LOOT : VILLAGE_LOOT;
        path(piece, centerX, centerZ, 0, 0, eroded, seed);
        for (Plot plot : plots) {
            path(piece, centerX, centerZ, 0, plot.pathZ, eroded, seed);
            path(piece, centerX, centerZ + plot.pathZ, plot.pathX, 0, eroded, seed);
            stampBuilding(piece, plot, eroded, seed, loot);
        }
        return true;
    }

    private static void addPlot(List<Plot> plots, Piece piece, Building shape, int x, int z,
            int centerX, int centerZ, int pathX, int pathZ) {
        int first = Integer.MAX_VALUE;
        int last = Integer.MIN_VALUE;
        for (int dx = 0; dx < shape.width; dx++) {
            for (int dz = 0; dz < shape.depth; dz++) {
                int height = piece.surface.applyAsInt(x + dx, z + dz);
                if (height < 0) {
                    return;
                }
                first = Math.min(first, height);
                last = Math.max(last, height);
            }
        }
        int previous = piece.surface.applyAsInt(centerX, centerZ);
        for (int step = 1; step <= Math.abs(pathZ); step++) {
            int height = piece.surface.applyAsInt(centerX, centerZ + Integer.signum(pathZ) * step);
            if (height < 0 || Math.abs(height - previous) > 1) return;
            previous = height;
        }
        for (int step = 1; step <= Math.abs(pathX); step++) {
            int height = piece.surface.applyAsInt(centerX + Integer.signum(pathX) * step, centerZ + pathZ);
            if (height < 0 || Math.abs(height - previous) > 1) return;
            previous = height;
        }
        if (last - first <= 5 && Math.abs(last - previous) <= 1) {
            plots.add(new Plot(shape, new BlockPos(x, last, z), pathX, pathZ));
        }
    }

    private static void path(Piece piece, int x, int z, int dx, int dz, boolean eroded, long seed) {
        int steps = Math.abs(dx) + Math.abs(dz);
        boolean eastWest = dx != 0;
        for (int step = 0; step <= steps; step++) {
            int bx = x + Integer.signum(dx) * step;
            int bz = z + Integer.signum(dz) * step;
            for (int side = -1; side <= 1; side++) {
                int px = bx + (eastWest ? 0 : side);
                int pz = bz + (eastWest ? side : 0);
                if (!piece.contains(px, pz)) {
                    continue;
                }
                int y = piece.surface.applyAsInt(px, pz);
                if (y < 0 || piece.state(px, y, pz).getMaterial().isLiquid()
                        || piece.state(px, y + 1, pz) != AIR) {
                    continue;
                }
                int wear = variation(seed, px, 0, pz);
                if (wear < (eroded ? 4 + Math.abs(side) : 2 + Math.abs(side))) {
                    if (side == 0) {
                        piece.support(px, y, pz);
                    }
                    continue;
                }
                piece.support(px, y - 1, pz);
                Family road = side == 0 ? WarpedRuinMasonry.RIFT : WarpedRuinMasonry.WARPED;
                piece.set(px, y, pz, weathered(road.bricks.getDefaultState(), wear));
            }
        }
    }

    private static void stampBuilding(Piece piece, Plot plot, boolean eroded, long seed, ResourceLocation loot) {
        for (Template.BlockInfo block : plot.building.blocks) {
            BlockPos pos = plot.origin.add(block.pos);
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            if (!piece.contains(x, z)) {
                continue;
            }
            IBlockState state = block.blockState;
            int wear = variation(seed, x, y, z);
            if (state == MASONRY && block.pos.getY() == 0) {
                state = WarpedRuinMasonry.RIFT.bricks.getDefaultState();
            }
            state = weathered(state, wear);
            if (block.pos.getY() == 0 && state.getMaterial().blocksMovement()) {
                piece.support(x, y - 1, z);
            }
            if (block.pos.getY() >= (eroded ? 2 : 4) && state.getMaterial().blocksMovement()) {
                int breach = block.pos.getX() + block.pos.getZ() / 2;
                int threshold = plot.building.width / 2;
                if ((eroded && Math.abs(breach - threshold) <= 2) || wear == 0) {
                    continue;
                }
            }
            if ((state != AIR || block.pos.getY() > 0) && !piece.state(x, y, z).getMaterial().isLiquid()) {
                piece.set(x, y, z, state);
            }
        }
        BlockPos chest = plot.origin.add(plot.building.chest);
        if (piece.contains(chest.getX(), chest.getZ())) {
            piece.set(chest.getX(), chest.getY(), chest.getZ(), Blocks.CHEST.getDefaultState());
            piece.tiles.put(chest, loot);
        }
    }

    private static void buildArch(World world, Piece piece, int x, int z) {
        long seed = world.getSeed();
        if (!INCURSION.equals(biome(world, x, z))
                || StructureSeekAltarStructure.reservesBounds(seed, new StructureBoundingBox(
                        x - 5, 0, z - 5, x + 5, 255, z + 5))) {
            return;
        }
        boolean eastWest = (variation(seed, x, 0, z) & 1) == 0;
        int center = piece.surface.applyAsInt(x, z);
        int[] floors = new int[2];
        for (int side = 0; side < floors.length; side++) {
            int offset = side == 0 ? -4 : 4;
            int px = eastWest ? x + offset : x;
            int pz = eastWest ? z : z + offset;
            int floor = piece.surface.applyAsInt(px, pz);
            if (floor < 0 || Math.abs(floor - center) > 3
                    || !piece.state(px, floor, pz).getMaterial().blocksMovement()) {
                return;
            }
            floors[side] = floor;
        }
        int archY = Math.max(floors[0], floors[1]) + 5;
        if (archY > 244) {
            return;
        }
        for (int side = 0; side < floors.length; side++) {
            int direction = side == 0 ? -1 : 1;
            for (int h = 0; h <= archY - floors[side] - side; h++) {
                archStone(piece, x, z, direction * 4, floors[side] + h, eastWest, seed);
            }
            archStone(piece, x, z, direction * 3, archY - side, eastWest, seed);
            archStone(piece, x, z, direction * 2, archY + 1 - side, eastWest, seed);
        }
        int signX = eastWest ? x : x + 2;
        int signZ = eastWest ? z + 2 : z;
        int signY = piece.surface.applyAsInt(signX, signZ);
        if (signY >= 0 && piece.state(signX, signY, signZ).getMaterial().blocksMovement()
                && piece.state(signX, signY + 1, signZ) == AIR) {
            piece.set(signX, signY, signZ, WarpedRuinMasonry.RIFT.chiseled.getDefaultState());
            BlockPos inscription = new BlockPos(signX, signY + 1, signZ);
            piece.set(signX, signY + 1, signZ, Blocks.STANDING_SIGN.getDefaultState());
            piece.tiles.put(inscription, ARCH_INSCRIPTION);
        }
    }

    private static void archStone(Piece piece, int x, int z, int offset, int y, boolean eastWest, long seed) {
        int px = eastWest ? x + offset : x;
        int pz = eastWest ? z : z + offset;
        if (!piece.state(px, y, pz).getMaterial().isLiquid()) {
            IBlockState state;
            if (Math.abs(offset) == 4) {
                state = WarpedRuinMasonry.RIFT.pillar.getDefaultState();
            } else if (Math.abs(offset) == 3) {
                EnumFacing inward = eastWest ? (offset < 0 ? EnumFacing.EAST : EnumFacing.WEST)
                        : (offset < 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                state = WarpedRuinMasonry.WARPED.stairs.getDefaultState()
                        .withProperty(BlockStairs.FACING, inward).withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP);
            } else {
                state = weathered(MASONRY, variation(seed, px, y, pz));
            }
            piece.set(px, y, pz, state);
        }
    }

    private static IBlockState weathered(IBlockState state, int wear) {
        for (Family family : MASONRY_FAMILIES) {
            if (state.getBlock() == family.bricks) {
                return (wear < 3 ? family.cracked : wear < 6 ? family.mossy : family.bricks).getDefaultState();
            }
        }
        return state;
    }

    private static int variation(long seed, int x, int y, int z) {
        long value = seed ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (y * 42317861L);
        value ^= value >>> 33;
        value *= 0xff51afd7ed558ccdL;
        return (int) (value >>> 60);
    }

    private static ResourceLocation biome(World world, int x, int z) {
        return world.getBiomeProvider().getBiome(new BlockPos(x, 0, z)).getRegistryName();
    }

    private static final class Templates {
        private static final Building CHURCH = new Building(GctAdditionsStructureTemplates.CHURCH, Rotation.CLOCKWISE_180, 8, 2);
        private static final Building STORAGE = new Building(GctAdditionsStructureTemplates.STORAGE, Rotation.NONE, 9, 7);
        private static final Building FARMHOUSE = new Building(GctAdditionsStructureTemplates.FARMHOUSE, Rotation.CLOCKWISE_90, 4, 4);
        private static final Building WEST_HOUSE = new Building(GctAdditionsStructureTemplates.FARMHOUSE, Rotation.NONE, 4, 4);
        private static final Building EAST_HOUSE = new Building(GctAdditionsStructureTemplates.FARMHOUSE, Rotation.CLOCKWISE_180, 4, 4);
        private static final Building BLACKSMITH = new Building(GctAdditionsStructureTemplates.BLACKSMITH, Rotation.CLOCKWISE_180, 8, 7);
    }

    private static final class Building {
        final List<Template.BlockInfo> blocks;
        final int width;
        final int depth;
        final BlockPos chest;

        Building(StructureTemplateId id, Rotation rotation, int chestX, int chestZ) {
            PlacementSettings settings = new PlacementSettings().setRotation(rotation);
            String path = "/assets/" + Tags.MOD_ID + "/structures/" + id.getName() + ".nbt";
            try (InputStream input = WarpedRuinStructures.class.getResourceAsStream(path)) {
                if (input == null) {
                    throw new IOException("Missing " + path);
                }
                NBTTagCompound nbt = CompressedStreamTools.readCompressed(input);
                NBTTagList size = nbt.getTagList("size", 3);
                BlockPos corner = Template.transformedBlockPos(settings, new BlockPos(size.getIntAt(0) - 1, 0,
                        size.getIntAt(2) - 1));
                BlockPos shift = new BlockPos(-Math.min(0, corner.getX()), 0, -Math.min(0, corner.getZ()));
                width = Math.abs(corner.getX()) + 1;
                depth = Math.abs(corner.getZ()) + 1;
                chest = Template.transformedBlockPos(settings, new BlockPos(chestX, 1, chestZ)).add(shift);
                NBTTagList rawPalette = nbt.getTagList("palette", 10);
                IBlockState[] palette = new IBlockState[rawPalette.tagCount()];
                for (int i = 0; i < palette.length; i++) {
                    palette[i] = ruinedState(rawPalette.getCompoundTagAt(i)).withRotation(rotation);
                }
                NBTTagList rawBlocks = nbt.getTagList("blocks", 10);
                blocks = new ArrayList<>(rawBlocks.tagCount());
                for (int i = 0; i < rawBlocks.tagCount(); i++) {
                    NBTTagCompound block = rawBlocks.getCompoundTagAt(i);
                    NBTTagList coords = block.getTagList("pos", 3);
                    BlockPos pos = new BlockPos(coords.getIntAt(0), coords.getIntAt(1), coords.getIntAt(2));
                    IBlockState state = palette[block.getInteger("state")];
                    blocks.add(new Template.BlockInfo(Template.transformedBlockPos(settings, pos).add(shift), state, null));
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot load ruin template " + id.getName(), e);
            }
        }
    }

    private static IBlockState ruinedState(NBTTagCompound state) {
        ResourceLocation id = new ResourceLocation(state.getString("Name"));
        String path = id.getPath();
        NBTTagCompound properties = state.getCompoundTag("Properties");
        // Translate masonry before resolving optional-mod blocks so absent dependencies
        // still produce the dimension's own building palette.
        if (path.contains("stairs")) {
            return withProperties(WarpedRuinMasonry.RIFT.stairs.getDefaultState(), properties);
        }
        if (path.contains("slab")) {
            Block slab = path.contains("double") ? WarpedRuinMasonry.RIFT.doubleSlab : WarpedRuinMasonry.RIFT.slab;
            IBlockState result = slab.getDefaultState();
            if (slab == WarpedRuinMasonry.RIFT.slab && "top".equals(properties.getString("half"))) {
                result = result.withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP);
            }
            return result;
        }
        if (path.endsWith("_wall") || path.contains("fence") && !path.contains("gate")) {
            return WarpedRuinMasonry.RIFT.wall.getDefaultState();
        }
        if (path.contains("pillar") || path.equals("quartz_block") && "lines".equals(properties.getString("variant"))) {
            return withProperties(WarpedRuinMasonry.WARPED.pillar.getDefaultState(), properties);
        }
        if (path.contains("chiseled") || "chiseled".equals(properties.getString("variant"))) {
            return CHISELED;
        }
        if (path.contains("cracked") || "cracked".equals(properties.getString("variant"))) {
            return CRACKED;
        }
        if (path.contains("mossy") || "mossy".equals(properties.getString("variant"))) {
            return MOTTLED;
        }
        if (path.equals("cobblestone") || path.equals("stone") || path.equals("omotholstone")) {
            return WarpedRuinMasonry.RIFT.bricks.getDefaultState();
        }
        if (path.contains("brick") || path.equals("quartz_block") || path.equals("sandstone")
                || path.equals("red_sandstone") || path.equals("stonebrick")) {
            return MASONRY;
        }
        if ("minecraft".equals(id.getNamespace())) {
            Block block = Block.REGISTRY.getObject(id);
            return block.hasTileEntity(block.getDefaultState()) ? AIR : NBTUtil.readBlockState(state);
        }
        if (path.equals("crate")) {
            return Blocks.PLANKS.getDefaultState();
        }
        return AIR;
    }

    private static IBlockState withProperties(IBlockState target, NBTTagCompound properties) {
        for (IProperty<?> property : target.getPropertyKeys()) {
            if (properties.hasKey(property.getName(), 8)) {
                target = withProperty(target, property, properties.getString(property.getName()));
            }
        }
        return target;
    }

    private static <T extends Comparable<T>> IBlockState withProperty(IBlockState target, IProperty<T> property, String value) {
        Optional<T> parsed = property.parseValue(value);
        return parsed.isPresent() ? target.withProperty(property, parsed.get()) : target;
    }

    private static final class Plot {
        final Building building;
        final BlockPos origin;
        final int pathX;
        final int pathZ;

        Plot(Building building, BlockPos origin, int pathX, int pathZ) {
            this.building = building;
            this.origin = origin;
            this.pathX = pathX;
            this.pathZ = pathZ;
        }
    }

    private static final class Piece {
        final int x;
        final int z;
        final ChunkPrimer primer;
        final IntBinaryOperator surface;
        final Map<BlockPos, ResourceLocation> tiles = new HashMap<>();

        Piece(int chunkX, int chunkZ, ChunkPrimer primer, IntBinaryOperator surface) {
            this.x = chunkX * 16;
            this.z = chunkZ * 16;
            this.primer = primer;
            this.surface = surface;
        }

        boolean contains(int x, int z) {
            return x >= this.x && x < this.x + 16 && z >= this.z && z < this.z + 16;
        }

        IBlockState state(int x, int y, int z) {
            return primer.getBlockState(x - this.x, y, z - this.z);
        }

        void set(int x, int y, int z, IBlockState state) {
            primer.setBlockState(x - this.x, y, z - this.z, state);
        }

        void support(int x, int y, int z) {
            while (y > 0 && state(x, y, z) == AIR) {
                set(x, y--, z, BlockWarprack.block.getDefaultState());
            }
        }
    }
}
