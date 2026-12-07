package tfcflorae.common.blocks.ceramics;

import java.util.function.Supplier;
import net.dries007.tfc.client.TFCSounds;
import net.dries007.tfc.common.TFCDamageSources;
import net.dries007.tfc.common.blockentities.AbstractFirepitBlockEntity;
import net.dries007.tfc.common.blockentities.PotBlockEntity;
import net.dries007.tfc.common.blocks.ExtendedProperties;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.devices.PotBlock;
import net.dries007.tfc.common.items.Powder;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.util.Helpers;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * 本模组陶土/瓷器陶锅的方块类。
 * <p>
 * 直接继承 TFC 的 {@link PotBlock}：篝火↔锅的方块转换、烹饪 tick、GUI、渲染、灰烬处理全部由 TFC 实现，
 * 本类只重写"空手潜行右键把锅拆回来"这一条路径，因为 TFC 在 {@code PotBlock#use} 里把要还给玩家的
 * 物品写死成了 {@code new ItemStack(TFCItems.POT.get())}（= {@code tfc:ceramic/pot}），
 * 对我们的陶锅会"变物品"。
 * <p>
 * 除了这一处替换，分支条件与 TFC 3.2.30 的 {@code PotBlock#use} 完全一致。
 */
public class TFCFPotBlock extends PotBlock
{
    private final Supplier<? extends Item> dropItem;

    public TFCFPotBlock(ExtendedProperties properties, Supplier<? extends Item> dropItem)
    {
        super(properties);
        this.dropItem = dropItem;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result)
    {
        if (level.getBlockEntity(pos) instanceof PotBlockEntity pot)
        {
            final ItemStack stack = player.getItemInHand(hand);
            if (!pot.isBoiling() && stack.isEmpty() && player.isShiftKeyDown())
            {
                // 与 TFC 一致：烧着的时候拆锅会被烫一下
                if (state.getValue(LIT))
                {
                    TFCDamageSources.pot(player, 1f);
                    Helpers.playSound(level, pos, TFCSounds.ITEM_COOL.get());
                }
                if (!state.getValue(LIT) && !pot.isBoiling() && pot.getAsh() > 0)
                {
                    ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(TFCItems.POWDERS.get(Powder.WOOD_ASH).get(), pot.getAsh()));
                    pot.setAsh(0);
                    Helpers.playSound(level, pos, SoundEvents.SAND_BREAK);
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                else
                {
                    // 唯一与 TFC 不同的地方：还回本模组的陶锅物品，而不是 tfc:ceramic/pot
                    ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(dropItem.get()));
                    AbstractFirepitBlockEntity.convertTo(level, pos, state, pot, TFCBlocks.FIREPIT.get());
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.use(state, level, pos, player, hand, result);
    }
}
