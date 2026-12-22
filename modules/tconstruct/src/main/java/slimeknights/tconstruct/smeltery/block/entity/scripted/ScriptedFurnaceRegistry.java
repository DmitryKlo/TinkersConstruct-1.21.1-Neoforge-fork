package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Runtime registry populated by the optional KubeJS builders. */
public final class ScriptedFurnaceRegistry {
  private static final Map<Block,ScriptedFurnaceDefinition> CONTROLLERS = new IdentityHashMap<>();
  private static final List<BlockEntityType<ScriptedFurnaceBlockEntity>> CONTROLLER_TYPES = new ArrayList<>();
  private static final List<BlockEntityType<ScriptedFurnaceTankBlockEntity>> TANK_TYPES = new ArrayList<>();

  private ScriptedFurnaceRegistry() {}

  public static synchronized void registerController(Block block, ScriptedFurnaceDefinition definition) {
    ScriptedFurnaceDefinition previous = CONTROLLERS.putIfAbsent(block, definition);
    if (previous != null) {
      throw new IllegalStateException("Duplicate scripted furnace controller block: " + block);
    }
  }

  public static ScriptedFurnaceDefinition getDefinition(Block block) {
    ScriptedFurnaceDefinition definition = CONTROLLERS.get(block);
    if (definition == null) {
      throw new IllegalStateException("Missing scripted furnace definition for " + block);
    }
    return definition;
  }

  public static synchronized void registerControllerType(BlockEntityType<ScriptedFurnaceBlockEntity> type) {
    CONTROLLER_TYPES.add(type);
  }

  public static synchronized void registerTankType(BlockEntityType<ScriptedFurnaceTankBlockEntity> type) {
    TANK_TYPES.add(type);
  }

  public static List<BlockEntityType<ScriptedFurnaceBlockEntity>> getControllerTypes() {
    return Collections.unmodifiableList(CONTROLLER_TYPES);
  }

  public static void registerCapabilities(RegisterCapabilitiesEvent event) {
    for (BlockEntityType<ScriptedFurnaceBlockEntity> type : CONTROLLER_TYPES) {
      event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getMeltingInventory());
    }
    for (BlockEntityType<ScriptedFurnaceTankBlockEntity> type : TANK_TYPES) {
      event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be.getTank());
    }
  }
}
