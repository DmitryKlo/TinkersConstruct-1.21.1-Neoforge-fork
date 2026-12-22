package slimeknights.mantle.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.recipe.ICommonRecipe;
import slimeknights.mantle.recipe.helper.RecipeHelper;

/** In 1.21 only the holder sees the ID, both after JSON parsing and after packet decoding. */
@Mixin(RecipeHolder.class)
abstract class RecipeHolderMixin {
  @Inject(method = "<init>", at = @At("RETURN"))
  private void mantle$bindId(ResourceLocation id, Recipe<?> value, CallbackInfo info) {
    if (value instanceof ICommonRecipe<?>) {
      RecipeHelper.bindRecipeId(value, id);
    }
  }
}
