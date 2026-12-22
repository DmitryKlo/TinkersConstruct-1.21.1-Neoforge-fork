package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Blocks, position and count constraints for one furnace component role. */
public record FurnaceRoleDefinition(
  ResourceLocation id,
  FurnacePosition position,
  int minimum,
  int maximum,
  List<BlockSelector> selectors
) {
  public FurnaceRoleDefinition {
    if (minimum < 0) {
      throw new IllegalArgumentException("Role minimum cannot be negative: " + id);
    }
    if (maximum != -1 && maximum < minimum) {
      throw new IllegalArgumentException("Role maximum must be -1 or at least the minimum: " + id);
    }
    selectors = List.copyOf(selectors);
    if (selectors.isEmpty()) {
      throw new IllegalArgumentException("Role must contain at least one block selector: " + id);
    }
  }

  public boolean matches(Block block, FurnacePosition actualPosition) {
    if (!position.accepts(actualPosition)) {
      return false;
    }
    for (BlockSelector selector : selectors) {
      if (selector.matches(block)) {
        return true;
      }
    }
    return false;
  }

  public boolean acceptsCount(int count) {
    return count >= minimum && (maximum == -1 || count <= maximum);
  }
}
