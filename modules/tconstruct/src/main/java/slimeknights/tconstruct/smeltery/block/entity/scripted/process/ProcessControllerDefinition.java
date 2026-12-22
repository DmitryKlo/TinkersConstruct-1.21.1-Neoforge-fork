package slimeknights.tconstruct.smeltery.block.entity.scripted.process;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/** Immutable configuration for a KubeJS-defined process controller. */
public record ProcessControllerDefinition(
  ResourceLocation controllerId,
  ResourceLocation providerId,
  int maxHeight,
  int innerLimit,
  int durationTicks,
  String shellVariant
) {
  public ProcessControllerDefinition {
    Objects.requireNonNull(controllerId, "controllerId");
    Objects.requireNonNull(providerId, "providerId");
    Objects.requireNonNull(shellVariant, "shellVariant");
    if (maxHeight < 1) {
      throw new IllegalArgumentException("maxHeight must be positive");
    }
    if (innerLimit < 1) {
      throw new IllegalArgumentException("innerLimit must be positive");
    }
    if (durationTicks < 1) {
      throw new IllegalArgumentException("durationTicks must be positive");
    }
    if (shellVariant.isBlank()) {
      throw new IllegalArgumentException("shellVariant must not be blank");
    }
  }
}
