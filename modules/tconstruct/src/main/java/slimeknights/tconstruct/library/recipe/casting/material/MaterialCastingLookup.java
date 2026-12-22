package slimeknights.tconstruct.library.recipe.casting.material;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.utils.SimpleCache;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Class serving as a lookup to get part costs for any material item.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class MaterialCastingLookup {
  private record CompositeCacheKey(Fluid fluid, MaterialVariantId input) {}

  private static final class Index {
    /** Map containing a lookup from a material item to the cost in mb */
    final Object2IntMap<IMaterialItem> costs = new Object2IntOpenHashMap<>(50);

    /** Fluids that cast into materials */
    final List<MaterialFluidRecipe> castingFluids = new ArrayList<>();
    /** Fluids that composite into materials */
    final List<MaterialFluidRecipe> compositeFluids = new ArrayList<>();

    /** Cache for casting recipe for a given fluid */
    final SimpleCache<Fluid,MaterialFluidRecipe> casting = new SimpleCache<>(fluid -> {
      for (MaterialFluidRecipe recipe : castingFluids) {
        if (recipe.matches(fluid)) {
          return recipe;
        }
      }
      return MaterialFluidRecipe.EMPTY;
    });

    /** Cache for a composite recipe for a given material */
    final SimpleCache<CompositeCacheKey,MaterialFluidRecipe> composite = new SimpleCache<>(key -> {
      for (MaterialFluidRecipe recipe : compositeFluids) {
        if (recipe.matches(key.fluid, key.input)) {
          return recipe;
        }
      }
      return MaterialFluidRecipe.EMPTY;
    });

    /** Cache for all casting recipes for a given material output */
    final SimpleCache<MaterialVariantId,List<MaterialFluidRecipe>> castableMaterials = new SimpleCache<>(material ->
      castingFluids.stream()
        .filter(recipe -> material.matchesVariant(recipe.getOutput()))
        .collect(Collectors.toList()));
    /** Cache for all composite recipes for a given material output */
    final SimpleCache<MaterialVariantId,List<MaterialFluidRecipe>> compositeMaterials = new SimpleCache<>(material ->
      compositeFluids.stream()
        .filter(recipe -> material.matchesVariant(recipe.getOutput()))
        .collect(Collectors.toList()));

    void add(IMaterialItem item, int cost) {
      int previous = costs.getOrDefault(item, cost);
      if (previous != cost) {
        TConstruct.LOG.error("Inconsistent cost for item {}", BuiltInRegistries.ITEM.getKey(item.asItem()));
      }
      costs.put(item, Math.min(previous, cost));
    }

    void add(MaterialFluidRecipe recipe) {
      (recipe.getInput() == null ? castingFluids : compositeFluids).add(recipe);
    }
  }

  private static final ActiveRecipeCache<Index> CACHE = new ActiveRecipeCache<>(recipes -> {
    Index index = new Index();
    for (var holder : recipes) {
      if (holder.value() instanceof MaterialCastingRecipe recipe) {
        index.add(recipe.getCastableItem(), recipe.itemCost);
      } else if (holder.value() instanceof MaterialFluidRecipe recipe) {
        index.add(recipe);
      }
    }
    return index;
  });

  public static void registerItemCost(IMaterialItem item, int cost) {
    CACHE.get().add(item, cost);
  }

  public static void registerFluid(MaterialFluidRecipe recipe) {
    Index index = CACHE.get();
    index.add(recipe);
    index.casting.clear();
    index.composite.clear();
    index.castableMaterials.clear();
    index.compositeMaterials.clear();
    MaterialRecipeCache.addKnownVariant(recipe.getOutput().getVariant());
  }

  /**
   * Gets the cost for the given material item in a table
   * @param item  Item
   * @return  Item cost
   */
  public static int getItemCost(IMaterialItem item) {
    return CACHE.get().costs.getOrDefault(item, 0);
  }

  /**
   * Gets the cost for the given material item in a table
   * @param item  Item
   * @return  Item cost
   */
  public static int getItemCost(Item item) {
    return CACHE.get().costs.getOrDefault(item, 0);
  }

  /**
   * Gets a collection of all registered table parts
   * @return Collection of parts
   */
  public static Collection<Entry<IMaterialItem>> getAllItemCosts() {
    return CACHE.get().costs.object2IntEntrySet();
  }

  /**
   * Gets the material the given fluid casts into
   * @param fluid  Fluid
   * @return  Recipe, or {@link MaterialFluidRecipe#EMPTY} if not found.
   */
  public static MaterialFluidRecipe getCastingFluid(Fluid fluid) {
    return CACHE.get().casting.apply(fluid);
  }

  /**
   * Gets the material the given fluid casts into
   * @param fluid  Fluid
   * @param filter Material filter, will skip recipes that don't match
   * @return  Recipe, or {@link MaterialFluidRecipe#EMPTY} if not found.
   */
  public static MaterialFluidRecipe getCastingFluid(Fluid fluid, IJsonPredicate<MaterialVariantId> filter) {
    MaterialFluidRecipe recipe = getCastingFluid(fluid);
    if (recipe != MaterialFluidRecipe.EMPTY && filter.matches(recipe.getOutput().getVariant())) {
      return recipe;
    }
    return MaterialFluidRecipe.EMPTY;
  }

  /**
   * Gets the composite fluid recipe for the given inventory
   * @param fluid     Fluid
   * @param material  Material input
   * @return  Composite fluid recipe, or {@link MaterialFluidRecipe#EMPTY} if not found.
   */
  public static MaterialFluidRecipe getCompositeFluid(Fluid fluid, MaterialVariantId material) {
    return CACHE.get().composite.apply(new CompositeCacheKey(fluid, material));
  }

  /**
   * Gets the composite fluid recipe for the given inventory
   * @param fluid     Fluid
   * @param material  Material input
   * @param filter    Material filter, will skip recipes that don't match
   * @return  Composite fluid recipe, or {@link MaterialFluidRecipe#EMPTY} if not found.
   */
  public static MaterialFluidRecipe getCompositeFluid(Fluid fluid, MaterialVariantId material, IJsonPredicate<MaterialVariantId> filter) {
    MaterialFluidRecipe recipe = getCompositeFluid(fluid, material);
    if (recipe != MaterialFluidRecipe.EMPTY && filter.matches(recipe.getOutput().getVariant())) {
      return recipe;
    }
    return MaterialFluidRecipe.EMPTY;
  }

  /**
   * Gets all recipes for the given material
   * @param material  Fluid
   * @return  Recipe
   */
  public static List<MaterialFluidRecipe> getCastingFluids(MaterialVariantId material) {
    return CACHE.get().castableMaterials.apply(material);
  }

  /**
   * Gets all recipes for the given material
   * @param material  Fluid
   * @return  Recipe
   */
  public static List<MaterialFluidRecipe> getCompositeFluids(MaterialVariantId material) {
    return CACHE.get().compositeMaterials.apply(material);
  }

  /**
   * Gets all casting fluid recipes
   * @return  Collection of all recipes
   */
  public static Collection<MaterialFluidRecipe> getAllCastingFluids() {
    return CACHE.get().castingFluids;
  }

  /**
   * Gets all composite fluid recipes
   * @return  Collection of all recipes
   */
  public static Collection<MaterialFluidRecipe> getAllCompositeFluids() {
    return CACHE.get().compositeFluids;
  }
}
