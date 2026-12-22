package slimeknights.tconstruct.plugin.jade;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.smeltery.block.AbstractCastingBlock;
import slimeknights.tconstruct.smeltery.block.CastingTankBlock;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.CastingTankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.AlloyerBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.FuelModule;
import slimeknights.tconstruct.smeltery.block.entity.module.FuelModule.FuelInfo;
import slimeknights.tconstruct.smeltery.block.entity.tank.SmelteryTank;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

@WailaPlugin(TConstruct.MOD_ID)
public class TConstructJadePlugin implements IWailaPlugin {
  private static final ResourceLocation SMELTERY_INFO = TConstruct.getResource("smeltery_info");

  @Override
  public void register(IWailaCommonRegistration registration) {
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, HeatingStructureBlockEntity.class);
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, MelterBlockEntity.class);
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, AlloyerBlockEntity.class);
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, CastingBlockEntity.class);
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, CastingTankBlockEntity.class);
    registration.registerBlockDataProvider(SmelteryInfoProvider.INSTANCE, TankBlockEntity.class);
  }

  @Override
  public void registerClient(IWailaClientRegistration registration) {
    registration.registerBlockComponent(SmelteryInfoProvider.INSTANCE, ControllerBlock.class);
    registration.registerBlockComponent(SmelteryInfoProvider.INSTANCE, AbstractCastingBlock.class);
    registration.registerBlockComponent(SmelteryInfoProvider.INSTANCE, CastingTankBlock.class);
    registration.registerBlockComponent(SmelteryInfoProvider.INSTANCE, SearedTankBlock.class);
  }

  private enum SmelteryInfoProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final MapCodec<List<Component>> LINES = ComponentSerialization.CODEC.listOf().fieldOf("tconstruct:jade_lines");

    @Override
    public ResourceLocation getUid() {
      return SMELTERY_INFO;
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
      BlockEntity blockEntity = accessor.getBlockEntity();
      List<Component> lines = new ArrayList<>();

      if (blockEntity instanceof HeatingStructureBlockEntity structure) {
        addSmelteryTank(lines, structure.getTank());
        addFuel(lines, structure.getFuelModule());
      } else if (blockEntity instanceof MelterBlockEntity melter) {
        addTank(lines, "fluid", melter.getTank());
        addFuel(lines, melter.getFuelModule());
      } else if (blockEntity instanceof AlloyerBlockEntity alloyer) {
        addTank(lines, "fluid", alloyer.getTank());
        addFuel(lines, alloyer.getFuelModule());
      } else if (blockEntity instanceof CastingBlockEntity casting) {
        addTank(lines, "casting_fluid", casting.getTank());
        addItem(lines, "input", casting.getItem(CastingBlockEntity.INPUT));
        addItem(lines, "output", casting.getItem(CastingBlockEntity.OUTPUT));
        if (casting.getCoolingTime() > 0) {
          lines.add(Component.translatable("jade.tconstruct.casting", casting.getTimer(), casting.getCoolingTime()));
        }
      } else if (blockEntity instanceof CastingTankBlockEntity castingTank) {
        addTank(lines, "fluid", castingTank.getTank());
        addItem(lines, "input", castingTank.getItem(CastingTankBlockEntity.INPUT));
        addItem(lines, "output", castingTank.getItem(CastingTankBlockEntity.OUTPUT));
      } else if (blockEntity instanceof ITankBlockEntity tankBlockEntity) {
        addTank(lines, "fluid", tankBlockEntity.getTank());
      }

      if (!lines.isEmpty()) {
        // Preserve translated fluid and item names until the tooltip reaches the player.
        accessor.writeData(LINES, lines);
      }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
      if (config.get(SMELTERY_INFO)) {
        accessor.readData(LINES).ifPresent(lines -> lines.forEach(tooltip::add));
      }
    }

    private static Component volume(long amount, int capacity) {
      return Component.translatable("gui.tconstruct.fluid.millibucket", capacity > 0 ? amount + "/" + capacity : Long.toString(amount));
    }

    private static void addSmelteryTank(List<Component> lines, SmelteryTank<?> tank) {
      if (tank.getContained() <= 0) {
        return;
      }
      lines.add(Component.translatable("jade.tconstruct.contents", volume(tank.getContained(), tank.getCapacity())));
      for (FluidStack fluid : tank.getFluids()) {
        lines.add(Component.literal(" - ").append(fluid.getHoverName()).append(": ").append(volume(fluid.getAmount(), 0)));
      }
    }

    private static void addTank(List<Component> lines, String label, IFluidHandler tank) {
      for (int i = 0; i < tank.getTanks(); i++) {
        FluidStack fluid = tank.getFluidInTank(i);
        if (!fluid.isEmpty()) {
          lines.add(Component.translatable("jade.tconstruct." + label, fluid.getHoverName(), volume(fluid.getAmount(), tank.getTankCapacity(i))));
        }
      }
    }

    private static void addFuel(List<Component> lines, FuelModule fuelModule) {
      if (fuelModule.hasFuel()) {
        lines.add(Component.translatable("jade.tconstruct.burn", fuelModule.getFuel(), fuelModule.getTemperature()));
      }
      List<FuelInfo> fuels = fuelModule.getFuelInfos();
      if (!fuels.isEmpty()) {
        long amount = 0;
        int capacity = 0;
        for (FuelInfo fuel : fuels) {
          amount += fuel.getTotalAmount();
          // Each entry already carries the combined capacity, including empty tanks.
          capacity = Math.max(capacity, fuel.getCapacity());
        }
        lines.add(Component.translatable("jade.tconstruct.fuel_tanks", volume(amount, capacity)));
        for (FuelInfo fuel : fuels) {
          Component temperature = fuel.getTemperature() > 0 ? Component.literal(fuel.getTemperature() + "°C")
            : Component.translatable("gui.tconstruct.melting.fuel.invalid");
          lines.add(Component.literal(" - ").append(fuel.getFluid().getHoverName()).append(": ")
            .append(volume(fuel.getTotalAmount(), 0)).append(", ").append(temperature));
        }
      }
    }

    private static void addItem(List<Component> lines, String label, ItemStack stack) {
      if (!stack.isEmpty()) {
        lines.add(Component.translatable("jade.tconstruct." + label, stack.getHoverName(), stack.getCount()));
      }
    }
  }
}
