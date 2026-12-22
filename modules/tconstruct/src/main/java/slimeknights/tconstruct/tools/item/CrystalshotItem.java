package slimeknights.tconstruct.tools.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import slimeknights.mantle.util.StackDataHelper;
import slimeknights.tconstruct.common.Sounds;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Internal item used by crystalshot modifier */
public class CrystalshotItem extends ArrowItem {
  /** Possible variants for a random crystalshot, so addons can register their own if desired */
  public static final List<String> RANDOM_VARIANTS;
  static {
    RANDOM_VARIANTS = new ArrayList<>();
    RANDOM_VARIANTS.add("amethyst");
    RANDOM_VARIANTS.add("earthslime");
    RANDOM_VARIANTS.add("skyslime");
    RANDOM_VARIANTS.add("ichor");
    RANDOM_VARIANTS.add("enderslime");
    RANDOM_VARIANTS.add("quartz");
  }
  /** NBT key for variants on the stack and entity */
  public static final String TAG_VARIANT = "variant";
  public CrystalshotItem(Properties props) {
    super(props);
  }

  @Override
  public AbstractArrow createArrow(Level pLevel, ItemStack pStack, LivingEntity pShooter, ItemStack weapon) {
    CrystalshotEntity arrow = new CrystalshotEntity(pLevel, pShooter, weapon);
    String variant = "random";
    CompoundTag tag = StackDataHelper.getTag(pStack);
    if (tag != null && tag.contains(TAG_VARIANT, Tag.TAG_STRING)) {
      variant = tag.getString(TAG_VARIANT);
    }
    if ("random".equals(variant)) {
      variant = RANDOM_VARIANTS.get(pShooter.getRandom().nextInt(RANDOM_VARIANTS.size()));
    }
    arrow.setAmmo(pStack, variant);
    return arrow;
  }

  @Override
  public boolean isInfinite(ItemStack stack, ItemStack bow, LivingEntity player) {
    var enchantments = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    return bow.getEnchantmentLevel(enchantments.getOrThrow(Enchantments.INFINITY)) > 0;
  }

  /** Creates a crystal shot with the given variant */
  public static ItemStack withVariant(String variant, int size) {
    ItemStack stack = new ItemStack(TinkerTools.crystalshotItem, size);
    CompoundTag tag = StackDataHelper.getOrCreateTag(stack);
    tag.putString(TAG_VARIANT, variant);
    StackDataHelper.setTag(stack, tag);
    return stack;
  }

  public static class CrystalshotEntity extends AbstractArrow {
    private static final EntityDataAccessor<String> SYNC_VARIANT = SynchedEntityData.defineId(CrystalshotEntity.class, EntityDataSerializers.STRING);

    public CrystalshotEntity(EntityType<? extends CrystalshotEntity> type, Level level) {
      super(type, level);
      setSoundEvent(Sounds.CRYSTALSHOT.getSound());
    }

    public CrystalshotEntity(Level level, LivingEntity shooter) {
      this(level, shooter, null);
    }

    public CrystalshotEntity(Level level, LivingEntity shooter, @Nullable ItemStack firedFromWeapon) {
      super(TinkerTools.crystalshotEntity.get(), shooter, level, new ItemStack(TinkerTools.crystalshotItem), firedFromWeapon);
      setSoundEvent(Sounds.CRYSTALSHOT.getSound());
    }

    @Override
    public void setSoundEvent(SoundEvent sound) {
      if (sound != SoundEvents.ARROW_HIT && sound != SoundEvents.CROSSBOW_HIT) {
        super.setSoundEvent(sound);
      }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(SYNC_VARIANT, "");
    }

    /** Gets the texture variant of this shot */
    public String getVariant() {
      String variant = this.entityData.get(SYNC_VARIANT);
      if (variant.isEmpty()) {
        return "amethyst";
      }
      return variant;
    }

    /** Sets the arrow's variant */
    public void setVariant(String variant) {
      setAmmo(getPickupItemStackOrigin(), variant);
    }

    private void setAmmo(ItemStack ammo, String variant) {
      this.entityData.set(SYNC_VARIANT, variant);
      ItemStack pickup = ammo.copyWithCount(1);
      net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, pickup,
        tag -> tag.putString(TAG_VARIANT, getVariant()));
      setPickupItemStack(pickup);
    }

    @Override
    public ItemStack getPickupItem() {
      return super.getPickupItem();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
      return withVariant(getVariant(), 1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString(TAG_VARIANT, getVariant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      setVariant(tag.getString(TAG_VARIANT));
    }
  }
}
