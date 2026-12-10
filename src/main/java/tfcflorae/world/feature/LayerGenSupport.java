package tfcflorae.world.feature;

import java.util.EnumSet;
import java.util.concurrent.atomic.LongAdder;

import net.dries007.tfc.world.ChunkHeightFiller;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@link GravelLayerFeature} / {@link SandLayerFeature} 共用的**区块级**缓存与可选分段计时。
 *
 * <h2>为什么需要这个类（两处被基准漏掉的开销）</h2>
 * 上一轮的离线基准只量了 {@code ChunkBiomeSampler.sampleBiomes}（5265 次群系查询，268 µs/区块），
 * 但 {@code TFCChunkGenerator.createHeightFillerForChunk(ChunkPos)} 还做三件**与 ChunkPos 无关**的事，
 * 全部被漏掉了（均按 TFC 3.2.30 字节码核对）：
 * <ol>
 *   <li>{@code createBiomeSamplersForChunk(null)} —— 见该类私有方法字节码：它
 *       <b>遍历 {@code TFCBiomes.getExtensions()} 的全部群系扩展</b>，对每个扩展调
 *       {@code BiomeExtension.createNoiseSampler(noiseSamplerSeed)}，
 *       每个采样器内部又建若干个 {@code OpenSimplex2D}（其构造 → {@code new FastNoiseLite(seed)}，
 *       会分配并打乱 256 项序列表）。传入的 {@code ChunkAccess} 参数**在方法体里根本没被用到**
 *       （字节码里 {@code aload_1} 只作为 {@code BiomeNoiseSampler.prepare} 的实参出现），
 *       所以这段开销**与区块无关、每建一个 filler 就付一次**。</li>
 *   <li>{@code createRiverSamplersForChunk()} —— 只读 {@code noiseSamplerSeed}，同样与区块无关。</li>
 *   <li>{@code createShoreSamplerForChunk()} —— 只读 {@code noiseSamplerSeed}，同样与区块无关。</li>
 * </ol>
 * 也就是说：**沙层和砾石层各自建一个 filler，等于把上面这套「全群系噪声采样器」每区块建两遍。**
 * {@code install} 之后两个 feature 在同一线程、同一区块上共用同一个 filler，建造次数减半。
 *
 * <p><b>为什么共用不改变生成结果：</b>{@code ChunkHeightFiller} 的全部输入只有
 * {@code (generator 身份, ChunkPos)}（噪声种子是 generator 的常量字段），同一对输入每次得到等价实例；
 * 而 {@code ChunkHeightFiller.sampleHeight(x, z)} 的 {@code setupColumn} 每次采样开头都会
 * clear/重填自己的 per-column 缓存（{@code columnBiomeNoiseSamplers}、{@code riverBlendWeights}），
 * 所以「复用实例的第 N 次采样」与「新建实例的第 1 次采样」逐位相同，**与调用顺序无关**。
 * {@code new ChunkHeightFiller(...)} 也不碰 {@code RandomSource}，RNG 消耗次数与顺序不变。
 *
 * <p><b>线程安全：</b>缓存是 {@link ThreadLocal} 单槽，只在同一线程上命中；区块生成任务在单线程内
 * 顺序执行 sand/gravel 两个 feature，所以槽里不会出现交错。键不匹配就重建 —— 最坏情况只是缓存未命中，
 * 输出永远不变。
 */
public final class LayerGenSupport
{
    /**
     * 诊断开关：{@code -Dtfcflorae.profileLayers=true}。**默认关闭**，没开就不产生任何计时开销
     * （下面的 {@code begin()} 直接返回 0，{@code add*} 全部短路）。
     * 打开后每 {@value #REPORT_EVERY} 次 {@code place()} 往
     * {@code tfcflorae/layer-profile} 这个 logger 打一行 INFO 汇总（在 latest.log 里就能看到）。
     */
    public static final boolean PROFILING = Boolean.getBoolean("tfcflorae.profileLayers");

    private static final Logger PROFILE_LOG = LoggerFactory.getLogger("tfcflorae/layer-profile");
    private static final int REPORT_EVERY = 256;
    private static final EnumSet<Types> OCEAN_FLOOR_ONLY = EnumSet.of(Types.OCEAN_FLOOR);

    // ------------------------------------------------------------------
    // ChunkHeightFiller 单槽缓存
    // ------------------------------------------------------------------

    private static final ThreadLocal<FillerSlot> FILLER = ThreadLocal.withInitial(FillerSlot::new);

    private static final class FillerSlot
    {
        private Object generator;
        private long chunkPos = Long.MIN_VALUE;
        private ChunkHeightFiller filler;
    }

    /**
     * 取 {@code (generator, chunkPos)} 对应的 {@link ChunkHeightFiller}，同一线程同一区块复用。
     * 等价性论证见类注释；{@code createHeightFillerForChunk} 本身是纯函数（只依赖 generator 的常量种子与 ChunkPos）。
     */
    public static ChunkHeightFiller heightFiller(TFCChunkGenerator generator, ChunkPos chunkPos)
    {
        final FillerSlot slot = FILLER.get();
        final long key = chunkPos.toLong();
        if (slot.filler == null || slot.chunkPos != key || slot.generator != generator)
        {
            slot.filler = generator.createHeightFillerForChunk(chunkPos);
            slot.chunkPos = key;
            slot.generator = generator;
            if (PROFILING)
            {
                FILLER_BUILDS.increment();
            }
        }
        else if (PROFILING)
        {
            FILLER_HITS.increment();
        }
        return slot.filler;
    }

    // ------------------------------------------------------------------
    // OCEAN_FLOOR 高度图缓存（避免每列一次 getChunk(...)）
    // ------------------------------------------------------------------

    /**
     * 4 槽高度图缓存：一次 {@code place()} 的 16×16 最多跨 4 个区块。
     * <p>
     * 等价性：{@code WorldGenRegion.getHeight(Types, x, z)} 的字节码是
     * <pre>getChunk(blockToSectionCoord(x), blockToSectionCoord(z)).getHeight(type, x &amp; 15, z &amp; 15) + 1</pre>
     * 而 {@code ChunkAccess.getHeight(type, x, z)} 是
     * <pre>heightmap.getFirstAvailable(x &amp; 15, z &amp; 15) - 1</pre>
     * 两者相加相消，等于直接读 {@code Heightmap.getFirstAvailable}。
     * 缺失时先 {@code primeHeightmaps} 一次（原来由 {@code ChunkAccess.getHeight} 惰性 prime），
     * 每区块只 prime 一次 —— 与原来的结果逐格相同，只是不再重复 256 次 {@code getChunk} 扫描。
     */
    public static final class HeightmapCache
    {
        private static final int SLOTS = 4;

        private final WorldGenRegion region;
        private final ChunkAccess[] chunks = new ChunkAccess[SLOTS];
        private final Heightmap[] maps = new Heightmap[SLOTS];
        private int next;

        public HeightmapCache(WorldGenRegion region)
        {
            this.region = region;
        }

        /** 与 {@code level.getHeight(Types.OCEAN_FLOOR, x, z)} 逐格相同。 */
        public int oceanFloor(int x, int z)
        {
            final int chunkX = x >> 4;
            final int chunkZ = z >> 4;
            for (int i = 0; i < SLOTS; i++)
            {
                final ChunkAccess chunk = chunks[i];
                if (chunk != null && chunk.getPos().x == chunkX && chunk.getPos().z == chunkZ)
                {
                    return maps[i].getFirstAvailable(x & 15, z & 15);
                }
            }

            final ChunkAccess chunk = region.getChunk(chunkX, chunkZ);
            if (!chunk.hasPrimedHeightmap(Types.OCEAN_FLOOR))
            {
                Heightmap.primeHeightmaps(chunk, OCEAN_FLOOR_ONLY);
            }
            final Heightmap map = chunk.getOrCreateHeightmapUnprimed(Types.OCEAN_FLOOR);
            final int slot = next;
            next = (next + 1) % SLOTS;
            chunks[slot] = chunk;
            maps[slot] = map;
            return map.getFirstAvailable(x & 15, z & 15);
        }
    }

    /**
     * {@code level.getHeight(Types.OCEAN_FLOOR, x, z)} 的快速等价替代。
     * 只对 {@link WorldGenRegion}（feature 阶段）走缓存；其它 {@code WorldGenLevel} 实现回落到原调用。
     */
    public static int oceanFloorHeight(HeightmapCache cache, net.minecraft.world.level.WorldGenLevel level, int x, int z)
    {
        return cache != null ? cache.oceanFloor(x, z) : level.getHeight(Types.OCEAN_FLOOR, x, z);
    }

    /** 给 {@code place()} 建一个高度图缓存；{@code level} 不是 {@link WorldGenRegion} 时返回 {@code null}（走回落）。 */
    public static HeightmapCache heightmapCache(net.minecraft.world.level.WorldGenLevel level)
    {
        return level instanceof WorldGenRegion region ? new HeightmapCache(region) : null;
    }

    // ------------------------------------------------------------------
    // 分段计时（默认关闭）
    // ------------------------------------------------------------------

    private static final LongAdder PLACES = new LongAdder();
    private static final LongAdder NS_PLACE = new LongAdder();
    private static final LongAdder NS_HEIGHT = new LongAdder();
    private static final LongAdder NS_ROCK = new LongAdder();
    private static final LongAdder NS_LAYER_HEIGHT = new LongAdder();
    private static final LongAdder NS_GUARD = new LongAdder();
    private static final LongAdder FILLER_BUILDS = new LongAdder();
    private static final LongAdder FILLER_HITS = new LongAdder();
    private static final LongAdder BE_SKIPS = new LongAdder();

    public static long begin()
    {
        return PROFILING ? System.nanoTime() : 0L;
    }

    public static void addHeight(long start) { if (PROFILING) NS_HEIGHT.add(System.nanoTime() - start); }
    public static void addRock(long start) { if (PROFILING) NS_ROCK.add(System.nanoTime() - start); }
    public static void addLayerHeight(long start) { if (PROFILING) NS_LAYER_HEIGHT.add(System.nanoTime() - start); }
    public static void addGuard(long start) { if (PROFILING) NS_GUARD.add(System.nanoTime() - start); }

    /** 世界生成阶段跳过的「无意义 block entity 查询」次数（每跳过一次就避免一行 WARN 日志）。 */
    public static void countBlockEntitySkip()
    {
        if (PROFILING)
        {
            BE_SKIPS.increment();
        }
    }

    /** 结束一次 {@code place()}；每 {@value #REPORT_EVERY} 次打一行汇总。 */
    public static void endPlace(long start)
    {
        if (!PROFILING)
        {
            return;
        }
        NS_PLACE.add(System.nanoTime() - start);
        PLACES.increment();
        final long n = PLACES.sum();
        if (n % REPORT_EVERY == 0L)
        {
            final double per = 1_000_000.0D; // ns -> ms
            PROFILE_LOG.info(
                "[layer-profile] places={} avgTotal={}ms avgHeight={}ms avgGuard={}ms avgLayerHeight={}ms avgRock={}ms | fillerBuilds={} fillerHits={} beSkips={}",
                n,
                String.format("%.3f", NS_PLACE.sum() / (double) n / per),
                String.format("%.3f", NS_HEIGHT.sum() / (double) n / per),
                String.format("%.3f", NS_GUARD.sum() / (double) n / per),
                String.format("%.3f", NS_LAYER_HEIGHT.sum() / (double) n / per),
                String.format("%.3f", NS_ROCK.sum() / (double) n / per),
                FILLER_BUILDS.sum(),
                FILLER_HITS.sum(),
                BE_SKIPS.sum()
            );
        }
    }

    private LayerGenSupport() {}
}
