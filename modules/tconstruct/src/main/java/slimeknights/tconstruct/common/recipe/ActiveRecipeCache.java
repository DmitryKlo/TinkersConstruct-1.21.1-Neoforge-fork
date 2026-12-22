package slimeknights.tconstruct.common.recipe;

import com.google.common.collect.MapMaker;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import slimeknights.mantle.client.SafeClientAccess;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

/** Index only installed recipes. Decoding a packet or building a JEI variant must not register a recipe. */
public final class ActiveRecipeCache<T> {
  private final ConcurrentMap<Collection<RecipeHolder<?>>,T> indexes = new MapMaker().weakKeys().makeMap();
  private final Function<Collection<RecipeHolder<?>>,T> build;

  public ActiveRecipeCache(Function<Collection<RecipeHolder<?>>,T> build) {
    this.build = build;
    RecipeCacheInvalidator.addReloadListener(client -> indexes.clear());
  }

  @Nullable
  public static RecipeManager manager() {
    var server = ServerLifecycleHooks.getCurrentServer();
    if (server != null && server.isSameThread()) return server.getRecipeManager();
    var level = SafeClientAccess.getLevel();
    return level != null ? level.getRecipeManager() : server != null ? server.getRecipeManager() : null;
  }

  public T get() {
    RecipeManager manager = manager();
    // ImmutableMap.values() has stable identity until RecipeManager applies or replaces recipes.
    // Builders must not retain the collection itself. Client and integrated server use distinct keys.
    return indexes.computeIfAbsent(manager == null ? List.of() : manager.getRecipes(), build);
  }
}
