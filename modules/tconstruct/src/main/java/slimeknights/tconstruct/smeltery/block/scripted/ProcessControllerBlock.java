package slimeknights.tconstruct.smeltery.block.scripted;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import slimeknights.tconstruct.smeltery.block.entity.scripted.process.ProcessControllerDefinition;
import slimeknights.tconstruct.smeltery.block.entity.scripted.process.ProcessControllerProvider;
import slimeknights.tconstruct.smeltery.block.entity.scripted.process.ProcessControllerRegistry;

import javax.annotation.Nullable;

/** Generic dynamic controller whose behavior is supplied by a registered addon provider. */
public class ProcessControllerBlock extends BaseEntityBlock {
  public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
  public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

  private final ProcessControllerDefinition definition;
  private BlockEntityType<?> blockEntityType;

  public ProcessControllerBlock(Properties properties, ProcessControllerDefinition definition) {
    super(properties);
    this.definition = definition;
    registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(ACTIVE, false));
  }

  /** Returns the immutable KubeJS configuration bound to this block. */
  public ProcessControllerDefinition definition() {
    return definition;
  }

  public void setBlockEntityType(BlockEntityType<?> blockEntityType) {
    this.blockEntityType = blockEntityType;
  }

  public BlockEntityType<?> getBlockEntityType() {
    if (blockEntityType == null) {
      throw new IllegalStateException("Process controller block entity type is not registered for " + definition.controllerId());
    }
    return blockEntityType;
  }

  private ProcessControllerProvider provider() {
    try {
      return ProcessControllerRegistry.getProvider(definition.providerId());
    } catch (IllegalStateException exception) {
      throw new IllegalStateException(
        "Process controller " + definition.controllerId() + " requires provider " + definition.providerId(), exception
      );
    }
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return MapCodec.unit(this);
  }

  @Override
  public RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  @Deprecated
  @Override
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Deprecated
  @Override
  public BlockState mirror(BlockState state, Mirror mirror) {
    return rotate(state, mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
    builder.add(FACING, ACTIVE);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return provider().createBlockEntity(getBlockEntityType(), pos, state, definition);
  }

  @Nullable
  @SuppressWarnings("unchecked")
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
    Level level, BlockState state, BlockEntityType<T> type
  ) {
    return (BlockEntityTicker<T>)provider().getTicker(level, state, type, definition);
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
  ) {
    return provider().useWithoutItem(state, level, pos, player, hit, definition);
  }

  @Override
  protected ItemInteractionResult useItemOn(
    ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
  ) {
    return provider().useItemOn(stack, state, level, pos, player, hand, hit, definition);
  }
}
