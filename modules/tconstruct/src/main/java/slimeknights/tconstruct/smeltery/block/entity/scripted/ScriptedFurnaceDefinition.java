package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable behavior and structure definition supplied by a KubeJS controller builder. */
public final class ScriptedFurnaceDefinition {
  public static final ResourceLocation CONTROLLER = ResourceLocation.fromNamespaceAndPath("tconstruct", "controller");
  public static final ResourceLocation CASING = ResourceLocation.fromNamespaceAndPath("tconstruct", "casing");
  public static final ResourceLocation FLOOR = ResourceLocation.fromNamespaceAndPath("tconstruct", "floor");
  public static final ResourceLocation WALL = ResourceLocation.fromNamespaceAndPath("tconstruct", "wall");
  public static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath("tconstruct", "frame");
  public static final ResourceLocation CEILING = ResourceLocation.fromNamespaceAndPath("tconstruct", "ceiling");
  public static final ResourceLocation FUEL_TANK = ResourceLocation.fromNamespaceAndPath("tconstruct", "fuel_tank");
  public static final ResourceLocation FLUID_TANK = ResourceLocation.fromNamespaceAndPath("tconstruct", "fluid_tank");
  public static final ResourceLocation BURNER = ResourceLocation.fromNamespaceAndPath("tconstruct", "burner");
  public static final ResourceLocation INJECTOR = ResourceLocation.fromNamespaceAndPath("tconstruct", "injector");
  public static final ResourceLocation NOZZLE = ResourceLocation.fromNamespaceAndPath("tconstruct", "nozzle");
  public static final ResourceLocation DRAIN = ResourceLocation.fromNamespaceAndPath("tconstruct", "drain");
  public static final ResourceLocation DUCT = ResourceLocation.fromNamespaceAndPath("tconstruct", "duct");
  public static final ResourceLocation FAUCET = ResourceLocation.fromNamespaceAndPath("tconstruct", "faucet");
  public static final ResourceLocation ITEM_INPUT = ResourceLocation.fromNamespaceAndPath("tconstruct", "item_input");
  public static final ResourceLocation ITEM_OUTPUT = ResourceLocation.fromNamespaceAndPath("tconstruct", "item_output");
  public static final ResourceLocation FLUID_INPUT = ResourceLocation.fromNamespaceAndPath("tconstruct", "fluid_input");
  public static final ResourceLocation FLUID_OUTPUT = ResourceLocation.fromNamespaceAndPath("tconstruct", "fluid_output");
  public static final ResourceLocation OBSERVER = ResourceLocation.fromNamespaceAndPath("tconstruct", "observer");

  public enum Mode {
    SMELTERY,
    FOUNDRY;

    public static Mode parse(String value) {
      return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
    }
  }

  private final ResourceLocation id;
  private final String translationKey;
  private final Mode mode;
  private final boolean hasFloor;
  private final boolean hasFrame;
  private final boolean hasCeiling;
  private final int maxHeight;
  private final int innerLimit;
  private final int capacityPerBlock;
  private final int capacityPerFluidTank;
  private final double slotsPerBlock;
  private final int blocksPerFuel;
  private final boolean alloying;
  private final double burnerEfficiency;
  private final double injectorSpeed;
  private final Map<ResourceLocation,FurnaceRoleDefinition> roles;

  public ScriptedFurnaceDefinition(
    ResourceLocation id, String translationKey, Mode mode,
    boolean hasFloor, boolean hasFrame, boolean hasCeiling,
    int maxHeight, int innerLimit, int capacityPerBlock, int capacityPerFluidTank,
    double slotsPerBlock, int blocksPerFuel, boolean alloying,
    double burnerEfficiency, double injectorSpeed,
    Map<ResourceLocation,FurnaceRoleDefinition> roles
  ) {
    this.id = id;
    this.translationKey = translationKey;
    this.mode = mode;
    this.hasFloor = hasFloor;
    this.hasFrame = hasFrame;
    this.hasCeiling = hasCeiling;
    this.maxHeight = Math.max(1, maxHeight);
    this.innerLimit = Math.max(1, innerLimit);
    this.capacityPerBlock = Math.max(1, capacityPerBlock);
    this.capacityPerFluidTank = Math.max(0, capacityPerFluidTank);
    this.slotsPerBlock = Math.max(0.01, slotsPerBlock);
    this.blocksPerFuel = Math.max(1, blocksPerFuel);
    this.alloying = alloying;
    this.burnerEfficiency = Math.max(0, burnerEfficiency);
    this.injectorSpeed = Math.max(0, injectorSpeed);
    this.roles = Map.copyOf(new LinkedHashMap<>(roles));
    if (this.roles.isEmpty()) {
      throw new IllegalArgumentException("Scripted furnace requires at least one component role: " + id);
    }
  }

  public ResourceLocation id() {
    return id;
  }

  public String translationKey() {
    return translationKey;
  }

  public Mode mode() {
    return mode;
  }

  public boolean hasFloor() {
    return hasFloor;
  }

  public boolean hasFrame() {
    return hasFrame;
  }

  public boolean hasCeiling() {
    return hasCeiling;
  }

  public int maxHeight() {
    return maxHeight;
  }

  public int innerLimit() {
    return innerLimit;
  }

  public int capacityPerBlock() {
    return capacityPerBlock;
  }

  public int capacityPerFluidTank() {
    return capacityPerFluidTank;
  }

  public double slotsPerBlock() {
    return slotsPerBlock;
  }

  public int blocksPerFuel() {
    return blocksPerFuel;
  }

  public boolean alloying() {
    return alloying;
  }

  public double burnerEfficiency() {
    return burnerEfficiency;
  }

  public double injectorSpeed() {
    return injectorSpeed;
  }

  public Map<ResourceLocation,FurnaceRoleDefinition> roles() {
    return roles;
  }

  public List<ResourceLocation> matchingRoles(Block block, FurnacePosition position) {
    List<ResourceLocation> matches = new ArrayList<>();
    roles.forEach((id, role) -> {
      if (role.matches(block, position)) {
        matches.add(id);
      }
    });
    return matches;
  }

  public boolean matches(Block block, FurnacePosition position) {
    for (FurnaceRoleDefinition role : roles.values()) {
      if (role.matches(block, position)) {
        return true;
      }
    }
    return false;
  }

  public boolean matchesAnywhere(Block block) {
    for (FurnaceRoleDefinition role : roles.values()) {
      for (BlockSelector selector : role.selectors()) {
        if (selector.matches(block)) {
          return true;
        }
      }
    }
    return false;
  }

  public boolean isFuelSource(ResourceLocation role) {
    return FUEL_TANK.equals(role);
  }
}
