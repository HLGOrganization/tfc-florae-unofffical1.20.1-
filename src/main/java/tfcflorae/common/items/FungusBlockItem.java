package tfcflorae.common.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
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
