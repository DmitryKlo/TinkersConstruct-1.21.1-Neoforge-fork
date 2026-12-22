package slimeknights.tconstruct.plugin.kubejs;

import dev.latvian.mods.kubejs.block.custom.CardinalBlockBuilder;
import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.registry.AdditionalObjectRegistry;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.util.ID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import slimeknights.tconstruct.smeltery.block.entity.scripted.process.ProcessControllerDefinition;
import slimeknights.tconstruct.smeltery.block.entity.scripted.process.ProcessControllerRegistry;
import slimeknights.tconstruct.smeltery.block.scripted.ProcessControllerBlock;

/** KubeJS block builder for an addon-supplied, non-heating process controller. */
public class ProcessControllerBuilder extends CardinalBlockBuilder {
  private ResourceLocation providerId;
  private int maxHeight = 1;
  private int innerLimit = 1;
  private int durationTicks = 1;
  private String shellVariant = "default";

  public ProcessControllerBuilder(ResourceLocation id) {
    super(id);
  }

  /** ID of the addon provider registered through {@code ProcessControllerRegistry.registerProvider}. */
  public ProcessControllerBuilder provider(String provider) {
    this.providerId = ResourceLocation.parse(provider);
    return this;
  }

  public ProcessControllerBuilder maxHeight(int maxHeight) {
    this.maxHeight = maxHeight;
    return this;
  }

  public ProcessControllerBuilder innerLimit(int innerLimit) {
    this.innerLimit = innerLimit;
    return this;
  }

  public ProcessControllerBuilder durationTicks(int durationTicks) {
    this.durationTicks = durationTicks;
    return this;
  }

  /** Opaque variant name interpreted only by the addon provider. */
  public ProcessControllerBuilder shellVariant(String shellVariant) {
    this.shellVariant = shellVariant;
    return this;
  }

  /** Alias for {@link #shellVariant(String)} for concise KubeJS definitions. */
  public ProcessControllerBuilder shell(String shellVariant) {
    return shellVariant(shellVariant);
  }

  /** Selects a pre-existing block model instead of generating the orientable fallback model. */
  public ProcessControllerBuilder model(String model) {
    this.parentModel = ResourceLocation.parse(model);
    return this;
  }

  private ProcessControllerDefinition buildDefinition() {
    if (providerId == null) {
      throw new IllegalStateException("Process controller " + id + " requires a provider ID");
    }
    return new ProcessControllerDefinition(id, providerId, maxHeight, innerLimit, durationTicks, shellVariant);
  }

  @Override
  public Block createObject() {
    ProcessControllerDefinition definition = buildDefinition();
    ProcessControllerBlock block = new ProcessControllerBlock(createProperties(), definition);
    ProcessControllerRegistry.registerController(block, definition);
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
        String key = "active=" + active + ",facing=" + directions[direction];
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
    private final ProcessControllerBuilder controller;

    private ControllerBlockEntityTypeBuilder(ResourceLocation id, ProcessControllerBuilder controller) {
      super(id);
      this.controller = controller;
    }

    @Override
    public BlockEntityType<?> createObject() {
      ProcessControllerBlock block = (ProcessControllerBlock)controller.get();
      BlockEntityType<?> type = BlockEntityType.Builder.of(block::newBlockEntity, block).build(null);
      block.setBlockEntityType(type);
      return type;
    }
  }
}
