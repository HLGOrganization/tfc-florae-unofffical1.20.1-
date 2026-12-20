package tfcflorae.common.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 菌类方块物品（{@code tfcflorae:plant/<mushroom>}）的「生蘑菇」版。
 *
 * <p>生蘑菇的食用属性不另写一份，直接复用对应烤熟版（{@code tfcflorae:food/roasted_<mushroom>} 的
 * {@link TFCFFood} 枚举项）在 {@code TFCFItems} 里已经配置好的 {@link FoodProperties}：
 * 原版 {@code FoodProperties}（nutrition 4 / saturationMod 0.3 / 效果 / alwaysEat）与 TFC 的
 * {@code Food.createProperties()} 结构一致；真正的 TFC 数值（hunger、saturation、decay_modifier、
 * 营养）来自 {@code data/tfcflorae/tfc/food_items/<mushroom>.json}，由 {@code FoodCapability} 挂载。</p>
 *
 * <p>这样有毒/有效果的蘑菇（amanita、death_cap、woolly_gomphus…）在生吃时也保留与烤熟版完全相同的
 * 效果表，且全仓库只有 {@code TFCFItems#foodMapper()} 里那一份效果定义，不会漂移（R46）。</p>
 */
public class FungusBlockItem extends BlockItem {
   private final TFCFFood roasted;

   public FungusBlockItem(Block block, Properties properties, TFCFFood roasted) {
      super(block, properties);
      this.roasted = roasted;
   }

   private Item roastedItem() {
      return TFCFItems.FOOD.get(this.roasted).get();
   }

   /**
    * 禁止生存模式重新放置摘下的生蘑菇，避免「放下再挖」把保质期时间戳刷新成新物品。
    *
    * <p>1.20.1（Forge 47.3.0）{@link BlockItem} 的放置判定链为
    * {@code useOn} → {@code place} → {@code getPlacementState} → {@code canPlace(BlockPlaceContext, BlockState)}；
    * 没有 {@code mayPlace}，也没有单参数的 {@code canPlace}（见报告中的 javap 证据）。
    * 这里返回 false 时 {@code getPlacementState} 返回 null、{@code place} 返回 FAIL；
    * Forge 给 {@code BlockItem.useOn} 打了补丁：放置未生效且物品可食用时会回落到
    * {@code Item.use}，于是对地右键变成开始进食。</p>
    *
    * <p>创造模式原样放行（仍然调用原版 {@code canPlace} 做可存活/未被阻挡等检查）。
    * 玩家为 null 的放置上下文（命令、发射器或其它模组的自动化调用）同样按原版处理：
    * 既保留原版放置行为，也避免 Forge 的 {@code useOn} 回落以 null 玩家调用 {@code Item.use} 触发 NPE。</p>
    */
   @Override
   protected boolean canPlace(BlockPlaceContext context, BlockState state) {
      final Player player = context.getPlayer();
      if (player != null && !player.isCreative()) {
         return false;
      }
      return super.canPlace(context, state);
   }

   @Override
   public boolean isEdible() {
      return this.roastedItem().isEdible();
   }

   @Override
   public FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity entity) {
      return this.roastedItem().getFoodProperties(stack, entity);
   }

   @Override
   @Deprecated
   public FoodProperties getFoodProperties() {
      return this.roastedItem().getFoodProperties();
   }
}
