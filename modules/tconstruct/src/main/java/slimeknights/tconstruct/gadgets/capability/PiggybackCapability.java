package slimeknights.tconstruct.gadgets.capability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import slimeknights.tconstruct.TConstruct;


/** Capability logic */
public class PiggybackCapability {
  private static final ResourceLocation ID = TConstruct.getResource("piggyback");
  public static final EntityCapability<PiggybackHandler, Void> PIGGYBACK = EntityCapability.createVoid(ID, PiggybackHandler.class);

  private static final AttachmentType<PiggybackHandler> HANDLERS = AttachmentType.builder(holder -> new PiggybackHandler((Player) holder)).build();

  public static void registerAttachment(RegisterEvent event) {
    event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID, () -> HANDLERS);
  }

  private PiggybackCapability() {}

  /** Registers the capability with the event bus */
  public static void registerCapabilities(RegisterCapabilitiesEvent event) {
    event.registerEntity(PIGGYBACK, EntityType.PLAYER, (player, ctx) -> player.getData(HANDLERS));
  }
}
