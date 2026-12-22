package slimeknights.tconstruct.tables.network;

import lombok.RequiredArgsConstructor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import slimeknights.mantle.network.packet.IThreadsafePacket;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.tables.block.ITabbedBlock;
import slimeknights.tconstruct.tables.menu.TabbedContainerMenu;

@RequiredArgsConstructor
public class StationTabPacket implements IThreadsafePacket {
  public static final CustomPacketPayload.Type<StationTabPacket> TYPE = new CustomPacketPayload.Type<>(TConstruct.getResource("station_tab"));
  public static final StreamCodec<RegistryFriendlyByteBuf, StationTabPacket> STREAM_CODEC = StreamCodec.of(
    (buffer, packet) -> packet.encode(buffer),
    StationTabPacket::new
  );

  private final BlockPos pos;

  public StationTabPacket(FriendlyByteBuf buffer) {
    this.pos = buffer.readBlockPos();
  }

  @Override
  public void encode(FriendlyByteBuf buffer) {
    buffer.writeBlockPos(pos);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  @Override
  public void handleThreadsafe(IPayloadContext context) {
    if (!(context.player() instanceof ServerPlayer sender)
        || !(sender.containerMenu instanceof TabbedContainerMenu<?> station)
        || station.getTile() == null || !station.stillValid(sender)
        || !Container.stillValidBlockEntity(station.getTile(), sender)) {
      return;
    }
    var level = sender.level();
    if (!level.isLoaded(pos) || !sender.canInteractWithBlock(pos, 4.0)
        || station.getTile().getBlockPos().equals(pos)) {
      return;
    }
    var block = level.getBlockState(pos).getBlock();
    if (!(block instanceof ITabbedBlock table)
        || station.stationBlocks.stream().noneMatch(entry -> entry.getLeft().equals(pos) && entry.getRight().is(block))) {
      return;
    }

    // Closing the old menu would return the carried stack to the inventory.
    ItemStack carried = station.getCarried();
    station.setCarried(ItemStack.EMPTY);
    try {
      table.openGui(sender, level, pos);
    } finally {
      if (!carried.isEmpty()) {
        sender.containerMenu.setCarried(carried);
        TinkerNetwork.getInstance().sendVanillaPacket(sender, new ClientboundContainerSetSlotPacket(-1, -1, -1, carried));
      }
    }
  }
}
