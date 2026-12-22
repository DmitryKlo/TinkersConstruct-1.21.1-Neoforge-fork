package slimeknights.tconstruct.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.TriState;

public class SlimeDirtBlock extends Block {

  public SlimeDirtBlock(Properties properties) {
    super(properties);
  }

  @Override
  public TriState canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction facing, BlockState plant) {
    // Let plants with special soil, light or water requirements make their own decision.
    if (facing == Direction.UP && (plant.getBlock() instanceof SlimeTallGrassBlock
        || plant.getBlock() instanceof TallGrassBlock || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.LARGE_FERN)
        || plant.is(BlockTags.SAPLINGS) || plant.is(BlockTags.FLOWERS))) {
      return TriState.TRUE;
    }
    return TriState.DEFAULT;
  }
}
