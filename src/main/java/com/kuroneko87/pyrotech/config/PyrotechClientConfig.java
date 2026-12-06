/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client options, {@code config/pyrotech-client.toml} (D-32). Read on the client only; nothing here affects gameplay.
 * 1.12 {@code ModuleCoreConfig.CLIENT}; more options join as their devices arrive.
 */
public final class PyrotechClientConfig {

  public static final ForgeConfigSpec SPEC;
  private static final ForgeConfigSpec.BooleanValue SHOW_RECIPE_PROGRESSION_PARTICLES;

  static {
    ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
    builder.push("core");
    SHOW_RECIPE_PROGRESSION_PARTICLES = builder
        .comment("Show green particles on devices while a recipe is progressing (1.12 SHOW_RECIPE_PROGRESSION_PARTICLES).", "Default: true")
        .define("show_recipe_progression_particles", true);
    builder.pop();
    SPEC = builder.build();
  }

  /** @return the option, or its default before the client config has loaded */
  public static boolean showRecipeProgressionParticles() {

    try {
      return SHOW_RECIPE_PROGRESSION_PARTICLES.get();

    } catch (IllegalStateException notLoaded) {
      return true;
    }
  }

  private PyrotechClientConfig() {
  }
}
