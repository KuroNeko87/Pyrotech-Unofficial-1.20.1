// Pyrotech scripting fixture for KubeJS 2001 (dev/test only, never shipped). Phase "full".
// Installed as <run dir>/kubejs/server_scripts/pyrotech_lifecycle.js by -Ppyrotech.lifecycle=kubejs|both.
// No KubeJS plugin: recipes through event.custom (same JSON as datapacks), switches and data through high-priority data.
// Expectations: src/gametest/java/.../scripting/ScriptingExpectations.java; examples: docs/KUBEJS_REFERENCE.md.

ServerEvents.recipes(event => {
  // K1 inherited (the default)
  event.custom({ type: 'pyrotech:crude_drying', ingredient: { item: 'minecraft:kelp' }, result: { item: 'minecraft:dried_kelp' }, time: 100 })
    .id('kubejs_test:kjs_inherited')
  // K2 crude rack only
  event.custom({ type: 'pyrotech:crude_drying', ingredient: { item: 'minecraft:cactus' }, result: { item: 'minecraft:green_dye' }, time: 100, inherit: false })
    .id('kubejs_test:kjs_crude_only')
  // K3 remove a source: its drying rack copy goes too
  event.remove({ id: 'pyrotech:crude_drying/plant_fibers_dried_from_sapling' })
  // K5 replace an inherited recipe: an explicit recipe with the derived id wins
  event.custom({ type: 'pyrotech:drying', ingredient: { item: 'minecraft:dead_bush' }, result: { item: 'minecraft:emerald' }, time: 3 })
    .id('pyrotech:crude_drying_rack/gametest/quick')
  // K6 overlap with a different id: pyrotech:drying/... sorts after pyrotech:crude_drying_rack/..., so the inherited
  // paper recipe would win; excluding it below lets this one take pulp
  event.custom({ type: 'pyrotech:drying', ingredient: { item: 'pyrotech:pulp' }, result: { item: 'minecraft:map' }, time: 9 })
    .id('pyrotech:drying/kjs_pulp')
})

ServerEvents.highPriorityData(event => {
  // K4 exclude one inherited recipe (replaces Pyrotech's default switch file; CraftTweaker exclusions add to it)
  event.addJson('pyrotech:athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack',
    { enabled: true, exclude: ['pyrotech:crude_drying_rack/crude_drying/paper'] })
  event.addJson('pyrotech:athenaeum/stage_requirements/drying_rack', { all_of: ['kjs_stage'] })
  event.addJson('pyrotech:pyrotech/biome_speeds/drying_rack', { 'minecraft:plains': 2.0, 'minecraft:jungle': 3.0 })
})
