/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import com.kuroneko87.pyrotech.Pyrotech;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

/**
 * Dev-only JEI plugin (gametest source set): hands JEI's runtime to {@link JeiClientDriver} each time JEI starts. It
 * registers nothing; the categories under test are Pyrotech's own plugin's.
 */
@JeiPlugin
public final class PyrotechTestJeiPlugin implements IModPlugin {

  @Override
  public ResourceLocation getPluginUid() {

    return new ResourceLocation(Pyrotech.MOD_ID, "jei_test");
  }

  @Override
  public void onRuntimeAvailable(IJeiRuntime runtime) {

    JeiClientDriver.onRuntime(new JeiProbe(runtime));
  }

  @Override
  public void onRuntimeUnavailable() {

    JeiClientDriver.onRuntimeGone();
  }
}
