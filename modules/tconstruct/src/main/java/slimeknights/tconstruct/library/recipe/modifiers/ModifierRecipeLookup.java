package slimeknights.tconstruct.library.recipe.modifiers;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.common.recipe.ActiveRecipeCache;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.util.LazyModifier;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Logic to check various modifier recipe based properties */
public class ModifierRecipeLookup {
  /** Special station recipes which provide a slotless modifier without a normal display result. */
  public interface Slotless {
    LazyModifier getSlotlessModifier();
  }

  private static final class Index {
    final Multimap<ModifierId,ModifierSalvage> salvage = HashMultimap.create();
    final Multimap<SlotType,LazyModifier> modifiers = HashMultimap.create();
    final Multimap<SlotType,ModifierId> ids = HashMultimap.create();
    @Nullable List<ModifierEntry> display;

    void add(@Nullable SlotType slot, LazyModifier modifier) {
      modifiers.put(slot, modifier);
      ids.put(slot, modifier.getModifierId());
      display = null;
    }
  }

  private static final ActiveRecipeCache<Index> CACHE = new ActiveRecipeCache<>(recipes -> {
    Index index = new Index();
    for (var holder : recipes) {
      if (holder.value() instanceof ModifierSalvage salvage) {
        index.salvage.put(salvage.getModifier(), salvage);
      } else if (holder.value() instanceof IDisplayModifierRecipe recipe) {
        index.add(recipe.getSlotType(), recipe.getDisplayResult().getLazyModifier());
      } else if (holder.value() instanceof Slotless recipe) {
        index.add(null, recipe.getSlotlessModifier());
      }
    }
    return index;
  });

  /* Salvage */

  /**
   * Stores a salvage recipe
   * @param salvage  Salvage recipe
   */
  public static void addSalvage(ModifierSalvage salvage) {
    CACHE.get().salvage.put(salvage.getModifier(), salvage);
  }

  /**
   * Gets a salvage recipe
   * @param tool            Tool stack, primarily used for tag checks, but may do weird things
   * @param modifier        Modifier instance
   * @param modifierLevel   Modifier level
   * @return  Salvage recipe, or null if no salvage is found
   */
  @Nullable
  public static ModifierSalvage getSalvage(ItemStack stack, IToolStackView tool, ModifierId modifier, int modifierLevel) {
    for (ModifierSalvage salvage : CACHE.get().salvage.get(modifier)) {
      if (salvage.matches(stack, tool, modifierLevel)) {
        return salvage;
      }
    }
    return null;
  }


  /* Recipe modifiers */

  /**
   * Adds a modifier requirement, typically called by the recipe
   * @param slotType  Slot type for the modifier, use null for slotless
   * @param modifier  Modifier in that slot
   */
  public static void addRecipeModifier(@Nullable SlotType slotType, LazyModifier modifier) {
    CACHE.get().add(slotType, modifier);
  }

  /** Gets a stream of all modifiers obtainable via recipes */
  public static Stream<Modifier> getAllRecipeModifiers() {
    return CACHE.get().modifiers.values().stream().map(LazyModifier::get).distinct();
  }

  /** Gets a list of modifier entries for display in JEI, basically the same as creating your own, but the result is cached */
  public static List<ModifierEntry> getRecipeModifierList() {
    Index index = CACHE.get();
    if (index.display == null) {
      index.display = index.modifiers.values().stream().distinct().sorted(Comparator.comparing(LazyModifier::getId))
        .map(mod -> new ModifierEntry(mod, 1)).toList();
    }
    return index.display;
  }

  /** Gets a stream of all modifiers obtainable via the given slot type */
  public static Stream<Modifier> getRecipeModifiers(@Nullable SlotType slotType) {
    return CACHE.get().modifiers.get(slotType).stream().map(LazyModifier::get);
  }

  /** Checks if the given modifier ID is a recipe modifier */
  public static boolean isRecipeModifier(ModifierId modifier) {
    return CACHE.get().ids.containsValue(modifier);
  }

  /** Checks if the given modifier ID is a recipe modifier */
  public static boolean isRecipeModifier(@Nullable SlotType slotType, ModifierId modifier) {
    return CACHE.get().ids.containsEntry(slotType, modifier);
  }
}
