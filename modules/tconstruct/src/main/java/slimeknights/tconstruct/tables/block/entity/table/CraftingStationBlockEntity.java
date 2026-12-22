package slimeknights.tconstruct.tables.block.entity.table;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.common.CommonHooks;
import slimeknights.mantle.recipe.helper.RecipeHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.shared.inventory.ConfigurableInvWrapperCapability;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.inventory.CraftingContainerWrapper;
import slimeknights.tconstruct.tables.block.entity.inventory.LazyResultContainer;
import slimeknights.tconstruct.tables.block.entity.inventory.LazyResultContainer.ILazyCrafter;
import slimeknights.tconstruct.tables.menu.CraftingStationContainerMenu;
import slimeknights.tconstruct.tables.network.UpdateCraftingRecipePacket;

import javax.annotation.Nullable;
import java.util.List;

public class CraftingStationBlockEntity extends RetexturedTableBlockEntity implements ILazyCrafter {
  public static final Component UNCRAFTABLE = TConstruct.makeTranslation("gui", "crafting_station.uncraftable");
  private static final Component NAME = TConstruct.makeTranslation("gui", "crafting_station");

  /** Last crafted crafting recipe */
  @Nullable
  private ResourceLocation lastRecipe;
  /** Result inventory, lazy loads results */
  @Getter
  private final LazyResultContainer craftingResult;
  /** Crafting inventory for the recipe calls */
  private final CraftingContainerWrapper craftingInventory;

  public CraftingStationBlockEntity(BlockPos pos, BlockState state) {
    super(TinkerTables.craftingStationTile.get(), pos, state, NAME, 9);
    this.itemHandler = new ConfigurableInvWrapperCapability(this, false, false);
    this.craftingInventory = new CraftingContainerWrapper(this, 3, 3);
    this.craftingResult = new LazyResultContainer(this);
  }

  @Nullable
  @Override
  public AbstractContainerMenu createMenu(int menuId, Inventory playerInventory, Player playerEntity) {
    return new CraftingStationContainerMenu(menuId, playerInventory, this);
  }

  @Override
  public AABB getRenderBoundingBox() {
    return AABB.encapsulatingFullBlocks(worldPosition, worldPosition.offset(1, 2, 1));
  }

  /* Crafting */

  @Override
  public ItemStack calcResult(@Nullable Player player) {
    if (this.level == null || isEmpty()) {
      return ItemStack.EMPTY;
    }
    if (level.isClientSide) {
      return getResultForPlayer(player);
    }
    CraftingInput input = craftingInventory.asCraftInput();
    var holder = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, lastRecipe).orElse(null);
    if (holder == null) {
      return ItemStack.EMPTY;
    }
    if (!holder.id().equals(lastRecipe)) {
      lastRecipe = holder.id();
      syncToRelevantPlayers(this::syncRecipe);
    }
    return holder.value().assemble(input, level.registryAccess());
  }

  /** Resolve the server's choice against the active recipe set, including after /reload. */
  public ItemStack getResultForPlayer(@Nullable Player player) {
    if (lastRecipe == null || level == null || isEmpty()) {
      return ItemStack.EMPTY;
    }
    CraftingInput input = craftingInventory.asCraftInput();
    return RecipeHelper.getRecipe(level.getRecipeManager(), lastRecipe, CraftingRecipe.class)
      .filter(recipe -> recipe.matches(input, level))
      .map(recipe -> recipe.assemble(input, level.registryAccess()))
      .orElse(ItemStack.EMPTY);
  }

  /**
   * Removes the result from this inventory, updating inputs and triggering recipe hooks
   * @param player  Player taking result
   * @param result  Result removed
   * @param amount  Number of times crafted
   */
  public void takeResult(Player player, ItemStack result, int amount) {
    if (lastRecipe == null || level == null || isEmpty()) {
      return;
    }
    RecipeHolder<?> holder = level.getRecipeManager().byKey(lastRecipe).orElse(null);
    CraftingInput.Positioned positioned = craftingInventory.asPositionedCraftInput();
    CraftingInput input = positioned.input();
    if (holder == null || !(holder.value() instanceof CraftingRecipe recipe) || !recipe.matches(input, level)) {
      return;
    }
    result.onCraftedBy(level, player, amount);
    EventHooks.firePlayerCraftingEvent(player, result, craftingInventory);
    if (player instanceof ServerPlayer serverPlayer) {
      serverPlayer.triggerRecipeCrafted(holder, craftingInventory.getItems());
      if (!recipe.isSpecial()) {
        serverPlayer.awardRecipes(List.of(holder));
      }
    }

    NonNullList<ItemStack> remaining;
    CommonHooks.setCraftingPlayer(player);
    try {
      remaining = recipe.getRemainingItems(input);
    } finally {
      CommonHooks.setCraftingPlayer(null);
    }
    // CraftingInput is trimmed. Apply both costs and container items to the original grid.
    for (int j = 0; j < input.size(); ++j) {
      int i = (positioned.top() + j / input.width()) * craftingInventory.getWidth() + positioned.left() + j % input.width();
      ItemStack original = this.getItem(i);
      ItemStack newStack = remaining.get(j);

      // if empty or size 1, set directly (decreases by 1)
      if (original.isEmpty() || original.getCount() == 1) {
        this.setItem(i, newStack);
      }
      else if (ItemStack.isSameItemSameComponents(original, newStack)) {
        // if matching, merge (decreasing by 1
        newStack.grow(original.getCount() - 1);
        this.setItem(i, newStack);
      }
      else {
        // directly update the slot
        this.setItem(i, original.copyWithCount(original.getCount() - 1));
        // otherwise, drop the item as the player
        if (!newStack.isEmpty()) {
          player.getInventory().add(newStack);
        }
        if (!newStack.isEmpty()) {
          player.drop(newStack, false);
        }
      }
    }
  }

  /** Sends a message alerting the player this item is currently uncraftable, typically due to gamerules */
  public void notifyUncraftable(Player player) {
    // if empty, send a message so the player is more aware of why they cannot craft it, sent to chat as status bar is not visible
    // TODO: consider moving into the UI somewhere
    if (level != null && !level.isClientSide) {
      player.displayClientMessage(CraftingStationBlockEntity.UNCRAFTABLE, false);
    }
  }

  @Override
  public void onCraft(Player player, ItemStack result, int amount) {
    // update the inputs and trigger recipe hooks
    if (amount != 0 && !result.isEmpty()) {
      takeResult(player, result, amount);
    }
  }

  @Override
  public void setItem(int slot, ItemStack itemstack) {
    super.setItem(slot, itemstack);
    // clear the crafting result when the matrix changes so we recalculate the result
    this.craftingResult.clearContent();
  }


  /* Syncing */

  /**
   * Sends the current recipe to the given player
   * @param player  Player to send an update to
   */
  public void syncRecipe(Player player) {
    // must have a last recipe and a server world
    if (this.lastRecipe != null && this.level != null && !this.level.isClientSide && player instanceof ServerPlayer) {
      TinkerNetwork.getInstance().sendTo(new UpdateCraftingRecipePacket(this.worldPosition, this.lastRecipe), (ServerPlayer) player);
    }
  }

  /**
   * Updates the recipe from the server
   * @param recipe  New recipe
   */
  public void updateRecipe(ResourceLocation recipe) {
    this.lastRecipe = recipe;
    this.craftingResult.clearContent();
  }
}
