package tfcflorae.util;

import net.dries007.tfc.common.blocks.DirectionPropertyBlock;
import net.dries007.tfc.util.BlockItemPlacement;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.InteractionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import tfcflorae.common.TFCFTags;
import tfcflorae.common.blocks.TFCFBlocks;
import tfcflorae.common.blocks.rock.MineralSheetBlock;

public final class TFCFInteractionManager {
   public TFCFInteractionManager() {
   }

   public static void init() {
      // 打制（knapping）不再注册自己的交互：TFC 的 InteractionManager 已经为
      // 标签 tfc:any_knapping（本模组通过 data/tfc/tags/items/any_knapping.json 追加了
      // 陶土/瓷器黏土与自定义岩石石子）注册了唯一的入口，门槛由
      // KnappingType.inputItem（ItemStackIngredient.test → count >= input.count）决定。
      // 旧实现是这里再注册一份，并用 amountToConsume 当门槛 —— 与 TFC 的 count 语义不同，
      // 且 tfcflorae:knapping_any 这个标签根本不存在（空 Ingredient），属于永远不会命中的死代码。
      InteractionManager.register(
         Ingredient.of(TFCFTags.Items.MINERAL_SHEETS),
         false,
         (stack, context) -> {
            Player player = context.getPlayer();
            if (player != null && player.isShiftKeyDown()) {
               Level level = context.getLevel();
               Direction clickedFace = context.getClickedFace();
               Direction sheetFace = clickedFace.getOpposite();
               BlockPos clickedPos = context.getClickedPos();
               BlockPos relativePos = clickedPos.relative(clickedFace);
               BlockState clickedState = level.getBlockState(clickedPos);
               BlockState relativeState = level.getBlockState(relativePos);
               BlockPlaceContext blockContext = new BlockPlaceContext(context);
               BooleanProperty property = DirectionPropertyBlock.getProperty(sheetFace);
               if (blockContext.replacingClickedOnBlock()) {
                  return InteractionResult.FAIL;
               }

               if (Helpers.isBlock(relativeState, (Block)TFCFBlocks.MINERAL_SHEET.get())) {
                  if (!(Boolean)relativeState.getValue(property)
                     && BlockItemPlacement.canPlace(blockContext, clickedState)
                     && clickedState.isFaceSturdy(level, clickedPos, clickedFace)) {
                     ItemStack insertStack = stack.split(1);
                     MineralSheetBlock.addSheet(level, relativePos, relativeState, sheetFace, insertStack);
                     return InteractionResult.SUCCESS;
                  }

                  return InteractionResult.FAIL;
               }

               if (level.getBlockState(relativePos).canBeReplaced(blockContext)) {
                  BlockState placingState = (BlockState)((Block)TFCFBlocks.MINERAL_SHEET.get()).defaultBlockState().setValue(property, true);
                  if (BlockItemPlacement.canPlace(blockContext, placingState) && clickedState.isFaceSturdy(level, clickedPos, clickedFace)) {
                     ItemStack insertStack = stack.split(1);
                     MineralSheetBlock.addSheet(level, relativePos, placingState, sheetFace, insertStack);
                     return InteractionResult.SUCCESS;
                  }
               }
            }

            return InteractionResult.PASS;
         }
      );

   }
}
