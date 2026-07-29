package slimeknights.tconstruct.tools.modifiers.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Shared serializable bonus-count formulas used by modifier-driven loot functions. */
final class BonusLootFormula {
  private BonusLootFormula() {}

  private static final Map<ResourceLocation, FormulaType> FORMULAS = Stream.of(
      BinomialWithBonusCount.TYPE, OreDrops.TYPE, UniformBonusCount.TYPE)
    .collect(Collectors.toMap(FormulaType::id, Function.identity()));
  private static final Codec<FormulaType> TYPE_CODEC = ResourceLocation.CODEC.comapFlatMap(
    id -> {
      FormulaType type = FORMULAS.get(id);
      return type == null
        ? DataResult.error(() -> "No bonus loot formula with id: '" + id + "'")
        : DataResult.success(type);
    },
    FormulaType::id);

  static final MapCodec<Formula> CODEC = ExtraCodecs.dispatchOptionalValue(
    "formula", "parameters", TYPE_CODEC, Formula::getType, FormulaType::codec);

  static Formula binomial(int extraRounds, float probability) {
    return new BinomialWithBonusCount(extraRounds, probability);
  }

  static Formula oreDrops() {
    return new OreDrops();
  }

  static Formula uniform(int bonusMultiplier) {
    return new UniformBonusCount(bonusMultiplier);
  }

  interface Formula {
    int calculateNewCount(RandomSource random, int originalCount, int level);

    FormulaType getType();
  }

  private record FormulaType(ResourceLocation id, Codec<? extends Formula> codec) {}

  private record BinomialWithBonusCount(int extraRounds, float probability) implements Formula {
    private static final Codec<BinomialWithBonusCount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
      Codec.INT.fieldOf("extra").forGetter(BinomialWithBonusCount::extraRounds),
      Codec.FLOAT.fieldOf("probability").forGetter(BinomialWithBonusCount::probability)
    ).apply(instance, BinomialWithBonusCount::new));
    private static final FormulaType TYPE = new FormulaType(
      ResourceLocation.withDefaultNamespace("binomial_with_bonus_count"), CODEC);

    @Override
    public int calculateNewCount(RandomSource random, int originalCount, int level) {
      for (int i = 0; i < level + extraRounds; i++) {
        if (random.nextFloat() < probability) {
          originalCount++;
        }
      }
      return originalCount;
    }

    @Override
    public FormulaType getType() {
      return TYPE;
    }
  }

  private record OreDrops() implements Formula {
    private static final Codec<OreDrops> CODEC = Codec.unit(OreDrops::new);
    private static final FormulaType TYPE = new FormulaType(
      ResourceLocation.withDefaultNamespace("ore_drops"), CODEC);

    @Override
    public int calculateNewCount(RandomSource random, int originalCount, int level) {
      if (level <= 0) {
        return originalCount;
      }
      return originalCount * (Math.max(0, random.nextInt(level + 2) - 1) + 1);
    }

    @Override
    public FormulaType getType() {
      return TYPE;
    }
  }

  private record UniformBonusCount(int bonusMultiplier) implements Formula {
    private static final Codec<UniformBonusCount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
      Codec.INT.fieldOf("bonusMultiplier").forGetter(UniformBonusCount::bonusMultiplier)
    ).apply(instance, UniformBonusCount::new));
    private static final FormulaType TYPE = new FormulaType(
      ResourceLocation.withDefaultNamespace("uniform_bonus_count"), CODEC);

    @Override
    public int calculateNewCount(RandomSource random, int originalCount, int level) {
      return originalCount + random.nextInt(bonusMultiplier * level + 1);
    }

    @Override
    public FormulaType getType() {
      return TYPE;
    }
  }
}
