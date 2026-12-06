/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.core.item;

import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Material item with a configurable furnace burn time (1.12 {@code ItemMaterial#getItemBurnTime}).
 *
 * <p>Before the server config is loaded (e.g. on a client's title screen) the 1.12 default is used.
 */
public class FuelItem extends Item {

  private final ForgeConfigSpec.IntValue burnTime;

  public FuelItem(Properties properties, ForgeConfigSpec.IntValue burnTime) {

    super(properties);
    this.burnTime = burnTime;
  }

  @Override
  public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {

    return PyrotechServerConfig.SPEC.isLoaded() ? this.burnTime.get() : this.burnTime.getDefault();
  }
}
