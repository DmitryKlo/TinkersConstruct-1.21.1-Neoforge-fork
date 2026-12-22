package slimeknights.tconstruct.smeltery.block.entity.scripted.process;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * Addon hook for a KubeJS-defined {@link ProcessControllerDefinition}.
 *
 * <p>The provider owns the ordinary block entity and may implement its own menu,
 * interactions, ticker, and multiblock scanner. Providers are resolved lazily so
 * an addon can register one during mod construction before a controller is used.</p>
 */
public interface ProcessControllerProvider {
  /** Stable ID used by {@link ProcessControllerDefinition#providerId()}. */
  ResourceLocation id();

  /** Creates the block entity for a controller block state. */
  BlockEntity createBlockEntity(
    BlockEntityType<?> type, BlockPos pos, BlockState state, ProcessControllerDefinition definition
  );

  /** Optional structure scanner used by the provider's block entity. */
  default ProcessControllerScanner scanner(ProcessControllerDefinition definition) {
    return (level, controllerPos, controllerState, ignored) -> true;
  }

  /** Optional ticker for the provider's block entity. */
  @Nullable
  default BlockEntityTicker<?> getTicker(
    Level level, BlockState state, BlockEntityType<?> type, ProcessControllerDefinition definition
  ) {
    return null;
  }

  /** Handles an empty-hand interaction. A menu can instead be supplied by the block entity. */
  default InteractionResult useWithoutItem(
    BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
    ProcessControllerDefinition definition
  ) {
    return InteractionResult.PASS;
  }

  /** Handles an item interaction. */
  default ItemInteractionResult useItemOn(
    ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
    BlockHitResult hit, ProcessControllerDefinition definition
  ) {
    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
  }
}
