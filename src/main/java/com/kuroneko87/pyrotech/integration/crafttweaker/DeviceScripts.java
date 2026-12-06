/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.CraftTweakerAPI;
import com.kuroneko87.athenaeum.integration.crafttweaker.ScriptAction;
import com.kuroneko87.athenaeum.integration.crafttweaker.ZenStageRequirement;
import com.kuroneko87.athenaeum.integration.crafttweaker.ZenStageRequirements;
import com.kuroneko87.pyrotech.data.BiomeSpeeds;
import net.minecraft.resources.ResourceLocation;

/** The device methods every 1.12 device class shares: {@code setGameStages}, {@code setBiomeSpeed}. */
final class DeviceScripts {

  /** 1.12 {@code setGameStages}: a script override of the device's stage requirement (D-07). */
  static void setGameStages(ResourceLocation device, ZenStageRequirement stages, String className) {

    ZenStageRequirements.set(device, stages, "CraftTweaker " + className + ".setGameStages");
  }

  /** 1.12 {@code setBiomeSpeed}: a script override of the device's biome speed table ({@link BiomeSpeeds}). */
  static void setBiomeSpeed(ResourceLocation device, float speed, String[] biomes, String className) {

    for (String biome : biomes) {
      ResourceLocation id = new ResourceLocation(biome);
      CraftTweakerAPI.apply(new ScriptAction("Setting " + device + " base speed in " + id + " to " + speed,
          () -> BiomeSpeeds.setScript(device, id, speed, "CraftTweaker " + className + ".setBiomeSpeed")));
    }
  }

  private DeviceScripts() {
  }
}
