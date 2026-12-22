package slimeknights.tconstruct.smeltery.block.entity.scripted;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.smeltery.block.component.SearedBlock;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.HeatingStructureMultiblock;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.MultiblockResult;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.MultiblockStructureData;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Cuboid detector driven by a scripted furnace definition instead of fixed block tags. */
public class ScriptedHeatingStructureMultiblock extends HeatingStructureMultiblock<ScriptedFurnaceBlockEntity> {
  private static final String TAG_ROLES = "scriptedRoles";

  private final ScriptedFurnaceDefinition definition;
  private final Map<ResourceLocation,Set<BlockPos>> rolePositions = new LinkedHashMap<>();

  public ScriptedHeatingStructureMultiblock(ScriptedFurnaceBlockEntity parent, ScriptedFurnaceDefinition definition) {
    super(parent, definition.hasFloor(), definition.hasFrame(), definition.hasCeiling(), definition.maxHeight(), definition.innerLimit());
    this.definition = definition;
  }

  @Nullable
  @Override
  public StructureData detectMultiblock(Level world, BlockPos master, Direction facing) {
    rolePositions.clear();
    StructureData detected = super.detectMultiblock(world, master, facing);
    if (detected == null) {
      return null;
    }

    ScriptedStructureData scripted = (ScriptedStructureData)detected;
    for (FurnaceRoleDefinition role : definition.roles().values()) {
      int count = scripted.getRoleCount(role.id());
      if (!role.acceptsCount(count)) {
        String maximum = role.maximum() == -1 ? "unlimited" : Integer.toString(role.maximum());
        setLastResult(MultiblockResult.error(
          null,
          Component.literal("Role " + role.id() + " has " + count + " blocks; expected " + role.minimum() + ".." + maximum)
        ));
        return null;
      }
    }
    return detected;
  }

  @Override
  public StructureData create(BlockPos min, BlockPos max, Set<BlockPos> extraPos) {
    // A partial layer may be rejected and re-evaluated as a cap. Ignore its unused edges.
    var shell = new MultiblockStructureData(min, max, extraPos, hasFloor, hasFrame, hasCeiling);
    tanks.removeIf(pos -> !shell.contains(pos));
    Map<ResourceLocation,List<BlockPos>> roles = new LinkedHashMap<>();
    rolePositions.forEach((role, positions) -> {
      List<BlockPos> filtered = positions.stream()
                                         .filter(shell::contains)
                                         .toList();
      if (!filtered.isEmpty()) {
        roles.put(role, filtered);
      }
    });
    return new ScriptedStructureData(
      min, max, extraPos, hasFloor, hasFrame, hasCeiling,
      ImmutableList.copyOf(tanks), roles
    );
  }

  @Nullable
  @Override
  public StructureData readFromTag(CompoundTag nbt, BlockPos controllerPos) {
    rolePositions.clear();
    if (nbt.contains(TAG_ROLES, Tag.TAG_COMPOUND)) {
      CompoundTag roles = nbt.getCompound(TAG_ROLES);
      for (String key : roles.getAllKeys()) {
        ResourceLocation role = ResourceLocation.tryParse(key);
        if (role != null) {
          rolePositions.put(role, new LinkedHashSet<>(readPosList(roles, key, controllerPos)));
        }
      }
    }
    return super.readFromTag(nbt, controllerPos);
  }

  @Override
  public boolean shouldUpdate(Level world, MultiblockStructureData structure, BlockPos pos, BlockState state) {
    // Two valid walls can satisfy different role minima, maxima and bonuses.
    return structure.contains(pos) || super.shouldUpdate(world, structure, pos, state);
  }

  @Override
  protected boolean isValidBlock(Block block) {
    return definition.matchesAnywhere(block);
  }

  @Override
  protected boolean isValidFloor(Block block) {
    return definition.matches(block, FurnacePosition.FLOOR);
  }

  @Override
  protected boolean isValidTank(Block block) {
    for (ResourceLocation role : definition.matchingRoles(block, FurnacePosition.WALL)) {
      if (definition.isFuelSource(role)) {
        return true;
      }
    }
    return false;
  }

  @Override
  protected boolean isValidWall(Block block) {
    return definition.matches(block, FurnacePosition.WALL)
           || definition.matches(block, FurnacePosition.FRAME)
           || definition.matches(block, FurnacePosition.CEILING);
  }

  @Override
  protected boolean isValidBlock(Level world, BlockPos pos, CuboidSide side, boolean isFrame) {
    if (pos.equals(parent.getBlockPos())) {
      rolePositions.computeIfAbsent(ScriptedFurnaceDefinition.CONTROLLER, key -> new LinkedHashSet<>()).add(pos.immutable());
      return true;
    }

    BlockState state = world.getBlockState(pos);
    if (state.hasProperty(SearedBlock.IN_STRUCTURE)
        && state.getValue(SearedBlock.IN_STRUCTURE)
        && !isValidSlave(world, pos)) {
      return false;
    }

    FurnacePosition position;
    if (isFrame) {
      position = FurnacePosition.FRAME;
    } else if (side == CuboidSide.FLOOR) {
      position = FurnacePosition.FLOOR;
    } else if (side == CuboidSide.CEILING) {
      position = FurnacePosition.CEILING;
    } else {
      position = FurnacePosition.WALL;
    }

    List<ResourceLocation> matches = definition.matchingRoles(state.getBlock(), position);
    if (matches.isEmpty()) {
      return false;
    }

    BlockPos immutable = pos.immutable();
    for (ResourceLocation role : matches) {
      Set<BlockPos> positions = rolePositions.computeIfAbsent(role, key -> new LinkedHashSet<>());
      if (positions.add(immutable) && definition.isFuelSource(role)) {
        tanks.add(immutable);
      }
    }
    return true;
  }

  /** Role positions are part of both the saved structure and the client snapshot. */
  public static class ScriptedStructureData extends StructureData {
    private final Map<ResourceLocation,List<BlockPos>> roles;

    protected ScriptedStructureData(
      BlockPos minPos, BlockPos maxPos, Set<BlockPos> extraPositions,
      boolean hasFloor, boolean hasFrame, boolean hasCeiling,
      List<BlockPos> tanks, Map<ResourceLocation,List<BlockPos>> roles
    ) {
      super(minPos, maxPos, extraPositions, hasFloor, hasFrame, hasCeiling, tanks);
      Map<ResourceLocation,List<BlockPos>> copy = new LinkedHashMap<>();
      roles.forEach((role, positions) -> copy.put(role, List.copyOf(positions)));
      this.roles = Collections.unmodifiableMap(copy);
    }

    public int getRoleCount(ResourceLocation role) {
      return roles.getOrDefault(role, Collections.emptyList()).size();
    }

    public List<BlockPos> getRolePositions(ResourceLocation role) {
      return roles.getOrDefault(role, Collections.emptyList());
    }

    public Map<ResourceLocation,List<BlockPos>> getRoles() {
      return roles;
    }

    @Override
    public CompoundTag writeClientTag(BlockPos controllerPos) {
      CompoundTag nbt = super.writeClientTag(controllerPos);
      if (!roles.isEmpty()) {
        CompoundTag roleTag = new CompoundTag();
        roles.forEach((role, positions) -> roleTag.put(role.toString(), writePosList(positions, controllerPos)));
        nbt.put(TAG_ROLES, roleTag);
      }
      return nbt;
    }
  }
}
