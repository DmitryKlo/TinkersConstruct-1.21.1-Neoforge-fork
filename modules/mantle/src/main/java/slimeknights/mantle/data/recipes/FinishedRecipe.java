package slimeknights.mantle.data.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ItemExistsCondition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public interface FinishedRecipe {
  ThreadLocal<HolderLookup.Provider> SERIALIZATION_REGISTRIES = new ThreadLocal<>();
  ThreadLocal<Set<ResourceLocation>> EMITTED_RECIPE_IDS = ThreadLocal.withInitial(HashSet::new);

  static RecipeOutput output(Consumer<FinishedRecipe> consumer) {
    HolderLookup.Provider registries = SERIALIZATION_REGISTRIES.get();
    if (registries == null) {
      registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
    return output(consumer, registries);
  }

  static void setSerializationRegistries(HolderLookup.Provider registries) {
    SERIALIZATION_REGISTRIES.set(registries);
  }

  static void clearSerializationRegistries() {
    SERIALIZATION_REGISTRIES.remove();
    EMITTED_RECIPE_IDS.remove();
  }

  static RecipeOutput output(Consumer<FinishedRecipe> consumer, HolderLookup.Provider registries) {
    return new RecipeOutput() {
      @Override
      @SuppressWarnings("removal") // As in RecipeProvider, vanilla supplies only the root ID, not a holder.
      public Advancement.Builder advancement() {
        return Advancement.Builder.recipeAdvancement().parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
      }

      @Override
      public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
        @SuppressWarnings("unchecked")
        RecipeSerializer<Recipe<?>> serializer = (RecipeSerializer<Recipe<?>>) (RecipeSerializer<?>) recipe.getSerializer();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        JsonElement encoded = serializer.codec().codec().encodeStart(ops, recipe)
          .getOrThrow(error -> new IllegalStateException("Failed to encode recipe " + id + ": " + error));
        if (!encoded.isJsonObject()) {
          throw new IllegalStateException("Recipe codec for " + id + " did not encode to a JSON object");
        }
        JsonObject recipeData = encoded.getAsJsonObject().deepCopy();
        recipeData.remove("type");
        if (conditions.length > 0) {
          ICondition.writeConditions(ops, recipeData, Arrays.asList(conditions));
        }
        @Nullable
        final JsonObject advancementJson = advancement == null ? null : Advancement.CODEC.encodeStart(ops, advancement.value())
            .getOrThrow(error -> new IllegalStateException("Failed to encode advancement for " + id + ": " + error))
          .getAsJsonObject();
        @Nullable
        final ResourceLocation advancementId = advancement == null ? null : advancement.id();
        consumer.accept(new FinishedRecipe() {
          @Override
          public void serializeRecipeData(JsonObject json) {
            for (Map.Entry<String, JsonElement> entry : recipeData.entrySet()) {
              json.add(entry.getKey(), entry.getValue());
            }
          }

          @Override
          public ResourceLocation getId() {
            return id;
          }

          @Override
          public RecipeSerializer<?> getType() {
            return recipe.getSerializer();
          }

          @Nullable
          @Override
          public JsonObject serializeAdvancement() {
            return advancementJson;
          }

          @Nullable
          @Override
          public ResourceLocation getAdvancementId() {
            return advancementId;
          }
        });
      }
    };
  }

  /** Adapts legacy {@link Consumer} based recipe builders to a {@link RecipeOutput}. */
  static Consumer<FinishedRecipe> consumer(RecipeOutput output) {
    return finishedRecipe -> {
      JsonObject json = finishedRecipe.serializeRecipe().deepCopy();
      HolderLookup.Provider registries = SERIALIZATION_REGISTRIES.get();
      if (registries == null) {
        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
      }
      RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
      // Legacy builders serialize only the recipe payload. The 1.21 RecipeOutput bridge
      // needs the registry serializer id to decode that payload before writing it.
      if (!json.has("type")) {
        ResourceLocation serializerId = BuiltInRegistries.RECIPE_SERIALIZER.getKey(finishedRecipe.getType());
        if (serializerId == null) {
          throw new IllegalStateException("Recipe " + finishedRecipe.getId() + " has an unregistered serializer");
        }
        json.addProperty("type", serializerId.toString());
      }
      JsonElement typeElement = json.remove("type");
      ResourceLocation typeId = ResourceLocation.parse(typeElement.getAsString());
      @SuppressWarnings("unchecked")
      RecipeSerializer<Recipe<?>> serializer = (RecipeSerializer<Recipe<?>>) (RecipeSerializer<?>) BuiltInRegistries.RECIPE_SERIALIZER.get(typeId);
      if (serializer == null) {
        throw new IllegalStateException("Unknown recipe serializer " + typeId);
      }
      ICondition[] conditions = extractConditions(json);
      if (Arrays.stream(conditions).anyMatch(FinishedRecipe::isDatagenFalseCondition)) {
        return;
      }
      unwrapLegacyVanillaIngredients(json);
      Recipe<?> recipe;
      try {
        recipe = serializer.codec().codec().parse(ops, json)
          .getOrThrow(error -> new IllegalStateException("Failed to decode recipe " + finishedRecipe.getId() + ": " + error));
      } catch (RuntimeException error) {
        throw new IllegalStateException("Failed to decode recipe " + finishedRecipe.getId() + ": " + json, error);
      }
      AdvancementHolder advancement = null;
      ResourceLocation advancementId = finishedRecipe.getAdvancementId();
      JsonObject advancementJson = finishedRecipe.serializeAdvancement();
      if (advancementId != null && advancementJson != null) {
        Advancement advancementValue = Advancement.CODEC.parse(ops, advancementJson)
          .getOrThrow(error -> new IllegalStateException("Failed to decode advancement for " + finishedRecipe.getId() + ": " + error));
        advancement = new AdvancementHolder(advancementId, advancementValue);
      }
      if (!EMITTED_RECIPE_IDS.get().add(finishedRecipe.getId())) {
        throw new IllegalStateException("Duplicate recipe ID: " + finishedRecipe.getId());
      }
      output.accept(finishedRecipe.getId(), recipe, advancement, conditions);
    };
  }

  private static ICondition[] extractConditions(JsonObject json) {
    if (json.has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) {
      List<ICondition> conditions = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, json.remove(ConditionalOps.DEFAULT_CONDITIONS_KEY))
        .getOrThrow(IllegalStateException::new);
      return conditions.toArray(ICondition[]::new);
    }
    if (json.has("conditions")) {
      JsonArray array = json.getAsJsonArray("conditions");
      json.remove("conditions");
      List<ICondition> conditions = new ArrayList<>(array.size());
      for (JsonElement element : array) {
        conditions.add(ICondition.CODEC.parse(JsonOps.INSTANCE, element).getOrThrow(IllegalStateException::new));
      }
      return conditions.toArray(ICondition[]::new);
    }
    return new ICondition[0];
  }

  /**
   * Legacy datagen represented plain ingredients through a Mantle custom-ingredient
   * wrapper. They are already vanilla ingredients by the time a 1.21 recipe is
   * decoded, so retaining the wrapper would try to deserialize an AbstractIngredient
   * from a plain Ingredient and fail.
   */
  private static void unwrapLegacyVanillaIngredients(JsonElement element) {
    if (element instanceof JsonArray array) {
      for (int i = 0; i < array.size(); i++) {
        JsonElement child = array.get(i);
        if (isLegacyVanillaIngredient(child)) {
          JsonObject unwrapped = child.getAsJsonObject().deepCopy();
          unwrapped.remove("type");
          array.set(i, unwrapped);
        } else {
          unwrapLegacyVanillaIngredients(child);
        }
      }
    } else if (element instanceof JsonObject object) {
      for (Map.Entry<String, JsonElement> entry : new ArrayList<>(object.entrySet())) {
        JsonElement child = entry.getValue();
        if (isLegacyVanillaIngredient(child)) {
          JsonObject unwrapped = child.getAsJsonObject().deepCopy();
          unwrapped.remove("type");
          object.add(entry.getKey(), unwrapped);
        } else {
          unwrapLegacyVanillaIngredients(child);
        }
      }
    }
  }

  private static boolean isLegacyVanillaIngredient(JsonElement element) {
    return element.isJsonObject() && element.getAsJsonObject().has("type")
      && "mantle:vanilla_ingredient".equals(element.getAsJsonObject().get("type").getAsString());
  }

  private static boolean isDatagenFalseCondition(ICondition condition) {
    if (condition instanceof ItemExistsCondition item) {
      return !item.test(ICondition.IContext.EMPTY);
    }
    if (condition.getClass().getSimpleName().equals("ModLoadedCondition")) {
      return !condition.test(ICondition.IContext.EMPTY);
    }
    return false;
  }

  default JsonObject serializeRecipe() {
    JsonObject json = new JsonObject();
    serializeRecipeData(json);
    return json;
  }

  void serializeRecipeData(JsonObject json);

  ResourceLocation getId();

  RecipeSerializer<?> getType();

  @Nullable
  JsonObject serializeAdvancement();

  @Nullable
  ResourceLocation getAdvancementId();
}
