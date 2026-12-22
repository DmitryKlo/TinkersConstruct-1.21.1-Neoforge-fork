package slimeknights.mantle.recipe.ingredient.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.util.CraftingHelper;
import slimeknights.mantle.util.RegistryHelper;

import java.util.stream.Stream;

public class StrictNBTIngredient extends AbstractIngredient {
  public StrictNBTIngredient(ItemStack stack) {
    super(Stream.of(new ItemValue(stack.copy())));
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  public IIngredientSerializer<?> getSerializer() {
    return Serializer.INSTANCE;
  }

  private static RegistryOps<JsonElement> stackOps(DynamicOps<?> ops) {
    return ops instanceof RegistryOps<?> registries ? registries.withParent(JsonOps.INSTANCE)
      : RegistryHelper.activeRegistries().createSerializationContext(JsonOps.INSTANCE);
  }

  @Override
  public JsonElement toJson() {
    return toJson(JsonOps.INSTANCE);
  }

  @Override
  public JsonElement toJson(DynamicOps<?> ops) {
    JsonObject json = new JsonObject();
    json.addProperty("type", CraftingHelper.getID(getSerializer()).toString());
    json.add("stack", ItemStack.CODEC.encodeStart(stackOps(ops), getItems()[0]).getOrThrow(JsonSyntaxException::new));
    return json;
  }

  public enum Serializer implements IIngredientSerializer<StrictNBTIngredient> {
    INSTANCE;

    @Override
    public StrictNBTIngredient parse(FriendlyByteBuf buffer) {
      return new StrictNBTIngredient(ItemStack.STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer));
    }

    @Override
    public StrictNBTIngredient parse(JsonObject json) {
      return parse(json, JsonOps.INSTANCE);
    }

    @Override
    public StrictNBTIngredient parse(JsonObject json, DynamicOps<?> ops) {
      ItemStack stack = json.has("stack")
        ? ItemStack.CODEC.parse(stackOps(ops), json.get("stack")).getOrThrow(JsonSyntaxException::new)
        : CraftingHelper.getItemStack(json, true);
      if (stack.isEmpty()) {
        throw new JsonSyntaxException("Strict ingredient requires a nonempty stack");
      }
      return new StrictNBTIngredient(stack);
    }

    @Override
    public void write(FriendlyByteBuf buffer, StrictNBTIngredient ingredient) {
      ItemStack.STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, ingredient.getItems()[0]);
    }
  }
}
