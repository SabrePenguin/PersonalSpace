package me.eigenraven.personalspace.world;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import mcp.MethodsReturnNonnullByDefault;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

import com.github.bsideup.jabel.Desugar;

import me.eigenraven.personalspace.PersonalSpaceMod;
import me.eigenraven.personalspace.config.Config;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PersonalChunkProvider implements IChunkGenerator {

    private final PersonalWorldProvider world;
    private final long seed;
    private final Random random;
    private final WorldGenTrees treeGen = new WorldGenTrees(false, 4, Blocks.LOG.getDefaultState(), Blocks.LEAVES.getDefaultState(), false);
    private String savedBiomeName = null;
    private int savedBiomeId = -1;

    public PersonalChunkProvider(PersonalWorldProvider world, long seed) {
        this.world = world;
        this.seed = seed;
        this.random = new Random(seed);
        if (Config.debugLogging) {
            PersonalSpaceMod.LOG.info("PersonalChunkProvider created for world {}", world.getDimension(), new Throwable());
        }
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        Chunk chunk = new Chunk(this.world.getWorld(), chunkX, chunkZ);
        chunk.setModified(true);

        List<FlatLayerInfo> layers = world.getConfig().getLayers();
        int y = 0;
        int worldHeight = world.getHeight();
        for (FlatLayerInfo info : layers) {
            IBlockState state = info.getLayerMaterial();
            Block block = state.getBlock();
            if (block == Blocks.AIR) {
                y += info.getLayerCount();
                continue;
            }
            for (; y < info.getMinY() + info.getLayerCount() && y < worldHeight; ++y) {
                int yChunk = y >> 4;
                ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[yChunk];
                if (ebs == Chunk.NULL_BLOCK_STORAGE) {
                    ebs = new ExtendedBlockStorage(y & ~15, true);
                    chunk.getBlockStorageArray()[yChunk] = ebs;
                }
                for (int z = 0; z < 16; ++z) {
                    for (int x = 0; x < 16; ++x) {
                        ebs.set(x, y & 15, z, state);
                    }
                }
            }
            if (y >= worldHeight) {
                break;
            }
        }

        DimensionConfig cfg = world.getConfig();

        int groundLevel = cfg.getGroundLevel() - 1;
        if (groundLevel >= 0 && groundLevel < worldHeight) {
            int bYChunk = groundLevel >> 4;

            int intervalX = MathHelper.clamp(cfg.getBoundaryChunkIntervalX(), 0, 20);
            int intervalZ = MathHelper.clamp(cfg.getBoundaryChunkIntervalZ(), 0, 20);

            int gapWidth = MathHelper.clamp(cfg.getGapWidth(), 0, 5);
            int periodX = intervalX + gapWidth;
            int periodZ = intervalZ + gapWidth;
            boolean isGapChunkX = gapWidth > 0 && intervalX > 0 && mod(chunkX, periodX) >= intervalX;
            boolean isGapChunkZ = gapWidth > 0 && intervalZ > 0 && mod(chunkZ, periodZ) >= intervalZ;

            if (isGapChunkX || isGapChunkZ) {
                generateGapInChunk(
                        chunk,
                        chunkX,
                        chunkZ,
                        groundLevel,
                        bYChunk,
                        cfg,
                        isGapChunkX,
                        isGapChunkZ,
                        periodX,
                        periodZ,
                        gapWidth,
                        intervalX,
                        intervalZ);
            }

            boolean isBoundaryX, prevBoundaryX, isBoundaryZ, prevBoundaryZ;
            if (gapWidth > 0) {
                // isBoundaryX: draw at localX=0 → first area chunk after gap (mod == 0)
                isBoundaryX = intervalX > 0 && mod(chunkX, periodX) == 0;
                // prevBoundaryX: draw at localX=15 → last area chunk before gap (mod == interval-1)
                prevBoundaryX = intervalX > 0 && mod(chunkX, periodX) == intervalX - 1;
                isBoundaryZ = intervalZ > 0 && mod(chunkZ, periodZ) == 0;
                prevBoundaryZ = intervalZ > 0 && mod(chunkZ, periodZ) == intervalZ - 1;
            } else {
                isBoundaryX = intervalX > 0 && mod(chunkX, intervalX) == 0;
                isBoundaryZ = intervalZ > 0 && mod(chunkZ, intervalZ) == 0;
                prevBoundaryX = intervalX > 0 && mod(chunkX + 1, intervalX) == 0;
                prevBoundaryZ = intervalZ > 0 && mod(chunkZ + 1, intervalZ) == 0;
            }

            Block boundaryBlockA = cfg.getBoundaryBlockAResolved();
            int boundaryMetaA = cfg.getBoundaryMetaA();
            @SuppressWarnings("deprecation")
            IBlockState stateA = boundaryBlockA != null ? boundaryBlockA.getStateFromMeta(boundaryMetaA) : Blocks.AIR.getDefaultState();
            Block boundaryBlockB = cfg.getBoundaryBlockBResolved();
            int boundaryMetaB = cfg.getBoundaryMetaB();
            @SuppressWarnings("deprecation")
            IBlockState stateB = boundaryBlockB != null ? boundaryBlockB.getStateFromMeta(boundaryMetaB) : Blocks.AIR.getDefaultState();

            boolean hasA = boundaryBlockA != null && boundaryBlockA != Blocks.AIR;
            boolean hasB = boundaryBlockB != null && boundaryBlockB != Blocks.AIR;

            boolean canDrawBoundary = hasA || hasB;

            if (canDrawBoundary && !isGapChunkX
                    && !isGapChunkZ
                    && (isBoundaryX || prevBoundaryX || isBoundaryZ || prevBoundaryZ)) {
                ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[bYChunk];
                if (ebs == null) {
                    ebs = new ExtendedBlockStorage(groundLevel & ~15, true);
                    chunk.getBlockStorageArray()[bYChunk] = ebs;
                }

                for (int localZ = 0; localZ < 16; localZ++) {
                    if (isBoundaryX) {
                        int localX = 0;
                        int worldX = (chunkX << 4) + localX;
                        int worldZ = (chunkZ << 4) + localZ;
                        IBlockState state = getBlock(worldX, worldZ, stateA, stateB);
                        if (state.getBlock() != Blocks.AIR) {
                            ebs.set(localX, groundLevel & 15, localZ, state);
                        }
                    }

                    if (prevBoundaryX) {
                        int localX = 15;
                        int worldX = (chunkX << 4) + localX;
                        int worldZ = (chunkZ << 4) + localZ;
                        IBlockState state = getBlock(worldX, worldZ, stateA, stateB);
                        if (state.getBlock() != Blocks.AIR) {
                            ebs.set(localX, groundLevel & 15, localZ, state);
                        }
                    }
                }

                for (int localX = 0; localX < 16; localX++) {
                    if (isBoundaryZ) {
                        int localZ = 0;
                        int worldX = (chunkX << 4) + localX;
                        int worldZ = (chunkZ << 4) + localZ;
                        IBlockState state = getBlock(worldX, worldZ, stateA, stateB);
                        if (state.getBlock() != Blocks.AIR) {
                            ebs.set(localX, groundLevel & 15, localZ, state);
                        }
                    }

                    if (prevBoundaryZ) {
                        int localZ = 15;
                        int worldX = (chunkX << 4) + localX;
                        int worldZ = (chunkZ << 4) + localZ;
                        IBlockState state = getBlock(worldX, worldZ, stateA, stateB);
                        if (state.getBlock() != Blocks.AIR) {
                            ebs.set(localX, groundLevel & 15, localZ, state);
                        }
                    }
                }
            }

            // --- Center block generation ---
            if (cfg.isCenterEnabled() && intervalX > 0 && intervalZ > 0) {
                Block centerBlock = cfg.getCenterBlockResolved();
                if (centerBlock != null && centerBlock != Blocks.AIR) {
                    @SuppressWarnings("deprecation")
                    IBlockState centerState = centerBlock.getStateFromMeta(cfg.getCenterMeta());
                    DimensionConfig.CenterDirection dir = cfg.getCenterDirection();
                    int dirOffX = (dir == DimensionConfig.CenterDirection.SW
                            || dir == DimensionConfig.CenterDirection.NW) ? -1 : 0;
                    int dirOffZ = (dir == DimensionConfig.CenterDirection.NE
                            || dir == DimensionConfig.CenterDirection.NW) ? -1 : 0;
                    int centerLocalX = intervalX * 8 + dirOffX;
                    int centerLocalZ = intervalZ * 8 + dirOffZ;

                    int modCX = mod(chunkX, periodX);
                    int modCZ = mod(chunkZ, periodZ);

                    if (modCX < intervalX && modCZ < intervalZ) {
                        int blockStartX = modCX * 16;
                        int blockStartZ = modCZ * 16;
                        if (centerLocalX >= blockStartX && centerLocalX < blockStartX + 16
                                && centerLocalZ >= blockStartZ
                                && centerLocalZ < blockStartZ + 16) {
                            int lx = centerLocalX - blockStartX;
                            int lz = centerLocalZ - blockStartZ;
                            ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[bYChunk];
                            if (ebs == null) {
                                ebs = new ExtendedBlockStorage(groundLevel & ~15, true);
                                chunk.getBlockStorageArray()[bYChunk] = ebs;
                            }
                            ebs.set(lx, groundLevel & 15, lz, centerState);
                        }
                    }
                }
            }
        }

        if (chunkX == 0 && chunkZ == 0) {
            int platformLevel = this.world.getAverageGroundLevel();
            int yChunk = platformLevel >> 4;
            ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[yChunk];
            if (ebs == null) {
                ebs = new ExtendedBlockStorage(platformLevel & ~15, true);
                chunk.getBlockStorageArray()[yChunk] = ebs;
            }
            for (int z = 4; z < 13; z++) {
                for (int x = 4; x < 13; x++) {
                    ebs.set(x, platformLevel & 15, z, Blocks.DOUBLE_STONE_SLAB.getDefaultState());
                }
            }
        }

        if (savedBiomeId < 0 || !Objects.equals(savedBiomeName, world.getConfig().getBiomeId())) {
            savedBiomeName = world.getConfig().getBiomeId();
            savedBiomeId = world.getConfig().getRawBiomeId();
        }

        Arrays.fill(chunk.getBiomeArray(), (byte) savedBiomeId);
        chunk.generateSkylightMap();

        return chunk;
    }

    @Desugar
    private record StripeBlock(Block block, int meta) {}

    private IBlockState getBlock(int x, int z, IBlockState blockA, IBlockState blockB) {
        boolean useA = ((x + z) & 1) == 0;
        if (useA) {
            if (blockA.getBlock() != Blocks.AIR)
                return blockA;
            if (blockB.getBlock() != Blocks.AIR)
                return blockB;
        } else {
            if (blockB.getBlock() != Blocks.AIR)
                return blockB;
            if (blockA.getBlock() != Blocks.AIR)
                return blockA;
        }
        return Blocks.AIR.getDefaultState();
    }

    private int mod(int a, int b) {
        int m = a % b;
        return m < 0 ? m + b : m;
    }

    private void generateGapInChunk(Chunk chunk, int chunkX, int chunkZ, int groundLevel, int bYChunk,
            DimensionConfig cfg, boolean isGapX, boolean isGapZ, int periodX, int periodZ, int gapWidth, int intervalX,
            int intervalZ) {
        ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[bYChunk];
        if (ebs == null) {
            ebs = new ExtendedBlockStorage(groundLevel & ~15, true);
            chunk.getBlockStorageArray()[bYChunk] = ebs;
        }

        DimensionConfig.GapPreset preset = cfg.getGapPreset();
        Block gapBlockA = cfg.getGapBlockAResolved();
        int gapMetaA = cfg.getGapMetaA();
        @SuppressWarnings("deprecation")
        IBlockState gapStateA = gapBlockA != null ? gapBlockA.getStateFromMeta(gapMetaA) : Blocks.AIR.getDefaultState();
        Block gapBlockB = cfg.getGapBlockBResolved();
        int gapMetaB = cfg.getGapMetaB();
        @SuppressWarnings("deprecation")
        IBlockState gapStateB = gapBlockB != null ? gapBlockB.getStateFromMeta(gapMetaB) : Blocks.AIR.getDefaultState();
        Block gapBlockC = cfg.getGapBlockCResolved();
        int gapMetaC = cfg.getGapMetaC();
        @SuppressWarnings("deprecation")
        IBlockState gapStateC = gapBlockC != null ? gapBlockC.getStateFromMeta(gapMetaC) : Blocks.AIR.getDefaultState();

        if (gapBlockA == null || gapBlockA == Blocks.AIR) return;

        int gapWidthBlocks = gapWidth * 16;
        int yLocal = groundLevel & 15;

        for (int localZ = 0; localZ < 16; localZ++) {
            for (int localX = 0; localX < 16; localX++) {
                int worldX = (chunkX << 4) + localX;
                int worldZ = (chunkZ << 4) + localZ;

                IBlockState state = gapStateA;

                if (preset == DimensionConfig.GapPreset.ROAD) {
                    boolean isIntersection = isGapX && isGapZ;
                    boolean hasStripe = gapBlockB != null && gapBlockB != Blocks.AIR;
                    if (isIntersection) {
                        // At intersection: draw corner blocks where both edges meet
                        if (hasStripe) {
                            int gapOffsetX = mod(chunkX, periodX) - intervalX;
                            int offsetX = gapOffsetX * 16 + localX;
                            int gapOffsetZ = mod(chunkZ, periodZ) - intervalZ;
                            int offsetZ = gapOffsetZ * 16 + localZ;
                            boolean onEdgeX = offsetX == 0 || offsetX == gapWidthBlocks - 1;
                            boolean onEdgeZ = offsetZ == 0 || offsetZ == gapWidthBlocks - 1;
                            if (onEdgeX && onEdgeZ) {
                                state = gapStateB;
                            }
                        }
                    } else {
                        if (isGapX && periodX > 0) {
                            int gapChunkOffset = mod(chunkX, periodX) - intervalX;
                            int offsetInGap = gapChunkOffset * 16 + localX;
                            state = getRoadBlock(offsetInGap, worldZ, gapWidthBlocks, gapStateA, gapStateB, gapStateC);
                        } else if (isGapZ && periodZ > 0) {
                            int gapChunkOffset = mod(chunkZ, periodZ) - intervalZ;
                            int offsetInGap = gapChunkOffset * 16 + localZ;
                            state = getRoadBlock(offsetInGap, worldX, gapWidthBlocks, gapStateA, gapStateB, gapStateC);
                        }
                    }
                }

                if (state.getBlock() != Blocks.AIR) {
                    ebs.set(localX, yLocal, localZ, state);
                }
            }
        }
    }

    private IBlockState getRoadBlock(int offsetInGap, int alongRoad, int gapWidthBlocks,
                                     IBlockState blockA, IBlockState blockB, IBlockState blockC) {
        boolean hasStripe = blockB.getBlock() != Blocks.AIR;
        boolean hasDash = blockC.getBlock() != Blocks.AIR;
        if (hasStripe && (offsetInGap == 0 || offsetInGap == gapWidthBlocks - 1)) {
            return blockB;
        }
        if (hasDash && gapWidthBlocks >= 4) {
            int center = gapWidthBlocks / 2;
            if ((offsetInGap == center || offsetInGap == center - 1) && mod(alongRoad + 2, 8) < 4) {
                return blockC;
            }
        }
        return blockA;
    }

    @Override
    public void populate(int chunkX, int chunkZ) {
        Biome biome = this.world.getWorld().getBiome(new BlockPos(chunkX * 16 + 16, 0, chunkZ * 16 + 16));
        this.random.setSeed(this.seed);
        long i1 = this.random.nextLong() / 2L * 2L + 1L;
        long j1 = this.random.nextLong() / 2L * 2L + 1L;
        this.random.setSeed((long) chunkX * i1 + (long) chunkZ * j1 ^ this.seed);
        if (this.world.getConfig().isGeneratingVegetation()) {
            biome.decorate(this.world.getWorld(), this.random, new BlockPos(chunkX * 16, 0, chunkZ * 16));
        }
        if (this.world.getConfig().isGeneratingTrees() && TerrainGen.decorate(
                world.getWorld(),
                random,
                new ChunkPos(chunkX * 16, chunkZ * 16),
                DecorateBiomeEvent.Decorate.EventType.TREE)) {
            int x = chunkX * 16 + random.nextInt(16) + 8;
            int z = chunkZ * 16 + random.nextInt(16) + 8;
            int y = this.world.getWorld().getHeight(x, z);
            WorldGenAbstractTree worldgenabstracttree = Biomes.PLAINS.getRandomTreeFeature(random);
            // TODO: Potential issue
            worldgenabstracttree.generate(world.getWorld(), random, new BlockPos(x, y, z));
        }
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        return List.of();
    }

    @Override
    public boolean generateStructures(Chunk chunkIn, int x, int z) {
        return false;
    }

    @Override
    public @Nullable BlockPos getNearestStructurePos(World worldIn, String structureName, BlockPos position, boolean findUnexplored) {
        return null;
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z) {}

    @Override
    public boolean isInsideStructure(World worldIn, String structureName, BlockPos pos) {
        return false;
    }
}
