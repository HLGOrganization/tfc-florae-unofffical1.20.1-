package tfcflorae.world.feature;

import java.util.HashMap;
import java.util.Map;
import com.mojang.serialization.Codec;

import net.dries007.tfc.common.blocks.GroundcoverBlock;
import net.dries007.tfc.common.blocks.rock.Rock;
import net.dries007.tfc.common.fluids.FluidHelpers;
import net.dries007.tfc.util.EnvironmentHelpers;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.registry.RegistryRock;
import net.dries007.tfc.world.ChunkHeightFiller;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.dries007.tfc.world.biome.BiomeExtension;
import net.dries007.tfc.world.biome.TFCBiomes;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.dries007.tfc.world.chunkdata.ChunkDataProvider;
import net.dries007.tfc.world.surface.SoilSurfaceState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.registries.RegistryObject;
import tfcflorae.Config;
import tfcflorae.common.TFCFTags;
import tfcflorae.common.blocks.TFCFBlocks;
import tfcflorae.common.blocks.rock.TFCFRock;
import tfcflorae.common.blocks.soil.Colors;
import tfcflorae.common.blocks.soil.SandLayerBlock;
import tfcflorae.util.TFCFHelpers;

/**
 * 砾石层地物（1.18.2 {@code tfcflorae:gravel_layer} 的 1:1 移植）。
 * <p>
 * 每次放置覆盖一个区块：逐列取 {@code OCEAN_FLOOR} 高度，按该列的岩石取 {@code rock/gravel_layer/<岩石>}，
 * 再用 {@link SandLayerBlock#placeSandPileStatic} 铺 0~7 层。低于海平面（y&lt;63）的海岸列改用沙层。
 * <p>
 * 与 1.18 的差异有两点：
 * <ol>
 *   <li>API 改名（{@code Material}/{@code Random}/{@code DripstoneUtils}）；</li>
 *   <li><b>1.18 没有的水下守卫</b>：整格是流体（水下）的列直接跳过，不再生成任何层。
 *       1.18 的意图是「水底也放、把层 waterlog 住」，但移植后 waterlog 只写属性不产生流体状态
 *       （见 {@link SandLayerBlock#getFluidState}），水被 {@code setBlock} 顶掉后不会恢复，
 *       海岸浅水处会留下「干坑」。判据是「该格 fluidState 非空」，不是 {@code y < 63}。</li>
 * </ol>
 * 另外两处「看着像 bug」的地方**刻意保持原样**，改了会改变分布：
 * <ol>
 *   <li>{@code for (Direction facing : Plane.HORIZONTAL)} 里 {@code mutablePos} 不随 {@code facing} 变化 →
 *       同一坐标重复尝试放置 4 次（实测等价于提高该列权重）；</li>
 *   <li>外层 {@code y >= 62} 与内层 {@code y <= 62} 的交集只有 {@code y == 62}。</li>
 * </ol>
 * <h2>关于 4 方向循环（性能改动，不改变分布）</h2>
 * 4 次「尝试」都保留着，只在一格**成功放置之后** {@code break}。为什么这是等价的：
 * <ul>
 *   <li>成功放置后 {@code mutablePos} 上是 {@link SandLayerBlock}（{@code rock/gravel_layer/<岩石>} 与
 *       {@code sand/sand_layer/<颜色>} 两种都是 {@code SandLayerBlock}，见 {@code TFCFRock.GRAVEL_LAYER}
 *       与 {@code TFCFBlocks.sandLayerMap}）；</li>
 *   <li>后 3 次与第 1 次的唯一差别是 {@code facing}，而 {@code facing} 只被
 *       {@code hasSturdyFaceNearby} 用到，它排在 {@code canReplace(...)} **之后**；</li>
 *   <li>对 SandLayerBlock 来说 {@code canReplace} 恒为 false：不在 {@code tfc:can_be_snow_piled}
 *       （本模组两个同名标签文件已核，0 条 layer），{@code FluidHelpers.isAirOrEmptyFluid} 为 false
 *       （非空气、非液体方块本身），不在 {@code tfc:single_block_replaceable}，不是 {@code GroundcoverBlock}，
 *       {@code state.liquid()} 为 false；</li>
 *   <li>{@code canReplace} 不读也不消耗 {@code RandomSource}，所以 RNG 序列不变。</li>
 * </ul>
 * 结论：后 3 次原本就只是「读 4 个方块状态然后短路」，既不会放置也不会多消耗 RNG，{@code break} 前后逐格相同。
 * 注意：**只在成功放置后** break；放置失败（{@code layerHeight <= 0}）时仍然继续试剩下 3 个方向，
 * 那条路径上每次都会重新抽一次 {@code nextGaussian}，动它会真的改变分布。
 */
public class GravelLayerFeature extends Feature<NoneFeatureConfiguration>
{
    public GravelLayerFeature(Codec<NoneFeatureConfiguration> codec)
    {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context)
    {
        if (!Config.COMMON.enableGravelLayers.get())
        {
            return false;
        }

        // 1.18: `if (chunkGenerator instanceof TFCChunkGenerator)` 写在 16x16 循环里，每次结果相同，
        // 这里提到循环外，语义不变。
        if (!(context.chunkGenerator() instanceof TFCChunkGenerator chunkGen))
        {
            return false;
        }

        final WorldGenLevel level = context.level();
        final BlockPos origin = context.origin();
        final RandomSource random = context.random();
        final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        // 每个 ChunkHeightFiller 只建一次（见 sandLayerHeight 的注释）。
        // origin 不保证 16 对齐 —— placement 第一项是 minecraft:heightmap，横坐标在区块内随机，
        // 所以这个 16x16 循环最多跨 4 个区块；这里按 ChunkPos 缓存，不同区块各建一个（最多 4 个）。
        final Map<Long, ChunkHeightFiller> heightFillers = new HashMap<>(4);
        // OCEAN_FLOOR 高度图缓存：原来每列一次 level.getHeight(...) → WorldGenRegion.getChunk(...)
        // + ChunkAccess.getHeight(...)（内含惰性 primeHeightmaps）。逐格结果相同，见 LayerGenSupport.HeightmapCache。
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

                // 新增守卫（1.18 没有）：整格是流体的位置一律不生成。
                //
                // 为什么不能用 y < 63 代替：
                //   - y < 63 只是「海平面」的近似，漏掉 y >= 63 的湖泊 / 河流 / 水塘，
                //     也漏掉 TFC/TFE 的 salt_water / river_water / spring_water
                //     （它们不一定在 minecraft:water 标签里，所以连 FluidTags.WATER 也不稳）；
                //   - 反过来，海平面以下的**干燥**陆地（海岸洼地）本来就该正常生成，不能被顺带跳过；
                //   - 这一格正是 OCEAN_FLOOR 高度图给出的「海床之上第一格」，它有流体就说明这一列在水下。
                // 放在 for (Direction facing ...) 之前，避免同一列白跑四次。
                //
                // 判据用 `level.getFluidState(mutablePos)`（世界里的真实流体状态），
                // 不要用「方块自己的 fluid 属性」——那正是 waterlog 没生效的那条路径。
                final long tGuard = LayerGenSupport.begin();
                final FluidState fluidAt = level.getFluidState(mutablePos);
                if (!fluidAt.isEmpty())
                {
                    LayerGenSupport.addGuard(tGuard);
                    continue;
                }
                LayerGenSupport.addGuard(tGuard);

                final long tRock = LayerGenSupport.begin();
                final RegistryRock rockType = TFCFHelpers.rockType(level, mutablePos);
                LayerGenSupport.addRock(tRock);
                BlockState gravelLayer = null;
                if (rockType instanceof Rock rock)
                {
                    gravelLayer = TFCFBlocks.ROCK_BLOCKS.get(rock)
                        .get(TFCFRock.TFCFBlockType.GRAVEL_LAYER).get().defaultBlockState();
                }
                else if (rockType instanceof TFCFRock rock)
                {
                    // TUFF 的岩石方块整套由 TFE 提供，rockTypeMapper 直接跳过了 TUFF，
                    // 所以 TFCF_ROCKTYPE_BLOCKS.get(TUFF) 是 null（不是空表）→ 必须判空，否则世界生成 NPE。
                    final Map<TFCFRock.TFCFBlockType, RegistryObject<Block>> rockBlocks = TFCFBlocks.TFCF_ROCKTYPE_BLOCKS.get(rock);
                    final RegistryObject<Block> layer = rockBlocks == null ? null : rockBlocks.get(TFCFRock.TFCFBlockType.GRAVEL_LAYER);
                    if (layer != null)
                    {
                        gravelLayer = layer.get().defaultBlockState();
                    }
                }

                // 与 1.18 相同：外层已经保证 y >= 62，所以这里只有 y == 62 才会命中。
                if (y <= 62 && level.canSeeSkyFromBelowWater(mutablePos) && this.isShoreBiome(level, mutablePos))
                {
                    gravelLayer = TFCFBlocks.SAND_LAYERS.get(
                        Colors.fromMaterialColour(
                            ChunkDataProvider.get(level).get(level, mutablePos).getRockData()
                                .getRock(mutablePos).sand().defaultMapColor()
                        )
                    ).get().defaultBlockState();
                }

                if (gravelLayer == null)
                {
                    continue;
                }

                for (Direction facing : Plane.HORIZONTAL)
                {
                    if (level.getBlockState(mutablePos.below()).isSolid()
                        && (level.isEmptyBlock(mutablePos.above())
                            || level.getBlockState(mutablePos.above()).liquid()
                            || isEmptyOrWater(level.getBlockState(mutablePos.above())))
                        && this.canReplace(level, mutablePos, random, gravelLayer))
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
                            if (layerHeight > 0 || y < 64 && layerHeight > 2)
                            {
                                gravelLayer = FluidHelpers.fillWithFluid(gravelLayer, level.getFluidState(mutablePos).getType());
                                SandLayerBlock.placeSandPileStatic(level, gravelLayer, mutablePos, level.getBlockState(mutablePos), layerHeight, false, shouldWaterLog);
                                placedAny = true;
                                // 提前退出 4 方向循环：这一格已经放好了，后 3 次必然在 canReplace 处失败
                                // （原地已是 SandLayerBlock），既不会放置也不会消耗 RNG，所以 break 不改变结果。
                                // 完整论证见类注释「关于 4 方向循环」。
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

    /**
     * 1.18 的 {@code isShoreBiome} 是 {@code biome == TFCBiomes.SHORE || biome == NEAR_SHORE}，
     * 其中 {@code NEAR_SHORE} 来自本模组 1.18 的 {@code TFCBiomesMixinInterface}（1.20.1 移植版没有该 mixin）。
     * 1.20.1 改用 TFC 自己的 {@link BiomeExtension#isShore()}（字段版，TFC 把 {@code shore} 与
     * {@code tidal_flats} 两个扩展标记为 shore，正好覆盖 1.18 的 SHORE + NEAR_SHORE 语义）。
     * <p>
     * TFC 的 {@code getExtension} 对非 TFC 群系返回 null（TFE 用 mixin 覆写过该方法，同样返回 null），
     * 因此必须判空，不能让世界生成 NPE。
     */
    public boolean isShoreBiome(WorldGenLevel level, BlockPos pos)
    {
        final BiomeExtension extension = TFCBiomes.getExtension(level, level.getBiome(pos).value());
        return extension != null && extension.isShore();
    }

    /**
     * 1.18.2 的 {@code net.minecraft.world.level.block.DripstoneUtils.isEmptyOrWater} 在 1.20.1 已删除，本地复刻。
     * 注意 {@code liquid()} 同时包含水与岩浆，比 1.18 版本略宽；这里只用于「上方可穿过的方块」判定，
     * 海底场景下两者等价。
     */
    private static boolean isEmptyOrWater(BlockState state)
    {
        return state.isAir() || state.liquid();
    }

    /** 1.18 的逐层高度公式，未做任何改动。 */
    public static int sandLayerHeight(TFCChunkGenerator chunkGen, BlockPos inputPos, RandomSource random, boolean isShort)
    {
        return sandLayerHeight(chunkGen, inputPos, random, isShort, null);
    }

    /**
     * 1.18 的逐层高度公式，未做任何改动；{@code fillerCache} 只影响「filler 从哪儿来」。
     * <p>
     * 1.18 原件每调用一次就 {@code createHeightFillerForChunk(new ChunkPos(pos))} 一次。实测（TFC 3.2.30 字节码
     * + 直接调用 {@code ChunkBiomeSampler.sampleBiomes} 的基准）这一次调用要：
     * 建 16+49 张 {@code Object2DoubleOpenHashMap}、跑 <b>5265</b> 次 {@code sampler.get(x,z)}（每次是一个
     * 群系查询）、再建 per-biome / per-river-blend 的噪声采样器和 {@code OpenSimplex2D}。
     * 而它本该「每区块一次」（TFC 自己就是每区块建一个 filler 再采 256 列）。
     * <p>
     * 缓存不改变结果，理由：
     * <ol>
     *   <li>{@code createHeightFillerForChunk(ChunkPos)} 的全部输入只有 ChunkPos（群系权重表按该 ChunkPos 采样，
     *       噪声采样器的种子是常量），同一 ChunkPos 每次得到等价实例；</li>
     *   <li>{@code ChunkHeightFiller.sampleHeight(x, z)} 的 {@code setupColumn} 只做
     *       {@code blockX=x; blockZ=z; localX=x&15; localZ=z&15}，其余内部缓存
     *       （{@code columnBiomeNoiseSamplers}、{@code riverBlendWeights}）每次采样开头就 clear/重填
     *       —— 所以「复用实例的第 N 次采样」与「新建实例的第 1 次采样」逐位相同，**与调用顺序无关**。
     *       （以上均由 TFC 3.2.30 的 javap 字节码核对：setupColumn / sampleHeight / sampleColumnHeightAndBiome）</li>
     *   <li>它完全不碰 {@code RandomSource}，RNG 的消耗次数与顺序不变。</li>
     * </ol>
     */
    public static int sandLayerHeight(TFCChunkGenerator chunkGen, BlockPos inputPos, RandomSource random, boolean isShort, Map<Long, ChunkHeightFiller> fillerCache)
    {
        // 1.18 原件是 `new BlockPos(x, y - 1, z)` 再 `new ChunkPos(pos)`；ChunkPos 只取 x/z，y 无关。
        final int y1 = inputPos.getY() - 1;
        final ChunkPos chunkPos = new ChunkPos(inputPos.getX(), inputPos.getZ());

        ChunkHeightFiller filler = fillerCache == null ? null : fillerCache.get(chunkPos.toLong());
        if (filler == null)
        {
            // 不再直接 chunkGen.createHeightFillerForChunk(chunkPos)：改走跨 feature 共享的单槽缓存。
            // 沙层与砾石层在同一线程、同一区块上各需要一次 filler，原来等于把
            // 「全群系噪声采样器 + 河流采样器 + 岸线采样器」的构建**每区块做两遍**；
            // 共享后只做一遍。等价性论证见 LayerGenSupport 类注释。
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
     * 1.18 反编译结果里是个「只跑第一轮就 return」的循环（{@code var8 = 0; if (var8 < var7) {...return}}），
     * 也就是**只看数组第一个方向**：非 picky 时是 {@code Direction.DOWN}（脚下必须是砾石），
     * picky 时是 {@code DIRECTIONS_HORIZONTAL[0]}（北面）。这里保留该行为（循环体首轮返回）。
     */
    public boolean hasNearbySandOrIsDryEnough(WorldGenLevel level, BlockPos pos, RandomSource random, boolean isPicky)
    {
        final Direction[] directions = isPicky ? TFCFHelpers.DIRECTIONS_HORIZONTAL : TFCFHelpers.DIRECTIONS;
        for (Direction direction : directions)
        {
            final boolean isSandy = Helpers.isBlock(level.getBlockState(pos.relative(direction)).getBlock(), TFCFTags.Blocks.GRAVEL);
            return isSandy || isSandy && this.properRainfall(level, pos, random);
        }
        return false;
    }

    public boolean canReplace(WorldGenLevel level, BlockPos pos, RandomSource random, BlockState sandLayer)
    {
        final BlockState state = level.getBlockState(pos);
        // 1.18 另有两个 `instanceof MossGrowingBoulderBlock / MossSpreadingBoulderBlock` 分支，
        // 这两个方块类没有移植过来（本模组没有 boulder 系列方块），故去掉；其余判定逐条照抄。
        // `Material.WATER / Material.LAVA` 两条 → `state.liquid()`（1.20.1 里 liquid() 就是当年的 Material.isLiquid()）。
        return SandLayerBlock.canPlaceSandPileStatic(level, pos, state, sandLayer)
            || FluidHelpers.isAirOrEmptyFluid(state)
            || EnvironmentHelpers.isWorldgenReplaceable(level, pos)
            || state.getBlock() instanceof GroundcoverBlock
            || state.liquid();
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
}
