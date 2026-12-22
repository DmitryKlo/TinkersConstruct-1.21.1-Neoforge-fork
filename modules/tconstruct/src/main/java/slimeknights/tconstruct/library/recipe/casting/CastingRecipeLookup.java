package slimeknights.tconstruct.library.recipe.casting;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.data.ItemNameOutput;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.util.RegistryHelper;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingRecipe;
import slimeknights.tconstruct.library.recipe.casting.material.ToolCastingRecipe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lookup for items which are castable and other relevant information.
 */
public class CastingRecipeLookup {
  private CastingRecipeLookup() {}

  private static final class Index {
    final Set<Item> items = new HashSet<>();
    final List<TagKey<Item>> tags = new ArrayList<>();
    final Map<Item,Boolean> lookup = new ConcurrentHashMap<>();

    void add(ItemOutput output) {
      TagKey<Item> tag = output.getTag();
      if (tag != null) {
        tags.add(tag);
      } else if (!(output instanceof ItemNameOutput) && !output.isEmpty()) {
        items.add(output.get().getItem());
      }
    }

    boolean contains(Item item) {
      if (items.contains(item)) return true;
      for (TagKey<Item> tag : tags) {
        if (RegistryHelper.contains(tag, item)) return true;
      }
      return false;
    }
  }

  private static final ActiveRecipeCache<Index> CACHE = new ActiveRecipeCache<>(recipes -> {
    Index index = new Index();
    for (var holder : recipes) {
      if (holder.value() instanceof ItemCastingRecipe recipe) {
        index.add(recipe.result);
      } else if (holder.value() instanceof PotionCastingRecipe recipe) {
        index.items.add(recipe.result);
      } else if (holder.value() instanceof MaterialCastingRecipe recipe) {
        index.items.add(recipe.getCastableItem().asItem());
      } else if (holder.value() instanceof ToolCastingRecipe recipe) {
        index.items.add(recipe.getCastableItem().asItem());
      }
    }
    return index;
  });

  public static void registerCastable(ItemLike item) {
    Index index = CACHE.get();
    index.items.add(item.asItem());
    index.lookup.remove(item.asItem());
  }

  public static void registerCastable(TagKey<Item> tag) {
    Index index = CACHE.get();
    index.tags.add(tag);
    index.lookup.clear();
  }

  public static void registerCastable(ItemOutput output) {
    Index index = CACHE.get();
    index.add(output);
    index.lookup.clear();
  }

  public static boolean isCastable(ItemLike item) {
    Index index = CACHE.get();
    return index.lookup.computeIfAbsent(item.asItem(), index::contains);
  }
}
