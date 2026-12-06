# Pyrotech Modernization and Feature-Complete Port
## Minecraft 1.12.2 → Minecraft 1.20.1 Forge

## 1. Project objective

Perform a comprehensive, feature-complete port and modernization of Pyrotech from Minecraft 1.12.2 to Minecraft 1.20.1 using Minecraft Forge.

Original repository:
https://github.com/codetaylor/pyrotech-1.12

Original documentation:
https://pyrotech.readthedocs.io/en/latest/

This project is not merely a mechanical port of Java source code. It is a modernization of Pyrotech's architecture while preserving its original gameplay identity, mechanics, configurability, extensibility, progression systems, and modpack integration capabilities.

The resulting mod must be suitable as the foundational primitive and early-game progression system of a large, heavily customized survival and technology modpack.

The original implementation is the behavioral reference. Modern Minecraft and Forge conventions are the architectural reference.

Do not simplify, silently remove, or replace original mechanics merely because their implementation is difficult to port.

## 2. Target environment

- Minecraft 1.20.1
- Minecraft Forge 47.x
- Java 17
- Compatible ForgeGradle version
- Official Mojang mappings
- Dedicated server and multiplayer support
- Modern Forge capabilities
- Modern Minecraft resource and data systems
- Datapack and resource pack compatibility
- Optional third-party mod integrations

Select and pin compatible dependency versions after inspecting their actual 1.20.1 APIs.

Do not target Fabric or NeoForge during this project.

Preserve the original `pyrotech` mod ID and registry names wherever technically and legally appropriate.

Before development, inspect the original project's license, asset licensing, dependency licenses, attribution requirements, and redistribution conditions. Record the findings and identify any restrictions affecting the port.

## 3. Fundamental development principles

The following requirements apply throughout the project:

1. Preserve gameplay and feature parity with the original mod.
2. Preserve all meaningful configuration and customization capabilities.
3. Prefer native Minecraft and Forge functionality over legacy libraries.
4. Make gameplay content data-driven wherever practical.
5. Avoid unnecessary mandatory dependencies.
6. Ensure optional integrations remain genuinely optional.
7. Preserve the original GUI-less physical interaction philosophy.
8. Avoid hardcoded assumptions about vanilla materials, recipes, tools, fuels, and fluids.
9. Support extensive customization without requiring Java modifications.
10. Maintain clear separation between gameplay logic, data loading, rendering, configuration, networking, and compatibility code.
11. Use shared APIs and abstractions rather than duplicating behavior across integrations.
12. Do not introduce mixins or core modifications unless ordinary Forge APIs cannot reasonably accomplish the required behavior.
13. Preserve original balance and progression by default.
14. Treat intentional behavioral changes as documented design decisions, not incidental consequences of porting.

## 4. Phase zero: comprehensive original source audit

Before implementing the port, obtain and inspect the complete original repository.

Pin the exact upstream commit and identify the latest applicable release. Keep an unmodified reference copy of the original source.

Inspect:

- Java source code
- Resources and assets
- Build scripts
- Dependency declarations
- Configuration classes
- Default configuration files
- Generated configuration files
- Custom JSON formats
- Recipe registries
- Ore Dictionary registrations
- Block and item registries
- Tile entities
- Capabilities
- Event handlers
- Network packets
- World generation
- Rendering systems
- Interaction frameworks
- Public APIs
- CraftTweaker integrations
- Dropt rules
- Patchouli documentation
- JEI integrations
- Compatibility modules
- Changelogs
- Relevant upstream issues and bug fixes

Where documentation and implementation disagree, investigate the discrepancy and record the actual behavior.

Do not rely exclusively on README files or public feature descriptions.

### 4.1 Required inventories

Generate the following inventories before substantial implementation:

| Inventory | Required contents |
|---|---|
| Feature inventory | Every gameplay mechanic and subsystem |
| Registry inventory | Blocks, items, entities, fluids, sounds and other registered content |
| Dependency inventory | Every required, optional, embedded and transitive dependency |
| Configuration inventory | Every configuration key, type, default, range and behavioral effect |
| Recipe inventory | Every recipe type, recipe property and inheritance mechanism |
| Ore Dictionary inventory | Every registration, lookup and compatibility mapping |
| Dropt inventory | Every rule, condition, replacement, modifier and event dependency |
| API inventory | Every public API, capability and extension point |
| Integration inventory | Every original mod compatibility feature |
| Asset inventory | Models, textures, sounds, translations and guidebook resources |
| World generation inventory | Every feature, placement rule and configurable generation behavior |
| Interaction inventory | Every physical interaction, tool requirement and device operation |

Each inventory entry must include:

- Unique tracking identifier
- Original source location
- Original behavior
- Dependencies
- Proposed modern equivalent
- Implementation status
- Testing requirements
- Known limitations

Use machine-readable CSV or JSON inventories alongside human-readable Markdown reports.

Do not consider an inventory complete merely because the main classes have been inspected.

## 5. Dependency modernization

Audit every original dependency and determine whether it should be retained, replaced, internalized, or removed.

Pay particular attention to:

- Athenaeum
- Dropt
- Patchouli
- CraftTweaker
- JEI
- Waila/HWYLA
- The One Probe
- GameStages
- Artisan Worktables
- Any additional dependencies discovered during the audit

For each dependency, identify every class, utility, interface, event, capability, configuration facility, and behavioral feature used by Pyrotech.

Produce a dependency migration matrix containing:

- Original dependency
- Original functionality
- Source references
- Proposed replacement
- Required implementation work
- Feature parity risks
- Testing strategy

### 5.1 Athenaeum replacement

Do not automatically port Athenaeum as a separate mandatory library.

Inventory the functionality Pyrotech consumes from Athenaeum, including any:

- Registration utilities
- Interaction frameworks
- Inventory abstractions
- Configuration systems
- Serialization helpers
- Rendering utilities
- Networking abstractions
- Recipe infrastructure
- Fluid handling
- Mathematical and general-purpose utilities

Replace these with native Minecraft or Forge systems wherever possible.

Implement narrowly scoped internal abstractions for functionality that has no suitable native equivalent.

Preserve physical interaction behavior, interaction bounds, quantity indicators, visual feedback, and configuration options associated with the original framework.

Do not copy third-party implementation code without confirming licensing compatibility.

### 5.2 Dropt replacement

Eliminate Dropt as a mandatory dependency.

Perform a complete audit of every Dropt rule used or generated by Pyrotech.

Preserve all associated functionality through a combination of:

- Vanilla loot tables
- Forge Global Loot Modifiers
- Custom loot conditions
- Custom loot functions
- Item and block tags
- Forge events
- Datapack-defined interaction rules
- Configurable progression restrictions

The replacement must preserve, where present in the original:

- Tool-dependent drops
- Harvest-tier-dependent drops
- Incremental harvesting
- Randomized quantities
- Weighted drops
- Conditional replacement drops
- Silk Touch behavior
- Fortune behavior
- Explosion-related drop modifications
- Block state conditions
- Player and entity conditions
- Tool damage and consumption
- Custom drop restrictions
- Configurable block exclusions
- Modded block compatibility

Distinguish ordinary loot generation from behaviors requiring event handling, block replacement, or persistent state.

Do not assume every Dropt feature can be represented by an ordinary vanilla loot table.

Provide documented, data-driven equivalents for all Pyrotech-relevant Dropt functionality.

## 6. Ore Dictionary to modern tag migration

Replace all legacy Forge Ore Dictionary functionality with modern Minecraft and Forge tags.

Audit every original:

- Ore Dictionary registration
- Ore Dictionary lookup
- Wildcard metadata usage
- Ore Dictionary-based recipe
- Generated compatibility entry
- Custom compatibility entry
- Material detection mechanism

Use established Minecraft and Forge 1.20.1 tag conventions wherever applicable.

Examples include:

- `minecraft:logs`
- `minecraft:planks`
- `minecraft:leaves`
- `forge:ores`
- `forge:ingots`
- `forge:nuggets`
- `forge:dusts`
- `forge:storage_blocks`
- Material-specific Forge tags

Verify actual conventions against the target Forge version and relevant mods rather than assuming tag names exist.

Create Pyrotech-specific tags for specialized behavior that cannot be represented by shared conventions.

Examples of possible specialized tags:

- `pyrotech:campfire_fuels`
- `pyrotech:chopping_tools`
- `pyrotech:hammering_tools`
- `pyrotech:igniters`
- `pyrotech:drying_rack_inputs`
- `pyrotech:bloomery_fuels`
- `pyrotech:carbonizable_materials`
- `pyrotech:mulch_materials`
- `pyrotech:heat_resistant_materials`

These names are illustrative. Establish the final naming scheme after the source audit.

Tags must support third-party materials without requiring hardcoded registry IDs or Java modifications.

Do not use tags as substitutes for properties they cannot express. Quantities, durations, temperatures, tool damage, output chances, and other behavioral properties belong in recipes or appropriate custom data definitions.

Produce an Ore Dictionary migration reference mapping every legacy entry to its modern equivalent.

## 7. Datapack-first architecture

Datapacks must be the primary method of defining and customizing gameplay content.

Use native Minecraft data systems wherever possible.

Use custom data reload listeners only for systems that cannot reasonably be represented by standard recipes, tags, loot tables, advancements, or world generation definitions.

### 7.1 Required data-driven systems

Make the following systems data-driven wherever technically appropriate:

- All custom machine recipes
- Worktable recipes
- Anvil recipes
- Chopping recipes
- Drying recipes
- Soaking recipes
- Kiln recipes
- Combustion recipes
- Carbonization recipes
- Bloomery recipes
- Wither Forge recipes
- Fuel definitions
- Fuel modifiers
- Slag definitions
- Metallurgical material definitions
- Wood compatibility
- Tool compatibility
- Ignition behavior
- Mulching behavior
- Mechanical device properties
- Cog definitions
- Food roasting
- Block drop behavior
- Harvest progression
- Recipe inheritance
- Device interaction restrictions
- Heat source definitions
- Environmental modifiers
- World generation

This list is not exhaustive. Expand it according to the source audit.

### 7.2 Recipe architecture

Use modern `Recipe`, `RecipeType`, `RecipeSerializer`, `Ingredient`, and `RecipeManager` infrastructure.

Every original custom recipe type must have a documented modern equivalent.

Support all original recipe properties, including those involving:

- Multiple ingredients
- Item tags
- Fluid ingredients
- Quantities
- Multiple outputs
- Probabilistic outputs
- Processing duration
- Tool requirements
- Tool damage
- Fuel consumption
- Temperature requirements
- Airflow requirements
- Byproducts
- Environmental conditions
- Progression requirements

Only introduce new properties where justified by original behavior or explicitly approved modernization requirements.

Ensure custom recipes can be:

- Added through datapacks
- Replaced by recipe ID
- Removed through supported scripting integrations
- Modified through CraftTweaker
- Modified through KubeJS
- Displayed correctly in JEI
- Referenced by the guidebook where appropriate

Provide meaningful validation errors identifying the file, recipe ID, field, and invalid value.

### 7.3 Custom data registries

Where ordinary recipes and tags are insufficient, create documented data registries for specialized definitions.

Potential examples include:

- Metallurgical materials
- Slag families
- Wood families
- Device fuels
- Fuel modifiers
- Tool behavior
- Environmental processing modifiers
- Heat sources
- Interaction rules
- Recipe inheritance rules

Use namespaced resource locations for all data entries.

Support deterministic resource priority and replacement semantics.

Provide an explicit disabling or removal mechanism for custom data types where normal datapack replacement is insufficient.

Avoid automatically rewriting user-authored datapacks.

### 7.4 Reloading and synchronization

Support `/reload` for data that can safely be reloaded.

Ensure:

- Recipe caches are invalidated correctly.
- Tags are refreshed correctly.
- Custom data registries are rebuilt deterministically.
- Recipe inheritance is recalculated.
- Removed entries do not remain in memory.
- Relevant server data is synchronized to clients.
- Active machine processes handle changed or removed recipes safely.
- Reloading does not duplicate items or destroy inventories.

Clearly document which settings require a world restart or full game restart.

Do not falsely advertise runtime reload support for registry objects that cannot be safely registered after startup.

### 7.5 Datapack examples and documentation

Provide working example datapacks demonstrating:

- Adding a new drying recipe
- Adding a custom worktable recipe
- Adding a new bloomery-compatible metal
- Adding a custom slag definition
- Adding a modded wood family
- Adding a new fuel
- Changing harvesting behavior
- Replacing a default recipe
- Disabling a default compatibility rule
- Adding a custom tool
- Changing environmental processing behavior

Provide schemas, field descriptions, default values, validation rules, and examples for every custom data format.

## 8. Configuration parity

Preserve every meaningful original configuration option.

Do not remove configuration options merely because a subsystem has been rewritten.

Classify every original configuration entry as:

- Forge common configuration
- Forge server configuration
- Forge client configuration
- Datapack definition
- Tag membership
- Recipe property
- Loot table or loot modifier
- World generation setting
- Compatibility configuration
- Obsolete implementation-specific setting

An obsolete setting may only be removed when its original purpose no longer applies or is fully replaced by another documented mechanism.

Produce a complete legacy-to-modern configuration mapping.

Preserve configurable behavior related to:

- Module enablement
- Recipe durations
- Processing speeds
- Fuel consumption
- Fuel capacity
- Storage capacity
- Fluid capacity
- Tool durability
- Tool effectiveness
- Harvest progression
- Light levels
- Fire behavior
- Device interaction
- World generation
- Explosion behavior
- Environmental effects
- Mechanical devices
- Airflow
- Compatibility
- Recipe inheritance
- Client rendering
- Interaction indicators
- Quality-of-life features

Maintain original defaults wherever feasible.

Where module disabling cannot safely unregister modern registry objects, provide an equivalent mechanism that disables their gameplay availability, recipes, generation, and functionality without destabilizing registries.

Provide migration documentation and, where practical, a standalone conversion utility for legacy configuration files.

## 9. Gameplay feature parity

Preserve every original gameplay subsystem.

The initial checklist includes, but is not limited to:

### Primitive survival

- Primitive resource collection
- Surface rocks and other generated resources
- Incremental harvesting
- Primitive tool progression
- Flint, bone, crude and obsidian tools
- Primitive lighting
- Ignition tools
- Campfires
- Food roasting
- Chopping blocks

### Primitive processing

- Drying racks
- Soaking pots
- Pit kilns
- Pit burning
- Carbonization
- Compacting bins
- Mulching
- Mulched farmland
- Worktables
- Anvils

### Storage and fluids

- Crates
- Shelves
- Stashes
- Wood racks
- Rock bags
- Primitive buckets
- Stone tanks
- Refractory tanks
- Faucets
- Fluid transfer interactions

### Combustion and metallurgy

- Stone machines
- Refractory machines
- Bellows
- Airflow mechanics
- Bloomery
- Wither Forge
- Slag
- Fuel modifiers
- Metallurgical processing
- Bloom processing
- Hammering and related interactions

### Mechanical systems

- Mechanical hoppers
- Mechanical compactors
- Mechanical mulchers
- Mechanical bellows
- Cogs
- Mechanical processing behavior

### Supporting systems

- Advancements
- Sounds
- Particles
- Animations
- Models
- Tooltips
- Guidebook
- Commands
- Public APIs
- Compatibility modules

Expand this checklist from the actual source inventory.

Preserve the original physical interaction experience. Do not replace in-world processing with conventional machine GUIs.

Preserve item placement, visible inventories, tool interactions, processing animations, feedback, and device-specific rendering.

## 10. Material compatibility and recipe inheritance

The original mod's automatic compatibility systems are essential to its usefulness in modpacks.

Audit and preserve:

- Automatic ore detection
- Automatic wood detection
- Custom ore compatibility definitions
- Custom wood compatibility definitions
- Slag generation
- Material-specific fuel modifiers
- Recipe inheritance
- Recipe exclusions
- Explicit recipe overrides
- Tool registration
- Cog registration

Use tags and datapack-defined material registries instead of legacy Ore Dictionary discovery.

Avoid relying solely on registry name string matching.

### 10.1 Metallurgical compatibility

Allow modpack authors to define new metals without modifying Java source.

Support configurable relationships between:

- Ores
- Raw ores
- Dusts
- Crushed materials
- Ingots
- Nuggets
- Storage blocks
- Blooms
- Slag
- Processing temperatures
- Fuel requirements
- Processing durations
- Output quantities

Account for the introduction of raw ore items in modern Minecraft.

Do not assume every modded metal has every possible processing form.

Prevent duplicate recipe generation and ambiguous outputs when multiple mods provide equivalent materials.

Where original systems dynamically registered material-specific items or blocks, distinguish between startup-time registration and reloadable gameplay data. Design an appropriate representation without falsely promising runtime registry creation.

### 10.2 Recipe inheritance

Preserve the original ability to derive Pyrotech recipes from other recipe systems.

Audit all original inheritance sources, rules, exclusions, and override mechanisms.

The modern implementation must support deterministic inheritance, explicit exclusions, duplicate prevention, and compatibility with scripted recipe changes.

Derived recipes must be visible to JEI and other supported recipe consumers.

Document the ordering between datapack loading, scripted recipe modification, inheritance generation, and final recipe synchronization.

Prevent circular inheritance and unintended processing loops.

## 11. CraftTweaker and KubeJS integration

Both CraftTweaker and KubeJS must be first-class optional integrations.

Do not treat generic JSON insertion as sufficient for complete scripting support.

### 11.1 CraftTweaker

Port all original Pyrotech ZenScript functionality to the modern CraftTweaker API.

Audit every original:

- Recipe manager
- Recipe builder
- Recipe removal method
- Fuel registration method
- Fuel modifier
- Whitelist and blacklist method
- Device restriction method
- Material compatibility method
- Tool registration method
- Recipe inheritance method

Provide modern equivalents wherever applicable.

Support recipe addition, removal, replacement, filtering, and inspection.

Provide typed builders or equivalent scripting interfaces for complex recipe types.

Document migration from original MineTweaker/CraftTweaker-era scripts to modern ZenScript.

Legacy 1.12.2 scripts do not need to execute unchanged, but their meaningful functionality must remain available.

### 11.2 KubeJS

Implement dedicated KubeJS integration using the actual API available for Minecraft 1.20.1.

Provide:

- Custom recipe schemas or builders
- Recipe addition and removal
- Recipe replacement
- Recipe filtering
- Tag modification
- Custom material definitions
- Fuel registration and modification
- Recipe inheritance control
- Tool compatibility
- Device behavior customization
- Appropriate startup and server-side extension points

Ensure complex recipes are convenient to author without manually constructing large JSON objects.

Provide examples for every custom recipe type.

### 11.3 Shared implementation

Datapacks, CraftTweaker, and KubeJS must use the same underlying recipe serializers, data registries, validation rules, and gameplay logic.

Do not create three independent recipe systems.

Ensure that scripted modifications are reflected in:

- Actual device processing
- JEI
- Server synchronization
- Recipe inheritance
- Debug commands
- Relevant documentation displays

Verify the actual lifecycle of both scripting mods.

Document deterministic behavior when CraftTweaker and KubeJS are installed together, including conflicting modifications.

## 12. Out-of-the-box mod compatibility

Implement meaningful compatibility with the following Minecraft 1.20.1 Forge mods.

Compatibility must activate automatically when the relevant mod is installed.

Users should not need to write CraftTweaker scripts, KubeJS scripts, or custom datapacks to obtain basic integration.

All integrations must remain configurable and overridable by modpack authors.

Before implementing each integration:

1. Obtain the relevant source code or development artifacts.
2. Pin the exact compatible version.
3. Inspect its public API.
4. Inspect its tags, recipes, capabilities and configuration systems.
5. Determine appropriate integration points.
6. Implement the least invasive reliable solution.
7. Test with the actual mod installed.

Do not invent APIs or assume that older API versions remain valid.

### 12.1 Serene Seasons

Implement appropriate seasonal compatibility for Pyrotech's agricultural and environmental processing systems.

Investigate and support:

- Mulched farmland
- Crop growth
- Seasonal fertility
- Greenhouse behavior
- Seasonal drying modifiers
- Seasonal temperature effects where supported
- Appropriate crop and farmland classification

Preserve Serene Seasons' intended restrictions.

Pyrotech farmland must not unintentionally bypass seasonal growth requirements.

Any new seasonal processing modifiers must be configurable.

### 12.2 Tough As Nails

Implement integration for temperature and thirst mechanics.

Investigate:

- Campfires as heat sources
- Lit combustion machines
- Kilns
- Bloomeries
- Wither Forges
- Torches
- Refractory machines
- Primitive fluid containers
- Water collection
- Water consumption
- Water purification
- Heat exposure during processing

Preserve the original Pyrotech temperature compatibility where applicable.

Use the target mod's actual supported temperature and thirst systems.

### 12.3 Legendary Survival Overhaul

Reference repository:
https://github.com/Alex-Hashtag/LegendarySurvivalOverhaul/tree/1.20.1

Investigate and implement integration with its relevant:

- Temperature mechanics
- Thirst mechanics
- Hydration
- Water quality
- Heat sources
- Food and drink systems
- Environmental survival mechanics

Ensure Pyrotech's primitive survival progression works naturally with Legendary Survival Overhaul.

Support primitive containers and water processing without allowing unintended survival-mechanic bypasses.

### 12.4 Thirst Was Taken

Implement appropriate compatibility for:

- Primitive water containers
- Fluid storage
- Drinking interactions
- Water quality
- Water purification
- Water collection
- Soaking and boiling systems where applicable

Preserve water quality information when transferring fluids where supported by the relevant APIs.

Prevent primitive containers or tanks from unintentionally converting unsafe water into safe water.

### 12.5 Cold Sweat

Implement compatibility for Pyrotech heat-producing devices.

Investigate:

- Campfires
- Torches
- Active kilns
- Stone combustion machines
- Refractory combustion machines
- Bloomeries
- Wither Forges
- Other relevant heat sources

Temperature effects should reflect the actual operational state of the device.

Unlit or inactive machines should not generate inappropriate heat.

Where supported, account for:

- Heat intensity
- Effective range
- Fuel state
- Processing state
- Environmental temperature

Prefer Cold Sweat's supported configuration, datapack, or API mechanisms.

### 12.6 Multiple survival mod coexistence

Do not assume only one survival mod will be installed.

Design integrations so that Pyrotech can coexist with combinations such as:

- Serene Seasons and Cold Sweat
- Serene Seasons and Tough As Nails
- Serene Seasons and Legendary Survival Overhaul
- Cold Sweat and Thirst Was Taken

Identify combinations where third-party survival systems are inherently incompatible.

Prevent Pyrotech itself from applying the same hydration or temperature effect multiple times to the same system.

Provide per-integration controls and document known upstream incompatibilities.

### 12.7 Create

Implement native interoperability with Create without replacing Pyrotech's primitive identity.

Investigate:

- Item transport
- Funnels
- Chutes
- Belts
- Mechanical arms
- Deployers
- Fluid pipes
- Fluid tanks
- Pumps
- Mechanical processing
- Rotational power
- Ponder documentation

Ensure Pyrotech inventories and fluid storage expose appropriate Forge capabilities.

Evaluate integration between Create's mechanical power system and Pyrotech's mechanical devices, including:

- Mechanical bellows
- Mechanical compactors
- Mechanical mulchers
- Mechanical hoppers
- Other applicable devices

Where rotational power integration is appropriate, implement configurable stress requirements, speed limits, processing behavior, and progression restrictions.

Do not automatically allow Create to bypass Pyrotech's intended early-game progression.

Support configurable automation policies.

Where appropriate, investigate recipe interoperability with Create processing systems.

Any cross-mod recipe inheritance must be explicit, configurable, and protected against processing loops.

### 12.8 Farmer's Delight

Reference repository:
https://github.com/vectorwing/FarmersDelight/tree/1.20

Implement integration with:

- Food ingredients
- Crop tags
- Food roasting
- Drying recipes
- Chopping recipes
- Cutting board recipes
- Cooking recipes
- Knives and other compatible tools
- Straw and plant fibers
- Organic compost
- Rich soil
- Mulched farmland

Investigate bidirectional recipe compatibility where appropriate.

Farmer's Delight ingredients should be usable naturally in Pyrotech devices.

Evaluate whether appropriate cutting board recipes can be inherited by Pyrotech chopping blocks and whether appropriate Pyrotech recipes can be exposed through Farmer's Delight.

Do not blindly inherit all recipes.

Avoid:

- Recipe duplication
- Infinite processing loops
- Resource duplication
- Tool requirement bypasses
- Unintended progression shortcuts

Keep all compatibility recipes and inheritance rules configurable.

## 13. JEI, Jade, The One Probe and documentation integration

### 13.1 JEI

Implement complete JEI integration for every relevant Pyrotech recipe type.

Display:

- Inputs
- Outputs
- Fluid quantities
- Output probabilities
- Processing durations
- Required tools
- Tool damage
- Fuel requirements
- Heat requirements
- Airflow requirements
- Environmental conditions
- Byproducts
- Device catalysts

Preserve the original JEI functionality and expand it where modern APIs permit.

Ensure recipes added through datapacks, CraftTweaker, and KubeJS appear correctly.

Support appropriate recipe and usage lookups.

### 13.2 Jade

Implement Jade integration as the modern successor to HWYLA.

Expose appropriate information about:

- Processing progress
- Stored items
- Stored fluids
- Fuel
- Temperature
- Airflow
- Missing requirements
- Device state
- Mechanical operation

Preserve the informational behavior of the original Waila integration.

### 13.3 The One Probe

Preserve equivalent functionality through the modern TOP API.

Jade and TOP must remain independently optional.

### 13.4 Patchouli

Port the complete original Pyrotech guidebook, including:

- Categories
- Entries
- Images
- Recipe templates
- Advancements
- Progression explanations
- Device usage
- Localization

Update outdated instructions to reflect Minecraft 1.20.1.

Where practical, make recipe references resolve actual registered recipes rather than hardcoded ingredient lists.

Ensure the core mod functions without Patchouli if the guidebook can reasonably remain optional.

### 13.5 Ponder

Implement optional Ponder scenes using the appropriate API for the selected Create/Ponder version.

Use Ponder to explain physical interactions that are difficult to communicate through conventional recipe displays.

Prioritize:

- Chopping blocks
- Worktables
- Anvils
- Drying racks
- Soaking pots
- Pit kilns
- Carbonization
- Bellows
- Bloomeries
- Wither Forges
- Faucets
- Mechanical devices

Ponder must complement, not replace, the original guidebook.

## 14. Modern Forge architecture

Use appropriate modern equivalents for legacy Minecraft and Forge systems.

Include:

- DeferredRegister
- RegistryObject
- BlockEntity
- BlockEntityType
- ForgeConfigSpec
- RecipeManager
- Modern networking
- ItemStackHandler or appropriate item capability implementations
- IItemHandler
- IFluidHandler
- IFluidHandlerItem
- Modern block state properties
- VoxelShape
- Modern tool tiers
- Modern loot systems
- Configured features
- Placed features
- Biome modifiers
- Data generation
- Modern block entity renderers

Verify actual 1.20.1 API signatures.

Maintain clear logical-side separation.

Do not load client-only classes on dedicated servers.

Ensure block entities persist their complete operational state through saving and loading.

Handle:

- Chunk unloading
- World restarts
- Recipe reloads
- Block destruction
- Capability invalidation
- Inventory synchronization
- Multiplayer interaction
- Automation

Avoid unnecessary per-tick allocations and global registry scans.

Cache expensive lookups and invalidate them appropriately.

## 15. Public API and extensibility

Audit the original Pyrotech API and preserve equivalent extension points.

Provide documented APIs for appropriate:

- Recipe registration and inspection
- Tool compatibility
- Fuel compatibility
- Material definitions
- Airflow producers and consumers
- Mechanical devices
- Heat sources
- Device interactions
- Environmental modifiers
- Automation
- Item and fluid handling

Avoid exposing internal implementation classes unnecessarily.

Provide stable abstractions that third-party mods can integrate with without relying on reflection or mixins.

Datapacks and scripting APIs should remain the preferred mechanisms for ordinary modpack customization.

## 16. Compatibility architecture

Organize compatibility integrations into isolated modules or packages.

Suggested structure:

- `compat.crafttweaker`
- `compat.kubejs`
- `compat.jei`
- `compat.jade`
- `compat.top`
- `compat.patchouli`
- `compat.ponder`
- `compat.sereneseasons`
- `compat.toughasnails`
- `compat.legendarysurvivaloverhaul`
- `compat.thirstwastaken`
- `compat.coldsweat`
- `compat.create`
- `compat.farmersdelight`

Use actual mod IDs for dependency detection.

Ensure:

- Optional dependencies are not mandatory runtime requirements.
- Missing optional mods do not cause classloading failures.
- Compatibility resources are conditionally loaded.
- Missing third-party registry entries do not break datapack loading.
- Integrations can be disabled independently.
- Compatibility defaults can be overridden by modpack authors.
- Core Pyrotech functionality does not depend on compatibility modules.

Prefer public APIs, tags, capabilities, recipes and supported datapack mechanisms over invasive modifications.

## 17. Testing and quality assurance

Compilation alone does not constitute a successful port.

Implement automated tests and in-game verification where appropriate.

Use Forge GameTests for deterministic gameplay behavior where feasible.

### 17.1 Core testing

Test:

- Every registered block and item
- Every original gameplay mechanic
- Every custom recipe type
- Every physical interaction
- Every configuration subsystem
- Every custom data registry
- Every item and fluid capability
- Every device's persistence
- Every automation interface
- Every world generation feature

### 17.2 Data-driven testing

Verify:

- Datapack recipe addition
- Datapack recipe replacement
- Tag overrides
- Custom material definitions
- Custom fuel definitions
- Invalid data handling
- Datapack priority
- Reload behavior
- Recipe removal
- Scripted recipe changes
- Recipe inheritance
- Client synchronization

### 17.3 Compatibility testing

Test the following configurations:

- Pyrotech alone with Forge
- Pyrotech with each optional integration individually
- Pyrotech with CraftTweaker
- Pyrotech with KubeJS
- Pyrotech with both scripting mods
- Pyrotech with JEI
- Pyrotech with all supported information overlays
- Pyrotech with representative survival mod combinations
- Pyrotech with Create and Farmer's Delight
- Pyrotech with all mutually compatible integrations

Test both integrated and dedicated servers.

### 17.4 Exploit prevention

Explicitly investigate:

- Item duplication
- Fluid duplication
- Item loss
- Fluid loss
- Infinite fuel generation
- Infinite recipe inheritance
- Processing loops
- Tool damage bypasses
- Harvest progression bypasses
- Automation bypasses
- Water purification bypasses
- Chunk unloading exploits
- Recipe reload exploits
- Multiplayer synchronization issues
- Unbounded block updates
- Excessive ticking
- Invalid persistent state

Review relevant historical Pyrotech bug reports and ensure previously fixed issues are not reintroduced.

Record actual test results. Do not mark unexecuted tests as passed.

## 18. Development milestones

Organize the project into the following milestones.

### M0: Research and audit

- License review
- Original source acquisition
- Complete inventories
- Dependency migration matrix
- Feature parity matrix
- Configuration migration matrix
- Architecture proposal
- Risk assessment

### M1: Project foundation

- Forge 1.20.1 development environment
- Gradle configuration
- Registration infrastructure
- Configuration infrastructure
- Networking
- Data generation
- Shared utilities
- Client/server separation

### M2: Primitive survival

- Primitive tools
- Harvesting
- Dropt replacement
- Surface resources
- Primitive lighting
- Ignition
- Campfires
- Chopping blocks

### M3: Basic processing

- Drying racks
- Soaking pots
- Pit kilns
- Carbonization
- Compacting bins
- Mulching
- Worktables
- Anvils

### M4: Storage and fluids

- Primitive containers
- Storage devices
- Tanks
- Faucets
- Item capabilities
- Fluid capabilities

### M5: Advanced processing and metallurgy

- Stone machines
- Refractory machines
- Bellows
- Airflow
- Bloomery
- Wither Forge
- Slag
- Metallurgical compatibility

### M6: Mechanical systems

- Mechanical devices
- Cogs
- Automation
- Mechanical interaction systems

### M7: Data-driven extensibility

- Complete custom recipe architecture
- Material registries
- Fuel registries
- Recipe inheritance
- Custom data loaders
- Reloading
- Data validation
- Example datapacks

The foundational data architecture must be implemented before dependent gameplay systems. M7 represents completion and validation, not the first introduction of data-driven design.

### M8: Presentation and documentation

- Rendering parity
- Animations
- Sounds
- Particles
- Advancements
- JEI
- Jade
- TOP
- Patchouli

### M9: Scripting integrations

- CraftTweaker
- KubeJS
- Shared extension APIs
- Script examples
- Legacy migration documentation

### M10: Survival integrations

- Serene Seasons
- Tough As Nails
- Legendary Survival Overhaul
- Thirst Was Taken
- Cold Sweat

### M11: Technology and food integrations

- Create
- Farmer's Delight
- Ponder
- Cross-mod recipe compatibility

### M12: Final validation

- Feature parity audit
- Configuration parity audit
- Dependency audit
- Compatibility audit
- Performance testing
- Multiplayer testing
- Dedicated server testing
- Exploit testing
- Documentation completion
- Release packaging

Break large milestones into smaller independently verifiable tasks.

Do not proceed through milestones blindly if foundational architectural problems remain unresolved.

## 19. Persistent project documentation

Maintain persistent project documentation so that development can continue across multiple development sessions without losing context.

Create and maintain:

- `PROJECT_STATUS.md`
- `PORTING_ROADMAP.md`
- `ARCHITECTURE.md`
- `FEATURE_PARITY_MATRIX.md`
- `DEPENDENCY_AUDIT.md`
- `CONFIGURATION_MIGRATION.md`
- `ORE_DICTIONARY_MIGRATION.md`
- `DROPT_MIGRATION.md`
- `ATHENAEUM_MIGRATION.md`
- `RECIPE_ARCHITECTURE.md`
- `DATAPACK_REFERENCE.md`
- `API_REFERENCE.md`
- `CRAFTTWEAKER_REFERENCE.md`
- `KUBEJS_REFERENCE.md`
- `COMPATIBILITY_MATRIX.md`
- `TEST_MATRIX.md`
- `KNOWN_ISSUES.md`
- `DECISION_LOG.md`
- `CHANGELOG.md`
- `LICENSE_AUDIT.md`

Maintain machine-readable inventories in a dedicated audit directory.

Every completed task must update the relevant documentation.

Record:

- What was implemented
- Original source references
- New implementation locations
- Tests executed
- Test results
- Outstanding issues
- Architectural decisions
- Remaining work
- Deviations from original behavior

Do not repeatedly rescan the entire original codebase when the required information has already been captured in the inventories.

At the beginning of every new development session, read the persistent project documentation and resume from the last verified state.

## 20. Development workflow

For each implementation task:

1. Identify the original behavior.
2. Locate the original implementation.
3. Identify relevant dependencies.
4. Determine the modern equivalent.
5. Implement the functionality.
6. Add or update data definitions.
7. Compile.
8. Execute relevant tests.
9. Update the parity inventory.
10. Update documentation.
11. Commit the completed work when version control is available.

Use small, reviewable commits.

Do not overwrite the original source reference.

Do not introduce placeholder implementations merely to satisfy compilation.

Do not silently discard unsupported functionality.

If a feature cannot be implemented exactly, document:

- The original behavior
- The technical obstacle
- Possible alternatives
- The proposed replacement
- Gameplay implications
- Required approval

Continue independently on unrelated tasks while unresolved decisions are pending.

## 21. Definition of done

The port is complete only when:

- Every original feature has been accounted for.
- Every original configuration option has been accounted for.
- Every original dependency usage has been accounted for.
- Every original Ore Dictionary entry has been mapped.
- Every original Dropt rule has been replaced or explicitly accounted for.
- Every original recipe type has a functional modern equivalent.
- All applicable custom recipes can be added through datapacks.
- CraftTweaker and KubeJS integrations are functional.
- All requested optional mod integrations have been implemented and tested.
- JEI displays the actual registered recipes.
- The original physical interaction experience is preserved.
- Dedicated server and multiplayer functionality are verified.
- Data loading and reload behavior are verified.
- No undocumented feature omissions remain.
- All known deviations from original behavior are documented.
- Release artifacts can be built reproducibly.

A successful build is not sufficient evidence of feature parity.

## 22. Initial assignment

Begin with M0.

Do not immediately start rewriting gameplay classes.

First:

1. Acquire and pin the original Pyrotech source.
2. Review licensing and redistribution requirements.
3. Inspect the complete source tree and dependency declarations.
4. Generate all required inventories.
5. Identify every Athenaeum and Dropt dependency usage.
6. Identify every Ore Dictionary registration and lookup.
7. Inventory all configuration options.
8. Inventory all recipe types and recipe properties.
9. Inventory all original compatibility features.
10. Identify the appropriate modern Forge replacements.
11. Research the actual APIs of all requested integration mods.
12. Produce the feature parity and migration matrices.
13. Produce the architecture proposal.
14. Produce the detailed implementation roadmap.

Present a summary containing:

- Original codebase statistics
- Number of registered objects
- Number of gameplay subsystems
- Number of configuration options
- Number of recipe types
- Number of dependency usages
- Number of Ore Dictionary mappings
- Number of Dropt rules
- Number of compatibility features
- Major technical risks
- Proposed architecture
- Estimated implementation complexity by milestone
- Decisions requiring approval

Once M0 is complete, proceed with implementation according to the approved roadmap.

The governing principle of this project is:

**Preserve the capabilities of the original Pyrotech while modernizing the infrastructure that provides them. Modpack authors should have at least the same degree of control as they had in Minecraft 1.12.2, preferably with fewer mandatory dependencies and more accessible customization mechanisms.**
