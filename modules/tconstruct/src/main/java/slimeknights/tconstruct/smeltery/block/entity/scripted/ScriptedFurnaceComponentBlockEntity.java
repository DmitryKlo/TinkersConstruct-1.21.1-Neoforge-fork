package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.smeltery.block.entity.component.SmelteryComponentBlockEntity;

/** Servant block entity used by KubeJS-created furnace components. */
public class ScriptedFurnaceComponentBlockEntity extends SmelteryComponentBlockEntity {
  public ScriptedFurnaceComponentBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
    super(type, pos, state);
  }
}
