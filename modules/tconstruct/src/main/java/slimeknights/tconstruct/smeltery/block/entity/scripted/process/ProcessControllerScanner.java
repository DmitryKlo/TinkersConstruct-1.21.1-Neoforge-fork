package slimeknights.tconstruct.smeltery.block.entity.scripted.process;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Addon-defined readiness scan for a process controller's structure. */
@FunctionalInterface
public interface ProcessControllerScanner {
  /** Returns whether the controller's process structure is currently ready. */
  boolean isReady(Level level, BlockPos controllerPos, BlockState controllerState, ProcessControllerDefinition definition);
}
