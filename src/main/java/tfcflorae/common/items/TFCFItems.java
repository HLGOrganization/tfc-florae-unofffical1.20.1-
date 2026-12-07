package tfcflorae.common.items;
import net.minecraft.core.registries.Registries;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.dries007.tfc.common.TFCCreativeTabs;
import net.dries007.tfc.common.blocks.Gem;
import net.dries007.tfc.common.blocks.rock.RockCategory;
import net.dries007.tfc.common.blocks.soil.SoilBlockType.Variant;
import net.dries007.tfc.common.blocks.wood.Wood.BlockType;
import net.dries007.tfc.common.entities.TFCEntities;
import net.dries007.tfc.common.items.JugItem;
import net.dries007.tfc.common.items.MoldItem;
import net.dries007.tfc.common.items.TFCMinecartItem;
import net.dries007.tfc.common.items.VesselItem;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.Metal.ItemType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import tfcflorae.common.blocks.TFCFBlocks;
import tfcflorae.common.blocks.ceramics.Clay;
import tfcflorae.common.blocks.rock.Mineral;
import tfcflorae.common.blocks.rock.TFCFOre;
import tfcflorae.common.blocks.rock.TFCFRock;
import tfcflorae.common.blocks.soil.Colors;
import tfcflorae.common.blocks.soil.TFCFSoil;
import tfcflorae.common.blocks.wood.TFCFWood;
import tfcflorae.common.entities.TFCFBoat;
import tfcflorae.common.entities.TFCFEntities;

public final class TFCFItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "tfcflorae");
   public static final Map<Colors, RegistryObject<Item>> WEATHERED_TERRACOTTA = Helpers.mapOfKeys(
      Colors.class, type -> register("sand/weathered_terracotta_shard/" + type.name(), TFCCreativeTabs.EARTH)
   );
   public static final RegistryObject<Item> COKE = register("ore/coke", TFCCreativeTabs.ORES);
   public static final Map<TFCFOre, RegistryObject<Item>> ORES = Helpers.mapOfKeys(
      TFCFOre.class, ore -> !ore.isGraded() && ore != TFCFOre.ANTHRACITE, type -> register("ore/" + type.name(), TFCCreativeTabs.ORES)
   );
   public static final Map<TFCFOre, Map<TFCFOre.Grade, RegistryObject<Item>>> GRADED_ORES = Helpers.mapOfKeys(
      TFCFOre.class,
      TFCFOre::isGraded,
      ore -> Helpers.mapOfKeys(TFCFOre.Grade.class, grade -> register("ore/" + grade.name() + "_" + ore.name(), TFCCreativeTabs.ORES))
   );
   public static final Map<TFCFPowder, RegistryObject<Item>> POWDERS = Helpers.mapOfKeys(
      TFCFPowder.class, powder -> powder != TFCFPowder.ANTHRACITE,
      powder -> register("powder/" + powder.name(), TFCCreativeTabs.MISC)
   );
   public static final RegistryObject<Item> BOG_IRON = register("ore/small_bog_iron", TFCCreativeTabs.ORES);
   public static final RegistryObject<Item> GLOWSTONE_SHARDS = register("crystal/shard/glowstone", TFCCreativeTabs.ORES);
   public static final Map<Gem, RegistryObject<Item>> GEM_SHARDS = Helpers.mapOfKeys(
      Gem.class,
      gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY,
      gem -> register("crystal/shard/" + gem.name(), TFCCreativeTabs.ORES)
   );
   public static final Map<Mineral, RegistryObject<Item>> MINERALS = Helpers.mapOfKeys(
      Mineral.class, mineral -> register("mineral/" + mineral.name(), TFCCreativeTabs.ORES)
   );
   public static final Map<Clay, RegistryObject<Item>> CLAY_MINERALS = Helpers.mapOfKeys(
      Clay.class, Clay::hasRock, mineral -> register("mineral/" + mineral.name(), TFCCreativeTabs.ORES)
   );
   public static final Map<TFCFRock, RegistryObject<Item>> BRICKS = Helpers.mapOfKeys(
      TFCFRock.class,
      // tuff 的砖由 TFE 提供，TFCF 不再重复注册物品
      type -> type != TFCFRock.TUFF,
      type -> register("brick/" + type.name(), TFCCreativeTabs.ROCKS)
   );
   public static final Map<TFCFFood, RegistryObject<Item>> FOOD = foodMapper();
   public static final Map<TFCFWood, RegistryObject<Item>> LUMBER = lumberWoodMapper();
   public static final Map<TFCFWood, RegistryObject<Item>> SUPPORTS = supportWoodMapper();
   public static final Map<TFCFWood, RegistryObject<Item>> BOATS = boatsWoodMapper();
   public static final Map<TFCFWood, RegistryObject<Item>> CHEST_MINECARTS = minecartChestWoodMapper();
   public static final Map<TFCFWood, RegistryObject<Item>> SIGNS = signWoodMapper();
   public static final RegistryObject<Item> HUMUS_MUD_BRICK = register("mud_brick/humus", TFCCreativeTabs.DECORATIONS);
   /* ----------------------------------------------------------------------------------------------
    * 陶瓷物品表
    *
    * 规则：**一张表 = 一种物件形态**，key 只有 {@link Clay} 一个维度，所以组合天然唯一，
    * 不存在「两个维度共用一个 key、后写覆盖前写」的问题。unfired / fired 一律拆成两张表，
    * 与父模组 TFC 的 UNFIRED_MOLDS / MOLDS、UNFIRED_GLAZED_VESSELS / GLAZED_VESSELS 同构。
    *
    * 这里只声明空表，全部由紧随其后的 static 块按拆分前的顺序填充。静态初始化按**文本顺序**
    * 执行，唯一的填充入口留在原来那四张表（CLAY_ITEMS / CLAY_POTS / CLAY_VESSELS / CLAY_MOLDS）
    * 所在的声明位置，所以物品注册顺序与拆分前逐条一致（注册表 id、创造模式物品栏排序不变）。
    * ---------------------------------------------------------------------------------------------- */
   public static final Map<Clay, RegistryObject<Item>> CLAY_BALLS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_BRICKS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_FIRED_BRICKS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_FLOWER_POTS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_PANS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_BOWLS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_FIRED_BOWLS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_JUGS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_FIRED_JUGS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_POTS = new HashMap<>();
   /**
    * 已烧制的陶锅物品（{@code tfcflorae:ceramic/<clay>/fired/pot}）。
    * 与 TFC 的 {@code tfc:ceramic/pot} 对应：它是"物品"，方块形态另外注册在
    * {@link TFCFBlocks#CLAY_POTS}（{@code tfcflorae:ceramic/<clay>/pot}）。
    */
   public static final Map<Clay, RegistryObject<Item>> CLAY_POTS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_SPINDLE_HEADS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_FIRED_SPINDLE_HEADS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_VESSELS = new HashMap<>();
   public static final Map<Clay, RegistryObject<Item>> CLAY_FIRED_VESSELS = new HashMap<>();
   /** 未烧制的大缸物品；烧制后是方块 {@link TFCFBlocks#CLAY_LARGE_VESSELS}，物品由该方块的 BlockItem 提供。 */
   public static final Map<Clay, RegistryObject<Item>> CLAY_UNFIRED_LARGE_VESSELS = new HashMap<>();
   public static final Map<Clay, Map<DyeColor, RegistryObject<Item>>> CLAY_UNFIRED_GLAZED_VESSELS = new HashMap<>();
   public static final Map<Clay, Map<DyeColor, RegistryObject<Item>>> CLAY_FIRED_GLAZED_VESSELS = new HashMap<>();
   public static final Map<Clay, Map<ItemType, RegistryObject<Item>>> CLAY_UNFIRED_MOLDS = new HashMap<>();
   public static final Map<Clay, Map<ItemType, RegistryObject<Item>>> CLAY_FIRED_MOLDS = new HashMap<>();

   static {
      registerClayBalls();
      registerClayItemFamilies();
      registerClayPots();
      registerClayGlazedVessels();
      registerClayMolds();
   }

   public static final Map<Variant, RegistryObject<Item>> SOIL_PILE_TFC = Helpers.mapOfKeys(
      Variant.class, variant -> register("soil_pile/" + variant.name(), TFCCreativeTabs.EARTH)
   );
   public static final Map<TFCFSoil.TFCFVariant, RegistryObject<Item>> SOIL_PILE_TFCF = Helpers.mapOfKeys(
      TFCFSoil.TFCFVariant.class, variant -> register("soil_pile/" + variant.name(), TFCCreativeTabs.EARTH)
   );
   public static final RegistryObject<Item> BRUSHES = register(
      "tools/brush", (Supplier<Item>)(() -> new BrushItem(new Properties().stacksTo(1).durability(250)))
   );
   public static final RegistryObject<Item> WALKING_CANES = register(
      "tools/walking_cane", (Supplier<Item>)(() -> new WalkingCaneItem(new Properties().stacksTo(1).durability(200)))
   );
   public static final RegistryObject<Item> MULBERRY_LEAVES = register("wood/leaf/mulberry", TFCCreativeTabs.MISC);
   public static final RegistryObject<Item> SILK_MOTH_EGG = register("animal/product/silk_moth_egg", TFCCreativeTabs.MISC);
   public static final RegistryObject<Item> SILK_WORM_HATCHERY = register("animal/product/silk_moth_hatchery", TFCCreativeTabs.MISC);
   public static final RegistryObject<Item> SILK_WORM = register("animal/product/silk_worm", TFCCreativeTabs.MISC);
   public static final RegistryObject<Item> SILK_WORM_COCOON = register("animal/product/silk_worm_cocoon", TFCCreativeTabs.MISC);
   public static final RegistryObject<Item> SILK_WORM_COCOON_BOILED = register("animal/product/silk_worm_cocoon_boiled", TFCCreativeTabs.MISC);
   // 蝌蚪桶随蝌蚪一起移除

   public static final RegistryObject<Item> SILKMOTH_EGG = registerSpawnEgg(TFCFEntities.SILKMOTH, 14126807, 14286841);
   // 青蛙 / 蝌蚪 / 鹦鹉刷怪蛋已随实体移除



   public TFCFItems() {
   }

   /** 每个黏土的黏土球（{@code ceramic/<clay>/clay}）。 */
   private static void registerClayBalls() {
      for (Clay clay : Clay.values()) {
         if (!clay.hasRock()) {
            String clayName = clay.getSerializedName().toLowerCase(Locale.ROOT);
            CLAY_BALLS.put(clay, register("ceramic/" + clayName + "/clay", TFCCreativeTabs.MISC));
         }
      }
   }

   /**
    * 每个黏土的 14 件套（砖 / 花盆 / 平底锅 / 碗 / 壶 / 锅 / 纺锤头 / 容器 / 大缸）。
    * <p>
    * 顺序 = 注册顺序，别重排。拆分前这里 14 次 {@code put} 全部写同一个 clay 键，
    * 前 13 条被覆盖，map 里只剩 {@code unfired/large_vessel}；现在一件一表，互不覆盖。
    * 已烧制的锅不在这里注册（见 {@link #registerClayPots()}）。
    */
   private static void registerClayItemFamilies() {
      for (Clay clay : Clay.values()) {
         if (!clay.hasRock()) {
            String clayName = clay.getSerializedName().toLowerCase(Locale.ROOT);
            CLAY_UNFIRED_BRICKS.put(clay, register("ceramic/" + clayName + "/unfired_brick", TFCCreativeTabs.MISC));
            CLAY_FIRED_BRICKS.put(clay, register("ceramic/" + clayName + "/fired_brick", TFCCreativeTabs.MISC));
            CLAY_UNFIRED_FLOWER_POTS.put(clay, register("ceramic/" + clayName + "/unfired/flower_pot", TFCCreativeTabs.MISC));
            CLAY_UNFIRED_PANS.put(clay, register("ceramic/" + clayName + "/unfired/pan", TFCCreativeTabs.MISC));
            CLAY_UNFIRED_BOWLS.put(clay, register("ceramic/" + clayName + "/unfired/bowl", TFCCreativeTabs.MISC));
            CLAY_FIRED_BOWLS.put(clay, register("ceramic/" + clayName + "/fired/bowl", TFCCreativeTabs.MISC));
            CLAY_UNFIRED_JUGS.put(clay, register("ceramic/" + clayName + "/unfired/jug", TFCCreativeTabs.MISC));
            CLAY_FIRED_JUGS.put(
               clay,
               register(
                  "ceramic/" + clayName + "/fired/jug",
                  (Supplier<Item>)(() -> new JugItem(
                        new Properties().stacksTo(1),
                        TFCConfig.SERVER.jugCapacity::get,
                        net.dries007.tfc.common.TFCTags.Fluids.USABLE_IN_JUG
                     ))
               )
            );
            CLAY_UNFIRED_POTS.put(clay, register("ceramic/" + clayName + "/unfired/pot", TFCCreativeTabs.MISC));
            // 已烧制的锅由 registerClayPots() 注册，这里只留 clay -> unfired/pot 的映射
            CLAY_UNFIRED_SPINDLE_HEADS.put(clay, register("ceramic/" + clayName + "/unfired/spindle_head", TFCCreativeTabs.MISC));
            CLAY_FIRED_SPINDLE_HEADS.put(clay, register("ceramic/" + clayName + "/fired/spindle_head", TFCCreativeTabs.MISC));
            CLAY_UNFIRED_VESSELS.put(clay, register("ceramic/" + clayName + "/unfired/vessel", TFCCreativeTabs.MISC));
            CLAY_FIRED_VESSELS.put(
               clay,
               register(
                  // 与 TFC 一致：VesselItem 内部固定返回 1（覆写 getMaxStackSize），Properties 不再写 stacksTo
                  "ceramic/" + clayName + "/fired/vessel", (Supplier<Item>)(() -> new VesselItem(new Properties()))
               )
            );
            CLAY_UNFIRED_LARGE_VESSELS.put(clay, register("ceramic/" + clayName + "/unfired/large_vessel", TFCCreativeTabs.MISC));
         }
      }
   }

   /** 每个黏土的已烧制陶锅物品（{@code ceramic/<clay>/fired/pot}）。 */
   private static void registerClayPots() {
      for (Clay clay : Clay.values()) {
         if (!clay.hasRock()) {
            String clayName = clay.getSerializedName().toLowerCase(Locale.ROOT);
            CLAY_POTS.put(clay, register("ceramic/" + clayName + "/fired/pot", TFCCreativeTabs.MISC));
         }
      }
   }

   /**
    * 每个黏土 × 16 种颜色的染色容器：未烧制与已烧制各一张表。
    * <p>
    * 拆分前 {@code subMap.put(color, ...)} 被写两次（unfired 然后 fired），
    * 未烧制的那条被覆盖 —— 现在两张表各留一份。
    */
   private static void registerClayGlazedVessels() {
      for (Clay clay : Clay.values()) {
         if (!clay.hasRock()) {
            Map<DyeColor, RegistryObject<Item>> unfired = new HashMap<>();
            Map<DyeColor, RegistryObject<Item>> fired = new HashMap<>();

            for (DyeColor color : DyeColor.values()) {
               String clayName = clay.getSerializedName().toLowerCase(Locale.ROOT);
               String colorName = color.name().toLowerCase(Locale.ROOT);
               unfired.put(color, register("ceramic/" + clayName + "/unfired/glazed_vessel/" + colorName, TFCCreativeTabs.MISC));
               fired.put(
                  color,
                  register(
                     "ceramic/" + clayName + "/fired/glazed_vessel/" + colorName,
                     // VesselItem 自带 getMaxStackSize = 1，与 TFC 一样不在 Properties 里设 stacksTo
                     (Supplier<Item>)(() -> new VesselItem(new Properties()))
                  )
               );
            }

            CLAY_UNFIRED_GLAZED_VESSELS.put(clay, unfired);
            CLAY_FIRED_GLAZED_VESSELS.put(clay, fired);
         }
      }
   }

   /**
    * 每个黏土 × 每种有模具的工具类型：未烧制与已烧制各一张表
    * （对齐 TFC 的 {@code UNFIRED_MOLDS} / {@code MOLDS}）。
    * <p>
    * 拆分前 {@code subMap.put(type, ...)} 被写两次（unfired 然后 fired），
    * 未烧制的那条被覆盖 —— 现在两张表各留一份。
    */
   private static void registerClayMolds() {
      for (Clay clay : Clay.values()) {
         if (!clay.hasRock()) {
            Map<ItemType, RegistryObject<Item>> unfired = new HashMap<>();
            Map<ItemType, RegistryObject<Item>> fired = new HashMap<>();

            for (ItemType type : ItemType.values()) {
               if (type.hasMold()) {
                  String clayName = clay.getSerializedName().toLowerCase(Locale.ROOT);
                  String typeName = type.name().toLowerCase(Locale.ROOT);
                  unfired.put(type, register("ceramic/" + clayName + "/unfired/mold/" + typeName, TFCCreativeTabs.MISC));
                  // 已烧制的模具必须留默认 Properties（maxStackSize = 64），不要写 .stacksTo(1)。
                  // TFC 的 MoldItem 自己覆写了 getMaxStackSize(ItemStack)：只有 tank 里有金属时返回 1，
                  // 空模具返回 super.getMaxStackSize(stack)（即 64）。写成 stacksTo(1) 会把空模具也锁死成 1。
                  fired.put(
                     type,
                     register(
                        "ceramic/" + clayName + "/fired/mold/" + typeName,
                        (Supplier<Item>)(() -> new MoldItem(type, new Properties()))
                     )
                  );
               }
            }

            CLAY_UNFIRED_MOLDS.put(clay, unfired);
            CLAY_FIRED_MOLDS.put(clay, fired);
         }
      }
   }

   private static Map<TFCFWood, RegistryObject<Item>> lumberWoodMapper() {
      Map<TFCFWood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFWood wood : TFCFWood.class.getEnumConstants()) {
         if (TFCFBlocks.WOODS.get(wood) != null) {
            Map.put(wood, register("wood/lumber/" + wood.name(), TFCCreativeTabs.WOOD));
         }
      }

      return Map;
   }

   private static Map<TFCFWood, RegistryObject<Item>> supportWoodMapper() {
      Map<TFCFWood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFWood wood : TFCFWood.class.getEnumConstants()) {
         if (TFCFBlocks.WOODS.get(wood) != null) {
            Map.put(
               wood,
               register(
                  "wood/support/" + wood.name(),
                  (Supplier<Item>)(() -> new StandingAndWallBlockItem(
                        (Block)TFCFBlocks.WOODS.get(wood).get(BlockType.VERTICAL_SUPPORT).get(),
                        (Block)TFCFBlocks.WOODS.get(wood).get(BlockType.HORIZONTAL_SUPPORT).get(),
                        new Properties(),
                        net.minecraft.core.Direction.DOWN
                     ))
               )
            );
         }
      }

      return Map;
   }

   private static Map<TFCFWood, RegistryObject<Item>> boatsWoodMapper() {
      Map<TFCFWood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFWood wood : TFCFWood.class.getEnumConstants()) {
         if (TFCFBlocks.WOODS.get(wood) != null) {
            if (wood == TFCFWood.BAMBOO) {
               Map.put(
                  wood,
                  register(
                     "wood/boat/" + wood.name(),
                     (Supplier<Item>)(() -> new TFCFBoatItem(
                           (Supplier<? extends EntityType<TFCFBoat>>)TFCFEntities.BOATS.get(wood), new Properties()
                        ))
                  )
               );
            } else {
               Map.put(
                  wood,
                  register(
                     "wood/boat/" + wood.name(),
                     (Supplier<Item>)(() -> new TFCFBoatItem(
                           (Supplier<? extends EntityType<TFCFBoat>>)TFCFEntities.BOATS.get(wood), new Properties()
                        ))
                  )
               );
            }
         }
      }

      return Map;
   }

   private static Map<TFCFWood, RegistryObject<Item>> minecartChestWoodMapper() {
      Map<TFCFWood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFWood wood : TFCFWood.class.getEnumConstants()) {
         if (TFCFBlocks.WOODS.get(wood) != null) {
            Map.put(
               wood,
               register(
                  "wood/chest_minecart/" + wood.name(),
                  (Supplier<Item>)(() -> new TFCMinecartItem(
                        new Properties(),
                        TFCEntities.CHEST_MINECART,
                        () -> ((Block)TFCFBlocks.WOODS.get(wood).get(BlockType.CHEST).get()).asItem()
                     ))
               )
            );
         }
      }

      return Map;
   }

   private static Map<TFCFWood, RegistryObject<Item>> signWoodMapper() {
      Map<TFCFWood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFWood wood : TFCFWood.class.getEnumConstants()) {
         if (TFCFBlocks.WOODS.get(wood) != null) {
            Map.put(
               wood,
               register(
                  "wood/sign/" + wood.name(),
                  (Supplier<Item>)(() -> new SignItem(
                        new Properties(),
                        (Block)TFCFBlocks.WOODS.get(wood).get(BlockType.SIGN).get(),
                        (Block)TFCFBlocks.WOODS.get(wood).get(BlockType.WALL_SIGN).get()
                     ))
               )
            );
         }
      }

      return Map;
   }

   private static Map<TFCFFood, RegistryObject<Item>> foodMapper() {
      Map<TFCFFood, RegistryObject<Item>> Map = new HashMap<>();

      for (TFCFFood food : TFCFFood.class.getEnumConstants()) {
         if (food.hasEffect()) {
            if (food == TFCFFood.DRAGONBERRY) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.POISON, 50, 0), 0.3F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_SULPHUR_SHELF) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 300, 0), 0.25F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_TURKEY_TAIL) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.BLINDNESS, 300, 0), 0.25F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_AMANITA) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.WITHER, 150, 1), 1.0F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_DEATH_CAP) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.WITHER, 150, 1), 1.0F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_WOOLLY_GOMPHUS) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 0.5F)
                                    .effect(new MobEffectInstance(MobEffects.POISON, 300, 0), 0.25F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_CHANTERELLE) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0), 0.5F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_STINKHORN) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.UNLUCK, 200, 0), 0.5F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_INDIGO_MILK_CAP) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.WATER_BREATHING, 50, 0), 0.3F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_LIONS_MANE) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.REGENERATION, 75, 0), 0.3F)
                                    .effect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0), 0.4F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else if (food == TFCFFood.ROASTED_BLACK_POWDERPUFF) {
               Map.put(
                  food,
                  register(
                     "food/" + food.name(),
                     (Supplier<Item>)(() -> new Item(
                           new Properties()
                              .food(
                                 new Builder()
                                    .nutrition(4)
                                    .saturationMod(0.3F)
                                    .effect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0), 0.5F)
                                    .alwaysEat()
                                    .build()
                              )
                              
                        ))
                  )
               );
            } else {
               Map.put(food, register("food/" + food.name(), (Supplier<Item>)(() -> new Item(food.createProperties()))));
            }
         } else {
            Map.put(food, register("food/" + food.name(), (Supplier<Item>)(() -> new Item(food.createProperties()))));
         }
      }

      return Map;
   }

   private static Properties prop() {
      return new Properties();
   }

   private static <T extends EntityType<? extends Mob>> RegistryObject<Item> registerSpawnEgg(RegistryObject<T> entity, int color1, int color2) {
      return register(
         "spawn_egg/" + entity.getId().getPath(),
         (Supplier<Item>)(() -> new ForgeSpawnEggItem(entity, color1, color2, new Properties()))
      );
   }

   private static RegistryObject<Item> register(String name, TFCCreativeTabs.CreativeTabHolder group) {
      return register(name, (Supplier<Item>)(() -> new Item(new Properties())));
   }

   private static <T extends Item> RegistryObject<T> register(String name, Supplier<T> item) {
      return ITEMS.register(name.toLowerCase(Locale.ROOT), item);
   }
}
