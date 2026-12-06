/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Per-world gameplay tunables ({@code serverconfig/pyrotech-server.toml}, synced to clients), CONFIGURATION_MIGRATION
 * rule 5. Keys keep the 1.12 names so the legacy converter can map them 1:1; defaults are the 1.12 initializers.
 *
 * <p>Sections are added as devices are ported. Present: core fuel values for the drying-rack materials, crude drying
 * rack.
 */
public final class PyrotechServerConfig {

  public static final ForgeConfigSpec SPEC;

  // --- core.FUEL (only the entries whose items exist so far)
  public static final ForgeConfigSpec.IntValue STRAW_BURN_TIME_TICKS;
  public static final ForgeConfigSpec.IntValue DRIED_PLANT_FIBERS;

  // --- tech.basic.CRUDE_DRYING_RACK
  public static final ForgeConfigSpec.DoubleValue CRUDE_DRYING_RACK_SPEED_MODIFIER;
  public static final ForgeConfigSpec.DoubleValue CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER;
  public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CRUDE_DRYING_RACK_BIOME_SPEEDS;
  public static final DryingRackModifiers CRUDE_DRYING_RACK_MODIFIERS;

  // --- tech.basic.DRYING_RACK (INHERIT_CRUDE_DRYING_RACK_RECIPES is in PyrotechCommonConfig: read at data load, D-37)
  public static final ForgeConfigSpec.DoubleValue DRYING_RACK_SPEED_MODIFIER;
  public static final ForgeConfigSpec.DoubleValue DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER;
  public static final ForgeConfigSpec.DoubleValue DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER;
  public static final ForgeConfigSpec.BooleanValue DRYING_RACK_USE_AS_LADDER;
  public static final ForgeConfigSpec.DoubleValue DRYING_RACK_CLIMB_SPEED;
  public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DRYING_RACK_BIOME_SPEEDS;
  public static final DryingRackModifiers DRYING_RACK_MODIFIERS;

  /**
   * The 1.12 {@code DryingRackConditionalModifiers} block (one instance per rack type).
   */
  public static final class DryingRackModifiers {

    public final ForgeConfigSpec.DoubleValue DIRECT_RAIN;
    public final ForgeConfigSpec.DoubleValue INDIRECT_RAIN;
    public final ForgeConfigSpec.DoubleValue NETHER;
    public final ForgeConfigSpec.DoubleValue BASE_DERIVED;
    public final ForgeConfigSpec.DoubleValue DERIVED_HOT;
    public final ForgeConfigSpec.DoubleValue DERIVED_DRY;
    public final ForgeConfigSpec.DoubleValue DERIVED_COLD;
    public final ForgeConfigSpec.DoubleValue DERIVED_WET;
    public final ForgeConfigSpec.IntValue FIRE_SOURCE_BONUS_RANGE;
    public final ForgeConfigSpec.DoubleValue FIRE_SOURCE_BONUS;
    public final ForgeConfigSpec.DoubleValue DAYTIME;

    DryingRackModifiers(ForgeConfigSpec.Builder b) {

      b.push("CONDITIONAL_MODIFIERS");
      this.DIRECT_RAIN = b.comment("The base speed if the device is being directly rained on.", "Default: -1")
          .defineInRange("DIRECT_RAIN", -1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.INDIRECT_RAIN = b.comment("The base speed if the it is raining, but not directly on the device, or", "the biome has high humidity.", "Default: 0.25")
          .defineInRange("INDIRECT_RAIN", 0.25, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.NETHER = b.comment("The base speed if the device is in the Nether.", "Default: 2")
          .defineInRange("NETHER", 2.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.BASE_DERIVED = b.comment("The base derived speed.", "Default: 1")
          .defineInRange("BASE_DERIVED", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.DERIVED_HOT = b.comment("Added to the base derived speed if the biome is hot (biome tag #forge:is_hot).", "Default: 0.2")
          .defineInRange("DERIVED_HOT", 0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.DERIVED_DRY = b.comment("Added to the base derived speed if the biome is dry (biome tag #forge:is_dry).", "Default: 0.2")
          .defineInRange("DERIVED_DRY", 0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.DERIVED_COLD = b.comment("Added to the base derived speed if the biome is cold (biome tag #forge:is_cold).", "Default: -0.2")
          .defineInRange("DERIVED_COLD", -0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.DERIVED_WET = b.comment("Added to the base derived speed if the biome is wet (biome tag #forge:is_wet).", "Default: -0.2")
          .defineInRange("DERIVED_WET", -0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.FIRE_SOURCE_BONUS_RANGE = b.comment("The device will gain a bonus for each fire source within this range.",
              "Fire sources are the blocks in #pyrotech:drying_rack_fire_sources (default: #minecraft:fire).", "Default: 2")
          .defineInRange("FIRE_SOURCE_BONUS_RANGE", 2, 0, 16);
      this.FIRE_SOURCE_BONUS = b.comment("Added to the base derived speed for each fire source block in range.", "Default: 0.2")
          .defineInRange("FIRE_SOURCE_BONUS", 0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.DAYTIME = b.comment("Added to the base derived speed if it isn't raining, the device has a",
              "direct line of sight to the sky, and it's daytime.", "Default: 0.2")
          .defineInRange("DAYTIME", 0.2, -Double.MAX_VALUE, Double.MAX_VALUE);
      b.pop();
    }
  }

  static {
    ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

    b.push("core").push("FUEL");
    STRAW_BURN_TIME_TICKS = b.comment("Straw burn time in ticks.", "A burn time of 200 ticks will smelt one item in the vanilla furnace.", "Default: 50")
        .defineInRange("STRAW_BURN_TIME_TICKS", 50, 0, Integer.MAX_VALUE);
    DRIED_PLANT_FIBERS = b.comment("Dried plant fibers burn time in ticks.", "A burn time of 200 ticks will smelt one item in the vanilla furnace.", "Default: 15")
        .defineInRange("DRIED_PLANT_FIBERS", 15, 0, Integer.MAX_VALUE);
    b.pop().pop();

    b.push("tech_basic").push("CRUDE_DRYING_RACK");
    CRUDE_DRYING_RACK_SPEED_MODIFIER = b.comment("speed = speed * SPEED_MODIFIER", "Default: 1.0")
        .defineInRange("SPEED_MODIFIER", 1.0, 0.0, Double.MAX_VALUE); // 1.12 @RangeDouble default min is Double.MIN_VALUE (> 0)
    CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER = b.comment("Multiplicative modifier applied to every recipe in this device.",
            "recipeDurationTicks = recipeDurationTicks * BASE_RECIPE_DURATION_MODIFIER", "Default: 1")
        .defineInRange("BASE_RECIPE_DURATION_MODIFIER", 1.0, 0.0, Double.MAX_VALUE);
    CRUDE_DRYING_RACK_BIOME_SPEEDS = b.comment("Explicit base speed per biome, replacing the derived speed in that biome.",
            "Format: \"<biome id>=<speed>\", e.g. \"minecraft:desert=1.5\". Replaces the 1.12 CraftTweaker-only biome speed map.",
            "Default: []")
        .defineListAllowEmpty(List.of("BIOME_SPEEDS"), List::of, PyrotechServerConfig::isBiomeSpeed);
    CRUDE_DRYING_RACK_MODIFIERS = new DryingRackModifiers(b);
    b.pop();

    b.push("DRYING_RACK");
    DRYING_RACK_SPEED_MODIFIER = b.comment("speed = speed * SPEED_MODIFIER", "Default: 1.35")
        .defineInRange("SPEED_MODIFIER", 1.35, 0.0, Double.MAX_VALUE);
    DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER = b.comment("Multiplicative modifier applied to the duration of all inherited recipes.",
            "(The switch INHERIT_CRUDE_DRYING_RACK_RECIPES is in pyrotech-common.toml.)", "Default: 1.0")
        .defineInRange("INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER", 1.0, 0.0, Double.MAX_VALUE);
    DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER = b.comment("Multiplicative modifier applied to every recipe in this device.",
            "recipeDurationTicks = recipeDurationTicks * BASE_RECIPE_DURATION_MODIFIER", "Default: 1")
        .defineInRange("BASE_RECIPE_DURATION_MODIFIER", 1.0, 0.0, Double.MAX_VALUE);
    DRYING_RACK_USE_AS_LADDER = b.comment("Set to true to allow the player to climb the sides of drying racks.", "Default: true")
        .define("USE_AS_LADDER", true);
    DRYING_RACK_CLIMB_SPEED = b.comment("Set the up / down movement speed for climbing.", "Default: 0.1")
        .defineInRange("CLIMB_SPEED", 0.1, 0.0, Double.MAX_VALUE);
    DRYING_RACK_BIOME_SPEEDS = b.comment("Explicit base speed per biome, replacing the derived speed in that biome.",
            "Format: \"<biome id>=<speed>\", e.g. \"minecraft:desert=1.5\". Replaces the 1.12 CraftTweaker-only biome speed map.",
            "Default: []")
        .defineListAllowEmpty(List.of("BIOME_SPEEDS"), List::of, PyrotechServerConfig::isBiomeSpeed);
    DRYING_RACK_MODIFIERS = new DryingRackModifiers(b);
    b.pop().pop();

    SPEC = b.build();
  }

  static boolean isBiomeSpeed(Object value) {

    if (!(value instanceof String entry)) {
      return false;
    }
    int split = entry.lastIndexOf('=');

    if (split <= 0 || net.minecraft.resources.ResourceLocation.tryParse(entry.substring(0, split).trim()) == null) {
      return false;
    }
    try {
      Double.parseDouble(entry.substring(split + 1).trim());
      return true;
    } catch (NumberFormatException e) {
      return false;
    }
  }

  private PyrotechServerConfig() {
  }
}
