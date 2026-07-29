package slimeknights.tconstruct.library.modifiers.modules.build;

import com.google.common.collect.ImmutableSet;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.data.predicate.block.BlockPredicate;
import slimeknights.mantle.data.predicate.entity.LivingEntityPredicate;
import slimeknights.tconstruct.library.json.LevelingInt;
import slimeknights.tconstruct.library.json.TinkerLoadables;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ProtectionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.behavior.EnchantmentModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.mining.BlockHarvestModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.mining.HarvestEnchantmentsModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.LevelingIntModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModuleBuilder;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.List;
import java.util.Set;

/** Modules that expose modifier effects as dynamic vanilla enchantments. */
public interface EnchantmentModule extends ModifierModule, LevelingIntModule, ConditionalModule<IToolStackView> {
  LoadableField<ResourceKey<Enchantment>,EnchantmentModule> ENCHANTMENT = Loadables
    .resourceKey(Registries.ENCHANTMENT)
    .requiredField("name", EnchantmentModule::enchantment);
  LoadableField<IJsonPredicate<BlockState>,EnchantmentModule> BLOCK = BlockPredicate.LOADER
    .defaultField("block", EnchantmentModule::block);
  LoadableField<IJsonPredicate<LivingEntity>,EnchantmentModule> HOLDER = LivingEntityPredicate.LOADER
    .defaultField("holder", EnchantmentModule::holder);

  ResourceKey<Enchantment> enchantment();

  default IJsonPredicate<BlockState> block() {
    return BlockPredicate.ANY;
  }

  default IJsonPredicate<LivingEntity> holder() {
    return LivingEntityPredicate.ANY;
  }

  static Builder builder(ResourceKey<Enchantment> enchantment) {
    return new Builder(enchantment);
  }

  @Setter
  @Accessors(fluent = true)
  @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
  class Builder extends ModuleBuilder.Stack<Builder> {
    private final ResourceKey<Enchantment> enchantment;
    private LevelingInt lootingLevel = LevelingInt.LEVEL;
    private IJsonPredicate<BlockState> block = BlockPredicate.ANY;
    private IJsonPredicate<LivingEntity> holder = LivingEntityPredicate.ANY;

    public Builder level(int level) {
      return lootingLevel(LevelingInt.eachLevel(level));
    }

    public Constant constant() {
      if (block != BlockPredicate.ANY || holder != LivingEntityPredicate.ANY) {
        throw new IllegalStateException("Cannot build a constant enchantment module with block or holder conditions");
      }
      return new Constant(enchantment, lootingLevel, condition);
    }

    public Protection protection() {
      if (block != BlockPredicate.ANY || holder != LivingEntityPredicate.ANY) {
        throw new IllegalStateException("Cannot build a protection enchantment module with block or holder conditions");
      }
      return new Protection(enchantment, lootingLevel, condition);
    }

    public MainHandHarvest mainHandHarvest(ResourceLocation key) {
      return new MainHandHarvest(enchantment, lootingLevel, condition, key, block, holder);
    }

    public ArmorHarvest armorHarvest(EquipmentSlot... slots) {
      if (slots.length == 0) {
        throw new IllegalArgumentException("Must have at least one slot");
      }
      Set<EquipmentSlot> set = ImmutableSet.copyOf(slots);
      if (set.contains(EquipmentSlot.MAINHAND)) {
        throw new IllegalArgumentException("Cannot create armor harvest for the main hand slot");
      }
      return new ArmorHarvest(enchantment, lootingLevel, condition, set, block, holder);
    }

    public ArmorHarvest armorHarvest() {
      return armorHarvest(HarvestEnchantmentsModifierHook.APPLICABLE_SLOTS);
    }
  }

  @Accessors(fluent = true)
  @Getter
  @RequiredArgsConstructor(access = AccessLevel.PROTECTED)
  class Constant implements EnchantmentModule, EnchantmentModifierHook {
    private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<Constant>defaultHooks(ModifierHooks.ENCHANTMENTS);
    public static final RecordLoadable<Constant> LOADER = RecordLoadable.create(
      ENCHANTMENT, LevelingIntModule.FIELD, ModifierCondition.TOOL_FIELD, Constant::new);
    private final ResourceKey<Enchantment> enchantment;
    private final LevelingInt level;
    private final ModifierCondition<IToolStackView> condition;

    @Override
    public int updateEnchantmentLevel(
      IToolStackView tool,
      ModifierEntry modifier,
      Holder<Enchantment> enchantment,
      int currentLevel
    ) {
      if (enchantment.is(this.enchantment) && condition.matches(tool, modifier)) {
        currentLevel += getLevel(modifier);
      }
      return currentLevel;
    }

    @Override
    public void updateEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      if (condition.matches(tool, modifier)) {
        lookup.get(this.enchantment).ifPresent(
          holder -> EnchantmentModifierHook.addEnchantment(enchantments, holder, getLevel(modifier)));
      }
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
    }

    @Override
    public RecordLoadable<Constant> getLoader() {
      return LOADER;
    }
  }

  class Protection extends Constant implements ProtectionModifierHook {
    private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<Protection>defaultHooks(
      ModifierHooks.ENCHANTMENTS, ModifierHooks.PROTECTION);
    public static final RecordLoadable<Constant> LOADER = RecordLoadable.create(
      ENCHANTMENT, LevelingIntModule.FIELD, ModifierCondition.TOOL_FIELD, Protection::new);

    protected Protection(
      ResourceKey<Enchantment> enchantment,
      LevelingInt level,
      ModifierCondition<IToolStackView> condition
    ) {
      super(enchantment, level, condition);
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
    }

    @Override
    public RecordLoadable<Constant> getLoader() {
      return LOADER;
    }

    @Override
    public float getProtectionModifier(
      IToolStackView tool,
      ModifierEntry modifier,
      EquipmentContext context,
      EquipmentSlot slotType,
      DamageSource source,
      float modifierValue
    ) {
      if (!condition().matches(tool, modifier)
        || source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)
        || !(context.getLevel() instanceof ServerLevel level)) {
        return modifierValue;
      }
      HolderLookup.RegistryLookup<Enchantment> lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      Holder<Enchantment> holder = lookup.get(enchantment()).orElse(null);
      if (holder == null || !holder.value().matchingSlot(slotType)) {
        return modifierValue;
      }

      MutableFloat protection = new MutableFloat();
      holder.value().modifyDamageProtection(
        level,
        getLevel(modifier),
        context.getEntity().getItemBySlot(slotType),
        context.getEntity(),
        source,
        protection);
      return modifierValue - protection.floatValue();
    }
  }

  record MainHandHarvest(
    ResourceKey<Enchantment> enchantment,
    LevelingInt level,
    ModifierCondition<IToolStackView> condition,
    ResourceLocation conditionFlag,
    IJsonPredicate<BlockState> block,
    IJsonPredicate<LivingEntity> holder
  ) implements EnchantmentModule, EnchantmentModifierHook, BlockHarvestModifierHook {
    private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<MainHandHarvest>defaultHooks(
      ModifierHooks.ENCHANTMENTS, ModifierHooks.BLOCK_HARVEST);
    public static final RecordLoadable<MainHandHarvest> LOADER = RecordLoadable.create(
      ENCHANTMENT,
      LevelingIntModule.FIELD,
      ModifierCondition.TOOL_FIELD,
      Loadables.RESOURCE_LOCATION.requiredField("condition_flag", MainHandHarvest::conditionFlag),
      BLOCK,
      HOLDER,
      MainHandHarvest::new);

    @Internal
    public MainHandHarvest {}

    @Override
    public void startHarvest(IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context) {
      if (condition.matches(tool, modifier) && block.matches(context.getState()) && holder.matches(context.getLiving())) {
        tool.getPersistentData().putBoolean(conditionFlag, true);
      }
      BlockHarvestModifierHook.super.startHarvest(tool, modifier, context);
    }

    @Override
    public void finishHarvest(IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context, int harvested) {
      tool.getPersistentData().remove(conditionFlag);
    }

    @Override
    public int updateEnchantmentLevel(
      IToolStackView tool,
      ModifierEntry modifier,
      Holder<Enchantment> enchantment,
      int currentLevel
    ) {
      if (enchantment.is(this.enchantment) && tool.getPersistentData().getBoolean(conditionFlag)) {
        currentLevel += getLevel(modifier);
      }
      return currentLevel;
    }

    @Override
    public void updateEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      if (tool.getPersistentData().getBoolean(conditionFlag)) {
        lookup.get(this.enchantment).ifPresent(
          holder -> EnchantmentModifierHook.addEnchantment(enchantments, holder, getLevel(modifier)));
      }
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
    }

    @Override
    public RecordLoadable<MainHandHarvest> getLoader() {
      return LOADER;
    }
  }

  record ArmorHarvest(
    ResourceKey<Enchantment> enchantment,
    LevelingInt level,
    ModifierCondition<IToolStackView> condition,
    Set<EquipmentSlot> slots,
    IJsonPredicate<BlockState> block,
    IJsonPredicate<LivingEntity> holder
  ) implements EnchantmentModule, HarvestEnchantmentsModifierHook {
    private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<ArmorHarvest>defaultHooks(
      ModifierHooks.HARVEST_ENCHANTMENTS);
    public static final RecordLoadable<ArmorHarvest> LOADER = RecordLoadable.create(
      ENCHANTMENT,
      LevelingIntModule.FIELD,
      ModifierCondition.TOOL_FIELD,
      TinkerLoadables.EQUIPMENT_SLOT_SET.requiredField("slots", ArmorHarvest::slots),
      BLOCK,
      HOLDER,
      ArmorHarvest::new);

    @Internal
    public ArmorHarvest {}

    @Override
    public void updateHarvestEnchantments(
      IToolStackView tool,
      ModifierEntry modifier,
      ToolHarvestContext context,
      EquipmentContext equipment,
      EquipmentSlot slot,
      ItemEnchantments.Mutable enchantments,
      HolderLookup.RegistryLookup<Enchantment> lookup
    ) {
      if (slots.contains(slot)
        && condition.matches(tool, modifier)
        && block.matches(context.getState())
        && holder.matches(context.getLiving())) {
        lookup.get(this.enchantment).ifPresent(
          enchantment -> EnchantmentModifierHook.addEnchantment(enchantments, enchantment, getLevel(modifier)));
      }
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
    }

    @Override
    public RecordLoadable<ArmorHarvest> getLoader() {
      return LOADER;
    }
  }
}
