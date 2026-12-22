package slimeknights.mantle.loot;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition.IContext;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.loot.LootTableInjection.LootPoolInjection;
import slimeknights.mantle.util.CraftingHelper;
import slimeknights.mantle.util.JsonHelper;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

/** Class handling injecting additional entries into loot tables */
public enum LootTableInjector {
  INSTANCE;

  /** Datapack folder for the injector */
  public static final String FOLDER = "mantle/loot_injectors";

  /** Initializes the loot table injector */
  public static void init() {
    NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> {
      // In 1.21 loot tables are parsed before the reload listeners are registered.
      // Capture only this reload's lookup, and apply once after the tags are available.
      var registries = event.getServerResources().fullRegistries();
      IContext context = event.getConditionContext();
      event.addListener((ResourceManagerReloadListener) manager -> INSTANCE.apply(manager, context, registries));
    });
  }

  private void apply(ResourceManager manager, IContext context, ReloadableServerRegistries.Holder registries) {
    long time = System.nanoTime();
    Map<ResourceLocation,LootTableInjection.Builder> builders = new HashMap<>();
    int loaded = 0;
    for (Entry<ResourceLocation,Resource> entry : manager.listResources(FOLDER, loc -> loc.getPath().endsWith(".json")).entrySet()) {
      try (Reader reader = entry.getValue().openAsReader()) {
        JsonObject json = GsonHelper.fromJson(JsonHelper.DEFAULT_GSON, reader, JsonObject.class);
        if (json != null) {
          // skip if empty for easy removals
          if (!json.keySet().isEmpty() && CraftingHelper.processConditions(json, "conditions", context)) {
            // the builder allows us to merge from multiple sources, for efficiency
            // ensures a given table name and pool name both show just once
            LootTableInjection injection = LootTableInjection.LOADABLE.deserialize(json);
            LootTableInjection.Builder builder = builders.computeIfAbsent(injection.name(), id -> new LootTableInjection.Builder());
            for (LootPoolInjection pool : injection.pools()) {
              builder.addToPool(pool);
            }
            loaded++;
          }
        } else {
          Mantle.logger.error("Couldn't parse loot table injection from {} as it's null or empty", entry.getKey());
        }
      } catch (IllegalArgumentException | IOException | JsonParseException ex) {
        Mantle.logger.error("Couldn't parse loot injection from {}", entry.getKey(), ex);
      }
    }
    int modified = 0;
    for (var entry : builders.entrySet()) {
      ResourceLocation id = entry.getKey();
      LootTable table = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
      if (table == LootTable.EMPTY) {
        Mantle.logger.debug("Skipping injection into missing loot table {}", id);
        continue;
      }
      boolean applied = false;
      for (LootPoolInjection pool : entry.getValue().build(id).pools()) {
        applied |= pool.tryInject(table);
      }
      if (applied) {
        modified++;
      }
    }
    Mantle.logger.info("Loaded {} loot table injectors, modified {} of {} tables in {} ms",
      loaded, modified, builders.size(), (System.nanoTime() - time) / 1000000f);
  }
}
