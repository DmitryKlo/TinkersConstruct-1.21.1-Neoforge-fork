package slimeknights.tconstruct.plugin.kubejs;

import dev.latvian.mods.kubejs.block.custom.BasicKubeBlock;
import dev.latvian.mods.kubejs.registry.AdditionalObjectRegistry;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceRegistry;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceTankBlockEntity;
import slimeknights.tconstruct.smeltery.block.scripted.ScriptedFurnaceComponentBlock;

/** KubeJS block builder for multiblock-aware walls, tanks, burners and other components. */
public class FurnaceComponentBuilder extends BasicKubeBlock.Builder {
  private int tankCapacity;

  public FurnaceComponentBuilder(ResourceLocation id) {
    super(id);
  }

  public FurnaceComponentBuilder tankCapacity(int capacity) {
    this.tankCapacity = Math.max(0, capacity);
    return this;
  }

  @Override
  public Block createObject() {
    return tankCapacity > 0
      ? new ScriptedFurnaceComponentBlock.Tank(createProperties(), tankCapacity)
      : new ScriptedFurnaceComponentBlock(createProperties());
  }

  @Override
  public void createAdditionalObjects(AdditionalObjectRegistry registry) {
    super.createAdditionalObjects(registry);
    registry.add(Registries.BLOCK_ENTITY_TYPE, new ComponentBlockEntityTypeBuilder(id, this));
  }

  private static class ComponentBlockEntityTypeBuilder extends BuilderBase<BlockEntityType<?>> {
    private final FurnaceComponentBuilder component;

    private ComponentBlockEntityTypeBuilder(ResourceLocation id, FurnaceComponentBuilder component) {
      super(id);
      this.component = component;
    }

    @SuppressWarnings("DataFlowIssue")
    @Override
    public BlockEntityType<?> createObject() {
      if (component.get() instanceof ScriptedFurnaceComponentBlock.Tank tank) {
        var type = BlockEntityType.Builder.<ScriptedFurnaceTankBlockEntity>of(tank::newBlockEntity, tank).build(null);
        tank.setBlockEntityType(type);
        ScriptedFurnaceRegistry.registerTankType(type);
        return type;
      }
      ScriptedFurnaceComponentBlock block = (ScriptedFurnaceComponentBlock)component.get();
      var type = BlockEntityType.Builder.of(block::newBlockEntity, block).build(null);
      block.setBlockEntityType(type);
      return type;
    }
  }
}
