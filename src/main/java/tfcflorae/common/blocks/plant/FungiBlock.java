package tfcflorae.common.blocks.plant;

import java.util.Map;
import net.minecraft.util.RandomSource;
import net.dries007.tfc.common.blocks.ExtendedProperties;
import net.dries007.tfc.common.blocks.TFCBlockStateProperties;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.plant.TFCBushBlock;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.blocks.soil.SoilBlockType;
import net.dries007.tfc.common.blocks.soil.SoilBlockType.Variant;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.Season;
import net.dries007.tfc.util.registry.RegistryPlant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.RegistryObject;
import tfcflorae.Config;
import tfcflorae.client.particle.TFCFParticles;
import tfcflorae.common.blocks.TFCFBlocks;
import tfcflorae.common.blocks.soil.TFCFSoil;
import tfcflorae.util.TFCFHelpers;

public abstract class FungiBlock extends TFCBushBlock {
   public static final IntegerProperty AGE = TFCBlockStateProperties.AGE_3;
   protected static final VoxelShape PLANT_SHAPE = box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
   public final TFCFPlant plantTFCF;
   public boolean canWalkThroughEffortlessly;

   public static FungiBlock create(final RegistryPlant plant, TFCFPlant plantTFCF, ExtendedProperties properties) {
      return new FungiBlock(properties, plantTFCF) {
         @Override
         public RegistryPlant getPlant() {
            return plant;
         }
      };
   }

   protected FungiBlock(ExtendedProperties properties, TFCFPlant plantTFCF) {
      super(properties);
      this.plantTFCF = plantTFCF;
      BlockState stateDefinition = (BlockState)((BlockState)this.getStateDefinition().any()).setValue(AGE, 0);
      IntegerProperty stageProperty = this.getPlant().getStageProperty();
      if (stageProperty != null) {
         stateDefinition = (BlockState)stateDefinition.setValue(stageProperty, 0);
      }

      this.registerDefaultState(stateDefinition);
   }

   /** 平均每多少次 animateTick 才真冒一次孢子；调小 = 更密。 */
   public static final int SPORE_TICK_CHANCE = 6;

   /** 一次最多冒几颗（1 ~ 本值）。 */
   private static final int SPORE_MAX_COUNT = 2;

   /** 孢子水平散布半径上限（格）。原来直接用 sporeSpread，最大 6 格。 */
   private static final int SPORE_MAX_RADIUS = 3;

   /**
    * 菌类孢子粒子。四种菌方块（{@link FungiBlock} / {@link FungiEpiphyteBlock} /
    * {@link FungiEpiphyteSolidBlock} / {@link FungiEpiphyteCeilingBlock}）共用这一份实现，
    * 别再各自复制一份 —— 之前的四份副本一字不差，改密度要改四处，改漏一处就会出现
    * 「有的菌还在下粒子雨」。
    * <p>
    * 密度：旧实现是 {@code for (l = 0; l <= sporeSpread + rand(3); l++)}，即每次
    * animateTick 冒 {@code sporeSpread+1 ~ sporeSpread+3} 颗（spread=2 时 3~5 颗、
    * spread=6 时 7~9 颗），配合 500~1000 tick 的寿命，单株就有上千颗粒子悬在空中。
    * 现在先过一道 1/{@link #SPORE_TICK_CHANCE} 的概率闸，每次只冒 1~2 颗。
    */
   public static void spawnSpores(BlockState state, Level level, BlockPos pos, RandomSource random, TFCFPlant plant) {
      if (plant == null || plant.getSporeColor() == -1) {
         return;
      }
      if (level.getRawBrightness(pos, 0) <= 9) {
         return;
      }
      final Season season = Calendars.get(level).getCalendarMonthOfYear().getSeason();
      if (season != Season.SUMMER && season != Season.FALL) {
         return;
      }
      if (random.nextInt(SPORE_TICK_CHANCE) != 0) {
         return;
      }

      final int i = pos.getX();
      final int j = pos.getY();
      final int k = pos.getZ();
      final int radius = Mth.clamp(plant.getSporeSpread(), 1, SPORE_MAX_RADIUS);
      final MutableBlockPos mutablePos = new MutableBlockPos();

      for (int l = 0; l < 1 + random.nextInt(SPORE_MAX_COUNT); l++) {
         mutablePos.set(i + Mth.nextInt(random, -radius, radius), j - random.nextInt(radius + 1), k + Mth.nextInt(random, -radius, radius));
         BlockState blockstate = level.getBlockState(mutablePos);
         if (!blockstate.isCollisionShapeFullBlock(level, mutablePos)) {
            level.addParticle(
               new BlockParticleOption((ParticleType)TFCFParticles.FALLING_SPORE.get(), state),
               (double)mutablePos.getX() + random.nextDouble(),
               (double)mutablePos.getY() + random.nextDouble(),
               (double)mutablePos.getZ() + random.nextDouble(),
               0.0,
               0.0,
               0.0
            );
         }
      }
   }

   /**
    * 空手右键摘下蘑菇：方块消失，对应的蘑菇物品进玩家背包（背包满则掉在脚边）。
    * <p>
    * 四种菌方块（{@link FungiBlock} / {@link FungiEpiphyteBlock} / {@link FungiEpiphyteSolidBlock} /
    * {@link FungiEpiphyteCeilingBlock}，共 27 个）共用这一份实现，各自的 {@code use} 只转调这里。
    * <p>
    * 语义照 TFC 的「右键捡起地面覆盖物」{@code net.dries007.tfc.common.blocks.GroundcoverBlock#use}（R46）：
    * 服务端用 {@code ItemHandlerHelper.giveItemToPlayer} 直接给物品，再 {@code level.destroyBlock(pos, false)}
    * 只移除方块、不走掉落表（空手碰掉落表也拿不到东西 —— 菌的掉落表要求 {@code tfc:sharp_tools}）。
    * 破坏音与碎块粒子由 {@code destroyBlock} 发出的 level event 2001 用
    * {@code state.getSoundType().getBreakSound()} 播放，不硬编码音效。
    * <p>
    * 物品用 {@code new ItemStack(state.getBlock())}（{@code Item.byBlock} → 注册的 {@code FungusBlockItem}）
    * 取，不写死注册名；再显式 {@code FoodCapability.updateFoodDecayOnCreate} 记下生产日期（保质期从摘下时算），
    * 不依赖 TFC 3.2.30 才有的 {@code Helpers.initFoodCapability}（编译用的 3.2.26 里没有它）。
    * <p>
    * 与 TFC 的 GroundcoverBlock 唯一不同：TFC 不看手里拿什么，这里只在「主手空手」时接管。
    * 否则会抢掉手持蘑菇物品的 {@code BlockItem#useOn}（放置 / 放置不了就吃）与其它方块的放置路径；
    * 副手直接 PASS —— {@code use} 会按手各调用一次，副手再摘一次就重复了。
    * <p>
    * 潜行不另作判断：TFC 的 {@code ForgeEventHandler#onPlayerRightClickBlockLowestPriority} 对空主手
    * 不分潜行地调用 {@code state.use}，其潜行专属交互只有 {@code Drinkable#attemptDrink}（只对含水流体块生效），
    * 与菌方块不冲突，所以蹲着右键一样能摘。
    */
   public static InteractionResult pickUpByHand(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) {
         return InteractionResult.PASS;
      }

      if (!level.isClientSide) {
         final ItemStack mushroom = new ItemStack(state.getBlock());
         if (!mushroom.isEmpty()) {
            FoodCapability.updateFoodDecayOnCreate(mushroom);
            ItemHandlerHelper.giveItemToPlayer(player, mushroom);
         }

         level.destroyBlock(pos, false);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return pickUpByHand(state, level, pos, player, hand);
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      spawnSpores(state, level, pos, random, this.plantTFCF);
   }

   protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
      return Helpers.isBlock(state, Blocks.STONE)
         || state.is(BlockTags.MUSHROOM_GROW_BLOCK)
         || Helpers.isBlock(state.getBlock(), BlockTags.LOGS)
         || Helpers.isBlock(state.getBlock(), net.dries007.tfc.common.TFCTags.Blocks.SEA_BUSH_PLANTABLE_ON)
         || Helpers.isBlock(state.getBlock(), net.dries007.tfc.common.TFCTags.Blocks.GRASS_PLANTABLE_ON)
         || Helpers.isBlock(state.getBlock(), net.dries007.tfc.common.TFCTags.Blocks.BUSH_PLANTABLE_ON)
         || super.mayPlaceOn(state, level, pos);
   }

   public OffsetType getOffsetType() {
      return OffsetType.XZ;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return PLANT_SHAPE;
   }

   public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (random.nextDouble() < (Double)TFCConfig.SERVER.plantGrowthChance.get()) {
         // 第一步：AGE 生长。四种菌共用这一套 AGE 属性，地面蘑菇保留它（还能长到下一阶段）。
         state = (BlockState)state.setValue(AGE, Math.min((Integer)state.getValue(AGE) + 1, 3));

         // 第二步：蔓延（原版 MushroomBlock 逻辑）—— 是否执行由 canSpread() 决定。
         // 地面蘑菇（BlockType.FUNGI）受配置项 server.fungiSpread 控制：默认 true = 会蔓延，
         // 也会执行下面的「菌丝转化」（把脚下 ROOTED_BOG_IRON / BOG_IRON 改成
         // MYCELIUM_BOG_IRON、把土改成菌丝土）；设成 false 就两者一起停掉，只保留 AGE 生长。
         // 菌丝转化原本就是每次判定成功都跑、与「有没有真的长出蘑菇」无关，所以它同样属于
         // 向外扩散行为，跟蔓延共用一个开关。
         // 注意：附生菌根本不经过这里 —— FungiEpiphyteBlock / FungiEpiphyteSolidBlock
         // 继承 TFC 的 EpiphytePlantBlock、FungiEpiphyteCeilingBlock 继承 PlantBlock，
         // 各自持有一份 randomTick 副本，只共用静态的 spawnSpores。保留这个 type 判定，
         // 是为了将来若有附生菌类型改走 FungiBlock.create 时蔓延不会意外消失。
         if (this.canSpread()) {
            int i = 5;

            for (BlockPos blockpos : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
               if (level.getBlockState(blockpos).is(this)) {
                  if (--i <= 0) {
                     return;
                  }
               }
            }

            BlockPos blockpos1 = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);

            for (int k = 0; k < 4; k++) {
               if (level.getBlockState(blockpos1).isAir() && state.canSurvive(level, blockpos1)) {
                  pos = blockpos1;
               }

               blockpos1 = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
            }

            if (level.getBlockState(blockpos1).isAir() && state.canSurvive(level, blockpos1)) {
               level.setBlock(blockpos1, state, 2);
            }

            BlockPos posBelow = pos.below();
            Block blockBelow = level.getBlockState(posBelow).getBlock();
            if (blockBelow == TFCFBlocks.ROOTED_BOG_IRON.get() || blockBelow == TFCFBlocks.BOG_IRON.get()) {
               level.setBlock(posBelow, ((Block)TFCFBlocks.MYCELIUM_BOG_IRON.get()).defaultBlockState(), 3);
               level.setBlockAndUpdate(pos, this.updateStateWithCurrentMonth(state));
               return;
            }

            for (Variant soilVariant : Variant.values()) {
               if (blockBelow == ((RegistryObject)((Map)TFCBlocks.SOIL.get(SoilBlockType.ROOTED_DIRT)).get(soilVariant)).get()
                  || blockBelow == ((RegistryObject)((Map)TFCBlocks.SOIL.get(SoilBlockType.DIRT)).get(soilVariant)).get()) {
                  level.setBlock(posBelow, ((Block)TFCFBlocks.TFCSOIL.get(TFCFSoil.MYCELIUM_DIRT).get(soilVariant).get()).defaultBlockState(), 3);
                  level.setBlockAndUpdate(pos, this.updateStateWithCurrentMonth(state));
                  return;
               }
            }

            for (TFCFSoil.TFCFVariant soilVariantx : TFCFSoil.TFCFVariant.values()) {
               // TFE 变体只在多石土一族注册，TFCFSOIL 里没有它们
               if (soilVariantx.isTfeOnly()) {
                  continue;
               }
               if (blockBelow == TFCFBlocks.TFCFSOIL.get(TFCFSoil.ROOTED_DIRT).get(soilVariantx).get()
                  || blockBelow == TFCFBlocks.TFCFSOIL.get(TFCFSoil.DIRT).get(soilVariantx).get()) {
                  level.setBlock(posBelow, ((Block)TFCFBlocks.TFCFSOIL.get(TFCFSoil.MYCELIUM_DIRT).get(soilVariantx).get()).defaultBlockState(), 3);
                  level.setBlockAndUpdate(pos, this.updateStateWithCurrentMonth(state));
                  return;
               }
            }
         }
      }

      level.setBlockAndUpdate(pos, this.updateStateWithCurrentMonth(state));
   }

   /**
    * 是否允许「蔓延」：向外长出新蘑菇 + 把脚下土壤 / 沼铁转成菌丝。
    * <p>
    * 地面蘑菇（{@link TFCFPlant.BlockType#FUNGI}）由配置项
    * {@code server.fungiSpread}（{@link Config.Server#fungiSpread}）控制 —— 默认 {@code true}
    * （即硬编码关掉蔓延之前的行为：会蔓延、会做菌丝转化），改 {@code false} 就只剩 AGE 生长。
    * (Ground fungi are controlled by the {@code server.fungiSpread} config, default {@code true}.)
    * <p>
    * 附生菌那一族（{@code FUNGI_EPIPHYTE} / {@code FUNGI_EPIPHYTE_SOLID} /
    * {@code FUNGI_EPIPHYTE_HANGING}）在各自的子类里有独立的 randomTick，本来就不走这里；
    * 这里返回 true 只是保持「非地面蘑菇的默认行为 = 蔓延」，且不受那个开关影响。
    */
   protected boolean canSpread() {
      // 类型守卫：只有地面蘑菇受配置开关控制；附生菌永远走原逻辑
      if (this.plantTFCF != null && this.plantTFCF.type == TFCFPlant.BlockType.FUNGI) {
         return Config.SERVER.fungiSpread.get();
      }

      return true;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos blockpos = pos.below();
      BlockState blockstate = level.getBlockState(blockpos);
      return this.mayPlaceOn(blockstate, level, pos) && level.getRawBrightness(pos, 0) < 14;
   }

   public abstract RegistryPlant getPlant();

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return this.updateStateWithCurrentMonth(this.defaultBlockState());
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      if (this.getPlant().getStageProperty() != null) {
         builder.add(new Property[]{this.getPlant().getStageProperty()});
      }

      builder.add(new Property[]{AGE});
   }

   public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
      if (entity != null) {
         if (TFCFHelpers.canWalkThroughEffortlessly(entity)) {
            this.canWalkThroughEffortlessly = true;
         } else {
            this.canWalkThroughEffortlessly = false;
         }
      }
   }

   public float getSpeedFactor() {
      float modifier = ((Double)TFCConfig.SERVER.plantsMovementModifier.get()).floatValue();
      return this.canWalkThroughEffortlessly ? 1.0F : Helpers.lerp(modifier, this.speedFactor, 1.0F);
   }

   protected BlockState updateStateWithCurrentMonth(BlockState state) {
      return this.getPlant().getStageProperty() != null
         ? (BlockState)state.setValue(this.getPlant().getStageProperty(), this.getPlant().stageFor(Calendars.SERVER.getCalendarMonthOfYear()))
         : state;
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block blockIn, BlockPos fromPos, boolean isMoving) {
      if (!this.canSurvive(state, level, pos)) {
         level.destroyBlock(pos, false);
      }
   }
}
