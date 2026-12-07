package tfcflorae.common.blocks;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Budding crystal block which grows buds of <b>its own</b> crystal type.
 * <p>
 * {@link BuddingAmethystBlock#randomTick} hardcodes the four vanilla amethyst blocks
 * ({@code minecraft:small_amethyst_bud} → {@code medium} → {@code large} → {@code cluster}),
 * so every TFCFlorae geode (glowstone, ruby) was growing amethyst buds no matter which
 * crystal the budding block belonged to. This class is a byte-for-byte copy of
 * {@code BuddingAmethystBlock.randomTick} (1.20.1, verified with {@code javap -c -p}) where
 * the only change is the four target blocks, which are supplied by the crystal type itself.
 * <p>
 * {@code DIRECTIONS} is {@code private} in the vanilla class, so an identical
 * {@code Direction.values()} copy is declared here.
 */
public class TFCFBuddingCrystalBlock extends BuddingAmethystBlock {
   private static final Direction[] DIRECTIONS = Direction.values();

   private final Supplier<? extends Block> smallBud;
   private final Supplier<? extends Block> mediumBud;
   private final Supplier<? extends Block> largeBud;
   private final Supplier<? extends Block> cluster;

   /**
    * @param smallBud  the {@code crystal/small_bud/<type>} block of this crystal
    * @param mediumBud the {@code crystal/medium_bud/<type>} block of this crystal
    * @param largeBud  the {@code crystal/large_bud/<type>} block of this crystal
    * @param cluster   the {@code crystal/cluster/<type>} block of this crystal
    */
   public TFCFBuddingCrystalBlock(Properties properties, Supplier<? extends Block> smallBud, Supplier<? extends Block> mediumBud, Supplier<? extends Block> largeBud, Supplier<? extends Block> cluster) {
      super(properties);
      this.smallBud = smallBud;
      this.mediumBud = mediumBud;
      this.largeBud = largeBud;
      this.cluster = cluster;
   }

   @Override
   public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (random.nextInt(5) == 0) {
         Direction direction = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
         BlockPos relativePos = pos.relative(direction);
         BlockState relativeState = level.getBlockState(relativePos);

         final Block small = this.smallBud.get();
         final Block medium = this.mediumBud.get();
         final Block large = this.largeBud.get();
         final Block full = this.cluster.get();

         Block block = null;
         if (canClusterGrowAtState(relativeState)) {
            block = small;
         } else if (relativeState.is(small) && relativeState.getValue(AmethystClusterBlock.FACING) == direction) {
            block = medium;
         } else if (relativeState.is(medium) && relativeState.getValue(AmethystClusterBlock.FACING) == direction) {
            block = large;
         } else if (relativeState.is(large) && relativeState.getValue(AmethystClusterBlock.FACING) == direction) {
            block = full;
         }

         if (block != null) {
            BlockState grownState = block.defaultBlockState()
               .setValue(AmethystClusterBlock.FACING, direction)
               .setValue(AmethystClusterBlock.WATERLOGGED, relativeState.getFluidState().getType() == Fluids.WATER);
            level.setBlockAndUpdate(relativePos, grownState);
         }
      }
   }
}
