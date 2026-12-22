package slimeknights.tconstruct.tools.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;

import javax.annotation.Nullable;
import java.io.IOException;

/** Sprite source creating modifier textures for banners using shield banner textures */
public record ShieldBannerModifierSpriteSource(int cropX, int cropY, int cropWidth, int cropHeight, ResourceLocation destinationPrefix, int offsetX, int offsetY, int outSize) implements SpriteSource {
  private static final FileToIdConverter SHIELDS = new FileToIdConverter("textures/entity/shield", ".png");
  private static final Codec<Integer> NON_NEGATIVE = ExtraCodecs.intRange(0, Integer.MAX_VALUE);
  private static final Codec<Integer> SHIELD_SIZE = ExtraCodecs.intRange(0, 64);
  public static final MapCodec<ShieldBannerModifierSpriteSource> CODEC = RecordCodecBuilder.<ShieldBannerModifierSpriteSource>mapCodec(inst -> inst.group(
    SHIELD_SIZE.fieldOf("crop_x").forGetter(ShieldBannerModifierSpriteSource::cropX),
    SHIELD_SIZE.fieldOf("crop_y").forGetter(ShieldBannerModifierSpriteSource::cropY),
    SHIELD_SIZE.fieldOf("crop_width").forGetter(ShieldBannerModifierSpriteSource::cropWidth),
    SHIELD_SIZE.fieldOf("crop_height").forGetter(ShieldBannerModifierSpriteSource::cropHeight),
    ResourceLocation.CODEC.fieldOf("destination_prefix").forGetter(ShieldBannerModifierSpriteSource::destinationPrefix),
    NON_NEGATIVE.fieldOf("offset_x").forGetter(ShieldBannerModifierSpriteSource::offsetX),
    NON_NEGATIVE.fieldOf("offset_y").forGetter(ShieldBannerModifierSpriteSource::offsetY),
    ExtraCodecs.intRange(1, 64).fieldOf("output_size").forGetter(ShieldBannerModifierSpriteSource::outSize)
  ).apply(inst, ShieldBannerModifierSpriteSource::new)).validate(source -> {
    if (source.cropWidth == 0 || source.cropHeight == 0 || source.cropX + source.cropWidth > 64 || source.cropY + source.cropHeight > 64
        || source.offsetX > source.outSize - source.cropWidth || source.offsetY > source.outSize - source.cropHeight) {
      return DataResult.error(() -> "Shield banner crop is outside the source or destination");
    }
    return DataResult.success(source);
  });
  /** Registered type set on init */
  private static SpriteSourceType TYPE = null;

  /** Registers this sprite source */
  @Internal
  public static SpriteSourceType register() {
    if (TYPE == null) {
      TYPE = new SpriteSourceType(CODEC);
    }
    return TYPE;
  }

  @Override
  public void run(ResourceManager manager, Output output) {
    // The pattern registry is server data and may not exist when the atlas is stitched.
    SHIELDS.listMatchingResources(manager).forEach((file, resource) -> {
      ResourceLocation pattern = SHIELDS.fileToId(file);
      ResourceLocation sprite = destinationPrefix.withSuffix(MaterialRenderInfo.getSuffix(pattern));
      output.add(sprite, loader -> crop(resource, sprite));
    });
  }

  @Nullable
  private SpriteContents crop(Resource resource, ResourceLocation sprite) {
    try (var stream = resource.open(); NativeImage source = NativeImage.read(stream)) {
      int scale = source.getWidth() / 64;
      if (scale < 1 || source.getWidth() % 64 != 0 || source.getHeight() < (cropY + cropHeight) * scale) {
        TConstruct.LOG.warn("Invalid shield texture size {}x{} for {}", source.getWidth(), source.getHeight(), sprite);
        return null;
      }
      int size = outSize * scale;
      NativeImage image = new NativeImage(size, size, true);
      try {
        source.copyRect(image, cropX * scale, cropY * scale, offsetX * scale, offsetY * scale,
          cropWidth * scale, cropHeight * scale, false, false);
        return new SpriteContents(sprite, new FrameSize(size, size), image, ResourceMetadata.EMPTY);
      } catch (RuntimeException error) {
        image.close();
        throw error;
      }
    } catch (IOException | IllegalArgumentException error) {
      TConstruct.LOG.warn("Unable to load shield banner {}", sprite, error);
      return null;
    }
  }

  @Override
  public SpriteSourceType type() {
    return register();
  }
}
