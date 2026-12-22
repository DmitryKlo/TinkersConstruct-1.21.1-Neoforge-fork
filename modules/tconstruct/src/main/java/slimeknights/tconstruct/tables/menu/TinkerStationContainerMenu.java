package slimeknights.tconstruct.tables.menu;

import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.helper.TooltipUtil;
import slimeknights.tconstruct.library.tools.layout.LayoutSlot;
import slimeknights.tconstruct.library.tools.layout.StationSlotLayout;
import slimeknights.tconstruct.library.tools.layout.StationSlotLayoutLoader;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tables.menu.slot.LazyResultSlot;
import slimeknights.tconstruct.tables.menu.slot.TinkerStationSlot;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TinkerStationContainerMenu extends TabbedContainerMenu<TinkerStationBlockEntity> {
  public static final int MAX_NAME_LENGTH = 50;
  @Getter
  private final List<Slot> inputSlots;
  private final LazyResultSlot resultSlot;
  private String itemName = "";
  private ItemStack namedSource = ItemStack.EMPTY;
  private ItemStack namedPreview = ItemStack.EMPTY;

  /**
   * Standard constructor
   * @param id    Window ID
   * @param inv   Player inventory
   * @param tile  Relevant tile entity
   */
  @SuppressWarnings("deprecation")
  public TinkerStationContainerMenu(int id, Inventory inv, @Nullable TinkerStationBlockEntity tile) {
    super(TinkerTables.tinkerStationContainer.get(), id, inv, tile);

    // unfortunately, nothing works with no tile
    if (tile != null) {
      tile.getCraftingResult().getResult();
      // send the player the current recipe, as we only sync to open containers
      tile.syncRecipe(inv.player);

      inputSlots = new ArrayList<>();
      this.addSlot(new TinkerStationSlot(tile, TinkerStationBlockEntity.TINKER_SLOT, 0, 0));

      for (int index = 0; index < tile.getContainerSize() - 1; index++) {
        inputSlots.add(this.addSlot(new TinkerStationSlot(tile, index + TinkerStationBlockEntity.INPUT_SLOT, 0, 0)));
      }

      // add result slot, will fetch result cache
      this.addSlot(this.resultSlot = new LazyResultSlot(tile.getCraftingResult(), 114, 38) {
        @Override
        public ItemStack getItem() {
          ItemStack recipe = super.getItem();
          return recipe == namedSource ? namedPreview : recipe;
        }
      });
      // set initial slot filters and activations
      setToolSelection(StationSlotLayoutLoader.getInstance().get(BuiltInRegistries.BLOCK.getKey(tile.getBlockState().getBlock())));
    }
    else {
      // requirement for final variable
      this.resultSlot = null;
      this.inputSlots = Collections.emptyList();
    }

    addEquipmentSlots(inv, 20);

    this.addInventorySlots();
  }

  /**
   * Factory constructor
   * @param id   Window ID
   * @param inv  Player inventory
   * @param buf  Buffer for fetching tile
   */
  public TinkerStationContainerMenu(int id, Inventory inv, FriendlyByteBuf buf) {
    this(id, inv, getTileEntityFromBuf(buf, TinkerStationBlockEntity.class));
  }

  /** The inventory is appended last, after the tool, inputs, result and equipment. */
  public List<Slot> getPlayerInventorySlots() {
    return List.copyOf(slots.subList(playerInventoryStart, slots.size()));
  }

  /** The station is shared, but a name belongs to one menu and one cached recipe result. */
  public void setItemName(String name) {
    if (tile == null || name.length() > MAX_NAME_LENGTH) {
      return;
    }
    ItemStack recipe = tile.getCraftingResult().getResult();
    name = StringUtil.filterText(name);
    if (name.isBlank() || recipe.isEmpty() || tile.getInputCount() <= 4 && !tile.getItem(TinkerStationBlockEntity.TINKER_SLOT).isEmpty()) {
      namedSource = namedPreview = ItemStack.EMPTY;
      itemName = "";
    } else {
      namedSource = recipe;
      namedPreview = recipe.copy();
      itemName = name;
      TooltipUtil.setDisplayName(namedPreview, name);
    }
  }

  public String getItemName() {
    return tile != null && tile.getCraftingResult().getResult() == namedSource ? itemName : "";
  }

  @Override
  protected int getInventoryYOffset() {
    return 102;
  }

  @Override
  public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
    return slot != this.resultSlot && super.canTakeItemForPickAll(stack, slot);
  }

  /**
   * Updates the active slots from the screen
   * @param layout     New layout
   */
  public void setToolSelection(StationSlotLayout layout) {
    assert this.tile != null;
    int maxSize = tile.getContainerSize();
    for (int i = 0; i < maxSize; i++) {
      Slot slot = this.slots.get(i);
      if (slot instanceof TinkerStationSlot slotToolPart) {
        // activate or deactivate the slots, sets the filters
        LayoutSlot layoutSlot = layout.getSlot(i);
        if (layoutSlot.isHidden()) {
          slotToolPart.deactivate();
        }
        else {
          slotToolPart.activate(layoutSlot);
        }
      }
    }
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    if (slots.get(index) != resultSlot) {
      return super.quickMoveStack(player, index);
    }
    if (tile == null || !resultSlot.hasItem()) {
      return ItemStack.EMPTY;
    }
    ItemStack result = resultSlot.getItem().copy();
    return quickCraft(player, result, () -> tile.getCraftingResult().craftResult(player, result, result.getCount()));
  }
}
