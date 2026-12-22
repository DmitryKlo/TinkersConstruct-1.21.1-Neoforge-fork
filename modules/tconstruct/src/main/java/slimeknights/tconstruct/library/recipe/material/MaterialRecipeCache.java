package slimeknights.tconstruct.library.recipe.material;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;
import slimeknights.tconstruct.library.materials.IMaterialRegistry;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialFluidRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/** Cache of details related to materials */
public class MaterialRecipeCache {
  private static final class Index {
    final List<MaterialRecipe> recipes = new ArrayList<>();
    final Map<Item,List<MaterialRecipe>> candidates = new ConcurrentHashMap<>();
    final Multimap<MaterialVariantId,MaterialRecipe> byMaterial = HashMultimap.create();
    final Map<MaterialVariantId,List<ItemStack>> items = new ConcurrentHashMap<>();
    final Multimap<MaterialId,MaterialVariantId> variants = HashMultimap.create();
    @Nullable List<MaterialVariantId> sorted;

    void add(MaterialRecipe recipe) {
      if (recipe.getValue() > 0) {
        recipes.add(recipe);
        MaterialVariantId variant = recipe.getMaterial().getVariant();
        variants.put(variant.getId(), variant);
        byMaterial.put(variant, recipe);
      }
    }

    // A custom ingredient can match two stacks of the same item differently. Keep its
    // position in the recipe order and only stop after the first unconditional match.
    List<MaterialRecipe> candidates(Item item) {
      ItemStack stack = new ItemStack(item);
      List<MaterialRecipe> applicable = new ArrayList<>();
      for (MaterialRecipe recipe : recipes) {
        if (!recipe.getIngredient().isSimple()) {
          applicable.add(recipe);
        } else if (recipe.getIngredient().test(stack)) {
          applicable.add(recipe);
          break;
        }
      }
      return applicable;
    }

    List<ItemStack> items(MaterialVariantId variant) {
      return byMaterial.get(variant).stream().flatMap(r -> {
        Stream<ItemStack> stacks = Arrays.stream(r.getIngredient().getItems());
        // if we need multiple, increase the stack size of the display stacks
        if (r.needed > r.value) {
          int size = (r.needed + r.value - 1) / r.value;
          stacks = stacks.map(stack -> stack.copyWithCount(size));
        }
        return stacks;
      }).toList();
    }
  }

  private static final ActiveRecipeCache<Index> CACHE = new ActiveRecipeCache<>(recipes -> {
    Index index = new Index();
    for (var holder : recipes) {
      if (holder.value() instanceof MaterialRecipe recipe) {
        index.add(recipe);
      } else if (holder.value() instanceof MaterialFluidRecipe recipe) {
        var variant = recipe.getOutput().getVariant();
        index.variants.put(variant.getId(), variant);
      }
    }
    return index;
  });

  /** Registers an additional recipe for the current set. */
  public static void registerRecipe(MaterialRecipe recipe) {
    Index index = CACHE.get();
    index.add(recipe);
    index.candidates.clear();
    index.items.clear();
    index.sorted = null;
  }

  /** Locates the first matching material, or {@link MaterialRecipe#EMPTY}. */
  public static MaterialRecipe findRecipe(ItemStack stack) {
    if (!stack.isEmpty()) {
      Index index = CACHE.get();
      for (MaterialRecipe recipe : index.candidates.computeIfAbsent(stack.getItem(), index::candidates)) {
        if (recipe.getIngredient().test(stack)) return recipe;
      }
    }
    return MaterialRecipe.EMPTY;
  }

  public static Collection<MaterialRecipe> getAllRecipes() {
    return Collections.unmodifiableList(CACHE.get().recipes);
  }

  public static Collection<MaterialRecipe> getRecipes(MaterialVariantId variant) {
    return Collections.unmodifiableCollection(CACHE.get().byMaterial.get(variant));
  }

  public static List<ItemStack> getItems(MaterialVariantId variant) {
    Index index = CACHE.get();
    return index.items.computeIfAbsent(variant, index::items);
  }

  public static void addKnownVariant(MaterialVariantId variant) {
    Index index = CACHE.get();
    index.variants.put(variant.getId(), variant);
    index.sorted = null;
  }

  public static Collection<MaterialVariantId> getVariants(MaterialId materialId) {
    Collection<MaterialVariantId> variants = CACHE.get().variants.get(materialId);
    return variants.isEmpty() ? List.of(materialId) : Collections.unmodifiableCollection(variants);
  }

  /** Gets a sorted list of all known material variants */
  public static List<MaterialVariantId> getAllVariants() {
    Index index = CACHE.get();
    if (index.sorted == null) {
      Comparator<MaterialVariantId> variantSorter = Comparator.comparing(MaterialVariantId::getVariant);
      index.sorted = MaterialRegistry.getInstance().getVisibleMaterials().stream()
        .flatMap(material -> {
          MaterialId id = material.getIdentifier();
          Collection<MaterialVariantId> variants = index.variants.get(id);
          return variants.isEmpty() ? Stream.of(id) : variants.stream().sorted(variantSorter);
        }).toList();
    }
    return index.sorted;
  }
}
