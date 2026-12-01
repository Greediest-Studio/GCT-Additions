package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.BlockPolarisiteDark;
import com.shiver.gct_additions.common.blocks.BlockStarGrass;
import com.shiver.gct_additions.common.blocks.BlockStarSoil;
import com.shiver.gct_additions.common.blocks.GctAdditionsStarlandWood.Species;
import com.shiver.gct_additions.common.entity.starland.StarlandEntities;
import com.shiver.gct_additions.common.world.biome.StarlandBiomes;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.IntBinaryOperator;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.storage.loot.LootTableList;

public final class StarlandStructures {
    private static final ResourceLocation TREASURE = new ResourceLocation(Tags.MOD_ID, "chests/starland");

    private StarlandStructures() {}

    public static void registerLoot() {
        LootTableList.register(TREASURE);
    }

    public static Map<BlockPos, ResourceLocation> generateTerrain(World world, int chunkX, int chunkZ,
            ChunkPrimer primer, IntBinaryOperator centerSurface) {
        Piece piece = new Piece(chunkX * 16, chunkZ * 16, primer);
        generate(world, chunkX, chunkZ, 16, 2, 8593553L, (x, z, random) -> {
            if (!hasBiome(world, x, z, StarlandBiomes.STAR_CLUSTER_WOODLAND, 7)) {
                return;
            }
            int y = centerSurface.applyAsInt(x >> 4, z >> 4) + 1;
            if (y > 0 && y <= 99) {
                giantTree(piece, x, y, z);
            }
        });
        generate(world, chunkX, chunkZ, 7, 1, 5631791L, (x, z, random) -> {
            Biome biome = biome(world, x, z);
            if (biome == StarlandBiomes.STARLIT_WOODLAND || biome == StarlandBiomes.STAR_CLUSTER_WOODLAND) {
                int y = centerSurface.applyAsInt(x >> 4, z >> 4) + 1;
                if (y > 0 && y < 229) {
                    treeHouse(piece, x, y, z);
                }
            }
        });
        generate(world, chunkX, chunkZ, 3, 1, 2311163L, (x, z, random) -> {
            if (biome(world, x, z) != StarlandBiomes.FLOATING_ISLAND_DESERT) {
                return;
            }
            int radius = 5 + random.nextInt(8);
            int y = Math.max(133 + random.nextInt(67), centerSurface.applyAsInt(x >> 4, z >> 4) + 34);
            if (y < 236 && y >= 0) {
                island(piece, x, y, z, radius, random.nextLong());
            }
        });
        return piece.tiles;
    }

    private static boolean hasBiome(World world, int x, int z, Biome expected, int radius) {
        return biome(world, x, z) == expected && biome(world, x - radius, z) == expected
                && biome(world, x + radius, z) == expected && biome(world, x, z - radius) == expected
                && biome(world, x, z + radius) == expected;
    }

    private static Biome biome(World world, int x, int z) {
        return world.getBiomeProvider().getBiome(new BlockPos(x, 0, z));
    }

    private interface Placement {
        void generate(int x, int z, Random random);
    }

    private static void generate(World world, int chunkX, int chunkZ, int spacing, int reach, long salt,
            Placement placement) {
        for (int rz = Math.floorDiv(chunkZ - reach, spacing); rz <= Math.floorDiv(chunkZ + reach, spacing); rz++) {
            for (int rx = Math.floorDiv(chunkX - reach, spacing); rx <= Math.floorDiv(chunkX + reach, spacing); rx++) {
                Random random = new Random(world.getSeed() + rx * 341873128712L + rz * 132897987541L + salt);
                int cx = rx * spacing + random.nextInt(spacing);
                int cz = rz * spacing + random.nextInt(spacing);
                if (Math.abs(cx - chunkX) <= reach && Math.abs(cz - chunkZ) <= reach) {
                    placement.generate(cx * 16 + 8, cz * 16 + 8, random);
                }
            }
        }
    }

    private static void giantTree(Piece piece, int x, int y, int z) {
        IBlockState log = Species.ASTRIPE.log.getDefaultState();
        IBlockState plank = Species.ASTRIPE.plank.getDefaultState();
        IBlockState leaves = Species.ASTRIPE.leaves.getDefaultState();
        for (int dy = -9; dy <= 146; dy++) {
            int bendX = Math.round(5 * (float) Math.sin(Math.max(0, dy) / 35.0));
            int bendZ = Math.round(5 * (float) Math.sin(Math.max(0, dy) / 27.0));
            int radius = dy <= 3 ? 11 : Math.max(3, 9 - dy / 22);
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int distance = dx * dx + dz * dz;
                    if (distance <= radius * radius) {
                        piece.set(x + bendX + dx, y + dy, z + bendZ + dz, log);
                    }
                }
            }
        }
        for (int direction = 0; direction < 8; direction++) {
            double angle = direction * Math.PI / 4;
            int branchY = 112 + direction * 4;
            int bx = x + Math.round(5 * (float) Math.sin(branchY / 35.0));
            int bz = z + Math.round(5 * (float) Math.sin(branchY / 27.0));
            for (int step = 0; step <= 13; step++) {
                int dx = (int) Math.round(Math.cos(angle) * step);
                int dz = (int) Math.round(Math.sin(angle) * step);
                piece.blob(bx + dx, y + branchY + step / 2, bz + dz, 2, 2, log, false);
            }
            piece.blob(bx + (int) Math.round(Math.cos(angle) * 13), y + branchY + 7,
                    bz + (int) Math.round(Math.sin(angle) * 13), 11, 5, leaves, true);
        }
        piece.blob(x - 4, y + 146, z - 4, 14, 7, leaves, true);
        for (int dy = 0; dy <= 8; dy++) {
            for (int dz = -6; dz <= 11; dz++) {
                for (int dx = -6; dx <= 6; dx++) {
                    boolean room = dx * dx + dz * dz <= 36;
                    boolean entrance = Math.abs(dx) <= 1 && dz >= 0 && dy <= 4;
                    if (room || entrance) {
                        piece.set(x + dx, y + dy, z + dz, dy == 0 ? plank : Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
        piece.tile(x, y + 1, z - 4, TREASURE);
        piece.tile(x - 4, y + 1, z, StarlandEntities.GUARDIAN_ID);
        piece.tile(x + 4, y + 1, z, StarlandEntities.GUARDIAN_ID);
    }

    private static void treeHouse(Piece piece, int x, int y, int z) {
        IBlockState log = Species.ASTRIPE.log.getDefaultState();
        IBlockState plank = Species.ASTRIPE.plank.getDefaultState();
        IBlockState leaves = Species.ASTRIPE.leaves.getDefaultState();
        for (int dy = -4; dy <= 17; dy++) {
            piece.set(x, y + dy, z, log);
            piece.set(x + 1, y + dy, z, log);
        }
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx = -4; dx <= 4; dx++) {
                if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                    continue;
                }
                piece.set(x + dx, y + 9, z + dz, plank);
                piece.set(x + dx, y + 14, z + dz, plank);
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4) {
                    for (int dy = 10; dy <= 13; dy++) {
                        boolean door = dz == 4 && dx == 0 && dy < 12;
                        boolean window = dy == 12 && (dx == 0 || dz == 0);
                        if (!door && !window) {
                            piece.set(x + dx, y + dy, z + dz, plank);
                        }
                    }
                }
            }
        }
        piece.blob(x, y + 17, z, 6, 3, leaves, true);
        for (int dy = 0; dy <= 11; dy++) {
            piece.set(x, y + dy, z + 1, Blocks.LADDER.getDefaultState()
                    .withProperty(BlockLadder.FACING, EnumFacing.SOUTH));
        }
        piece.tile(x + 2, y + 10, z - 2, StarlandEntities.WIZARD_ID);
    }

    private static void island(Piece piece, int x, int y, int z, int radius, long seed) {
        Random random = new Random(seed);
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                double edge = (dx * dx + dz * dz) / (double) (radius * radius) + random.nextDouble() * 0.13;
                if (edge >= 1) {
                    continue;
                }
                int height = y + (int) Math.round(Math.sin(dx * 0.53) + Math.cos(dz * 0.47));
                int depth = Math.max(3, (int) ((1 - edge) * radius * 1.15));
                for (int dy = depth; dy >= 0; dy--) {
                    IBlockState state = dy == 0 ? BlockStarGrass.block.getDefaultState() : dy <= 2
                            ? BlockStarSoil.block.getDefaultState() : BlockPolarisiteDark.block.getDefaultState();
                    piece.set(x + dx, height - dy, z + dz, state);
                }
            }
        }
        if (radius >= 10 && random.nextInt(3) != 0) {
            piece.tile(x, y + 2, z, TREASURE);
            piece.tile(x - 2, y + 1, z, StarlandEntities.GUARDIAN_ID);
        }
    }

    public static void configureTiles(Chunk chunk, Map<BlockPos, ResourceLocation> tiles) {
        for (Map.Entry<BlockPos, ResourceLocation> entry : tiles.entrySet()) {
            BlockPos pos = entry.getKey();
            ResourceLocation id = entry.getValue();
            if (id.equals(TREASURE)) {
                TileEntityChest chest = new TileEntityChest();
                chest.setLootTable(id, pos.toLong() ^ chunk.getWorld().getSeed());
                chunk.addTileEntity(pos, chest);
            } else {
                TileEntityMobSpawner spawner = new TileEntityMobSpawner();
                spawner.getSpawnerBaseLogic().setEntityId(id);
                chunk.addTileEntity(pos, spawner);
            }
        }
    }

    private static final class Piece {
        private final int x;
        private final int z;
        private final ChunkPrimer primer;
        private final Map<BlockPos, ResourceLocation> tiles = new HashMap<>();

        Piece(int x, int z, ChunkPrimer primer) {
            this.x = x;
            this.z = z;
            this.primer = primer;
        }

        void set(int wx, int y, int wz, IBlockState state) {
            if (within(wx, y, wz)) {
                primer.setBlockState(wx - x, y, wz - z, state);
            }
        }

        void tile(int wx, int y, int wz, ResourceLocation id) {
            if (within(wx, y, wz)) {
                set(wx, y, wz, (id.equals(TREASURE) ? Blocks.CHEST : Blocks.MOB_SPAWNER).getDefaultState());
                tiles.put(new BlockPos(wx, y, wz), id);
            }
        }

        boolean within(int wx, int y, int wz) {
            return wx >= x && wx < x + 16 && wz >= z && wz < z + 16 && y >= 0 && y < 256;
        }

        void blob(int cx, int cy, int cz, int width, int height, IBlockState state, boolean airOnly) {
            for (int wx = Math.max(x, cx - width); wx <= Math.min(x + 15, cx + width); wx++) {
                for (int wz = Math.max(z, cz - width); wz <= Math.min(z + 15, cz + width); wz++) {
                    int dx = wx - cx;
                    int dz = wz - cz;
                    for (int dy = -height; dy <= height; dy++) {
                        int wy = cy + dy;
                        if (within(wx, wy, wz) && (dx * dx + dz * dz) / (double) (width * width)
                                + dy * dy / (double) (height * height) <= 1
                                && (!airOnly || primer.getBlockState(wx - x, wy, wz - z).getBlock() == Blocks.AIR)) {
                            set(wx, wy, wz, state);
                        }
                    }
                }
            }
        }
    }
}
