package slimeknights.tconstruct.smeltery.block.entity.scripted;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Block ID or block tag used by a scripted furnace role. */
public record BlockSelector(ResourceLocation id, boolean tag) {
  public static BlockSelector parse(String value) {
    String selector = value.trim();
    boolean tag = selector.startsWith("#");
    if (tag) {
      selector = selector.substring(1);
    }
    return new BlockSelector(ResourceLocation.parse(selector), tag);
  }

  public boolean matches(Block block) {
    if (tag) {
      return block.defaultBlockState().is(TagKey.create(Registries.BLOCK, id));
    }
    return BuiltInRegistries.BLOCK.getKey(block).equals(id);
  }

  @Override
  public String toString() {
    return (tag ? "#" : "") + id;
  }
}
