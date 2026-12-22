package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;

/** Fluid-capable servant used for scripted fuel and auxiliary tanks. */
public class ScriptedFurnaceTankBlockEntity extends TankBlockEntity {
  public ScriptedFurnaceTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ITankBlock block) {
    super(type, pos, state, block);
  }
}
