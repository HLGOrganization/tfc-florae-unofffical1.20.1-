package tfcflorae;

import java.util.EnumMap;
import java.util.function.Function;
import net.dries007.tfc.util.Helpers;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig.Type;
import org.apache.commons.lang3.tuple.Pair;
import tfcflorae.common.blocks.wood.TFCFWood;

public class Config {
   public static final Config COMMON = register(Type.COMMON, Config::new);
   /** SERVER 配置，见文件末尾的 {@link Server}。 */
   public static final Server SERVER = register(Type.SERVER, Server::new);
   public final BooleanValue enableDebug;
   public final BooleanValue enableDunes;
   public final BooleanValue enableSandLayers;
   public final BooleanValue enableGravelLayers;
   public final BooleanValue enableUndergroundRivers;
   public final BooleanValue toggleCheapSandColourCalculations;
   public final IntValue maxFortressHeight;
   public final IntValue minFortressHeight;
   public final IntValue mineralGenFrequency;
   public final IntValue fruitingLeavesUpdateChance;
   public final IntValue leavesSaplingPlacementChance;
   public final IntValue leavesSaplingSpreadDistance;
   public final EnumMap<TFCFWood, IntValue> saplingGrowthDays;
   public final IntValue landBiomeSizes;
   public final IntValue earlyBiomeSizes;
   public final IntValue midBiomeSizes;
   public final IntValue lateBiomeSizes;
   public final DoubleValue foliageDecayThreshold;

   public static void init() {
   }

   private static <C> C register(Type type, Function<Builder, C> factory) {
      Pair<C, ForgeConfigSpec> specPair = new Builder().configure(factory);
      if (!Helpers.BOOTSTRAP_ENVIRONMENT) {
         ModLoadingContext.get().registerConfig(type, (IConfigSpec)specPair.getRight());
      }

      return (C)specPair.getLeft();
   }

   Config(Builder innerBuilder) {
      Function<String, Builder> builder = name -> innerBuilder.translation("tfcflorae.config.common." + name);
      innerBuilder.push("general");
      this.enableDebug = builder.apply("enableDebug").comment("Toggles debug mode").define("enableDebug", false);
      this.enableDunes = builder.apply("enableDunes")
         .comment("Toggles generation of sand dunes in deserts. Disabling this (false) will shorten world generation time.")
         .define("enableDunes", false);
      this.enableSandLayers = builder.apply("enableSandLayers")
         .comment("Toggles generation of sand layers. EXPERIMENTAL / DEFAULT OFF: the layer feature measures extremely expensive during chunk generation (it builds a ChunkHeightFiller per chunk, which allocates every biome noise sampler), and world loading becomes noticeably slower when enabled. The blocks, loot tables and recipes are always registered; only the natural world generation is gated by this. Enable only if you can accept the chunk generation cost.")
         .define("enableSandLayers", false);
      this.enableGravelLayers = builder.apply("enableGravelLayers")
         .comment("Toggles generation of gravel layers. EXPERIMENTAL / DEFAULT OFF: same perf caveat as enableSandLayers above. The blocks, loot tables and recipes are always registered; only natural world generation is gated by this.")
         .define("enableGravelLayers", false);
      this.enableUndergroundRivers = builder.apply("enableUndergroundRivers")
         .comment("Toggles generation of underground rivers.")
         .define("enableUndergroundRivers", false);
      this.toggleCheapSandColourCalculations = builder.apply("toggleCheapSandColourCalculations")
         .comment(
            "Toggles calculation method for sand colour detection. If true, then it simply checks for the colour of the block below, while false checks for every direction."
         )
         .define("toggleCheapSandColourCalculations", true);
      this.maxFortressHeight = builder.apply("maxFortressHeight")
         .comment("Heighest Y-value the Nether Fortress can generate at.")
         .defineInRange("maxFortressHeight", -170, -256, 512);
      this.minFortressHeight = builder.apply("minFortressHeight")
         .comment("Lowest Y-value the Nether Fortress can generate at.")
         .defineInRange("minFortressHeight", -220, -256, 512);
      this.mineralGenFrequency = builder.apply("mineralGenFrequency")
         .comment("How often minerals can generate near hot springs and lava.")
         .defineInRange("mineralGenFrequency", 32, 0, Integer.MAX_VALUE);
      this.fruitingLeavesUpdateChance = builder.apply("fruitingLeavesUpdateChance")
         .comment("How often seasonal/fruiting leaves should check for updates. Higher values --> slower updates.")
         .defineInRange("fruitingLeavesUpdateChance", 10, 0, Integer.MAX_VALUE);
      this.leavesSaplingPlacementChance = builder.apply("leavesSaplingPlacementChance")
         .comment("The chance for the tree leaves to spread and place saplings. Set to \"0\" to disable entirely.")
         .defineInRange("leavesSaplingPlacementChance", 200, 0, Integer.MAX_VALUE);
      this.leavesSaplingSpreadDistance = builder.apply("leavesSaplingSpreadDistance")
         .comment(
            "Distance multiplication factor of which leaves will randomly spread and place saplings, for natural regrowth of the forests, during fall and spring seasons."
         )
         .defineInRange("leavesSaplingSpreadDistance", 12, 0, 16);
      this.saplingGrowthDays = new EnumMap<>(TFCFWood.class);

      for (TFCFWood wood : TFCFWood.VALUES) {
         String valueName = String.format("%sSaplingGrowthDays", wood.getSerializedName());
         this.saplingGrowthDays
            .put(
               wood,
               builder.apply(valueName)
                  .comment(String.format("Days for a %s tree sapling to be ready to grow into a full tree.", wood.getSerializedName()))
                  .defineInRange(valueName, wood.defaultDaysToGrow(), 0, Integer.MAX_VALUE)
            );
      }

      this.landBiomeSizes = builder.apply("landBiomeSizes")
         .comment(
            new String[]{
               "The amount of times to increase land biome sizes. Setting to 0 equates to regular TFC-sized land biomes.",
               "Game needs to restart in order to take effect."
            }
         )
         .defineInRange("landBiomeSizes", 1, 0, 64);
      this.earlyBiomeSizes = builder.apply("earlyBiomeSizes")
         .comment(
            new String[]{
               "The amount of times to increase all biome sizes, after generating oceans, and prior to making edge biomes.",
               "This settings stacks on top of \"landBiomeSizes\", so choose wisely. Setting to 0 equates to smaller than regular TFC biome sizes.",
               "Game needs to restart in order to take effect."
            }
         )
         .defineInRange("earlyBiomeSizes", 1, 0, 64);
      this.midBiomeSizes = builder.apply("midBiomeSizes")
         .comment(
            new String[]{
               "The amount of times to increase all biome sizes, after generating edge-biomes and before final biome expansions.",
               "This settings stacks on top of \"earlyBiomeSizes\", so choose wisely. Setting to 0 equates to smaller than regular TFC biome sizes.",
               "Game needs to restart in order to take effect."
            }
         )
         .defineInRange("midBiomeSizes", 1, 0, 64);
      this.lateBiomeSizes = builder.apply("lateBiomeSizes")
         .comment(
            new String[]{
               "The amount of times to increase all biome sizes, during the final touches.",
               "This includes beaches, shores, lakes and similar garnishes. This settings stacks on top of \"midBiomeSizes\", so choose wisely.",
               "Setting to 0 equates to smaller than regular TFC biome sizes. Game needs to restart in order to take effect."
            }
         )
         .defineInRange("lateBiomeSizes", 4, 0, 64);
      this.foliageDecayThreshold = builder.apply("foliageDecayThreshold")
         .comment(
            "Mean temperature over the last 24 days, at which foliage will \"decay\" for it to later return to normal, when the temperature rises past the set threshold value."
         )
         .defineInRange("foliageDecayThreshold", -4.0, -20.0, 30.0);
   }

   /**
    * SERVER 配置。
    * <p>
    * 写入位置：<b>{@code <游戏目录>/saves/<世界存档>/serverconfig/tfcflorae-server.toml}</b>
    * （Forge 47.x：{@code ServerLifecycleHooks.SERVERCONFIG} = {@code LevelResource("serverconfig")}，
    * SERVER 配置是<b>每个世界存档一份</b>，不在 {@code config/} 下；{@code config/} 只放 COMMON / CLIENT）。
    * 文件不存在时会先用 {@code defaultconfigs/tfcflorae-server.toml}（若有），否则由本 spec 生成默认内容。
    * <p>
    * 生效时机：世界启动时（server about to start）读盘，值加载后 {@code ConfigValue} 会缓存，
    * 下一次加载时清缓存；Forge 47.x 没有配置文件监听，所以改完必须退出世界重进（或重启游戏）。
    */
   public static final class Server {
      /** 地面蘑菇（{@link tfcflorae.common.blocks.plant.TFCFPlant.BlockType#FUNGI}）是否蔓延 + 是否做菌丝转化。 */
      public final BooleanValue fungiSpread;

      Server(Builder innerBuilder) {
         Function<String, Builder> builder = name -> innerBuilder.translation("tfcflorae.config.server." + name);
         innerBuilder.push("server");
         this.fungiSpread = builder.apply("fungiSpread")
            .comment(
               new String[]{
                  "地面蘑菇是否蔓延（含菌丝转化）。/ Whether ground fungi may spread (including mycelium conversion).",
                  "true  = 向外长出新蘑菇，并把脚下的土 / 沼铁转成菌丝（默认，即硬编码关掉蔓延之前的行为）。",
                  "        Grow new mushroom blocks outward and turn dirt / bog iron underneath into mycelium (default; same as before the hard-coded spread disable).",
                  "false = 不蔓延、不转化，只保留 AGE 生长。/ No spreading and no conversion; AGE growth only.",
                  "影响范围：仅地面蘑菇（BlockType.FUNGI）。附生菌 / 垂挂菌不走这个开关。/ Scope: ground fungi only; epiphyte and hanging fungi are unaffected.",
                  "本项是 SERVER 配置，每份世界存档各一份；改完需退回主菜单重进世界（或重启游戏）。/ This is a per-world SERVER config; re-enter the world (or restart) after editing."
               }
            )
            .define("fungiSpread", true);
      }
   }
}
