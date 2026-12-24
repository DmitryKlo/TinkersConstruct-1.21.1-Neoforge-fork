// Crafting recipes only. Requires bronze_furnace.js at startup.
ServerEvents.recipes(event => {
  event.shapeless('kubejs:bronze_casing', [
    'tconstruct:seared_bricks', 'minecraft:copper_ingot'
  ]).id('kubejs:bronze/casing')

  event.shapeless('kubejs:bronze_fuel_tank', [
    'kubejs:bronze_casing', 'minecraft:glass', 'minecraft:bucket'
  ]).id('kubejs:bronze/fuel_tank')

  event.shapeless('kubejs:bronze_extension', [
    'kubejs:bronze_casing', 'minecraft:cauldron'
  ]).id('kubejs:bronze/extension')

  event.shapeless('kubejs:bronze_burner', [
    'kubejs:bronze_casing', 'minecraft:magma_block'
  ]).id('kubejs:bronze/burner')

  event.shapeless('kubejs:bronze_injector', [
    'kubejs:bronze_casing', 'minecraft:dispenser'
  ]).id('kubejs:bronze/injector')

  event.shapeless('kubejs:bronze_controller', [
    'kubejs:bronze_casing', 'minecraft:blast_furnace'
  ]).id('kubejs:bronze/controller')
})
