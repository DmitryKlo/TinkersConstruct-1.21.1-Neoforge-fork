package slimeknights.mantle.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public final class StackDataHelper {
  private StackDataHelper() {}

  /** Returns a detached snapshot. Mutating a shared custom data component also mutates stack copies. */
  @Nullable
  public static CompoundTag getTag(ItemStack stack) {
    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
    return data == null ? null : data.copyTag();
  }

  /** Returns a mutable snapshot; use setTag to publish it after making changes. */
  public static CompoundTag getOrCreateTag(ItemStack stack) {
    return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
  }

  public static boolean hasTag(ItemStack stack) {
    return !stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty();
  }

  public static void updateTag(ItemStack stack, Consumer<CompoundTag> edit) {
    CustomData.update(DataComponents.CUSTOM_DATA, stack, edit);
  }

  public static void setTag(ItemStack stack, @Nullable CompoundTag tag) {
    if (tag == null || tag.isEmpty()) {
      stack.remove(DataComponents.CUSTOM_DATA);
    } else {
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
  }
}
