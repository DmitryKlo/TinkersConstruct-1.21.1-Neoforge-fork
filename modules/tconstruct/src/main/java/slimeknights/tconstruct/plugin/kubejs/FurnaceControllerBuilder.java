package slimeknights.tconstruct.plugin.kubejs;

import dev.latvian.mods.kubejs.block.custom.CardinalBlockBuilder;
import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.registry.AdditionalObjectRegistry;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.util.ID;
import dev.latvian.mods.kubejs.util.ListJS;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.recipe.FluidValues;
import slimeknights.tconstruct.smeltery.block.entity.scripted.BlockSelector;
import slimeknights.tconstruct.smeltery.block.entity.scripted.FurnacePosition;
import slimeknights.tconstruct.smeltery.block.entity.scripted.FurnaceRoleDefinition;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceDefinition;
import slimeknights.tconstruct.smeltery.block.entity.scripted.ScriptedFurnaceRegistry;
import slimeknights.tconstruct.smeltery.block.scripted.ScriptedFurnaceControllerBlock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** KubeJS block builder that also declares a complete heating multiblock. */
public class FurnaceControllerBuilder extends CardinalBlockBuilder {
  private ScriptedFurnaceDefinition.Mode mode = ScriptedFurnaceDefinition.Mode.SMELTERY;
  private boolean hasFloor = true;
  private boolean hasFrame = false;
  private boolean hasCeiling = false;
  private int maxHeight = 64;
  private int innerLimit = 14;
  private int capacityPerBlock = FluidValues.INGOT * 12;
  private int capacityPerFluidTank = 0;
  private double slotsPerBlock = 1;
  private int blocksPerFuel = 15;
  private boolean alloying = true;
  private double burnerEfficiency = 0;
  private double injectorSpeed = 0;
  private final Map<ResourceLocation,FurnaceRoleDefinition> roles = new LinkedHashMap<>();

  public FurnaceControllerBuilder(ResourceLocation id) {
    super(id);
  }

  private static ResourceLocation roleId(String value) {
    String role = value.trim();
    return role.indexOf(':') >= 0 ? ResourceLocation.parse(role) : TConstruct.getResource(role);
  }

  private static List<BlockSelector> selectors(Object values) {
    List<BlockSelector> selectors = new ArrayList<>();
    for (Object value : ListJS.orSelf(values)) {
      selectors.add(BlockSelector.parse(String.valueOf(value)));
    }
    return selectors;
  }

  public FurnaceControllerBuilder mode(String mode) {
    this.mode = ScriptedFurnaceDefinition.Mode.parse(mode);
    return this;
  }

  public FurnaceControllerBuilder geometry(boolean floor, boolean frame, boolean ceiling) {
    this.hasFloor = floor;
    this.hasFrame = frame;
    this.hasCeiling = ceiling;
    return this;
  }

  public FurnaceControllerBuilder maxHeight(int maxHeight) {
    this.maxHeight = maxHeight;
    return this;
  }

  public FurnaceControllerBuilder innerLimit(int innerLimit) {
    this.innerLimit = innerLimit;
    return this;
  }

  public FurnaceControllerBuilder capacityPerBlock(int amount) {
    this.capacityPerBlock = amount;
    return this;
  }

  public FurnaceControllerBuilder capacityPerFluidTank(int amount) {
    this.capacityPerFluidTank = amount;
    return this;
  }

  public FurnaceControllerBuilder slotsPerBlock(double slots) {
    this.slotsPerBlock = slots;
    return this;
  }

  public FurnaceControllerBuilder blocksPerFuel(int blocks) {
    this.blocksPerFuel = blocks;
    return this;
  }

  public FurnaceControllerBuilder alloying(boolean alloying) {
    this.alloying = alloying;
    return this;
  }

  /** Fuel consumption reduction contributed by every burner block. */
  public FurnaceControllerBuilder burnerEfficiency(double efficiencyPerBurner) {
    this.burnerEfficiency = efficiencyPerBurner;
    return this;
  }

  /** Melting-rate bonus contributed by every injector or nozzle block. */
  public FurnaceControllerBuilder injectorSpeed(double speedPerInjector) {
    this.injectorSpeed = speedPerInjector;
    return this;
  }

  public FurnaceControllerBuilder role(String role, String position, int minimum, int maximum, Object blocks) {
    ResourceLocation id = roleId(role);
    roles.put(id, new FurnaceRoleDefinition(id, FurnacePosition.parse(position), minimum, maximum, selectors(blocks)));
    return this;
  }

  public FurnaceControllerBuilder casing(Object blocks) {
    return role("casing", "any", 0, -1, blocks);
  }

  public FurnaceControllerBuilder floor(Object blocks) {
    return role("floor", "floor", 0, -1, blocks);
  }

  public FurnaceControllerBuilder wall(Object blocks) {
    return role("wall", "wall", 0, -1, blocks);
  }

  public FurnaceControllerBuilder frame(Object blocks) {
    return role("frame", "frame", 0, -1, blocks);
  }

  public FurnaceControllerBuilder ceiling(Object blocks) {
    return role("ceiling", "ceiling", 0, -1, blocks);
  }

  public FurnaceControllerBuilder fuelTank(int minimum, int maximum, Object blocks) {
    return role("fuel_tank", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder fluidTank(int minimum, int maximum, Object blocks) {
    return role("fluid_tank", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder burner(int minimum, int maximum, Object blocks) {
    return role("burner", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder injector(int minimum, int maximum, Object blocks) {
    return role("injector", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder nozzle(int minimum, int maximum, Object blocks) {
    return role("nozzle", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder drain(int minimum, int maximum, Object blocks) {
    return role("drain", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder duct(int minimum, int maximum, Object blocks) {
    return role("duct", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder faucet(int minimum, int maximum, Object blocks) {
    return role("faucet", "any", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder itemInput(int minimum, int maximum, Object blocks) {
    return role("item_input", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder itemOutput(int minimum, int maximum, Object blocks) {
    return role("item_output", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder fluidInput(int minimum, int maximum, Object blocks) {
    return role("fluid_input", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder fluidOutput(int minimum, int maximum, Object blocks) {
    return role("fluid_output", "wall", minimum, maximum, blocks);
  }

  public FurnaceControllerBuilder observer(int minimum, int maximum, Object blocks) {
    return role("observer", "any", minimum, maximum, blocks);
  }

  private void addDefaults() {
    boolean foundry = mode == ScriptedFurnaceDefinition.Mode.FOUNDRY;
    String floorTag = "#" + (foundry ? TinkerTags.Blocks.FOUNDRY_FLOOR : TinkerTags.Blocks.SMELTERY_FLOOR).location();
    String wallTag = "#" + (foundry ? TinkerTags.Blocks.FOUNDRY_WALL : TinkerTags.Blocks.SMELTERY_WALL).location();
    String tankTag = "#" + (foundry ? TinkerTags.Blocks.FOUNDRY_TANKS : TinkerTags.Blocks.SMELTERY_TANKS).location();
    roles.computeIfAbsent(ScriptedFurnaceDefinition.FLOOR, key ->
      new FurnaceRoleDefinition(key, FurnacePosition.FLOOR, 0, -1, selectors(floorTag)));
    roles.computeIfAbsent(ScriptedFurnaceDefinition.WALL, key ->
      new FurnaceRoleDefinition(key, FurnacePosition.WALL, 0, -1, selectors(wallTag)));
    roles.computeIfAbsent(ScriptedFurnaceDefinition.FUEL_TANK, key ->
      new FurnaceRoleDefinition(key, FurnacePosition.WALL, 1, -1, selectors(tankTag)));
    if (hasFrame) {
      roles.computeIfAbsent(ScriptedFurnaceDefinition.FRAME, key ->
        new FurnaceRoleDefinition(key, FurnacePosition.FRAME, 0, -1, selectors(wallTag)));
    }
    if (hasCeiling) {
      roles.computeIfAbsent(ScriptedFurnaceDefinition.CEILING, key ->
        new FurnaceRoleDefinition(key, FurnacePosition.CEILING, 0, -1, selectors(wallTag)));
    }
  }

  private ScriptedFurnaceDefinition buildDefinition() {
    addDefaults();
    return new ScriptedFurnaceDefinition(
      id, getBuilderTranslationKey(), mode,
      hasFloor, hasFrame, hasCeiling,
      maxHeight, innerLimit, capacityPerBlock, capacityPerFluidTank,
      slotsPerBlock, blocksPerFuel, alloying,
      burnerEfficiency, injectorSpeed, roles
    );
  }

  @Override
  public Block createObject() {
    ScriptedFurnaceDefinition definition = buildDefinition();
    ScriptedFurnaceControllerBlock block = new ScriptedFurnaceControllerBlock(createProperties(), definition);
    ScriptedFurnaceRegistry.registerController(block, definition);
    return block;
  }

  @Override
  public void createAdditionalObjects(AdditionalObjectRegistry registry) {
    super.createAdditionalObjects(registry);
    registry.add(Registries.BLOCK_ENTITY_TYPE, new ControllerBlockEntityTypeBuilder(id, this));
  }

  @Override
  protected void generateBlockState(VariantBlockStateGenerator states) {
    ResourceLocation model = parentModel == null ? id.withPath(ID.BLOCK) : parentModel;
    String[] directions = {"north", "east", "south", "west"};
    int[] rotations = {0, 90, 180, 270};
    for (int direction = 0; direction < directions.length; direction++) {
      for (boolean active : new boolean[]{false, true}) {
        for (boolean formed : new boolean[]{false, true}) {
          String key = "active=" + active + ",facing=" + directions[direction] + ",in_structure=" + formed;
          int rotation = rotations[direction];
          states.variant(key, variant -> {
            VariantBlockStateGenerator.Model variantModel = variant.model(model);
            if (rotation != 0) {
              variantModel.y(rotation);
            }
          });
        }
      }
    }
  }

  @Override
  protected void generateBlockModels(KubeAssetGenerator generator) {
    generator.blockModel(id, model -> {
      String side = textures.getOrDefault("side", baseTexture);
      model.texture("side", side);
      model.texture("front", textures.getOrDefault("front", baseTexture));
      model.texture("particle", textures.getOrDefault("particle", side));
      model.texture("top", textures.getOrDefault("top", side));
      if (textures.containsKey("bottom")) {
        model.parent(ResourceLocation.withDefaultNamespace("block/orientable_with_bottom"));
        model.texture("bottom", textures.get("bottom"));
      } else {
        model.parent(ResourceLocation.withDefaultNamespace("block/orientable"));
      }
      if (parentModel != null) {
        model.parent(parentModel);
      }
    });
  }

  private static class ControllerBlockEntityTypeBuilder extends BuilderBase<BlockEntityType<?>> {
    private final FurnaceControllerBuilder controller;

    private ControllerBlockEntityTypeBuilder(ResourceLocation id, FurnaceControllerBuilder controller) {
      super(id);
      this.controller = controller;
    }

    @SuppressWarnings({"DataFlowIssue", "unchecked"})
    @Override
    public BlockEntityType<?> createObject() {
      ScriptedFurnaceControllerBlock block = (ScriptedFurnaceControllerBlock)controller.get();
      BlockEntityType<ScriptedFurnaceBlockEntity> type =
        BlockEntityType.Builder.of(
          (pos, state) -> (ScriptedFurnaceBlockEntity)block.newBlockEntity(pos, state), block
        ).build(null);
      block.setBlockEntityType(type);
      ScriptedFurnaceRegistry.registerControllerType(type);
      return type;
    }
  }
}
