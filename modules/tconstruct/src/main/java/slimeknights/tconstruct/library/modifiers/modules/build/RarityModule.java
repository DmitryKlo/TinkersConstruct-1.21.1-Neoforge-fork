package slimeknights.tconstruct.library.modifiers.modules.build;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import slimeknights.mantle.data.loadable.primitive.EnumLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.VolatileDataModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

import java.util.List;

/** Module for setting a tool's display rarity. */
public record RarityModule(Rarity rarity) implements VolatileDataModifierHook, ModifierModule {
  public static final ResourceLocation RARITY = TConstruct.getResource("rarity");
  private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<RarityModule>defaultHooks(ModifierHooks.VOLATILE_DATA);
  public static final RecordLoadable<RarityModule> LOADER = RecordLoadable.create(
    new EnumLoadable<>(Rarity.class).requiredField("rarity", RarityModule::rarity),
    RarityModule::new);

  @Override
  public void addVolatileData(IToolContext context, ModifierEntry modifier, ToolDataNBT volatileData) {
    setRarity(volatileData, rarity);
  }

  @Override
  public RecordLoadable<RarityModule> getLoader() {
    return LOADER;
  }

  @Override
  public List<ModuleHook<?>> getDefaultHooks() {
    return DEFAULT_HOOKS;
  }

  public static Rarity getRarity(ItemStack stack) {
    int ordinal = ModifierUtil.getVolatileInt(stack, RARITY);
    Rarity[] values = Rarity.values();
    return ordinal >= 0 && ordinal < values.length ? values[ordinal] : Rarity.COMMON;
  }

  public static void setRarity(ModDataNBT volatileData, Rarity rarity) {
    if (rarity.ordinal() > volatileData.getInt(RARITY)) {
      volatileData.putInt(RARITY, rarity.ordinal());
    }
  }
}
