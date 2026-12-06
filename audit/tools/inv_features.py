"""Feature inventory: curated gameplay subsystems, each linked to source classes found in the pinned 1.12.2 tree.
Source paths are verified to exist; a missing path aborts the script so the inventory cannot drift silently."""
import os, sys
from jparse import *

OUT = AUDIT_OUT
M = "src/main/java/com/codetaylor/mc/pyrotech/modules/"

# (id, milestone, subsystem, feature, sources(list of class names), behaviour, deps, modern, tests, limits)
F = [
 # ---------------- Primitive survival ----------------
 ("FEAT-ROCKS", "M2", "Primitive survival", "Surface rocks (12 rock variants, grass/netherrack rocks) + throwable rock entities",
  ["BlockRock", "ItemRock", "BlockRockGrass", "BlockRockNetherrack", "EntityRock", "WorldGenRocks"],
  "Placeable/collectible rocks generated on surface; right-click pickup; throwable as projectile; rocks used for crude tools & cobble crafting.",
  "worldgen, Dropt rules", "Flattened per-variant blocks (pyrotech:rock_stone...) + projectile entity; placed feature + biome modifier",
  "GameTest: place/pickup/throw; worldgen density smoke test", "Flattening changes IDs (rock:meta -> rock_<variant>)"),
 ("FEAT-INCREMENTAL-HARVEST", "M2", "Primitive survival", "Incremental harvesting & tool-gated drops (Dropt rules: rocks from stone, dirt clumps, plant fibers, flint/bone shards, coal pieces, clay lumps)",
  ["PluginDropt", "ModulePluginDroptConfig"], "114 Dropt rules across 26 toggleable groups; drops vary by harvester type, tool type & harvest level; block replacement (stone->cobbled variants).",
  "Dropt (mandatory)", "Global Loot Modifiers + custom loot conditions (tool_action_tier, empty_hand, explosion) + datapack toggles", "Loot GameTests per rule group", "See DROPT_MIGRATION"),
 ("FEAT-CRUDE-TOOLS", "M2", "Primitive survival", "Crude/bone/flint/stone/obsidian/quartz/redstone tool tiers, durable variants, repair kits, shears, crude shield/fishing rod",
  ["ItemCrudeAxe", "ItemAxeBase", "ItemRedstoneAxe", "ItemQuartzAxe", "ItemCrudeShield", "ItemDurableShield", "ItemCrudeFishingRod", "RedstoneToolDelegate", "QuartzToolDelegate", "ModuleToolConfig"],
  "Per-material durability & harvest level from config maps; redstone tools repair near dense redstone; quartz tools special behaviour; bone/flint repair recipes.",
  "config maps DURABILITY/HARVEST_LEVEL", "Tier impls with TierSortingRegistry + config-driven durability (startup); repair as custom crafting serializer", "Tool stats GameTest; repair recipe tests", "Harvest levels become Tier ordering + tags (needs_<tier>_tool)"),
 ("FEAT-HAMMERS", "M2", "Primitive survival", "Hammers (10 materials) used by worktable/anvil/compacting; PyrotechAPI.registerHammer",
  ["ItemCrudeHammer", "ItemBoneHammer", "ItemFlintHammer", "ItemStoneHammer", "ItemIronHammer", "ItemGoldHammer", "ItemDiamondHammer", "ItemObsidianHammer", "PyrotechAPI"],
  "Hammer harvest level gates anvil tiers; oredict toolHammer.", "API", "Tag pyrotech:tools/hammers + data map hammer->level; ToolAction pyrotech:hammer", "Interaction tests", ""),
 ("FEAT-IGNITION", "M2", "Ignition", "Bow drill (+durable/spindle), flint & tinder, matchstick, igniter block, tinder", ["ItemBowDrill", "ItemFlintAndTinder", "ItemMatchstick", "BlockIgniter", "TileIgniter", "ItemTinder"],
  "Use-duration fire starters with chance; igniter block lights adjacent devices on redstone.", "", "Items with use animation; data-driven ignition behaviour (pyrotech:igniters tag + success chance config)", "Ignite campfire/kiln tests", ""),
 ("FEAT-LIGHTING", "M2", "Ignition", "Fiber/stone torches (burn out, relight, rain), oil lamp w/ fluid fuels (lamp_oil, pyroberry_wine)", ["BlockTorchFiber", "BlockTorchStone", "TileTorchFiber", "TileTorchStone", "BlockLampOil", "TileLampOil"],
  "Torches have duration, can be extinguished by rain and relit; lamp burns allowed fluids per config map.", "fluids", "BlockEntity timers + random ticks; lamp fuel map -> data registry", "Duration/relight tests", ""),
 ("FEAT-CAMPFIRE", "M2", "Primitive survival", "Campfire: ash, logs, cooking food (campfire recipes inherit from smelting food), marshmallows, comfort/well-fed/resting/focused/well-rested effects",
  ["BlockCampfire", "TileCampfire", "CampfireRecipe", "ItemMarshmallow", "ItemMarshmallowStick", "PotionComfort", "PotionWellFed", "PotionResting", "PotionWellRested", "PotionFocused"],
  "Fuel = logs; burns down to ash; cooks one item; 5 status effects with complex player trackers.", "Capability Focused", "Separate pyrotech:campfire block (vanilla campfire untouched) + MobEffects + player capability", "Cooking & effect GameTests", "Name clash with vanilla campfire UX - keep pyrotech: namespace"),
 ("FEAT-CHOPPING", "M2", "Primitive survival", "Chopping block: axe chops logs to planks (chops/quantities by harvest level), shovel collects wood chips, block damage",
  ["BlockChoppingBlock", "TileChoppingBlock", "ChoppingBlockRecipe"], "Recipe arrays chops[]/quantities[] indexed by axe harvest level; auto log->plank inheritance from wood compat.", "wood compat", "Recipe type pyrotech:chopping + inheritance from crafting (log->planks) via wood registry", "Chop tests per tier", ""),
 ("FEAT-FOOD", "M2", "Primitive survival", "Roasted foods, berries (pyro/gloam/freckle) bushes, wines, cocktail entity, strange tuber, tainted meat, burned food, sticks from leaves",
  ["ItemPyroberries", "BlockPyroberryBush", "BlockGloamberryBush", "BlockFreckleberryPlant", "EntityPyroberryCocktail", "HarvestDropsEventHandler", "LootTableLoadEventHandler"],
  "Berry crops (worldgen), fermented wines (fluids), extra stick drops from leaves, loot table injection.", "", "Crops + GLM for sticks + loot table injection via GLM", "", ""),
 # ---------------- Primitive processing ----------------
 ("FEAT-DRYING", "M3", "Primitive processing", "Crude & normal drying racks (speed modified by biome/rain/fire nearby)", ["BlockDryingRack", "TileDryingRack", "TileDryingRackCrude", "DryingRackRecipe", "CrudeDryingRackRecipe"],
  "Timed drying; speed multipliers (rain, adjacent fire, biome temperature).", "", "pyrotech:drying / pyrotech:crude_drying recipe types + environmental modifier data registry", "Timing tests w/ modifiers", ""),
 ("FEAT-SOAKING", "M3", "Primitive processing", "Soaking pot (fluid + item -> item, campfire-heated variant)", ["BlockSoakingPot", "TileSoakingPot", "SoakingPotRecipe"], "Fluid input w/ amount, optional campfire requirement.", "", "pyrotech:soaking recipe w/ FluidIngredient", "", ""),
 ("FEAT-PIT-KILN", "M3", "Primitive processing", "Pit kiln: thatch+logs, failure chance & failure items, rain extinguish, drop pottery", ["BlockKilnPit", "TileKilnPit", "KilnPitRecipe"],
  "Multi-stage build (thatch, logs, light), burn time, failure chance, failure items.", "", "pyrotech:pit_kiln recipe; blockstate stages", "", ""),
 ("FEAT-PIT-BURN", "M3", "Primitive processing", "Pit burning / carbonization: log piles & coal blocks -> charcoal/coke + tar, active pile, ash pit, refractory burns", ["BlockActivePile", "TileActivePile", "BlockPitAsh", "PitBurnRecipe", "BurnPitRecipesAdd"],
  "Multiblock-ish pile burn with stages, fluid (wood/coal tar) produced into collectors, failure chance, refractory requirement.", "", "pyrotech:pit_burn recipe (block-state input via BlockPredicate/tag)", "Burn GameTests", "Block-matcher input with meta → blockstate predicate"),
 ("FEAT-TAR", "M3", "Primitive processing", "Tar collectors & drains (stone/brick), tar fluids, tarred planks/wool/kindling", ["BlockTarCollector", "BlockTarDrain", "TileTarCollectorBase", "TileTarDrainBase"], "Collect fluids from pit burns; drain to world/tanks.", "", "BlockEntities w/ IFluidHandler", "", ""),
 ("FEAT-COMPACTING", "M3", "Primitive processing", "Compacting bin (hammer to compact items -> blocks)", ["BlockCompactingBin", "TileCompactingBin", "CompactingBinRecipe"], "N items + hits -> output; inherited into mechanical compactor.", "", "pyrotech:compacting recipe", "", ""),
 ("FEAT-COMPOST-MULCH", "M3", "Primitive processing", "Compost bin -> mulch; mulched farmland (charges, moisture, crop growth boost)", ["BlockCompostBin", "TileCompostBin", "CompostBinRecipe", "BlockFarmlandMulched", "TileFarmlandMulched", "ItemMulch"],
  "Compost values per item; mulch applied to farmland; farmland ticks crops.", "", "pyrotech:composting recipe; farmland via BlockState#randomTick (Serene Seasons safe)", "", "Must not bypass seasonal fertility"),
 ("FEAT-WORKTABLE", "M3", "Primitive processing", "Worktable (wood/stone): in-world 3x3 grid, hammer hits per craft, durability, shelf, recipe whitelist/blacklist, recipe repeat/clear, GameStages",
  ["BlockWorktable", "TileWorktable", "TileWorktableStone", "WorktableRecipe", "RecipeRepeat"], "Inherits vanilla crafting recipes (filterable); no GUI.", "GameStages (optional)", "Uses RecipeType.CRAFTING via CraftingContainer stub + filters; worktable-only recipe type", "", ""),
 ("FEAT-ANVIL", "M3", "Primitive processing", "Anvils (granite/iron-plated/obsidian): hammer & pickaxe recipes, tiers, durability, bloom hammering", ["BlockAnvilGranite", "TileAnvilBase", "AnvilRecipe", "AnvilIroncladRecipesAdd", "AnvilObsidianRecipesAdd"],
  "Tiered anvil recipes with hits & type (hammer/pickaxe); inherits lower tiers.", "", "pyrotech:anvil recipe w/ tier list", "", ""),
 ("FEAT-BARREL", "M3", "Primitive processing", "Barrel (sealed fermentation: wines, rain collection)", ["BlockBarrel", "TileBarrel", "BarrelRecipe"], "Fluid + items -> fluid over time; collects rain water.", "", "pyrotech:barrel recipe", "", "Not in user's checklist - discovered in audit"),
 ("FEAT-BUILDING", "M3", "Building", "Cob, mud, thatch, masonry/refractory bricks (stairs/slabs/walls), stone/refractory doors, refractory/slag glass, log pile, piles (ash/wood chips), straw bed, crafting table template, limestone, tarred blocks",
  ["BlockCobWet", "BlockMud", "BlockThatch", "BlockMasonryBrick", "BlockRefractoryBrick", "BlockStoneDoor", "BlockStrawBed", "BlockLogPile", "BlockPileWoodChips", "BlockCraftingTableTemplate"],
  "Straw bed: sleep without setting spawn (config).", "", "Standard blocks; slabs flatten (no _double block)", "", "Slab double blocks disappear (SlabBlock)"),
 # ---------------- Storage & fluids ----------------
 ("FEAT-STORAGE", "M4", "Storage", "Crates, shelves, stashes (wood/stone), wood rack, rock bags (simple/durable)", ["BlockCrate", "TileCrate", "BlockShelf", "TileShelf", "BlockStash", "TileStash", "BlockWoodRack", "TileWoodRack", "TileBagBase"],
  "In-world item storage with visible contents, no GUI; bags auto-collect rocks.", "", "BlockEntities exposing IItemHandler; BER rendering", "Capability/automation tests", ""),
 ("FEAT-BUCKETS", "M4", "Fluids", "Primitive buckets (wood/clay/stone/refractory) w/ durability & hot-fluid damage", ["ItemBucketWood", "ItemBucketClay", "ItemBucketStone", "ItemBucketRefractory", "ItemBucketBase"],
  "NBT fluid buckets with drain count durability; hot fluids damage; config SHOW_ALL_BUCKETS.", "", "IFluidHandlerItem capability; preserve FluidStack NBT (Thirst purity)", "", ""),
 ("FEAT-TANKS-FAUCETS", "M4", "Fluids", "Stone/brick tanks (connect, flush recipe), faucets (stone/brick; transfer limits)", ["BlockTankStone", "TileTankBase", "BlockFaucetStone", "TileFaucetStone", "TileFaucetBrick"],
  "Faucets pour between tanks/containers below; hot fluid restrictions.", "", "IFluidHandler BEs", "Duplication tests", ""),
 # ---------------- Combustion & metallurgy ----------------
 ("FEAT-STONE-MACHINES", "M5", "Combustion machines", "Stone/brick kiln, oven, sawmill, crucible (two-block machines w/ top)", ["TileStoneKiln", "TileBrickKiln", "TileStoneOven", "TileStoneSawmill", "TileStoneCrucible", "TileCombustionWorkerStoneBase"],
  "Fuel-burning in-world machines; inheritance between stone/brick & from pit kiln/drying/chopping; sawmill blades.", "", "4 recipe-type pairs; shared combustion BE base; airflow capability", "", ""),
 ("FEAT-BELLOWS-AIRFLOW", "M5", "Combustion machines", "Bellows & mechanical bellows; IAirflowConsumerCapability speed-up", ["TileBellows", "TileMechanicalBellows", "IAirflowConsumerCapability"], "Pushes airflow into consumer, speeds combustion; GameStages gate.", "", "Public capability pyrotech:airflow_consumer", "", ""),
 ("FEAT-BLOOMERY", "M5", "Metallurgy", "Bloomery & wither forge: blooms (NBT), slag, tongs, hammering blooms on anvils, ore compat (per-ore slag), fuel modifiers",
  ["TileBloomery", "TileWitherForge", "BlockBloom", "ItemSlag", "BlockPileSlag", "SlagInitializer", "BloomeryRecipe", "WitherForgeRecipe", "ItemTongsEmptyStone"],
  "Recipes with failure items, slag, bloom yield min/max; dynamic slag items per ore from JSON; special fuel burn-time modifiers.", "ore compat JSON", "Material registry (datapack) + generic slag item w/ material NBT/tint; startup-time optional registration", "", "Dynamic registration -> decision D-03"),
 ("FEAT-ORE-COMPAT", "M5", "Metallurgy", "Ore & wood compat auto-detection (Generated/Custom JSON)", ["CompatInitializerOre", "CompatInitializerWood", "JsonOreDict", "OreDictInitializer"],
  "Detect ores with matching nuggets via oredict; detect log->plank & plank->slab recipes.", "OreDictionary", "Datapack material/wood registries + tag-based detection after tags load", "", ""),
 # ---------------- Mechanical ----------------
 ("FEAT-MECHANICAL", "M6", "Mechanical", "Mechanical hopper, compacting bin (+worker), mulch spreader, trip hammer, cogs (8) w/ damage types", ["TileStoneHopper", "TileMechanicalCompactingBin", "TileMechanicalMulchSpreader", "TileTripHammer", "ItemCog", "ModuleTechMachineConfig"],
  "Cog-driven automation; cog stats per config map; cog damage.", "", "Cog definitions data registry; optional Create kinetic adapter", "", ""),
 # ---------------- Hunting (discovered) ----------------
 ("FEAT-HUNTING", "M6", "Hunting (not in brief)", "Hunter's/butcher's knives, spears (entity, capability), flint/bone arrows, carcasses, butcher's block, pelts/hides, scraping/washing/tanning (tanning rack), durable leather, repair/upgrade kits",
  ["ItemHuntersKnife", "ItemButchersKnife", "EntitySpear", "CapabilitySpear", "BlockCarcass", "TileCarcass", "BlockButchersBlock", "TileButchersBlock", "TileTanningRack", "TanningRackRecipe"],
  "Kills drop carcasses processed in-world; LivingDrops replacement; 17 pelt types; custom crafting serializers.", "", "Port as module; GLM for drop changes", "", "Module not listed in brief - confirm parity scope (decision D-09)"),
 # ---------------- Supporting ----------------
 ("FEAT-WORLDGEN", "M2", "World generation", "Rocks, limestone, fossil ore, mud, dense coal/nether coal/redstone/quartz ores, berry bushes", ["WorldGenerator", "WorldGenRocks", "WorldGenLimestone", "WorldGenFossil", "WorldGenMud", "WorldGenDenseRedstoneOre"],
  "12 generators with dimension white/blacklists & per-feature config.", "", "Configured/placed features + biome modifiers (datapack)", "", "Dimension ID lists -> biome tags"),
 ("FEAT-ADVANCEMENTS", "M8", "Presentation", "33 advancement JSONs", [], "Progression advancements.", "", "data/pyrotech/advancements (datagen)", "", ""),
 ("FEAT-GUIDEBOOK", "M8", "Presentation", "Patchouli guidebook (1,185 files incl. 5 languages) + 26 component processors; give book on start", ["ModulePluginPatchouli"], "", "Patchouli", "Patchouli 1.20.1 book", "", ""),
 ("FEAT-INFO-OVERLAYS", "M8", "Presentation", "Waila/HWYLA providers (12 files) + TOP providers (8)", [], "Progress/contents/fuel display.", "Waila, TOP", "Jade + TOP plugins", "", ""),
 ("FEAT-JEI", "M8", "Presentation", "JEI categories for every recipe type (8 plugin dirs)", [], "", "JEI", "JEI 15 plugin", "", ""),
 ("FEAT-CT", "M9", "Scripting", "CraftTweaker: 47 Zen classes / 183 methods (recipes, fuels, whitelist/blacklist, stages)", [], "", "CraftTweaker", "CT 14 recipe managers + KubeJS schemas", "", ""),
 ("FEAT-GAMESTAGES", "M9", "Progression", "GameStages gating of 13 devices + bellows + worktable", ["PluginGameStages"], "Stages per device via CT.", "GameStages", "Decision D-07", "", ""),
 ("FEAT-PATREON", "—", "Cosmetic", "Patreon cosmetic effects (hothead/hotfoot) fetched remotely", ["ModulePatreon", "EffectHotfoot", "EffectHothead"], "Remote list of supporters; client particle effects.", "network fetch", "Recommend removal (decision D-08)", "", ""),
 ("FEAT-VANILLA-TWEAKS", "M2", "Core", "Vanilla crafting/furnace recipe removals & additions, fuel burn time overrides, ItemCrafted hooks, no-hunger indicator, sticks from leaves",
  ["VanillaCraftingRecipesRemove", "VanillaFurnaceRecipesAdd", "VanillaFurnaceRecipesRemove", "FurnaceFuelBurnTimeEventHandler", "ItemCraftedEventHandler", "NoHungerEventHandler"],
  "Configurable list removing vanilla recipes; hunger-gated device use.", "", "Datapack recipe overrides/conditions; FurnaceFuelBurnTimeEvent; data-driven", "", ""),
 ("FEAT-COMMANDS", "M8", "Core", "Commands (2 files)", ["ModuleCore"], "", "", "Brigadier commands", "", ""),
]

# verify every class exists
by_name = {}
for p in java_files():
    by_name.setdefault(os.path.basename(p)[:-5], []).append(rel(p))
for p in java_files(os.path.join(REF, "src/api/java")):
    by_name.setdefault(os.path.basename(p)[:-5], []).append(rel(p))
rows, missing = [], []
for (fid, ms, sub, feat, srcs, beh, deps, modern, tests, lim) in F:
    locs = []
    for s in srcs:
        if s not in by_name:
            missing.append((fid, s))
        else:
            locs += by_name[s]
    rows.append({"id": fid, "milestone": ms, "subsystem": sub, "feature": feat, "original_source": locs, "original_behavior": beh,
                 "dependencies": deps, "proposed_modern": modern, "testing": tests, "known_limitations": lim, "status": "not_started"})
if missing:
    print("MISSING CLASSES:", missing)
    sys.exit(1)
write_json(f"{OUT}/feature_inventory.json", rows)
write_csv(f"{OUT}/feature_inventory.csv", rows, ["id", "milestone", "subsystem", "feature", "original_behavior", "dependencies",
                                                  "proposed_modern", "testing", "known_limitations", "original_source", "status"])
print(len(rows), "features; all source classes verified")
