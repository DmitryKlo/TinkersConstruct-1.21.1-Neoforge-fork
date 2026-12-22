package slimeknights.tconstruct.smeltery.block.entity.scripted.process;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Runtime registry for process-controller definitions and addon providers. */
public final class ProcessControllerRegistry {
  private static final Map<ResourceLocation,ProcessControllerProvider> PROVIDERS = new LinkedHashMap<>();
  private static final Map<Block,ProcessControllerDefinition> CONTROLLERS = new IdentityHashMap<>();

  private ProcessControllerRegistry() {}

  /** Registers an addon provider. Duplicate IDs indicate two incompatible addon implementations. */
  public static synchronized void registerProvider(ProcessControllerProvider provider) {
    Objects.requireNonNull(provider, "provider");
    ResourceLocation id = Objects.requireNonNull(provider.id(), "provider.id()");
    ProcessControllerProvider previous = PROVIDERS.putIfAbsent(id, provider);
    if (previous != null) {
      throw new IllegalStateException("Duplicate process controller provider: " + id);
    }
  }

  /** Gets a provider at point of use, allowing normal addon construction order. */
  public static synchronized ProcessControllerProvider getProvider(ResourceLocation id) {
    ProcessControllerProvider provider = PROVIDERS.get(id);
    if (provider == null) {
      throw new IllegalStateException("Missing process controller provider: " + id);
    }
    return provider;
  }

  public static synchronized void registerController(Block block, ProcessControllerDefinition definition) {
    ProcessControllerDefinition previous = CONTROLLERS.putIfAbsent(block, definition);
    if (previous != null) {
      throw new IllegalStateException("Duplicate process controller block: " + block);
    }
  }

  public static ProcessControllerDefinition getDefinition(Block block) {
    ProcessControllerDefinition definition = CONTROLLERS.get(block);
    if (definition == null) {
      throw new IllegalStateException("Missing process controller definition for " + block);
    }
    return definition;
  }
}
