package slimeknights.tconstruct.smeltery.block.scripted;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.smeltery.block.component.SearedBlock;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceComponentBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceTankBlockEntity;

import java.util.Objects;

/** A structural component has no tank state. Fluid components reuse the complete seared tank contract. */
public class ScriptedFurnaceComponentBlock extends SearedBlock {
  private BlockEntityType<?> blockEntityType;

  public ScriptedFurnaceComponentBlock(Properties properties) {
    super(properties, true);
  }

  public void setBlockEntityType(BlockEntityType<?> type) {
    blockEntityType = type;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new ScriptedFurnaceComponentBlockEntity(Objects.requireNonNull(blockEntityType), pos, state);
  }

  public static class Tank extends SearedTankBlock {
    private BlockEntityType<?> blockEntityType;

    public Tank(Properties properties, int capacity) {
      super(properties.lightLevel(LIGHT_GETTER), capacity);
    }

    public void setBlockEntityType(BlockEntityType<?> type) {
      blockEntityType = type;
    }

    @Override
    public ScriptedFurnaceTankBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ScriptedFurnaceTankBlockEntity(Objects.requireNonNull(blockEntityType), pos, state, this);
    }
  }
}
