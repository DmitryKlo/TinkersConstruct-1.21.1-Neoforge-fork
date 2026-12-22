package slimeknights.mantle.util;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class PotionHelper {
  private PotionHelper() {}

  public static ItemStack setPotion(ItemStack stack, Potion potion) {
    return setPotion(stack, BuiltInRegistries.POTION.wrapAsHolder(potion));
  }

  public static ItemStack setPotion(ItemStack stack, Holder<Potion> potion) {
    stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
    return stack;
  }

  public static PotionContents getContents(ItemStack stack) {
    return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
  }

  public static PotionContents getContents(@Nullable CompoundTag tag) {
    if (tag == null || tag.isEmpty()) {
      return PotionContents.EMPTY;
    }
    ResourceLocation id = ResourceLocation.tryParse(tag.getString("Potion"));
    Optional<Holder<Potion>> potion = id == null ? Optional.empty()
      : BuiltInRegistries.POTION.getHolder(ResourceKey.create(BuiltInRegistries.POTION.key(), id)).map(holder -> holder);
    Optional<Integer> color = tag.contains("CustomPotionColor", Tag.TAG_ANY_NUMERIC)
      ? Optional.of(tag.getInt("CustomPotionColor")) : Optional.empty();
    List<MobEffectInstance> effects = new ArrayList<>();
    for (Tag entry : tag.getList("CustomPotionEffects", Tag.TAG_COMPOUND)) {
      MobEffectInstance effect = MobEffectInstance.load((CompoundTag) entry);
      if (effect != null) {
        effects.add(effect);
      }
    }
    return new PotionContents(potion, color, List.copyOf(effects));
  }

  @Nullable
  public static Potion getPotion(ItemStack stack) {
    return getContents(stack).potion().map(Holder::value).orElse(null);
  }

  @Nullable
  public static Potion getPotion(@Nullable CompoundTag tag) {
    return getContents(tag).potion().map(Holder::value).orElse(null);
  }

  public static boolean isPotion(ItemStack stack, Holder<Potion> potion) {
    return getContents(stack).is(potion);
  }

  public static boolean isPotion(ItemStack stack, Potion potion) {
    return isPotion(stack, BuiltInRegistries.POTION.wrapAsHolder(potion));
  }

  public static int getColor(ItemStack stack) {
    return getContents(stack).getColor();
  }

  public static int getColor(@Nullable CompoundTag tag) {
    return getContents(tag).getColor();
  }

  public static List<MobEffectInstance> getMobEffects(ItemStack stack) {
    List<MobEffectInstance> effects = new ArrayList<>();
    getContents(stack).getAllEffects().forEach(effects::add);
    return effects;
  }

  public static void addPotionTooltip(ItemStack stack, List<Component> tooltip, float durationFactor) {
    addPotionTooltip(getContents(stack), tooltip::add, durationFactor);
  }

  public static void addPotionTooltip(PotionContents contents, Consumer<Component> tooltip, float durationFactor) {
    contents.addPotionTooltip(tooltip, durationFactor, 20.0F);
  }

  public static CompoundTag toTag(PotionContents contents) {
    CompoundTag tag = new CompoundTag();
    contents.potion().ifPresent(potion -> tag.putString("Potion", potion.getRegisteredName()));
    contents.customColor().ifPresent(color -> tag.putInt("CustomPotionColor", color));
    if (!contents.customEffects().isEmpty()) {
      ListTag effects = new ListTag();
      contents.customEffects().forEach(effect -> effects.add(effect.save()));
      tag.put("CustomPotionEffects", effects);
    }
    return tag;
  }

  public static CompoundTag toTag(ItemStack stack) {
    return toTag(getContents(stack));
  }

  /** Old transfer recipes use one tag for custom fields and vanilla potion contents. */
  @Nullable
  public static CompoundTag getContainerTag(ItemStack stack) {
    CompoundTag data = StackDataHelper.getTag(stack);
    PotionContents contents = getContents(stack);
    if (contents.equals(PotionContents.EMPTY)) {
      return data;
    }
    return mergeContents(data, contents);
  }

  public static void setContainerTag(ItemStack stack, @Nullable CompoundTag tag) {
    if (stack.isEmpty() || tag == null) {
      return;
    }
    if (stack.has(DataComponents.POTION_CONTENTS) || stack.getItem() instanceof PotionItem) {
      stack.set(DataComponents.POTION_CONTENTS, getContents(tag));
      tag = tag.copy();
      removeContents(tag);
    }
    StackDataHelper.setTag(stack, tag);
  }

  @Nullable
  public static CompoundTag getTag(FluidStack stack) {
    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
    PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
    if (contents == null) {
      return data != null ? data.copyTag() : null;
    }
    return mergeContents(data != null ? data.copyTag() : null, contents);
  }

  private static CompoundTag mergeContents(@Nullable CompoundTag tag, PotionContents contents) {
    if (tag == null) {
      return toTag(contents);
    }
    removeContents(tag);
    return tag.merge(toTag(contents));
  }

  private static void removeContents(CompoundTag tag) {
    tag.remove("Potion");
    tag.remove("CustomPotionColor");
    tag.remove("CustomPotionEffects");
  }

  public static FluidStack withTag(FluidStack stack, @Nullable CompoundTag tag) {
    FluidStack copy = stack.copy();
    copy.remove(DataComponents.POTION_CONTENTS);
    if (tag == null || tag.isEmpty()) {
      copy.remove(DataComponents.CUSTOM_DATA);
    } else {
      copy.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
    return copy;
  }

  public static FluidStack potionFluid(Fluid fluid, int amount, @Nullable CompoundTag tag) {
    FluidStack stack = new FluidStack(fluid, amount);
    if (!stack.isEmpty() && tag != null && !tag.isEmpty()) {
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
    return stack;
  }

  public static String getPotionName(Potion potion, String prefix) {
    return potion.getName(Optional.of(BuiltInRegistries.POTION.wrapAsHolder(potion)), prefix);
  }
}
