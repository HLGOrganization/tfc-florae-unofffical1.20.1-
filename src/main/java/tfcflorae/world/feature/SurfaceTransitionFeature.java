package tfcflorae.world.feature;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * 地表过渡带。
 * <p>
 * TFC 的 岩 / 土 / 沙 三类表层是在 {@code TFCChunkGenerator} 里按气候和岩层逐列判定的硬阈值，
 * 交界处是一条生硬的线。这个地物在表层生成完成之后（{@code #tfc:in_biome/top_layer_modification}）
 * 扫一遍整块 chunk，沿着真正的接触线往两侧铺过渡方块。
 * <p>
 * 一共有三条独立规则：
 * <ol>
 *   <li><b>水平交界</b>：只看<b>前后左右</b>四邻（不含对角），两侧都是地形方块且类别不同才算接触。
 *       水下/其它方块不参与，所以「沙滩挨着海」不算接触。然后沿同类方块做 BFS 得到「离接触线几格」，
 *       并用同类连通块的最大深度做薄地带保护（至少留一半原样）。</li>
 *   <li><b>草 ↔ 沙</b>：沙一侧铺沙草渐变，由密到疏 ——
 *       {@code sand/grass}（顶面 100% 草）→ {@code sand/dense_grass}（41.8%）→ {@code sand/sparse_grass}（10.2%）。
 *       这条<b>优先于</b>多石沙：同时挨着草和岩石时用沙草。</li>
 *   <li><b>垂直贴岩</b>：裸土/沙 直接压在岩石/砂砾上时，把紧贴岩石的那一层换成多石变体（只换 1 层）。</li>
 * </ol>
 * 岩石类型从该列下方真实岩层读取，找不到就跳过该列 —— 不会出现「花岗岩地上长安山岩混石土」。
 * 恶地类群系通过 {@code tfcflorae:no_surface_transition} 标签整段跳过。
 * <p>
 * <b>性能</b>（每区块一次，与结果逐格等价的前提下做过的事）：
 * <ol>
 *   <li>{@code findTop} 在采样阶段一次算完，16×16 列直接查表 —— 采样格 (gx,gz) 的世界坐标是
 *       {@code (chunkX*16 + gx - margin, chunkZ*16 + gz - margin)}，列 (dx,dz) 取
 *       {@code gx = dx + margin}，代入后与列坐标 {@code (chunkX*16 + dx, ...)} 恒等，
 *       且 {@code 0 <= margin <= margin+15 <= span-1}，所以 256 列<b>恒为</b> span² 采样子集。
 *       写入只落在「当前正在处理的那一列」，不会污染别列的地表，因此这一步可以安全提前。</li>
 *   <li>方块派生信息（类别 / 注册名末段 / 岩石名）按 {@link Block} 缓存：这些量只由注册名决定，
 *       与 blockstate 属性、流体、邻居无关。原来每格都要 {@code BuiltInRegistries.BLOCK.getKey(...)}
 *       加一长串字符串前缀比较。</li>
 *   <li>{@code lookup(id)} 按 id 字符串缓存（注册表在世界生成期已冻结）。</li>
 *   <li>临时数组按线程复用（{@link Scratch}），BFS 用 int 环形队列代替
 *       {@code ArrayDeque<Integer>}，坐标读取用可复用的 {@code MutableBlockPos} ——
 *       原来每区块要分配 576 个 {@code Sample} 对象、6 个 span² 数组、2 个 ArrayDeque
 *       和几千个 BlockPos/Integer。</li>
 * </ol>
 */
public class SurfaceTransitionFeature extends Feature<SurfaceTransitionConfig>
{
    private static final int CHUNK = 16;

    /** {@code findTop} 没找到地表时的返回值：合法高度都在 build height 内，不可能是这个值。 */
    private static final int NO_TOP = Integer.MIN_VALUE;

    /** {@code tfcflorae:rockier_compact_dirt} 实际存在的 8 种土壤变体，其余变体回退到 loam。 */
    private static final Set<String> ROCKY_SOIL_VARIANTS = Set.of(
        "silt", "loam", "sandy_loam", "silty_loam",
        "fluvisol", "mollisol", "oxisol", "podzol"
    );

    /**
     * 我们真正做了多石变体的岩石：TFC 原版 20 种 + 本模组自己的 10 种（含 {@code tuff}）。
     * <p>
     * {@code rockier_compact_dirt} 与 {@code sand/rocky} 两侧都有这 30 种。
     * tuff 的整套岩石方块（raw/gravel/cobble…）虽已移除、改由 TFE 提供，
     * 但 tuff 仍会生成在世界表层（{@code tfe:rock/raw/tuff}），所以它的多石变体照常注册，
     * 贴图直接引用 {@code tfe:block/rock/raw/tuff}。不在这张表里的岩石就跳过该列，
     * 硬套只会刷出「别的岩石地上长花岗岩混石土」。
     */
    private static final Set<String> ROCKY_ROCKS = Set.of(
        "andesite", "basalt", "boninite", "carbonatite", "chalk", "chert", "claystone",
        "conglomerate", "dacite", "diorite", "dolomite", "gabbro", "gneiss", "granite",
        "jaspillite", "laterite", "limestone", "marble", "mudstone", "phyllite", "porphyry",
        "quartzite", "red_granite", "rhyolite", "schist", "shale", "slate", "soapstone",
        "wackestone", "tuff"
    );

    private static final String ROCKY_SAND_PREFIX = "sand/rocky/";
    private static final String ROCKY_SOIL_PREFIX = "rockier_compact_dirt/";
    private static final String SAND_GRASS_PREFIX = "sand/grass/";
    private static final String SAND_DENSE_GRASS_PREFIX = "sand/dense_grass/";
    private static final String SAND_SPARSE_GRASS_PREFIX = "sand/sparse_grass/";
    private static final String ROCK_RAW_PREFIX = "rock/raw/";
    private static final String ROCK_GRAVEL_PREFIX = "rock/gravel/";

    /**
     * 每个方块只算一次的派生信息。
     * <p>
     * 三项都只依赖方块本身（→ 注册名 → 字符串），<b>与 blockstate 属性、流体、邻居、位置全都无关</b>，
     * 所以可以按 {@link Block} 安全缓存：
     * <ul>
     *   <li>{@code kind}：{@link #classify(ResourceLocation)} 的结果；</li>
     *   <li>{@code last}：注册名最后一段（{@code sand/rocky/yellow/granite} → {@code granite}）；</li>
     *   <li>{@code rock}：{@code rock/raw/<名>} / {@code rock/gravel/<名>} 且该岩石有我们的多石变体时的岩石名。</li>
     * </ul>
     * <b>线程安全</b>：worldgen 在多条 worker 线程上跑，{@link ConcurrentHashMap} 是必须的。
     * 没有用 {@code IdentityHashMap}（它不加锁，多线程写会破坏内部数组）；也不需要 ——
     * {@link Block} 没有覆写 {@code equals/hashCode}，{@code ConcurrentHashMap} 的键实际上就是按身份比较。
     * 映射函数不读这张表（不构成递归更新），只做注册表查询和字符串运算。
     * <p>
     * <b>不会无限增长</b>：键只能是世界里出现过的已注册方块，种类上限就是方块注册表的大小（几千个），
     * 一个方块最多一条记录，生命周期与类相同（worldgen 常驻数据，无需清理）。
     */
    private static final Map<Block, BlockInfo> BLOCK_INFO = new ConcurrentHashMap<>();

    /**
     * {@link #lookup(String)} 的缓存：id → 方块默认状态（{@code Optional.empty()} 表示注册表里没有）。
     * <p>
     * 每列最多查 8 次，id 由「族前缀 + 变体 + 岩石名」拼出来，可能的组合同样是有限集合
     * （多石沙 7×30、多石土 8×30、沙草 3×7 再加少量查不到的），所以缓存有界。
     * 方块注册表在世界生成期已经冻结，同一个 id 永远解析成同一个方块。
     */
    private static final Map<String, Optional<BlockState>> LOOKUP_CACHE = new ConcurrentHashMap<>();

    /** 表层类别。 */
    private enum Kind
    {
        GRASS,  // 带草的土
        SOIL,   // 裸土
        SAND,   // 沙
        ROCK,   // 裸岩
        OTHER   // 其它（含水下、非地表方块、已过渡方块）
    }

    /** 一个方块的派生信息，见 {@link #BLOCK_INFO}。 */
    private static final class BlockInfo
    {
        final Kind kind;
        /** 注册名最后一段。 */
        final String last;
        /** 有对应多石变体的岩石名，否则 null。 */
        final String rock;

        BlockInfo(Block block)
        {
            final ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            final String path = id.getPath();
            this.kind = classify(id);
            this.last = lastSegment(path);
            this.rock = resolveRock(rockName(path));
        }
    }

    /**
     * 每线程复用的一次性缓冲区。
     * <p>
     * worldgen 多线程，所以这些数组<b>不能静态共享</b>；每线程一份，默认配置下 span=24、total=576，
     * 全部数组加起来约 20 KB。数组按需扩容（span 上限 80：{@code min_width=64} 时 margin=32）。
     * {@link #busy} 是重入保护 —— 本类不会递归调用自己，纯属防御。
     */
    private static final class Scratch
    {
        Kind[] kinds = new Kind[0];
        /** 采样阶段 findTop 得到的 y（{@link #NO_TOP} 表示没有地表）。 */
        int[] topY = new int[0];
        /** 真正要改的那一格 y（「草盖沙」时是草下面那块沙）。 */
        int[] targetY = new int[0];
        BlockState[] targetState = new BlockState[0];
        int[] dist = new int[0];
        int[] contacts = new int[0];
        int[] comp = new int[0];
        int[] thick = new int[0];
        /** BFS 队列：每个下标最多入队一次，长度 span² 足够。 */
        int[] queue = new int[0];
        final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        /** findTop 找到的地表状态，顺手带出来，调用方不用再读一次世界。 */
        BlockState foundState;
        boolean busy;

        void ensureCapacity(int total)
        {
            if (kinds.length >= total)
            {
                return;
            }
            final int cap = Math.max(total, 576);
            kinds = new Kind[cap];
            topY = new int[cap];
            targetY = new int[cap];
            targetState = new BlockState[cap];
            dist = new int[cap];
            contacts = new int[cap];
            comp = new int[cap];
            thick = new int[cap];
            queue = new int[cap];
        }
    }

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    public SurfaceTransitionFeature(Codec<SurfaceTransitionConfig> codec)
    {
        super(codec);
    }

    private static Scratch acquire()
    {
        final Scratch scratch = SCRATCH.get();
        if (scratch.busy)
        {
            // 理论不可达（本类不递归调用自己）：万一重入就退回一次性分配，别去踩正在用的数组。
            return new Scratch();
        }
        scratch.busy = true;
        return scratch;
    }

    @Override
    public boolean place(FeaturePlaceContext<SurfaceTransitionConfig> context)
    {
        final Scratch scratch = acquire();
        try
        {
            return placeChunk(context, scratch);
        }
        finally
        {
            scratch.busy = false;
        }
    }

    private boolean placeChunk(FeaturePlaceContext<SurfaceTransitionConfig> context, Scratch scratch)
    {
        final WorldGenLevel level = context.level();
        final SurfaceTransitionConfig config = context.config();
        final BlockPos origin = context.origin();

        final int chunkX = origin.getX() >> 4;
        final int chunkZ = origin.getZ() >> 4;
        // 采样环要在 chunk 外留够余量：过渡带本身、最小宽度检测的半径，再各加 1 格容错。
        // 否则 chunk 边缘的接触线判断不到，最小宽度也数不准。
        final int minHalf = (Math.max(4, config.minWidth()) - 1) / 2;
        final int margin = Math.max(config.widthMax(), minHalf) + 1;
        final int span = CHUNK + margin * 2;
        final int total = span * span;
        final TagKey<Biome> skip = config.skipBiomes().orElse(null);

        scratch.ensureCapacity(total);
        final Kind[] kinds = scratch.kinds;
        final int[] topY = scratch.topY;
        final int[] targetY = scratch.targetY;
        final BlockState[] targetState = scratch.targetState;
        final BlockPos.MutableBlockPos probe = scratch.probe;

        // ---------- 1. 采样表层类别 ----------
        // 这里一次把 span² 格的 findTop 也算完并记下来：
        // 采样格 (gx,gz) 的世界坐标 = (chunkX*16 + gx - margin, chunkZ*16 + gz - margin)，
        // 第 5 步要处理的列 (dx,dz) 对应 gx = dx + margin、gz = dz + margin，代入后
        //   chunkX*16 + (dx + margin) - margin = chunkX*16 + dx   （z 同理）
        // 与列自己的世界坐标逐字相同；而 span = 16 + 2*margin、margin >= 2，所以
        // 0 <= margin <= margin+15 <= span-1，256 列始终落在这张网格里、且互不重复。
        // 这一阶段是纯读；后面所有 setBlock 都只落在「当前正在处理的那一列」，
        // 不可能改变别的列的地表，因此把 findTop 提前到这里与原地重算完全等价。
        final int baseX = (chunkX << 4) - margin;
        final int baseZ = (chunkZ << 4) - margin;
        for (int gx = 0; gx < span; gx++)
        {
            final int x = baseX + gx;
            final int row = gx * span;
            for (int gz = 0; gz < span; gz++)
            {
                final int z = baseZ + gz;
                final int idx = row + gz;
                final int y = findTop(level, x, z, scratch);
                topY[idx] = y;
                if (y == NO_TOP)
                {
                    kinds[idx] = Kind.OTHER;
                    targetY[idx] = 0;
                    targetState[idx] = null;
                    continue;
                }
                final BlockState state = scratch.foundState;
                final Kind kind = kindOf(state.getBlock());
                if (kind == Kind.GRASS)
                {
                    final int belowY = y - 1;
                    if (belowY >= level.getMinBuildHeight()
                        && level.getFluidState(probe.set(x, y, z)).isEmpty())
                    {
                        final BlockState belowState = level.getBlockState(probe.set(x, belowY, z));
                        if (kindOf(belowState.getBlock()) == Kind.SAND)
                        {
                            // 草方块压在沙上：类别仍是 GRASS，只把写入目标改成底下那块沙。
                            // 绝不能归类成 SAND —— TFC 的海岸/沙岸表层全是「草盖沙」，
                            // 那样整条海岸就没有 GRASS 与 SAND 的边界，沙草渐变永远不触发
                            // （这正是「同群系内正常、跨群系到海岸几乎不出现」的原因）。
                            kinds[idx] = Kind.GRASS;
                            targetY[idx] = belowY;
                            targetState[idx] = belowState;
                            continue;
                        }
                    }
                }
                kinds[idx] = kind;
                targetY[idx] = y;
                targetState[idx] = state;
            }
        }

        // ---------- 2. 找接触线（只认前后左右） ----------
        final int[] dist = scratch.dist;
        final int[] contacts = scratch.contacts;
        final int[] queue = scratch.queue;
        Arrays.fill(dist, 0, total, -1);
        Arrays.fill(contacts, 0, total, 0);

        int tail = 0;
        for (int gx = 0; gx < span; gx++)
        {
            for (int gz = 0; gz < span; gz++)
            {
                final int idx = gx * span + gz;
                final Kind self = kinds[idx];
                if (self == Kind.OTHER)
                {
                    continue;
                }
                int mask = 0;
                if (gx > 0 && needsPair(self, kinds[idx - span])) mask |= bitOf(kinds[idx - span]);
                if (gx < span - 1 && needsPair(self, kinds[idx + span])) mask |= bitOf(kinds[idx + span]);
                if (gz > 0 && needsPair(self, kinds[idx - 1])) mask |= bitOf(kinds[idx - 1]);
                if (gz < span - 1 && needsPair(self, kinds[idx + 1])) mask |= bitOf(kinds[idx + 1]);
                if (mask != 0)
                {
                    dist[idx] = 1;
                    contacts[idx] = mask;
                    queue[tail++] = idx;
                }
            }
        }

        // ---------- 3. 沿同类方块向外扩散 ----------
        // 队列是 int[] + 头尾下标：每个格子最多入队一次（dist 为 -1 才入队），span² 长度足够，
        // 省掉 ArrayDeque<Integer> 的装箱与节点分配。
        int head = 0;
        while (head < tail)
        {
            final int cur = queue[head++];
            final int gx = cur / span;
            final int gz = cur % span;
            final Kind self = kinds[cur];
            final int nd = dist[cur] + 1;
            final int mask = contacts[cur];
            if (gx > 0) tail = relax(kinds, dist, contacts, queue, tail, cur - span, self, nd, mask);
            if (gx < span - 1) tail = relax(kinds, dist, contacts, queue, tail, cur + span, self, nd, mask);
            if (gz > 0) tail = relax(kinds, dist, contacts, queue, tail, cur - 1, self, nd, mask);
            if (gz < span - 1) tail = relax(kinds, dist, contacts, queue, tail, cur + 1, self, nd, mask);
        }

        // ---------- 4. 同类连通块 ----------
        final int[] comp = scratch.comp;
        Arrays.fill(comp, 0, total, -1);
        int compCount = 0;
        for (int i = 0; i < total; i++)
        {
            if (kinds[i] == Kind.OTHER || comp[i] != -1)
            {
                continue;
            }
            final int id = compCount++;
            int floodTail = 1;
            queue[0] = i;
            comp[i] = id;
            int floodHead = 0;
            while (floodHead < floodTail)
            {
                final int cur = queue[floodHead++];
                final int gx = cur / span;
                final int gz = cur % span;
                final Kind self = kinds[cur];
                if (gx > 0) floodTail = floodInto(kinds, comp, queue, floodTail, cur - span, self, id);
                if (gx < span - 1) floodTail = floodInto(kinds, comp, queue, floodTail, cur + span, self, id);
                if (gz > 0) floodTail = floodInto(kinds, comp, queue, floodTail, cur - 1, self, id);
                if (gz < span - 1) floodTail = floodInto(kinds, comp, queue, floodTail, cur + 1, self, id);
            }
        }

        // 每列「在较长方向上有多长」：这是过渡带会不会把整块地带吞掉的依据。
        // 为什么不能只量「垂直接触线方向的厚度」：海滩天然是垂直方向只有 2~3 格，
        // 那样一量，所有沙列都被 min_width 挡掉 —— 实测存档里 sand/grass、
        // sand/dense_grass、sand/sparse_grass、sand/rocky 全是 0，而多石土正常
        // （土的长边很长，所以只有沙被全灭）。这正是「沙草过渡不生效」的根因。
        // 现在取两个轴向里较长的那个：薄而长的海滩能通过，方块状的小沙岸
        // （两个方向都短）仍然被拦下，不会把河道两侧的小沙岸整个盖住。
        final int[] thick = scratch.thick;
        Arrays.fill(thick, 0, total, 0);
        {
            // 最近边界的反方向：BFS 只沿同类扩散，所以「上一层」就在来的方向上。
            // 这里改用一个更直接的度量：沿 BFS 深度增加的方向计数，
            // 即「该列到同类方块中心的厚度」。用 dist 无法直接得到，改为逐列实测四个方向，
            // 取「垂直接触线」的那个轴 —— 接触线方向由 contacts 掩码决定。
            final int maxCheck = Math.min(16, config.minWidth() + 8);
            for (int gx = 0; gx < span; gx++)
            {
                for (int gz = 0; gz < span; gz++)
                {
                    final int idx = gx * span + gz;
                    final Kind self = kinds[idx];
                    if (self == Kind.OTHER)
                    {
                        continue;
                    }
                    // 两个轴向都量，取较长者。只要地带在任一方向够长，
                    // 2~3 格宽的海滩 / 薄沙层就不会被过渡带整条吞掉。
                    final int tx = measure(kinds, span, gx, gz, self, 0, maxCheck);
                    final int tz = measure(kinds, span, gx, gz, self, 1, maxCheck);
                    thick[idx] = Math.max(tx, tz);
                }
            }
        }

        // ---------- 5. 逐列处理 chunk 本体 ----------
        boolean changed = false;
        // 诊断用（只在 debug 日志级别下输出）：每区块统计
        // 「沙列 / 有草邻接的沙列 / 真正写入的渐变格数」
        int statsSand = 0;
        int statsGrassCt = 0;
        int statsApplied = 0;
        final int minWidth = config.minWidth();
        final int searchDepth = config.searchDepth();
        final int originX = chunkX << 4;
        final int originZ = chunkZ << 4;
        for (int dx = 0; dx < CHUNK; dx++)
        {
            final int wx = originX + dx;
            for (int dz = 0; dz < CHUNK; dz++)
            {
                final int wz = originZ + dz;
                final int idx = (dx + margin) * span + (dz + margin);

                // 与原来的 samples[idx] == null 等价：采样阶段找不到地表时 topY 就是 NO_TOP
                final int top = topY[idx];
                if (top == NO_TOP)
                {
                    continue;
                }
                // 群系白名单：恶地类整段跳过
                if (skip != null && level.getBiome(new BlockPos(wx, top, wz)).is(skip))
                {
                    continue;
                }

                final Kind selfKind = kinds[idx];
                if (selfKind == Kind.OTHER || selfKind == Kind.ROCK)
                {
                    continue;
                }

                // 地带太窄就不生成，避免把小河道两侧的小沙岸整个盖住。
                // 判定用「垂直接触线方向的厚度」，不是整块连通块的面积、也不是最窄跨度。
                if (thick[idx] < minWidth)
                {
                    continue;
                }

                if (selfKind == Kind.SAND)
                {
                    statsSand++;
                }

                final BlockState selfState = targetState[idx];
                final int selfY = targetY[idx];
                final int depth = dist[idx];

                // ---------- 沙草渐变：不需要岩层，必须放在岩石扫描之前 ----------
                // 之前它排在岩石扫描之后，而岩石扫描探不到岩层就 continue，
                // 于是「沙层比 search_depth(8) 厚」的地方（海岸沙滩正是如此）
                // 整列被跳过，渐变永远不出现；同群系内 1~2 格厚的河道沙岸却能找到岩石、
                // 正常生成 —— 这就是「同群系内生效、海岸不出现」的真正原因。
                if (depth > 0
                    && selfKind == Kind.SAND
                    && (contacts[idx] & bitOf(Kind.GRASS)) != 0
                    && config.grassToSand()
                    && depth <= config.grassRings())
                {
                    statsGrassCt++;
                    if (applySandGrass(level, selfState, wx, selfY, wz, depth))
                    {
                        changed = true;
                        statsApplied++;
                    }
                    continue;
                }

                // 向下扫一遍：同时拿到岩层名 + 紧贴岩层上方那一块。
                // 对「草方块压在沙上」的列，从底下那块沙开始扫，草方块不参与。
                String rock = null;
                int rockDepth = 0;
                for (int d = 1; d <= searchDepth; d++)
                {
                    final int qy = selfY - d;
                    if (qy < level.getMinBuildHeight())
                    {
                        break;
                    }
                    final String name = info(level.getBlockState(probe.set(wx, qy, wz)).getBlock()).rock;
                    if (name != null)
                    {
                        rock = name;
                        rockDepth = d;
                        break;
                    }
                }
                if (rock == null)
                {
                    continue; // 这一列探不到岩层，两条规则都没法确定岩石类型
                }

                // ---------- 规则一/二：水平交界 ----------
                boolean done = false;
                if (depth > 0)
                {
                    done = applyHorizontal(level, config, selfKind, selfState, contacts[idx], depth,
                        wx, selfY, wz, rock);
                }
                if (done)
                {
                    changed = true;
                    continue;
                }

                // ---------- 规则三：垂直贴岩 ----------
                // rockDepth == 1 时 aboveRock 就是目标方块本身（原代码用 !aboveRock.equals(self.pos) 挡掉）。
                if (config.rockContact() && rockDepth > 1)
                {
                    final BlockPos aboveRock = new BlockPos(wx, selfY - rockDepth + 1, wz);
                    final BlockState above = level.getBlockState(aboveRock);
                    final BlockInfo aboveInfo = info(above.getBlock());
                    if (aboveInfo.kind == Kind.SOIL || aboveInfo.kind == Kind.SAND)
                    {
                        BlockState repl = null;
                        if (aboveInfo.kind == Kind.SAND)
                        {
                            repl = lookup("tfcflorae:" + ROCKY_SAND_PREFIX + aboveInfo.last + "/" + rock);
                        }
                        else
                        {
                            // 没有对应多石变体的土壤（如 bog_iron）不做，不回退成 loam
                            final String v = normalizeVariant(aboveInfo.last);
                            if (v != null)
                            {
                                repl = lookup("tfcflorae:" + ROCKY_SOIL_PREFIX + v + "/" + rock);
                            }
                        }
                        if (repl != null && !repl.is(above.getBlock()))
                        {
                            level.setBlock(aboveRock, repl, 3);
                            changed = true;
                        }
                    }
                }
            }
        }
        if (statsGrassCt > 0 && statsApplied == 0)
        {
            tfcflorae.TFCFlorae.LOGGER.debug(
                "[surface_transition] 有草邻接沙但未写入 chunk=({}, {}) 沙列={} 草邻接沙列={} 写入={} minWidth={} rings={}",
                chunkX, chunkZ, statsSand, statsGrassCt, statsApplied,
                config.minWidth(), config.grassRings());
        }
        else if (statsApplied > 0)
        {
            tfcflorae.TFCFlorae.LOGGER.debug(
                "[surface_transition] 沙草渐变已写入 chunk=({}, {}) 沙列={} 草邻接={} 写入={}",
                chunkX, chunkZ, statsSand, statsGrassCt, statsApplied);
        }
        return changed;
    }

    /**
     * 沙草渐变：把一列沙换成由密到疏的三档沙草方块。
     * <p>
     * 这一支<b>不需要岩层</b>，所以必须在岩石扫描之前单独判断 —— 岩石扫描探不到岩层会
     * 直接跳过整列，而海岸沙滩的沙层常常比 {@code search_depth} 厚，那样渐变就永远不出现。
     */
    private static boolean applySandGrass(WorldGenLevel level, BlockState selfState, int x, int y, int z, int depth)
    {
        final BlockState sandGrass = lookup("tfcflorae:" + sandGrassFamily(depth) + info(selfState.getBlock()).last);
        if (sandGrass != null && !sandGrass.is(selfState.getBlock()))
        {
            level.setBlock(new BlockPos(x, y, z), sandGrass, 3);
            return true;
        }
        return false;
    }

    /**
     * 水平交界规则。返回是否真的改了方块。
     * <p>
     * 沙一侧的优先级：<b>挨着草</b> ＞ 挨着土/岩。挨着草时铺沙草渐变（由密到疏），否则铺多石沙。
     * <p>
     * <b>沙草渐变不参与宽度抖动</b>：环数由 {@code grass_rings} 定死，只要地带够厚就整圈铺满。
     * 之前给它加了「每 4 格抖一次」的宽度，结果最外那一环（{@code sparse_grass}）只在宽度=3 的格子里出现，
     * 沿沙滩看是「4 格有 4 格无」的虚线，也就是肉眼看到的断层。
     * 多石变体没有渐变，抖动不会破坏图案，所以照旧保留抖动。
     */
    private static boolean applyHorizontal(WorldGenLevel level, SurfaceTransitionConfig config, Kind kind,
                                           BlockState selfState, int mask, int depth, int wx, int wy, int wz,
                                           String rock)
    {
        final String last = info(selfState.getBlock()).last;
        final boolean touchGrass = (mask & bitOf(Kind.GRASS)) != 0;
        final boolean touchSoil = (mask & bitOf(Kind.SOIL)) != 0;
        final boolean touchSand = (mask & bitOf(Kind.SAND)) != 0;
        final boolean touchRock = (mask & bitOf(Kind.ROCK)) != 0;

        // ---------- 沙草渐变：固定环数，不抖动 ----------
        // 沙草方块「下方必须是沙」，所以这一支只在 self 本身就是沙方块时成立。
        // 若这一列是「草方块压在沙上」，pos 指向底下那块沙，「顶上那块草」原样保留 ——
        // 绝不会出现「草方块上面再叠一个沙草方块」。
        if (kind == Kind.SAND && touchGrass && config.grassToSand() && depth <= config.grassRings())
        {
            final BlockState sandGrass = lookup("tfcflorae:" + sandGrassFamily(depth) + last);
            if (sandGrass != null && !sandGrass.is(selfState.getBlock()))
            {
                level.setBlock(new BlockPos(wx, wy, wz), sandGrass, 3);
                return true;
            }
            return false;
        }

        // ---------- 多石变体：保留宽度抖动，让边缘不齐整 ----------
        final int rockyWidth = widthAt(config, wx, wz);
        if (depth > rockyWidth)
        {
            return false;
        }

        BlockState replacement = null;
        if (kind == Kind.SAND)
        {
            if ((touchSoil && config.dirtToSand()) || (touchRock && config.sandToRock()))
            {
                replacement = lookup("tfcflorae:" + ROCKY_SAND_PREFIX + last + "/" + rock);
            }
        }
        else if (kind == Kind.SOIL)
        {
            if ((touchSand && config.dirtToSand()) || (touchRock && config.dirtToRock()))
            {
                // 没有对应多石变体的土壤（如 bog_iron）不做，不回退成 loam
                final String v = normalizeVariant(last);
                if (v != null)
                {
                    replacement = lookup("tfcflorae:" + ROCKY_SOIL_PREFIX + v + "/" + rock);
                }
            }
        }
        else if (kind == Kind.GRASS)
        {
            if (touchRock && config.grassToRock())
            {
                final String v = normalizeVariant(last);
                if (v != null)
                {
                    replacement = lookup("tfcflorae:" + ROCKY_SOIL_PREFIX + v + "/" + rock);
                }
            }
        }

        if (replacement == null || replacement.is(selfState.getBlock()))
        {
            return false;
        }
        level.setBlock(new BlockPos(wx, wy, wz), replacement, 3);
        return true;
    }

    /**
     * 沙草渐变的三档。密度实测（顶面不透明覆盖率）：
     * {@code sand/grass} = 100%（等同 {@code tfc:grass_top}）、
     * {@code sand/dense_grass} = 41.8%、
     * {@code sand/sparse_grass} = 10.2%。
     * 所以 1 格用 grass 最密，3 格及以外用 sparse_grass 最疏。
     */
    private static String sandGrassFamily(int depth)
    {
        if (depth <= 1)
        {
            return SAND_GRASS_PREFIX;
        }
        return depth == 2 ? SAND_DENSE_GRASS_PREFIX : SAND_SPARSE_GRASS_PREFIX;
    }

    // ------------------------------------------------------------------ 图遍历

    /** 入队（顺带把 dist/contacts 写好），返回新的队尾下标。 */
    private static int relax(Kind[] kinds, int[] dist, int[] contacts, int[] queue, int tail,
                             int next, Kind self, int nd, int mask)
    {
        if (kinds[next] != self || dist[next] != -1)
        {
            return tail;
        }
        dist[next] = nd;
        contacts[next] = mask;
        queue[tail] = next;
        return tail + 1;
    }

    /** 入队（连通块洪水填充），返回新的队尾下标。 */
    private static int floodInto(Kind[] kinds, int[] comp, int[] queue, int tail, int next, Kind self, int id)
    {
        if (kinds[next] != self || comp[next] != -1)
        {
            return tail;
        }
        comp[next] = id;
        queue[tail] = next;
        return tail + 1;
    }

    /** 沿某个轴（0 = x，1 = z）数同类连续长度，含自身，最多数到 max 格。 */
    private static int measure(Kind[] kinds, int span, int gx, int gz, Kind self, int axis, int max)
    {
        int len = 1;
        for (int sign = -1; sign <= 1; sign += 2)
        {
            for (int k = 1; k <= max; k++)
            {
                final int nx = gx + (axis == 0 ? sign * k : 0);
                final int nz = gz + (axis == 1 ? sign * k : 0);
                if (nx < 0 || nz < 0 || nx >= span || nz >= span)
                {
                    break;
                }
                if (kinds[nx * span + nz] != self)
                {
                    break;
                }
                len++;
            }
        }
        return len;
    }

    /**
     * 这一类地形会不会「因为」邻接另一类地形而需要改变。
     * <p>
     * 不能直接用「类别不同」：草地挨着岩石也会判成接触，于是 {@code dist} 被点亮，
     * 但 {@code grass_to_rock} 默认关，草分支什么都不做 —— 结果就是草侧整片没有过渡，
     * 而且还会把「草 ↔ 沙」的沙侧触发挡在后面（因为沙侧靠的是同一张 {@code dist} 图）。
     * <p>
     * 这里按已确认的设计表逐对声明：
     * <pre>
     *   草 需要 沙   ← 关键：草侧必须感知沙，沙草渐变才会被触发
     *   土 需要 沙 / 岩
     *   沙 需要 草 / 土 / 岩
     *   岩 不需要任何（岩侧永远不动）
     * </pre>
     */
    private static boolean needsPair(Kind self, Kind other)
    {
        if (other == Kind.OTHER || other == self)
        {
            return false;
        }
        return switch (self)
        {
            case GRASS -> other == Kind.SAND;
            case SOIL -> other == Kind.SAND || other == Kind.ROCK;
            case SAND -> other == Kind.GRASS || other == Kind.SOIL || other == Kind.ROCK;
            case ROCK -> false;
            default -> false;
        };
    }

    private static int bitOf(Kind kind)
    {
        return switch (kind)
        {
            case GRASS -> 1;
            case SOIL -> 2;
            case SAND -> 4;
            case ROCK -> 8;
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ 缓存查询

    private static BlockInfo info(Block block)
    {
        final BlockInfo cached = BLOCK_INFO.get(block);
        if (cached != null)
        {
            return cached;
        }
        // 映射函数只做注册表查询 + 字符串运算，不碰这张表（不会触发递归更新异常）
        return BLOCK_INFO.computeIfAbsent(block, BlockInfo::new);
    }

    /** 方块类别（带缓存）。等价于 {@code classify(BuiltInRegistries.BLOCK.getKey(block))}。 */
    private static Kind kindOf(Block block)
    {
        return info(block).kind;
    }

    private static BlockState lookup(String id)
    {
        final Optional<BlockState> cached = LOOKUP_CACHE.computeIfAbsent(id, key ->
        {
            final Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(key));
            return block == Blocks.AIR ? Optional.empty() : Optional.of(block.defaultBlockState());
        });
        return cached.orElse(null);
    }

    // ------------------------------------------------------------------ 取样

    /**
     * 找这一列真正的地表方块，返回它的 y（找不到返回 {@link #NO_TOP}），
     * 并把找到的方块状态放进 {@code scratch.foundState}。
     * <p>
     * 高度图上方向上容错 2 格、向下找 4 格，取第一个「地形方块」——
     * 这样压在地表上的松散岩石、雪层、草叶、树叶都会被跳过。
     * <p>
     * 返回 y 而不是 {@link BlockPos}：调用方本来就要读同一格的 blockstate，
     * 用线程内复用的 {@link BlockPos.MutableBlockPos} 读即可，省掉每列 1~7 个 BlockPos 分配。
     */
    private static int findTop(WorldGenLevel level, int x, int z, Scratch scratch)
    {
        final BlockPos.MutableBlockPos probe = scratch.probe;
        final int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        for (int d = 2; d >= -4; d--)
        {
            final int y = surfaceY + d;
            if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight())
            {
                continue;
            }
            final BlockState state = level.getBlockState(probe.set(x, y, z));
            if (kindOf(state.getBlock()) == Kind.OTHER)
            {
                continue;
            }
            if (!level.getFluidState(probe.set(x, y + 1, z)).isEmpty())
            {
                scratch.foundState = null;
                return NO_TOP; // 水下不做
            }
            scratch.foundState = state;
            return y;
        }
        scratch.foundState = null;
        return NO_TOP;
    }

    private static Kind classify(ResourceLocation id)
    {
        final String ns = id.getNamespace();
        // 必须把 tfe 也算进来！TerraFirmaEarth 的新土壤草方块用的是 tfe: 命名空间
        // （tfe:grass/fluvisol 等），只认 tfc / tfcflorae 会把整片 TFE 新土壤地表当成 OTHER，
        // 那一带上就完全不会有任何过渡。
        if (!"tfc".equals(ns) && !"tfcflorae".equals(ns) && !"tfe".equals(ns))
        {
            return Kind.OTHER;
        }
        final String p = id.getPath();

        if (p.startsWith(ROCK_RAW_PREFIX) || p.startsWith(ROCK_GRAVEL_PREFIX))
        {
            // tfe:rock/raw/tuff_slab 这类不是整块岩石
            if (p.contains("slab") || p.contains("stairs") || p.contains("wall"))
            {
                return Kind.OTHER;
            }
            return Kind.ROCK;
        }
        // 已经是过渡方块，不重复处理
        if (p.startsWith(ROCKY_SAND_PREFIX)
            || p.startsWith(ROCKY_SOIL_PREFIX)
            || p.startsWith(SAND_GRASS_PREFIX)
            || p.startsWith(SAND_DENSE_GRASS_PREFIX)
            || p.startsWith(SAND_SPARSE_GRASS_PREFIX))
        {
            return Kind.OTHER;
        }
        if (p.startsWith("sand/"))
        {
            return Kind.SAND;
        }
        // 地表覆盖物、植物不是地形方块
        if (p.startsWith("groundcover/") || p.startsWith("plant/"))
        {
            return Kind.OTHER;
        }
        if (p.contains("grass"))
        {
            return Kind.GRASS;
        }
        // 腐殖层（TFE 的「X腐殖层」）按草处理 —— 它是有机质表土层，视觉上就是草皮那种质感，
        // 归成 SOIL 会在接沙时被换成多石土，反而更不对。
        // 注意 duff / clay_duff 两个都要，别漏 clay_duff。
        if (p.startsWith("duff/") || p.startsWith("clay_duff/"))
        {
            return Kind.GRASS;
        }
        if (p.startsWith("dirt/")
            || p.startsWith("clay/")
            || p.startsWith("mud/")
            || p.startsWith("coarse_dirt/")
            || p.startsWith("compact_dirt/")
            || p.startsWith("rooted_dirt/")
            || p.startsWith("podzol/")
            || p.startsWith("mycelium_dirt/")
            || p.startsWith("loose_mud/")
            || p.startsWith("packed_mud/")
            || p.startsWith("mossy_packed_mud/"))
        {
            return Kind.SOIL;
        }
        return Kind.OTHER;
    }

    /** 是岩层就返回岩石名（如 {@code granite}），否则 null。 */
    private static String rockName(String path)
    {
        if (path.startsWith(ROCK_RAW_PREFIX) && path.indexOf('/', ROCK_RAW_PREFIX.length()) < 0)
        {
            return path.substring(ROCK_RAW_PREFIX.length());
        }
        if (path.startsWith(ROCK_GRAVEL_PREFIX) && path.indexOf('/', ROCK_GRAVEL_PREFIX.length()) < 0)
        {
            return path.substring(ROCK_GRAVEL_PREFIX.length());
        }
        return null;
    }

    /**
     * 这一列的岩石名 → 我们模组里对应的多石方块岩石名。
     * <p>
     * 我们只给 TFC 的岩石做了 {@code rockier_compact_dirt/*} 和 {@code sand/rocky/*}。
     * TFE 的 {@code tuff} 也有 {@code tfe:rock/raw/tuff}，但我们没做 tuff 的多石变体，
     * 所以这里返回 null —— 该列跳过，不会刷出「tuff 地上长花岗岩混石土」。
     */
    private static String resolveRock(String raw)
    {
        return raw != null && ROCKY_ROCKS.contains(raw) ? raw : null;
    }

    private static String lastSegment(String path)
    {
        final int i = path.lastIndexOf('/');
        return i < 0 ? path : path.substring(i + 1);
    }

    /**
     * 把土壤变体归一到我们有 {@code rockier_compact_dirt} 的那 8 种之一。
     * <p>
     * 没有对应多石变体的（目前只有 {@code bog_iron}）返回 {@code null} ——
     * 该列跳过，<b>不回退成 loam</b>。回退会刷出「沼铁土变成壤土」这种错误方块，
     * 宁可不做过渡。
     */
    private static String normalizeVariant(String variant)
    {
        return variant != null && ROCKY_SOIL_VARIANTS.contains(variant) ? variant : null;
    }

    /** 这一列用多宽的过渡带：按 4 格粒度的位置哈希在 [widthMin, widthMax] 内取，让带子边缘不齐整。 */
    private static int widthAt(SurfaceTransitionConfig config, int x, int z)
    {
        final int span = config.widthMax() - config.widthMin();
        if (span <= 0)
        {
            return config.widthMin();
        }
        return config.widthMin() + Math.floorMod(hash(x >> 2, z >> 2), span + 1);
    }

    private static int hash(int x, int z)
    {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }
}
