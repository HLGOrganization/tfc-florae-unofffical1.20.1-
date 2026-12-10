package tfcflorae.world.feature;

import java.util.HashMap;
import java.util.Map;
import com.mojang.serialization.Codec;

import net.dries007.tfc.common.blocks.GroundcoverBlock;
import net.dries007.tfc.common.fluids.FluidHelpers;
import net.dries007.tfc.util.EnvironmentHelpers;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.world.ChunkHeightFiller;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.dries007.tfc.world.chunkdata.ChunkDataProvider;
import net.dries007.tfc.world.surface.SoilSurfaceState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.FluidState;
import tfcflorae.Config;
import tfcflorae.common.blocks.TFCFBlocks;
import tfcflorae.common.blocks.soil.Colors;
import tfcflorae.common.blocks.soil.SandLayerBlock;
import tfcflorae.util.TFCFHelpers;

/**
 * 沙层地物（1.18.2 {@code tfcflorae:sand_layer} 的 1:1 移植）。
 * <p>
 * 与 {@link GravelLayerFeature} 同构，区别只有：
 * 沙层颜色取自 {@link TFCFHelpers#getSandColorTFCF}（最近方块的地图色，或配置开启时取脚下方块），
 * 且只有 {@code sandLayerHeight > 0} 才放置（砾石层多一条 {@code y < 64 && > 2}）。
 * 1.18 没有的「水下整列跳过」守卫在这里同样生效（判据与理由见 {@link GravelLayerFeature} 的类注释）。
 * 两处「看着像 bug」的地方同样**刻意保持原样**（见 {@link GravelLayerFeature} 的类注释）。
 * 4 方向循环只在**成功放置之后** {@code break}，等价性论证见 {@link GravelLayerFeature} 的类注释
 * （1.18 的两份副本逐行相同，这条性能改动也保持一致）。
 */
public class SandLayerFeature extends Feature<NoneFeatureConfiguration>
{
    public SandLayerFeature(Codec<NoneFeatureConfiguration> codec)
    {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context)
    {
        if (!Config.COMMON.enableSandLayers.get())
        {
            return false;
        }

        if (!(context.chunkGenerator() instanceof TFCChunkGenerator chunkGen))
        {
            return false;
        }

        final WorldGenLevel level = context.level();
        final BlockPos origin = context.origin();
        final RandomSource random = context.random();
        final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        // 每个 ChunkHeightFiller 只建一次（理由与等价性论证见 GravelLayerFeature#sandLayerHeight）；
        // origin 不保证 16 对齐（placement 首项是 minecraft:heightmap），16x16 最多跨 4 个区块，故按 ChunkPos 缓存。
        final Map<Long, ChunkHeightFiller> heightFillers = new HashMap<>(4);
        // 与砾石层共用同一套缓存（见 LayerGenSupport 类注释）：
        // heightmap 缓存按区块只 prime 一次，filler 单槽缓存让同一区块在 sand/gravel 之间只建一个 filler。
        final LayerGenSupport.HeightmapCache heightmaps = LayerGenSupport.heightmapCache(level);

        final long tPlace = LayerGenSupport.begin();
        boolean placedAny = false;
        for (int i = 0; i < 16; i++)
        {
            for (int j = 0; j < 16; j++)
            {
                final int x = origin.getX() + i;
                final int z = origin.getZ() + j;
                final long tHeight = LayerGenSupport.begin();
                final int y = LayerGenSupport.oceanFloorHeight(heightmaps, level, x, z);
                LayerGenSupport.addHeight(tHeight);
                mutablePos.set(x, y, z);

                if (y < 62 || level.getBlockState(mutablePos).getBlock() instanceof SandLayerBlock)
                {
                    continue;
                }

                // 新增守卫（1.18 没有），与砾石层完全同构：整格是流体的位置一律不生成。
                // 判据、位置、理由见 GravelLayerFeature#place 中的同名守卫 —— 为什么不是 y < 63、
                // 为什么用 level.getFluidState(pos)，那里写全了，这里不重复。
                final long tGuard = LayerGenSupport.begin();
                final FluidState fluidAt = level.getFluidState(mutablePos);
                final boolean isFluid = !fluidAt.isEmpty();
                LayerGenSupport.addGuard(tGuard);
                if (isFluid)
                {
                    continue;
                }

                final long tRock = LayerGenSupport.begin();
                final Colors sandColor = TFCFHelpers.getSandColorTFCF(level, mutablePos, Config.COMMON.toggleCheapSandColourCalculations.get());
                LayerGenSupport.addRock(tRock);
                BlockState sandLayer = TFCFBlocks.SAND_LAYERS.get(sandColor).get().defaultBlockState();

                for (Direction facing : Plane.HORIZONTAL)
                {
                    if (level.getBlockState(mutablePos.below()).isSolid()
                        && (level.isEmptyBlock(mutablePos.above())
                            || level.getBlockState(mutablePos.above()).liquid()
                            || isEmptyOrWater(level.getBlockState(mutablePos.above())))
                        && this.canReplace(level, mutablePos, random, sandLayer))
                    {
                        final boolean isBelowSeaLevel = y < 63;
                        final boolean shouldWaterLog = isBelowSeaLevel || level.getBlockState(mutablePos).liquid();
                        final boolean canPlaceInLiquidIfBelowSeaLevel = isBelowSeaLevel || !level.getBlockState(mutablePos).liquid();
                        final boolean hasSturdyFaceNearby = isBelowSeaLevel
                            || level.getBlockState(mutablePos.relative(facing).below())
                                .isFaceSturdy(level, mutablePos.relative(facing).below(), Direction.UP);

                        if (this.hasNearbySandOrIsDryEnough(level, mutablePos, random, false) && hasSturdyFaceNearby && canPlaceInLiquidIfBelowSeaLevel)
                        {
                            final long tLayerHeight = LayerGenSupport.begin();
                            final int layerHeight = sandLayerHeight(chunkGen, mutablePos, random, false, heightFillers);
                            LayerGenSupport.addLayerHeight(tLayerHeight);
                            if (layerHeight > 0)
                            {
                                sandLayer = FluidHelpers.fillWithFluid(sandLayer, level.getFluidState(mutablePos).getType());
                                SandLayerBlock.placeSandPileStatic(level, sandLayer, mutablePos, level.getBlockState(mutablePos), layerHeight, false, shouldWaterLog);
                                placedAny = true;
                                // 同砾石层：放置成功后原地已是 SandLayerBlock，后 3 次必在 canReplace 处短路
                                // （不放置、不消耗 RNG），故 break 不改变输出。论证见 GravelLayerFeature 类注释。
                                break;
                            }
                        }
                    }
                }
            }
        }

        LayerGenSupport.endPlace(tPlace);
        return placedAny;
    }

    /** 1.18.2 的 {@code DripstoneUtils.isEmptyOrWater} 在 1.20.1 已删除，本地复刻（见 {@link GravelLayerFeature}）。 */
    private static boolean isEmptyOrWater(BlockState state)
    {
        return state.isAir() || state.liquid();
    }

    /** 1.18 的逐层高度公式，未做任何改动（与 {@link GravelLayerFeature#sandLayerHeight} 逐行相同，1.18 就是两份副本）。 */
    public static int sandLayerHeight(TFCChunkGenerator chunkGen, BlockPos inputPos, RandomSource random, boolean isShort)
    {
        return sandLayerHeight(chunkGen, inputPos, random, isShort, null);
    }

    /**
     * 与 {@link GravelLayerFeature#sandLayerHeight(TFCChunkGenerator, BlockPos, RandomSource, boolean, Map)} 逐行相同：
     * {@code fillerCache} 只决定 filler 从哪儿来，公式与 RNG 消耗完全不变（等价性论证写在那边的注释里）。
     */
    public static int sandLayerHeight(TFCChunkGenerator chunkGen, BlockPos inputPos, RandomSource random, boolean isShort, Map<Long, ChunkHeightFiller> fillerCache)
    {
        final int y1 = inputPos.getY() - 1;
        final ChunkPos chunkPos = new ChunkPos(inputPos.getX(), inputPos.getZ());

        ChunkHeightFiller filler = fillerCache == null ? null : fillerCache.get(chunkPos.toLong());
        if (filler == null)
        {
            // 与砾石层共用 LayerGenSupport 的单槽缓存，理由与等价性见该类注释。
            filler = LayerGenSupport.heightFiller(chunkGen, chunkPos);
            if (fillerCache != null)
            {
                fillerCache.put(chunkPos.toLong(), filler);
            }
        }

        final double actualHeight = filler.sampleHeight(inputPos.getX(), inputPos.getZ());
        final double actualHeightToInt = Mth.floor(actualHeight);
        if (actualHeightToInt < (double) y1 && y1 > 62)
        {
            return 0;
        }

        final double adjustedSandLayerHeight = (actualHeight - actualHeightToInt) * 8.0 + random.nextGaussian() * 0.2F;
        final int layerHeight = isShort
            ? Mth.clamp(Mth.floor(Math.pow(0.75, -adjustedSandLayerHeight * 1.125) - 2.5), 0, 7)
            : Mth.clamp(Mth.floor(Math.pow(0.75, -adjustedSandLayerHeight * 1.1) - 1.0), 0, 7);

        return y1 > 62 ? layerHeight - 1 : layerHeight;
    }

    /**
     * 保留 1.18 的行为：循环体第一轮就 return，所以只看方向数组的第一个元素。
     * 与砾石层不同的是 picky 分支用 {@code BlockTags.SAND}（1.18 的 {@code BlockTags.f_13029_}）。
     */
    public boolean hasNearbySandOrIsDryEnough(WorldGenLevel level, BlockPos pos, RandomSource random, boolean isPicky)
    {
        final Direction[] directions = isPicky ? TFCFHelpers.DIRECTIONS_HORIZONTAL : TFCFHelpers.DIRECTIONS;
        for (Direction direction : directions)
        {
            final boolean isSandy = Helpers.isBlock(level.getBlockState(pos.relative(direction)).getBlock(), BlockTags.SAND);
            return isSandy || isSandy && this.properRainfall(level, pos, random);
        }
        return false;
    }

    public boolean canReplace(WorldGenLevel level, BlockPos pos, RandomSource random, BlockState sandLayer)
    {
        final BlockState state = level.getBlockState(pos);
        // 与砾石层相同：去掉两个未移植的 boulder 分支，`Material.WATER / LAVA` → `state.liquid()`。
        return SandLayerBlock.canPlaceSandPileStatic(level, pos, state, sandLayer)
            || FluidHelpers.isAirOrEmptyFluid(state)
            || EnvironmentHelpers.isWorldgenReplaceable(level, pos)
            || state.getBlock() instanceof GroundcoverBlock
            || state.liquid();
    }

    /** 1.18 的死代码（{@code place()} 不调用），照抄以免以后补上层逻辑时缺件。 */
    public boolean isSmallerThanNew(WorldGenLevel level, BlockPos pos, int height)
    {
        final BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SandLayerBlock && state.getValue(SandLayerBlock.LAYERS) >= height;
    }

    public boolean properRainfall(WorldGenLevel level, BlockPos pos, RandomSource random)
    {
        final ChunkDataProvider provider = ChunkDataProvider.get(level);
        final ChunkData data = provider.get(level, pos);
        final float rainfall = data.getRainfall(pos);
        // 1.18 的 Noise2D.noise(float, float) 返回 float；1.20.1 改成了 noise(double, double) → double，
        // 这里显式收窄回 float，保持与原式的精度一致。
        final float noise = (float) SoilSurfaceState.PATCH_NOISE.noise((float) pos.getX(), (float) pos.getZ());
        final float noiseGauss = noise + 2.0F * (float) random.nextGaussian();
        final float noiseRainfall = rainfall + 10.0F * (float) random.nextGaussian();
        return noiseRainfall <= 80.0F ? noiseRainfall <= 50.0F || noiseGauss > 0.2F : false;
    }

    /** 1.18 的死代码，照抄。 */
    public int maxHeightSmallerThanPrevious(WorldGenLevel level, BlockPos pos, Direction facing, int distance, int inputHeight, int maxHeight, int minHeight)
    {
        final BlockState state = level.getBlockState(pos.relative(facing));
        if (distance > 3)
        {
            return 1;
        }
        else if (distance > 0 && state.getBlock() instanceof SandLayerBlock && state.getValue(SandLayerBlock.LAYERS) >= inputHeight)
        {
            final int heightDifference = state.getValue(SandLayerBlock.LAYERS) - inputHeight;
            return Mth.clamp(inputHeight - (heightDifference + 1), minHeight, maxHeight);
        }
        else
        {
            return inputHeight;
        }
    }

    /** 1.18 的死代码，照抄。 */
    public BlockPos getNearestSandBlock(WorldGenLevel level, BlockPos sourcePos, int radius)
    {
        BlockPos closestPos = null;

        for (int x = sourcePos.getX() - radius; x < sourcePos.getX() + radius; x++)
        {
            for (int z = sourcePos.getZ() - radius; z < sourcePos.getZ() + radius; z++)
            {
                final BlockPos checkPos = new BlockPos(x, sourcePos.getY(), z);
                if (level.getBlockState(checkPos).getBlock() instanceof SandBlock
                    && !(level.getBlockState(checkPos).getBlock() instanceof SandLayerBlock)
                    && (closestPos == null
                        || TFCFHelpers.distanceToSqr(
                            sourcePos,
                            sourcePos.getX() - checkPos.getX(),
                            sourcePos.getY() - checkPos.getY(),
                            sourcePos.getZ() - checkPos.getZ())
                            < TFCFHelpers.distanceToSqr(
                            sourcePos,
                            sourcePos.getX() - closestPos.getX(),
                            sourcePos.getY() - closestPos.getY(),
                            sourcePos.getZ() - closestPos.getZ())))
                {
                    closestPos = checkPos;
                }
            }
        }

        return closestPos;
    }
}
