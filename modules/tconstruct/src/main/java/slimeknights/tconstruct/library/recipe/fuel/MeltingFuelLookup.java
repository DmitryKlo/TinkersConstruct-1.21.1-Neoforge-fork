package slimeknights.tconstruct.library.recipe.fuel;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.recipe.ingredient.FluidIngredient;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;

import javax.annotation.Nullable;

/** Resolve only active recipes, after loader conditions and script removals have been applied. */
public final class MeltingFuelLookup {
  private MeltingFuelLookup() {}

  private static final MeltingFuel EMPTY = new MeltingFuel(ResourceLocation.parse("missingno"), FluidIngredient.EMPTY, 0, 0, 0);

  public static boolean isFuel(Fluid fluid) {
    return findFuel(fluid) != null;
  }

  public static MeltingFuel getSolid() {
    return getSolid(ActiveRecipeCache.manager());
  }

  public static MeltingFuel getSolid(@Nullable RecipeManager manager) {
    if (manager != null) {
      for (var holder : manager.getAllRecipesFor(TinkerRecipeTypes.FUEL.get())) {
        if (holder.value().getInput() == FluidIngredient.EMPTY) return holder.value();
      }
    }
    return EMPTY;
  }

  @Nullable
  public static MeltingFuel findFuel(Fluid fluid) {
    return findFuel(ActiveRecipeCache.manager(), fluid);
  }

  @Nullable
  public static MeltingFuel findFuel(@Nullable RecipeManager manager, Fluid fluid) {
    if (manager != null) {
      for (var holder : manager.getAllRecipesFor(TinkerRecipeTypes.FUEL.get())) {
        if (holder.value().matches(fluid)) return holder.value();
      }
    }
    return null;
  }
}
