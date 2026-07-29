package slimeknights.tconstruct.tools.modifiers.effect;
import slimeknights.tconstruct.shared.TinkerEffects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.MobEffectTextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.TinkerModifiers;

import java.util.Set;
import java.util.function.Consumer;

/** Effect for rendering the charge up when you start using a helmet */
public class HelmetChargingEffect extends MobEffect {
  private static final ResourceLocation BAR_TEXTURE =
    TConstruct.getResource("textures/mob_effect/helmet_charging_bar.png");

  public HelmetChargingEffect() {
    super(MobEffectCategory.NEUTRAL, -1);
  }

  @Override
  public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {}

  @SuppressWarnings("removal")
  @Override
  public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
    consumer.accept(new IClientMobEffectExtensions() {
      private final Minecraft mc = Minecraft.getInstance();

      @Override
      public boolean isVisibleInInventory(MobEffectInstance instance) {
        return false;
      }

      @Override
      public boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics graphics, int x, int y, float z, float alpha) {
        // start by drawing the original texture, skip alpha
        MobEffectTextureManager textures = mc.getMobEffectTextures();
        var sprite = textures.get(instance.getEffect());
        graphics.blit(x + 3, y + 3, 0, 18, 18, sprite);

        if (mc.player != null) {
          ItemStack helmet = mc.player.getItemBySlot(EquipmentSlot.HEAD);
          if (!helmet.isEmpty()) {
            int duration = instance.getDuration();
            int drawtime = ModifierUtil.getPersistentInt(
              helmet, GeneralInteractionModifierHook.KEY_DRAWTIME, 0);
            int fullDuration = drawtime + 20;
            if (drawtime > 0 && duration < fullDuration) {
              int height = duration < 20 ? 18 : (fullDuration - duration) * 18 / drawtime;
              int yOffset = 18 - height;
              graphics.blit(BAR_TEXTURE, x + 3, y + 3 + yOffset, 0, yOffset, 18, height, 18, 18);
            }
          }
        }
        return true;
      }
    });
  }


  /* Helpers */

  /** Starts using the helmet with the charge time rendering */
  public static int startUsingHelmet(IToolStackView tool, LivingEntity living, float speedFactor) {
    int time = GeneralInteractionModifierHook.startDrawing(tool, living, speedFactor);
    living.addEffect(new MobEffectInstance(TinkerEffects.holder(TinkerModifiers.helmetCharging), time + 20, 0, true, false, true));
    return time;
  }
}

