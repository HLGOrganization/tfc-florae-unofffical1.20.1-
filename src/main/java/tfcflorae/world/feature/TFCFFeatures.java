package tfcflorae.world.feature;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.dries007.tfc.world.feature.tree.RandomTreeConfig;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import tfcflorae.world.feature.tree.BambooLeavesDecorator;
import tfcflorae.world.feature.tree.TemplateTreeFeature;

/**
 * TFC Florae 的 worldgen 注册表。
 * <p>
 * 树木相关注册：{@code template_tree}（模板树）、
 * {@code bamboo_leaves}（竹叶装饰器）。普通树木仍然只用 TFC 的 {@code tfc:random_tree}，
 * 形状来自 data/tfcflorae/structures 下的结构模板。
 */
public final class TFCFFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
        DeferredRegister.create(ForgeRegistries.FEATURES, "tfcflorae");

    public static final TFCFAbstractDeferredRegistry<TreeDecoratorType<?>> LEAF_DECOR =
        TFCFDeferredRegistry.create(Registries.TREE_DECORATOR_TYPE, "tfcflorae");

    public static final Supplier<TreeDecoratorType<BambooLeavesDecorator>> BAMBOO_LEAVES = LEAF_DECOR.register(
        "bamboo_leaves", () -> new TreeDecoratorType<>(BambooLeavesDecorator.CODEC)
    );


    public static final RegistryObject<TemplateTreeFeature> TEMPLATE_TREE =
        register("template_tree", TemplateTreeFeature::new, RandomTreeConfig.CODEC);

    /**
     * 地表过渡带：在 岩 / 土 / 沙 三类表层的交界处铺 2-3 格宽的「多石」变体。
     * 挂在 {@code #tfc:in_biome/top_layer_modification} 上，覆盖 TFC 全部群系。
     */
    public static final RegistryObject<SurfaceTransitionFeature> SURFACE_TRANSITION =
        register("surface_transition", SurfaceTransitionFeature::new, SurfaceTransitionConfig.CODEC);

    /** 石柱 / 岩柱（radius=0 为单根立柱，radius>0 为成片柱群）。 */
    public static final RegistryObject<RockColumnFeature> ROCK_COLUMN =
        register("rock_column", RockColumnFeature::new, RockColumnFeatureConfig.CODEC);

    /** 间歇泉簇。 */
    public static final RegistryObject<GeyserClusterFeature> GEYSER_CLUSTER =
        register("geyser_cluster", GeyserClusterFeature::new, GeyserClusterFeatureConfig.CODEC);

    /**
     * 砾石层 / 沙层：在 OCEAN_FLOOR 上按当地岩石铺 0~7 层 {@code rock/gravel_layer/<岩石>} /
     * {@code sand/sand_layer/<颜色>}（1.18.2 {@code tfcflorae:gravel_layer} / {@code tfcflorae:sand_layer} 的移植）。
     * 由 {@code data/tfcflorae/forge/biome_modifier/{gravel_layer,sand_layer}.json} 挂到
     * {@code underground_structures} 步骤（与 1.18 的 {@code tfc:in_biome/underground_structures} 一致）。
     */
    public static final RegistryObject<GravelLayerFeature> GRAVEL_LAYER =
        register("gravel_layer", GravelLayerFeature::new, NoneFeatureConfiguration.CODEC);

    public static final RegistryObject<SandLayerFeature> SAND_LAYER =
        register("sand_layer", SandLayerFeature::new, NoneFeatureConfiguration.CODEC);

    private TFCFFeatures() {}

    private static <C extends FeatureConfiguration, F extends Feature<C>> RegistryObject<F> register(
        String name, Function<Codec<C>, F> factory, Codec<C> codec
    ) {
        return FEATURES.register(name, () -> factory.apply(codec));
    }
}
