package slimeknights.mantle.recipe.ingredient.compat;

import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import net.minecraft.network.FriendlyByteBuf;

public interface IIngredientSerializer<T> {
  T parse(FriendlyByteBuf buffer);

  T parse(JsonObject json);

  default T parse(JsonObject json, DynamicOps<?> ops) {
    return parse(json);
  }

  void write(FriendlyByteBuf buffer, T ingredient);
}
