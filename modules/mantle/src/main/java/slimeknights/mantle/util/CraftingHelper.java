package slimeknights.mantle.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import slimeknights.mantle.data.JsonCodec;
import slimeknights.mantle.data.loadable.common.NBTLoadable;
import slimeknights.mantle.recipe.ingredient.compat.AbstractIngredient;
import slimeknights.mantle.recipe.ingredient.compat.IConditionSerializer;
import slimeknights.mantle.recipe.ingredient.compat.IIngredientSerializer;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class CraftingHelper {
  private CraftingHelper() {}

  private static final Map<Object, IngredientType<?>> INGREDIENT_TYPES_BY_SERIALIZER = new IdentityHashMap<>();

  /** Legacy registration bridge; must be called during the condition codec registry event. */
  public static void register(Object serializer) {
    if (serializer instanceof IConditionSerializer<?> condition && !NeoForgeRegistries.CONDITION_SERIALIZERS.containsKey(condition.getID())) {
      Registry.register(NeoForgeRegistries.CONDITION_SERIALIZERS, condition.getID(), condition.asCodec());
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void register(ResourceLocation id, Object serializer) {
    if (serializer instanceof IIngredientSerializer ingredientSerializer) {
      Optional<IngredientType<?>> existing = NeoForgeRegistries.INGREDIENT_TYPES.getOptional(id);
      if (existing.isPresent()) {
        INGREDIENT_TYPES_BY_SERIALIZER.put(serializer, existing.get());
        return;
      }

      final IngredientType<LegacyCustomIngredient>[] holder = new IngredientType[1];
      IngredientType<LegacyCustomIngredient> type = new IngredientType<>(
        MapCodec.assumeMapUnsafe(new JsonCodec<>() {
          @Override
          public LegacyCustomIngredient deserialize(JsonElement element, DynamicOps<?> ops) {
            return new LegacyCustomIngredient(asAbstractIngredient(ingredientSerializer.parse(GsonHelper.convertToJsonObject(element, "ingredient"), ops), id), holder[0]);
          }

          @Override
          public JsonElement serialize(LegacyCustomIngredient object, DynamicOps<?> ops) {
            return object.ingredient().toJson(ops);
          }
        }),
        StreamCodec.of(
          (buffer, ingredient) -> ingredientSerializer.write(buffer, ingredient.ingredient()),
          buffer -> new LegacyCustomIngredient(asAbstractIngredient(ingredientSerializer.parse(buffer), id), holder[0])));
      holder[0] = type;
      Registry.register(NeoForgeRegistries.INGREDIENT_TYPES, id, type);
      INGREDIENT_TYPES_BY_SERIALIZER.put(serializer, type);
    }
  }

  private static AbstractIngredient asAbstractIngredient(Object parsed, ResourceLocation id) {
    if (parsed instanceof AbstractIngredient ingredient) {
      return ingredient;
    }
    throw new IllegalArgumentException("Ingredient serializer " + id + " returned " + parsed + " instead of an AbstractIngredient");
  }

  public static Ingredient asIngredient(AbstractIngredient ingredient) {
    IngredientType<?> type = INGREDIENT_TYPES_BY_SERIALIZER.get(ingredient.getSerializer());
    if (type == null) {
      throw new IllegalStateException("Missing NeoForge ingredient type for " + ingredient.getSerializer());
    }
    return new Ingredient(new LegacyCustomIngredient(ingredient, type));
  }

  public static ResourceLocation getID(Object serializer) {
    IngredientType<?> type = INGREDIENT_TYPES_BY_SERIALIZER.get(serializer);
    ResourceLocation id = type == null ? null : NeoForgeRegistries.INGREDIENT_TYPES.getKey(type);
    if (id == null) {
      throw new IllegalStateException("Unregistered ingredient serializer " + serializer);
    }
    return id;
  }

  public static JsonObject serialize(ICondition condition) {
    ResourceLocation id = NeoForgeRegistries.CONDITION_SERIALIZERS.getKey(condition.codec());
    if (id == null) {
      throw new IllegalStateException("Missing NeoForge condition codec registration for " + condition.getClass().getName());
    }
    @SuppressWarnings("unchecked")
    MapCodec<ICondition> codec = (MapCodec<ICondition>) (MapCodec<?>) condition.codec();
    JsonObject json = codec.codec().encodeStart(JsonOps.INSTANCE, condition)
      .getOrThrow(IllegalStateException::new)
      .getAsJsonObject();
    json.addProperty("type", id.toString());
    return json;
  }

  public static JsonArray serialize(ICondition[] conditions) {
    JsonArray array = new JsonArray();
    for (ICondition condition : conditions) {
      array.add(serialize(condition));
    }
    return array;
  }

  public static JsonArray serialize(Iterable<ICondition> conditions) {
    JsonArray array = new JsonArray();
    for (ICondition condition : conditions) {
      array.add(serialize(condition));
    }
    return array;
  }

  public static boolean processConditions(JsonObject json, String key, Object context) {
    if (!json.has(key)) {
      return true;
    }
    JsonElement element = json.get(key);
    if (element.isJsonArray()) {
      return processConditions(element.getAsJsonArray(), context);
    }
    return getCondition(GsonHelper.convertToJsonObject(element, key)).test(conditionContext(context));
  }

  private static ICondition.IContext conditionContext(Object context) {
    return context instanceof ICondition.IContext conditions ? conditions : ICondition.IContext.EMPTY;
  }

  public static boolean processConditions(JsonArray json, Object context) {
    ICondition.IContext conditions = conditionContext(context);
    for (JsonElement element : json) {
      if (!getCondition(GsonHelper.convertToJsonObject(element, "condition")).test(conditions)) {
        return false;
      }
    }
    return true;
  }

  /** Support legacy Forge conditions, including nested logical operators, without mutating the input. */
  private static void normalizeCondition(JsonObject condition) {
    String type = GsonHelper.getAsString(condition, "type");
    if (type.startsWith("forge:")) {
      type = "neoforge:" + type.substring("forge:".length());
      condition.addProperty("type", type);
    }
    if ("neoforge:not".equals(type)) {
      normalizeCondition(GsonHelper.getAsJsonObject(condition, "value"));
    } else if ("neoforge:and".equals(type) || "neoforge:or".equals(type)) {
      for (JsonElement child : GsonHelper.getAsJsonArray(condition, "values")) {
        normalizeCondition(GsonHelper.convertToJsonObject(child, "condition"));
      }
    }
  }

  public static ICondition getCondition(JsonObject json) {
    JsonObject normalized = json.deepCopy();
    normalizeCondition(normalized);
    return ICondition.CODEC.parse(JsonOps.INSTANCE, normalized).getOrThrow(JsonSyntaxException::new);
  }

  public static Ingredient getIngredient(JsonElement element, boolean allowEmpty) {
    Ingredient ingredient = Ingredient.CODEC.parse(JsonOps.INSTANCE, element).result().orElse(Ingredient.EMPTY);
    if (!allowEmpty && ingredient.isEmpty()) {
      throw new IllegalArgumentException("Ingredient cannot be empty");
    }
    return ingredient;
  }

  public static JsonElement serializeIngredient(Ingredient ingredient) {
    return Ingredient.CODEC.encodeStart(JsonOps.INSTANCE, ingredient).result().orElseGet(JsonObject::new);
  }

  public static ItemStack getItemStack(JsonObject json, boolean readNbt) {
    ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(json, "item"));
    Item item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new JsonSyntaxException("Unknown item " + id));
    ItemStack stack = new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
    if (readNbt && json.has("nbt")) {
      StackDataHelper.setTag(stack, NBTLoadable.ALLOW_STRING.getIfPresent(json, "nbt"));
    }
    return stack;
  }

  public record LegacyCustomIngredient(AbstractIngredient ingredient, IngredientType<?> type) implements ICustomIngredient {
    @Override
    public boolean test(ItemStack stack) {
      return ingredient.test(stack);
    }

    @Override
    public Stream<ItemStack> getItems() {
      return Arrays.stream(ingredient.getItems());
    }

    @Override
    public boolean isSimple() {
      return ingredient.isSimple();
    }

    @Override
    public IngredientType<?> getType() {
      return type;
    }
  }
}
