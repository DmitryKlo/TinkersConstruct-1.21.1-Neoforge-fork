package slimeknights.tconstruct.library.modifiers.hook.behavior;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.mining.BlockHarvestModifierHook;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.Collection;

/** Exposes virtual vanilla enchantments supplied by modifiers. */
public interface EnchantmentModifierHook {
  int updateEnchantmentLevel(
    IToolStackView tool,
    ModifierEntry modifier,
    Holder<Enchantment> enchantment,
    int level
  );

  void updateEnchantments(
    IToolStackView tool,
    ModifierEntry modifier,
    ItemEnchantments.Mutable enchantments,
    HolderLookup.RegistryLookup<Enchantment> lookup
  );

  static void addEnchantment(ItemEnchantments.Mutable enchantments, Holder<Enchantment> enchantment, int amount) {
    if (amount != 0) {
      enchantments.set(enchantment, enchantments.getLevel(enchantment) + amount);
    }
  }

  static int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
    int level = stack.getEnchantments().getLevel(enchantment);
    IToolStackView tool = ToolStack.from(stack);
    for (ModifierEntry entry : tool.getModifierList()) {
      level = entry.getHook(ModifierHooks.ENCHANTMENTS)
        .updateEnchantmentLevel(tool, entry, enchantment, level);
    }
    return Math.max(level, 0);
  }

  static ItemEnchantments getAllEnchantments(
    ItemStack stack,
    HolderLookup.RegistryLookup<Enchantment> lookup
  ) {
    ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(stack.getEnchantments());
    IToolStackView tool = ToolStack.from(stack);
    for (ModifierEntry entry : tool.getModifierList()) {
      entry.getHook(ModifierHooks.ENCHANTMENTS)
        .updateEnchantments(tool, entry, enchantments, lookup);
    }
    return enchantments.toImmutable();
  }

  record AllMerger(Collection<EnchantmentModifierHook> modules) implements EnchantmentModifierHook {
    @Override
    public int updateEnchantmentLevel(
      IToolStackView tool,
      ModifierEntry modifier,
      Holder<Enchantment> enchantment,
      int level
    ) {
      for (EnchantmentModifierHook module : modules) {
        level = module.updateEnchantmentLevel(tool, modifier, enchantment, level);
      }
      return level;
    }

    @Override
    public void updateEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      for (EnchantmentModifierHook module : modules) {
        module.updateEnchantments(tool, modifier, enchantments, lookup);
      }
    }
  }

  interface SingleEnchantment extends EnchantmentModifierHook {
    ResourceKey<Enchantment> getEnchantment(IToolStackView tool, ModifierEntry modifier);

    default int getEnchantmentLevel(IToolStackView tool, ModifierEntry modifier) {
      return modifier.getLevel();
    }

    @Override
    default int updateEnchantmentLevel(
      IToolStackView tool,
      ModifierEntry modifier,
      Holder<Enchantment> enchantment,
      int level
    ) {
      if (enchantment.is(getEnchantment(tool, modifier))) {
        level += getEnchantmentLevel(tool, modifier);
      }
      return level;
    }

    @Override
    default void updateEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      lookup.get(getEnchantment(tool, modifier)).ifPresent(
        holder -> addEnchantment(enchantments, holder, getEnchantmentLevel(tool, modifier)));
    }
  }

  interface SingleHarvestEnchantment extends SingleEnchantment, BlockHarvestModifierHook.MarkHarvesting {
    @Override
    default int updateEnchantmentLevel(
      IToolStackView tool,
      ModifierEntry modifier,
      Holder<Enchantment> enchantment,
      int level
    ) {
      return BlockHarvestModifierHook.MarkHarvesting.isHarvesting(tool)
        ? SingleEnchantment.super.updateEnchantmentLevel(tool, modifier, enchantment, level)
        : level;
    }

    @Override
    default void updateEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      if (BlockHarvestModifierHook.MarkHarvesting.isHarvesting(tool)) {
        SingleEnchantment.super.updateEnchantments(tool, modifier, enchantments, lookup);
      }
    }
  }
}
