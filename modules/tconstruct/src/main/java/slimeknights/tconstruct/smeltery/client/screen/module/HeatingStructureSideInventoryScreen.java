package slimeknights.tconstruct.smeltery.client.screen.module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import slimeknights.mantle.client.screen.ScalableElementScreen;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.client.screen.HeatingStructureScreen;
import slimeknights.tconstruct.tables.client.inventory.module.SideInventoryScreen;
import slimeknights.tconstruct.tables.menu.module.SideInventoryContainer;

public class HeatingStructureSideInventoryScreen extends SideInventoryScreen<HeatingStructureScreen,SideInventoryContainer<? extends HeatingStructureBlockEntity>> {
  public static final ResourceLocation SLOT_LOCATION = HeatingStructureScreen.BACKGROUND;

  // TODO: read from a proper place
  public HeatingStructureSideInventoryScreen(HeatingStructureScreen parent, SideInventoryContainer<? extends HeatingStructureBlockEntity> container, Inventory playerInventory, int slotCount, int columns) {
    super(parent, container, playerInventory, Component.empty(), slotCount, columns, false, true);
    slot = new ScalableElementScreen(SLOT_LOCATION, 0, 238, 22, 18, 256, 256);
    slotEmpty = new ScalableElementScreen(SLOT_LOCATION, 22, 238, 22, 18, 256, 256);
    yOffset = 4;
  }

  @Override
  protected boolean shouldDrawName() {
    return false;
  }

  @Override
  public int getSlotX(Slot slot) {
    // The slot texture reserves four pixels on the left for the heat bar.
    return super.getSlotX(slot) + 4;
  }

  @Override
  protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    super.renderTooltip(graphics, mouseX, mouseY);
    if (parent.melting != null) {
      parent.melting.drawHeatTooltips(graphics, mouseX, mouseY);
    }
  }
}
