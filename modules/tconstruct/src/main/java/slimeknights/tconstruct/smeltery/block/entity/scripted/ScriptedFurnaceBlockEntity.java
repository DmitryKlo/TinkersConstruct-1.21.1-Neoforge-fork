package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.smeltery.block.component.SearedBlock;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.ByproductMeltingModuleInventory;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;
import slimeknights.tconstruct.smeltery.block.entity.module.alloying.MultiAlloyingModule;
import slimeknights.tconstruct.smeltery.block.entity.module.alloying.SmelteryAlloyTank;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.HeatingStructureMultiblock;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.HeatingStructureMultiblock.StructureData;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedHeatingStructureMultiblock.ScriptedStructureData;
import slimeknights.tconstruct.smeltery.block.scripted.ScriptedFurnaceControllerBlock;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Generic operational controller configured by a KubeJS furnace definition. */
public class ScriptedFurnaceBlockEntity extends HeatingStructureBlockEntity {
  private final SmelteryAlloyTank alloyTank = new SmelteryAlloyTank(tank);
  private final MultiAlloyingModule alloyingModule = new MultiAlloyingModule(this, alloyTank);
  private final Map<BlockPos,Block> passiveComponents = new HashMap<>();
  private boolean revalidateOnLoad;

  public ScriptedFurnaceBlockEntity(BlockEntityType<? extends ScriptedFurnaceBlockEntity> type, BlockPos pos, BlockState state) {
    super(type, pos, state, Component.translatable(definition(state).translationKey()));
  }

  private static ScriptedFurnaceDefinition definition(BlockState state) {
    return ScriptedFurnaceRegistry.getDefinition(state.getBlock());
  }

  private ScriptedFurnaceDefinition definition() {
    return definition(getBlockState());
  }

  @Override
  protected HeatingStructureMultiblock<?> createMultiblock() {
    return new ScriptedHeatingStructureMultiblock(this, definition());
  }

  @Override
  protected MeltingModuleInventory createMeltingInventory() {
    if (definition().mode() == ScriptedFurnaceDefinition.Mode.FOUNDRY) {
      return new ByproductMeltingModuleInventory(this, tank, Config.COMMON.foundryOreRate);
    }
    return new MeltingModuleInventory(this, tank, Config.COMMON.smelteryOreRate);
  }

  @Override
  protected boolean isDebugItem(ItemStack stack) {
    return definition().mode() == ScriptedFurnaceDefinition.Mode.FOUNDRY
           ? stack.is(TinkerTags.Items.FOUNDRY_DEBUG)
           : stack.is(TinkerTags.Items.SMELTERY_DEBUG);
  }

  private int roleCount(ResourceLocation role) {
    return structure instanceof ScriptedStructureData scripted ? scripted.getRoleCount(role) : 0;
  }

  private int heatingRate() {
    int injectors = roleCount(ScriptedFurnaceDefinition.INJECTOR) + roleCount(ScriptedFurnaceDefinition.NOZZLE);
    double multiplier = 1 + definition().injectorSpeed() * injectors;
    return Math.clamp(Math.round(fuelModule.getRate() * multiplier), 1, Integer.MAX_VALUE);
  }

  @Override
  public void onLoad() {
    super.onLoad();
    revalidateOnLoad = structure != null;
  }

  @Override
  protected void serverTick(Level level, BlockPos pos, BlockState state) {
    if (structure != null) {
      if (revalidateOnLoad) {
        // The controller may load before the other chunks of a saved furnace.
        BlockPos min = structure.getMinPos(), max = structure.getMaxPos();
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) {
          for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) {
            if (!level.getChunkSource().hasChunk(x, z)) return;
          }
        }
        revalidateOnLoad = false;
        updateStructure();
      } else if (tick == 0) {
        // Blocks supplied by other mods need not implement the servant notification contract.
        for (var entry : passiveComponents.entrySet()) {
          if (level.isLoaded(entry.getKey()) && !level.getBlockState(entry.getKey()).is(entry.getValue())) {
            updateStructure();
            break;
          }
        }
      }
    }
    super.serverTick(level, pos, state);
  }

  @Override
  protected void heat() {
    if (structure == null || level == null) {
      return;
    }

    if (!structure.hasTanks()) {
      cool();
      return;
    }

    boolean entityMelted = tick == 12 && entityModule.interactWithEntities();
    switch (tick % 4) {
      case 0 -> {
        if (!fuelModule.hasFuel()) {
          if (entityMelted) {
            fuelModule.findFuel(true);
          } else {
            int possibleTemp = fuelModule.findFuel(false);
            alloyTank.setTemperature(possibleTemp);
            boolean canAlloy = definition().alloying() && alloyingModule.canAlloy();
            if (meltingInventory.canHeat(possibleTemp) || canAlloy) {
              fuelModule.findFuel(true);
            }
          }
        }
      }
      case 1 -> {
        if (fuelModule.hasFuel()) {
          meltingInventory.heatItems(fuelModule.getTemperature(), heatingRate());
        } else {
          meltingInventory.coolItems();
        }
      }
      case 2 -> {
        if (definition().alloying() && fuelModule.hasFuel()) {
          alloyTank.setTemperature(fuelModule.getTemperature());
          alloyingModule.doAlloy();
        }
      }
      case 3 -> {
        boolean hasFuel = fuelModule.hasFuel();
        BlockState state = getBlockState();
        if (state.getValue(ControllerBlock.ACTIVE) != hasFuel) {
          level.setBlockAndUpdate(worldPosition, state.setValue(ControllerBlock.ACTIVE, hasFuel));
        }
        fuelModule.decreaseFuel(fuelRate);
      }
    }
  }

  @Override
  protected void syncStructure(StructureData structure) {
    // The normal dimensions packet cannot express role bonuses. Send the same authoritative
    // snapshot a newly tracking client receives, also when only a wall component changed.
    if (level != null) {
      if (structure instanceof ScriptedStructureData scripted) {
        scripted.getRoles().forEach((role, positions) -> {
          for (BlockPos pos : positions) {
            Block block = level.getBlockState(pos).getBlock();
            if (!(block instanceof SearedBlock) && !pos.equals(worldPosition)) {
              passiveComponents.put(pos, block);
            }
          }
        });
      }
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
  }

  @Override
  public void setStructureSize(BlockPos minPos, BlockPos maxPos, List<BlockPos> tanks) {
    // A geometry-only refresh must not replace a full snapshot with inferred default values.
    if (structure == null || !structure.getMinPos().equals(minPos) || !structure.getMaxPos().equals(maxPos)
        || !structure.getTanks().equals(tanks)) {
      super.setStructureSize(minPos, maxPos, tanks);
    }
  }

  @Override
  protected void setStructure(@Nullable StructureData structure) {
    super.setStructure(structure);
    passiveComponents.clear();
    if (structure == null) {
      return;
    }

    ScriptedFurnaceDefinition definition = definition();
    long volume = (long) structure.getInnerX() * structure.getInnerY() * structure.getInnerZ();
    int fluidTanks = structure instanceof ScriptedStructureData scripted
                     ? scripted.getRoleCount(ScriptedFurnaceDefinition.FLUID_TANK)
                     : 0;
    tank.setCapacity(Math.clamp(definition.capacityPerBlock() * volume
      + (long) definition.capacityPerFluidTank() * fluidTanks, 0, Integer.MAX_VALUE));
    meltingInventory.resize(Math.max(1, (int)Math.ceil(volume * definition.slotsPerBlock())), dropItem);

    int baseFuelRate = 1 + structure.getPerimeterCount() / definition.blocksPerFuel();
    int burners = structure instanceof ScriptedStructureData scripted
                  ? scripted.getRoleCount(ScriptedFurnaceDefinition.BURNER)
                  : 0;
    fuelRate = Math.max(1, (int)Math.ceil(baseFuelRate / (1 + burners * definition.burnerEfficiency())));
  }

  @Override
  public void notifyFluidsChanged(FluidChange type, FluidStack fluid) {
    super.notifyFluidsChanged(type, fluid);
    if (type == FluidChange.ADDED) {
      alloyingModule.clearCachedRecipes();
    }
  }

  public static BlockEntityType<ScriptedFurnaceBlockEntity> type(BlockState state) {
    return ((ScriptedFurnaceControllerBlock)state.getBlock()).getBlockEntityType();
  }
}
