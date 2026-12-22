package slimeknights.tconstruct.plugin.kubejs;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import net.minecraft.core.registries.Registries;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceDefinition;

import java.util.LinkedHashMap;
import java.util.Map;

/** Optional KubeJS entrypoint for recipes and scripted furnace registration. */
public class TConstructKubeJSPlugin implements KubeJSPlugin {
  @Override
  public void registerBuilderTypes(BuilderTypeRegistry registry) {
    registry.of(Registries.BLOCK, blocks -> {
      blocks.add(TConstruct.getResource("furnace_controller"), FurnaceControllerBuilder.class, FurnaceControllerBuilder::new);
      blocks.add(TConstruct.getResource("furnace_component"), FurnaceComponentBuilder.class, FurnaceComponentBuilder::new);
      blocks.add(TConstruct.getResource("process_controller"), ProcessControllerBuilder.class, ProcessControllerBuilder::new);
    });
  }

  @Override
  public void registerBindings(BindingRegistry bindings) {
    Map<String,String> roles = new LinkedHashMap<>();
    roles.put("CONTROLLER", ScriptedFurnaceDefinition.CONTROLLER.toString());
    roles.put("CASING", ScriptedFurnaceDefinition.CASING.toString());
    roles.put("FLOOR", ScriptedFurnaceDefinition.FLOOR.toString());
    roles.put("WALL", ScriptedFurnaceDefinition.WALL.toString());
    roles.put("FRAME", ScriptedFurnaceDefinition.FRAME.toString());
    roles.put("CEILING", ScriptedFurnaceDefinition.CEILING.toString());
    roles.put("FUEL_TANK", ScriptedFurnaceDefinition.FUEL_TANK.toString());
    roles.put("FLUID_TANK", ScriptedFurnaceDefinition.FLUID_TANK.toString());
    roles.put("BURNER", ScriptedFurnaceDefinition.BURNER.toString());
    roles.put("INJECTOR", ScriptedFurnaceDefinition.INJECTOR.toString());
    roles.put("NOZZLE", ScriptedFurnaceDefinition.NOZZLE.toString());
    roles.put("DRAIN", ScriptedFurnaceDefinition.DRAIN.toString());
    roles.put("DUCT", ScriptedFurnaceDefinition.DUCT.toString());
    roles.put("FAUCET", ScriptedFurnaceDefinition.FAUCET.toString());
    roles.put("ITEM_INPUT", ScriptedFurnaceDefinition.ITEM_INPUT.toString());
    roles.put("ITEM_OUTPUT", ScriptedFurnaceDefinition.ITEM_OUTPUT.toString());
    roles.put("FLUID_INPUT", ScriptedFurnaceDefinition.FLUID_INPUT.toString());
    roles.put("FLUID_OUTPUT", ScriptedFurnaceDefinition.FLUID_OUTPUT.toString());
    roles.put("OBSERVER", ScriptedFurnaceDefinition.OBSERVER.toString());
    bindings.add("TConstrictFurnaceRoles", Map.copyOf(roles));
  }
}
