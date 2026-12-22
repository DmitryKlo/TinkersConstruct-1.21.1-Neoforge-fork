package slimeknights.tconstruct.plugin.jei.util;

import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import slimeknights.mantle.client.screen.MultiModuleScreen;
import slimeknights.tconstruct.smeltery.client.screen.IScreenWithFluidTank;
import slimeknights.tconstruct.smeltery.client.screen.IScreenWithFluidTank.FluidLocation;

import java.util.Optional;

/**
 * Class to pass {@link IScreenWithFluidTank} into JEI
 */
public class GuiContainerTankHandler<C extends AbstractContainerMenu, T extends AbstractContainerScreen<C> & IScreenWithFluidTank> implements IGuiContainerHandler<T> {
  @Override
  public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory, T containerScreen, double mouseX, double mouseY) {
    FluidLocation fluid = containerScreen.getFluidUnderMouse((int)mouseX, (int)mouseY);
    if (fluid != null && !fluid.fluid().isEmpty()) {
      var area = fluid.location();
      // MultiModuleScreen restores the expanded bounds (including the side inventory) after rendering.
      int left = containerScreen instanceof MultiModuleScreen<?> multi ? multi.cornerX : containerScreen.getGuiLeft();
      int top = containerScreen instanceof MultiModuleScreen<?> multi ? multi.cornerY : containerScreen.getGuiTop();
      return factory.createBuilder(NeoForgeTypes.FLUID_STACK, fluid.fluid())
        .buildWithArea(left + area.getX(), top + area.getY(), area.getWidth(), area.getHeight());
    }
    return Optional.empty();
  }
}
