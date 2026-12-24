// OPTIONAL: changing these recipes affects ALL compatible machines.
// Each pair removes the original recipe and registers its replacement.
ServerEvents.recipes(event => {
  event.remove({ id: 'tconstruct:smeltery/melting/metal/iron/ingot' })
  event.custom({
    type: 'tconstruct:melting',
    ingredient: { tag: 'c:ingots/iron' },
    result: { fluid: 'tconstruct:molten_iron', amount: 90 },
    temperature: 800,
    time: 45
  }).id('kubejs:metal/iron_ingot')

  event.remove({ id: 'tconstruct:smeltery/melting/fuel/lava' })
  event.custom({
    type: 'tconstruct:melting_fuel',
    fluid: { fluid: 'minecraft:lava', amount: 50 },
    duration: 120,
    temperature: 1000,
    rate: 10
  }).id('kubejs:metal/lava')

  event.remove({ id: 'tconstruct:smeltery/alloys/molten_rose_gold' })
  event.custom({
    type: 'tconstruct:alloy',
    inputs: [
      { tag: 'c:molten_copper', amount: 90 },
      { tag: 'c:molten_gold', amount: 90 }
    ],
    result: { fluid: 'tconstruct:molten_rose_gold', amount: 180 },
    temperature: 650
  }).id('kubejs:metal/rose_gold')

  event.remove({ id: 'tconstruct:smeltery/casting/metal/iron/ingot_gold_cast' })
  event.custom({
    type: 'tconstruct:casting_table',
    cast: { tag: 'tconstruct:casts/multi_use/ingot' },
    cast_consumed: false,
    fluid: { tag: 'c:molten_iron', amount: 90 },
    result: { tag: 'c:ingots/iron' },
    cooling_time: 40
  }).id('kubejs:metal/iron_cast')

  event.remove({ id: 'tconstruct:smeltery/casting/metal/iron/block' })
  event.custom({
    type: 'tconstruct:casting_basin',
    fluid: { tag: 'c:molten_iron', amount: 810 },
    result: { tag: 'c:storage_blocks/iron' },
    cooling_time: 120
  }).id('kubejs:metal/iron_block')
})
