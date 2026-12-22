package slimeknights.tconstruct.smeltery.block.scripted;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.smeltery.block.controller.HeatingControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceDefinition;

import javax.annotation.Nullable;

/** Controller block created through the TConstrict KubeJS builder. */
public class ScriptedFurnaceControllerBlock extends HeatingControllerBlock {
  private final ScriptedFurnaceDefinition definition;
  private BlockEntityType<ScriptedFurnaceBlockEntity> blockEntityType;

  public ScriptedFurnaceControllerBlock(Properties properties, ScriptedFurnaceDefinition definition) {
    super(properties);
    this.definition = definition;
  }

  public ScriptedFurnaceDefinition getDefinition() {
    return definition;
  }

  public void setBlockEntityType(BlockEntityType<ScriptedFurnaceBlockEntity> blockEntityType) {
    this.blockEntityType = blockEntityType;
  }

  public BlockEntityType<ScriptedFurnaceBlockEntity> getBlockEntityType() {
    if (blockEntityType == null) {
      throw new IllegalStateException("Scripted furnace controller block entity type is not registered");
    }
    return blockEntityType;
  }

  @Nullable
  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new ScriptedFurnaceBlockEntity(getBlockEntityType(), pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return HeatingStructureBlockEntity.getTicker(level, type, getBlockEntityType());
  }

  @Override
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
    super.setPlacedBy(level, pos, state, placer, stack);
    if (level.getBlockEntity(pos) instanceof ScriptedFurnaceBlockEntity controller) {
      controller.updateStructure();
    }
  }

  @Deprecated
  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
    if (!newState.is(this) && level.getBlockEntity(pos) instanceof ScriptedFurnaceBlockEntity controller) {
      controller.invalidateStructure();
    }
    super.onRemove(state, level, pos, newState, moving);
  }

  @Override
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (state.getValue(ACTIVE)) {
      double x = pos.getX() + 0.5;
      double y = pos.getY() + (random.nextFloat() * 6 + 2) / 16;
      double z = pos.getZ() + 0.5;
      spawnFireParticles(level, state, x, y, z, 0.52, random.nextDouble() * 0.6 - 0.3);
    }
  }
}
