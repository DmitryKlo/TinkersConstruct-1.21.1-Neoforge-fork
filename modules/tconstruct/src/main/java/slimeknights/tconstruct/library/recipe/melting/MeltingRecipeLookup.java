package slimeknights.tconstruct.library.recipe.melting;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.recipe.helper.FluidOutput;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lookup for melting recipe, used for a few modifiers.
 * Notably does not contain information on dynamic melting recipes such as tool parts.
 */
public class MeltingRecipeLookup {
  private MeltingRecipeLookup() {}

  /** Record holding data from the melting recipe */
  public record MeltingFluid(Ingredient ingredient, FluidOutput result, int temperature) {
    /** Empty instance, used to cache missing results */
    public static final MeltingFluid EMPTY = new MeltingFluid(Ingredient.EMPTY, FluidOutput.EMPTY, 0);

    /** Checks if this result is present */
    public boolean isEmpty() {
      return result.isEmpty();
    }
  }

  private static boolean meltingFrozen;

  private static final class Index {
    final List<MeltingFluid> fluids = new ArrayList<>();
    final Map<Item,MeltingFluid> lookup = new ConcurrentHashMap<>();

    MeltingFluid find(Item item) {
      if (item != Items.AIR) {
        ItemStack stack = new ItemStack(item);
        for (MeltingFluid fluid : fluids) {
          if (fluid.ingredient.test(stack)) return fluid;
        }
      }
      return MeltingFluid.EMPTY;
    }
  }

  private static final ActiveRecipeCache<Index> CACHE = new ActiveRecipeCache<>(recipes -> {
    Index index = new Index();
    for (var holder : recipes) {
      if (holder.value() instanceof MeltingRecipe recipe && recipe.addLookup) {
        index.fluids.add(new MeltingFluid(recipe.input, recipe.output, recipe.temperature));
      }
    }
    return index;
  });

  /** Explicit additions apply only to the current recipe set. */
  public static void addMeltingFluid(Ingredient ingredient, FluidOutput result, int temperature) {
    if (!meltingFrozen) {
      Index index = CACHE.get();
      index.fluids.add(new MeltingFluid(ingredient, result, temperature));
      index.lookup.clear();
    }
  }

  /** Logic to find a fluid for a given item */
  public static MeltingFluid findFluid(ItemLike item) {
    Index index = CACHE.get();
    return index.lookup.computeIfAbsent(item.asItem(), index::find);
  }

  /** Finds the result fluid for the given input and temperature */
  public static FluidStack findResult(ItemLike input, int temperature) {
    MeltingFluid fluid = findFluid(input);
    if (fluid.temperature > temperature) {
      return FluidStack.EMPTY;
    }
    return fluid.result.get();
  }

  /** Checks if the given item can melt */
  public static boolean canMelt(ItemLike input) {
    return !findFluid(input).isEmpty();
  }

  /** Freezes the fluid list in the cache. Used to allow command driven datagen. */
  @Internal
  public static void freeze() {
    meltingFrozen = true;
  }

  /** Unfreezes the fluid list in the cache. Used to allow resuming the normal game without running reload. */
  @Internal
  public static void unfreeze() {
    meltingFrozen = false;
  }
}
