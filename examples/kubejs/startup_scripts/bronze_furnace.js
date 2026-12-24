// KubeJS 7, NeoForge 1.21.1. Install on both sides and restart.
StartupEvents.registry('block', event => {
  const component = 'tconstruct:furnace_component'

  event.create('kubejs:bronze_casing', component)
    .displayName('Bronze Furnace Casing')
    .texture('minecraft:block/copper_block')

  event.create('kubejs:bronze_fuel_tank', component)
    .displayName('Bronze Fuel Tank')
    .texture('minecraft:block/cut_copper')
    .tankCapacity(8000)

  event.create('kubejs:bronze_extension', component)
    .displayName('Bronze Melt Reservoir')
    .texture('minecraft:block/exposed_cut_copper')

  event.create('kubejs:bronze_burner', component)
    .displayName('Bronze Burner')
    .texture('minecraft:block/magma')

  event.create('kubejs:bronze_injector', component)
    .displayName('Bronze Injector')
    .texture('minecraft:block/iron_block')

  event.create('kubejs:bronze_controller', 'tconstruct:furnace_controller')
    .displayName('Bronze Furnace')
    .texture('minecraft:block/copper_block')
    .textures({ front: 'minecraft:block/blast_furnace_front' })
    .mode('smeltery')
    .geometry(true, false, false)
    .floor('kubejs:bronze_casing')
    .wall('kubejs:bronze_casing')
    .fuelTank(1, 4, 'kubejs:bronze_fuel_tank')
    .fluidTank(0, 1, 'kubejs:bronze_extension')
    .burner(1, 4, 'kubejs:bronze_burner')
    .injector(1, 4, 'kubejs:bronze_injector')
    .drain(1, 4, 'tconstruct:seared_drain')
    .itemInput(0, 4, 'tconstruct:seared_chute')
    .capacityPerBlock(1080)
    .capacityPerFluidTank(4000)
    .slotsPerBlock(1)
    .blocksPerFuel(6)
    .burnerEfficiency(0.5)
    .injectorSpeed(0.2)
    .alloying(true)
})
