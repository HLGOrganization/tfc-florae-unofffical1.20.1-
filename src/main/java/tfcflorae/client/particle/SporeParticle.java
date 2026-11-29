package tfcflorae.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import tfcflorae.common.blocks.plant.FungiBlock;
import tfcflorae.common.blocks.plant.FungiEpiphyteBlock;
import tfcflorae.common.blocks.plant.FungiEpiphyteCeilingBlock;
import tfcflorae.common.blocks.plant.FungiEpiphyteSolidBlock;

public class SporeParticle extends TextureSheetParticle {
   protected SporeParticle(ClientLevel level, double x, double y, double z, SpriteSet set, boolean tinted, BlockState state) {
      super(level, x, y, z);
      int color = sporeColorOf(state);

      if (color != -1) {
         this.setColor((float)(color >> 16 & 0xFF) / 255.0F, (float)(color >> 8 & 0xFF) / 255.0F, (float)(color & 0xFF) / 255.0F);
      }
   }

   /**
    * 这颗孢子到底是从哪株菌冒出来的。
    * <p>
    * 旧实现是 {@code for (TFCFPlant plant : TFCFPlant.values()) { if (getSporeColor() != -1) { color = ...; break; } }}，
    * 也就是永远取枚举里第一个带孢子色的成员 —— 那是 AMANITA 的红色，
    * 于是白粉菌、蓝乳菇、硫磺菌、木紫菇冒出来的孢子全是红的。现在按实际方块反查。
    */
   private static int sporeColorOf(BlockState state) {
      final Block block = state.getBlock();
      if (block instanceof FungiBlock fungi) {
         return fungi.plantTFCF == null ? -1 : fungi.plantTFCF.getSporeColor();
      }
      if (block instanceof FungiEpiphyteBlock epiphyte) {
         return epiphyte.plantTFCF == null ? -1 : epiphyte.plantTFCF.getSporeColor();
      }
      if (block instanceof FungiEpiphyteSolidBlock solid) {
         return solid.plantTFCF == null ? -1 : solid.plantTFCF.getSporeColor();
      }
      if (block instanceof FungiEpiphyteCeilingBlock ceiling) {
         return ceiling.plantTFCF == null ? -1 : ceiling.plantTFCF.getSporeColor();
      }
      return -1;
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
   }

   public static record Provider(SpriteSet set, boolean tinted) implements ParticleProvider<BlockParticleOption> {
      public Particle createParticle(BlockParticleOption type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
         SporeParticle particle = new SporeParticle(level, x, y, z, this.set, this.tinted, type.getState());
         // 原来是 500~1000 tick（25~50 秒），孢子会长时间堆在空中；
         // 配合 animateTick 的密度一起收，降到 120~260 tick（6~13 秒）。
         particle.setLifetime(Mth.randomBetweenInclusive(level.getRandom(), 120, 260));
         particle.gravity = 0.01F;
         particle.pickSprite(this.set);
         return particle;
      }
   }
}
