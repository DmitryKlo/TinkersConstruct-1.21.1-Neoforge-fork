package slimeknights.tconstruct.tools.modifiers.loot;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.tools.TinkerModifiers;

import java.util.List;
import java.util.Set;

/** Boosts drop rates based on modifier level. */
public class ModifierBonusLootFunction extends LootItemConditionalFunction {
  public static final MapCodec<ModifierBonusLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance ->
    commonFields(instance).and(instance.group(
      ModifierId.CODEC.fieldOf("modifier").forGetter(function -> function.modifier),
      BonusLootFormula.CODEC.forGetter(function -> function.formula),
      Codec.BOOL.optionalFieldOf("include_base", true).forGetter(function -> function.includeBase)
    )).apply(instance, ModifierBonusLootFunction::new));

  private final ModifierId modifier;
  private final BonusLootFormula.Formula formula;
  private final boolean includeBase;

  protected ModifierBonusLootFunction(
    List<LootItemCondition> conditions,
    ModifierId modifier,
    BonusLootFormula.Formula formula,
    boolean includeBase
  ) {
    super(conditions);
    this.modifier = modifier;
    this.formula = formula;
    this.includeBase = includeBase;
  }

  private static Builder<?> builder(ModifierId modifier, BonusLootFormula.Formula formula, boolean includeBase) {
    return simpleBuilder(conditions -> new ModifierBonusLootFunction(conditions, modifier, formula, includeBase));
  }

  public static Builder<?> binomialWithBonusCount(
    ModifierId modifier, float probability, int extra, boolean includeBase
  ) {
    return builder(modifier, BonusLootFormula.binomial(extra, probability), includeBase);
  }

  public static Builder<?> oreDrops(ModifierId modifier, boolean includeBase) {
    return builder(modifier, BonusLootFormula.oreDrops(), includeBase);
  }

  public static Builder<?> uniformBonusCount(ModifierId modifier, int bonusMultiplier, boolean includeBase) {
    return builder(modifier, BonusLootFormula.uniform(bonusMultiplier), includeBase);
  }

  @Override
  public LootItemFunctionType<ModifierBonusLootFunction> getType() {
    return TinkerModifiers.modifierBonusFunction.get();
  }

  @Override
  public Set<LootContextParam<?>> getReferencedContextParams() {
    return ImmutableSet.of(LootContextParams.TOOL);
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    int level = ModifierUtil.getModifierLevel(context.getParam(LootContextParams.TOOL), modifier);
    if (!includeBase) {
      level--;
    }
    if (level > 0) {
      stack.setCount(formula.calculateNewCount(context.getRandom(), stack.getCount(), level));
    }
    return stack;
  }
}
