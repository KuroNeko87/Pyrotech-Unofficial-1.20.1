/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Options read while recipes load ({@code config/pyrotech-common.toml}), D-37. The first data load of a world happens
 * before Forge loads SERVER configs, so anything the recipe pipeline reads at load time lives here; keys keep the 1.12
 * names and sections (CONFIGURATION_MIGRATION rule 8). Changes apply on the next data load ({@code /reload}).
 */
public final class PyrotechCommonConfig {

  public static final ForgeConfigSpec SPEC;

  // --- tech.basic.DRYING_RACK
  public static final ForgeConfigSpec.BooleanValue DRYING_RACK_INHERIT_CRUDE_DRYING_RACK_RECIPES;

  static {
    ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

    b.push("tech_basic").push("DRYING_RACK");
    DRYING_RACK_INHERIT_CRUDE_DRYING_RACK_RECIPES = b.comment("If true, all the crude drying rack recipes will also be available in this device.",
            "Further switches per world: data/<ns>/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json (\"enabled\", \"exclude\")",
            "and the recipe field \"inherit\": false. Applies on the next data load (/reload).", "Default: true")
        .define("INHERIT_CRUDE_DRYING_RACK_RECIPES", true);
    b.pop().pop();

    SPEC = b.build();
  }

  private PyrotechCommonConfig() {
  }
}
