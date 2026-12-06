/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.recipe;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;

/**
 * The 1.12 drying rack removals that also hit inherited recipes ({@code DryingRack.removeRecipes(output)},
 * {@code DryingRack.removeAllRecipes()}, D-38). 1.12 ran them after inheritance; here scripts run first, so they are
 * recorded for the current data load and the inheritance rule's filter skips matching crude sources.
 *
 * <p>Reset at the start of every load by a reload listener at normal priority, which applies before CraftTweaker's
 * (low priority); read by the rule at the end of the load. Server thread only.
 */
public final class DryingRackScriptRemovals {

  private static final List<Ingredient> OUTPUTS = new ArrayList<>();
  private static boolean all;

  public static void register(IEventBus forgeBus) {

    forgeBus.addListener((AddReloadListenerEvent event) -> event.addListener((ResourceManagerReloadListener) manager -> begin()));
  }

  public static synchronized void begin() {

    OUTPUTS.clear();
    all = false;
  }

  public static synchronized void removeOutputs(Ingredient output) {

    OUTPUTS.add(output);
  }

  public static synchronized void removeAll() {

    all = true;
  }

  /** @return whether a drying rack recipe with this result was removed by script in this load */
  public static synchronized boolean removes(ItemStack result) {

    if (all) {
      return true;
    }
    for (Ingredient output : OUTPUTS) {
      if (output.test(result)) {
        return true;
      }
    }
    return false;
  }

  private DryingRackScriptRemovals() {
  }
}
