/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech;

import com.kuroneko87.pyrotech.config.PyrotechClientConfig;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Pyrotech (Unofficial Port) entry point: modules (COMMON config), per-world gameplay values (SERVER config) and
 * registries. Content lands device by device (docs/PORTING_ROADMAP.md); the first device is the crude drying rack.
 */
@Mod(Pyrotech.MOD_ID)
public final class Pyrotech {

  public static final String MOD_ID = "pyrotech";
  public static final Logger LOGGER = LogUtils.getLogger();

  public Pyrotech() {

    ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
    PyrotechModules.MANAGER.defineConfig(common);
    ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, common.build(), MOD_ID + "/modules.toml");
    ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.kuroneko87.pyrotech.config.PyrotechCommonConfig.SPEC, MOD_ID + "-common.toml");
    ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, PyrotechServerConfig.SPEC, MOD_ID + "-server.toml");
    ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, PyrotechClientConfig.SPEC, MOD_ID + "-client.toml");

    PyrotechRegistry.init();
    PyrotechRegistry.REG.register(FMLJavaModLoadingContext.get().getModEventBus());
    com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackInheritance.register(); // A5.3, D-34
    com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackScriptRemovals.register(net.minecraftforge.common.MinecraftForge.EVENT_BUS); // A5.4
    com.kuroneko87.pyrotech.data.BiomeSpeeds.init(); // A5.4

    LOGGER.info("Pyrotech (Unofficial Port) constructed with {} modules", PyrotechModules.MANAGER.modules().size());
  }
}
