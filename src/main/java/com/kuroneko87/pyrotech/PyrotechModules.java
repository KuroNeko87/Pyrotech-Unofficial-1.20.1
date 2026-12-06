/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech;

import com.kuroneko87.athenaeum.api.module.ModuleSpec;
import com.kuroneko87.athenaeum.api.module.ModuleManager;

/**
 * Pyrotech's module toggles, backed by Athenaeum's {@link ModuleManager}.
 *
 * <p>Ids follow the 1.12 {@code modules.cfg} entries without the {@code module.} prefix
 * (docs/CONFIGURATION_MIGRATION.md). As in 1.12, modules have no hard dependencies on each other:
 * cross-module content checks {@link #isEnabled(String)} at the point of use. Per D-04, disabling a
 * module hides its content and switches off its recipes, loot, worldgen and behaviour; registry
 * objects stay registered so worlds and scripts never see missing ids.
 */
public final class PyrotechModules {

  public static final String BUCKET = "bucket";
  public static final String HUNTING = "hunting";
  public static final String IGNITION = "ignition";
  public static final String STORAGE = "storage";
  public static final String TECH_BASIC = "tech.basic";
  public static final String TECH_BLOOMERY = "tech.bloomery";
  public static final String TECH_MACHINE = "tech.machine";
  public static final String TECH_REFRACTORY = "tech.refractory";
  public static final String TOOL = "tool";
  public static final String WORLD_GEN = "world_gen";
  /** Replaces 1.12 {@code plugin.dropt}: Pyrotech's own loot tables and global loot modifiers (docs/DROPT_MIGRATION.md). */
  public static final String DROPS = "drops";
  public static final String PATCHOULI = "plugin.patchouli";

  public static final ModuleManager MANAGER = ModuleManager.create(Pyrotech.MOD_ID)
      .add(ModuleSpec.of(BUCKET).describedAs("Durable wood, clay and stone buckets"))
      .add(ModuleSpec.of(HUNTING).describedAs("Hunting knives, hides, carcasses and butchery"))
      .add(ModuleSpec.of(IGNITION).describedAs("Bow drill, flint and steel alternatives and other early fire starters"))
      .add(ModuleSpec.of(STORAGE).describedAs("Crates, shelves, stashes, tanks and faucets"))
      .add(ModuleSpec.of(TECH_BASIC).describedAs("Primitive devices: campfire, drying racks, chopping block, kiln pit, soaking pot, ..."))
      .add(ModuleSpec.of(TECH_BLOOMERY).describedAs("Bloomery, wither forge, blooms and slag"))
      .add(ModuleSpec.of(TECH_MACHINE).describedAs("Stone and brick machines: kiln, sawmill, oven, crucible, compacting bin"))
      .add(ModuleSpec.of(TECH_REFRACTORY).describedAs("Refractory brick, active pile and tar collection"))
      .add(ModuleSpec.of(TOOL).describedAs("Crude, bone, flint and obsidian tools"))
      .add(ModuleSpec.of(WORLD_GEN).describedAs("Rocks, ores and dense clay in world generation"))
      .add(ModuleSpec.of(DROPS).describedAs("Pyrotech block drop overrides (replaces the 1.12 Dropt plugin)"))
      .add(ModuleSpec.of(PATCHOULI).describedAs("Guide book (only active when Patchouli is installed)"));

  /**
   * GameTest-only overrides (package-private, set from the gametest source set). Production code never sets them.
   */
  static final java.util.Map<String, Boolean> TEST_OVERRIDES = new java.util.concurrent.ConcurrentHashMap<>();

  public static boolean isEnabled(String moduleId) {

    Boolean override = TEST_OVERRIDES.get(moduleId);
    return override != null ? override : MANAGER.isEnabled(moduleId);
  }

  private PyrotechModules() {
  }
}
