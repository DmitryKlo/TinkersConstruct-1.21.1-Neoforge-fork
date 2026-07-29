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
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.modifiers.traits.skull.ChrysophiliteModifier;

import java.util.List;
import java.util.Set;

/** Boosts ore drops based on the chrysophilite armor bonus. */
public class ChrysophiliteBonusFunction extends LootItemConditionalFunction {
  public static final MapCodec<ChrysophiliteBonusFunction> CODEC = RecordCodecBuilder.mapCodec(instance ->
    commonFields(instance).and(instance.group(
      BonusLootFormula.CODEC.forGetter(function -> function.formula),
      Codec.BOOL.optionalFieldOf("include_base", true).forGetter(function -> function.includeBase)
    )).apply(instance, ChrysophiliteBonusFunction::new));

  private final BonusLootFormula.Formula formula;
  private final boolean includeBase;

  protected ChrysophiliteBonusFunction(
    List<LootItemCondition> conditions,
    BonusLootFormula.Formula formula,
    boolean includeBase
  ) {
    super(conditions);
    this.formula = formula;
    this.includeBase = includeBase;
  }

  private static Builder<?> builder(BonusLootFormula.Formula formula, boolean includeBase) {
    return simpleBuilder(conditions -> new ChrysophiliteBonusFunction(conditions, formula, includeBase));
  }

  public static Builder<?> binomialWithBonusCount(float probability, int extra, boolean includeBase) {
    return builder(BonusLootFormula.binomial(extra, probability), includeBase);
  }

  public static Builder<?> oreDrops(boolean includeBase) {
    return builder(BonusLootFormula.oreDrops(), includeBase);
  }

  public static Builder<?> uniformBonusCount(int bonusMultiplier, boolean includeBase) {
    return builder(BonusLootFormula.uniform(bonusMultiplier), includeBase);
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    int level = ChrysophiliteModifier.getTotalGold(context.getParamOrNull(LootContextParams.THIS_ENTITY));
    if (!includeBase) {
      level--;
    }
    if (level > 0) {
      stack.setCount(formula.calculateNewCount(context.getRandom(), stack.getCount(), level));
    }
    return stack;
  }

  @Override
  public Set<LootContextParam<?>> getReferencedContextParams() {
    return ImmutableSet.of(LootContextParams.THIS_ENTITY);
  }

  @Override
  public LootItemFunctionType<ChrysophiliteBonusFunction> getType() {
    return TinkerModifiers.chrysophiliteBonusFunction.get();
  }
}
