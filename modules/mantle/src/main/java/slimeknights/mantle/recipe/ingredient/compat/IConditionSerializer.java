package slimeknights.mantle.recipe.ingredient.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import slimeknights.mantle.data.JsonCodec;

public interface IConditionSerializer<T extends ICondition> {
  ResourceLocation getID();

  void write(JsonObject json, T value);

  T read(JsonObject json);

  /** Bridge the legacy JSON fields to one registered, round-trippable NeoForge codec. */
  default MapCodec<T> asCodec() {
    return MapCodec.assumeMapUnsafe(new JsonCodec<>() {
      @Override
      public T deserialize(JsonElement element, DynamicOps<?> ops) {
        return read(element.getAsJsonObject());
      }

      @Override
      public JsonElement serialize(T object, DynamicOps<?> ops) {
        JsonObject json = new JsonObject();
        write(json, object);
        return json;
      }
    });
  }
}
