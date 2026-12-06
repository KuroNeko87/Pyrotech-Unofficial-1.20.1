/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.Set;
import java.util.SortedMap;

/**
 * What JEI must show in one phase of the JEI client check (no JEI types: {@link JeiClientDriver} builds it).
 *
 * @param phase    name for the report
 * @param moduleOn whether module {@code tech.basic} is on (off: no categories, catalysts or rack items at all)
 * @param crude    crude drying category: recipe id → expected content
 * @param drying   drying category: recipe id → expected content
 */
public record JeiExpected(String phase, boolean moduleOn, SortedMap<ResourceLocation, Want> crude, SortedMap<ResourceLocation, Want> drying) {

  /**
   * One recipe as JEI must show it.
   *
   * @param result        output item
   * @param count         output count
   * @param durationTicks the duration under the arrow, computed independently from the recipe time and the config
   * @param source        the crude source of an inherited drying recipe, or null
   * @param inputs        exactly the items of the input slot
   */
  public record Want(Item result, int count, int durationTicks, ResourceLocation source, Set<ResourceLocation> inputs) {
  }
}
