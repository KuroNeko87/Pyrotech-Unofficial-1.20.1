/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.scripting;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Switches the installed scripting fixtures between phases ({@code src/lifecycle}, copied to
 * {@code pyrotech-lifecycle/variants} by {@code prepareLifecycleRun}) and reloads as {@code /reload} does. Shared by the
 * scripting GameTest (A5.4) and the JEI client check (A5.5).
 */
public final class ScriptPhases {

  /** Installs a phase's scripts ({@code "full"}, {@code "reduced"}, or null for none) where CraftTweaker and KubeJS read them. */
  public static void install(boolean ct, boolean kjs, String phase) {

    Path game = FMLPaths.GAMEDIR.get();
    Path variants = game.resolve("pyrotech-lifecycle/variants");

    try {
      write(ct, game.resolve("scripts/pyrotech_lifecycle.zs"), phase == null ? null : variants.resolve("crafttweaker-" + phase + ".zs"));
      write(kjs, game.resolve("kubejs/server_scripts/pyrotech_lifecycle.js"), phase == null ? null : variants.resolve("kubejs-" + phase + ".js"));
    } catch (IOException e) {
      throw new UncheckedIOException("could not install the " + phase + " scripts", e);
    }
  }

  private static void write(boolean installed, Path target, Path source) throws IOException {

    if (!installed) {
      return;
    }
    if (source == null) {
      Files.deleteIfExists(target);
    } else {
      Files.createDirectories(target.getParent());
      Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  /** Reloads all server data with the selected packs, as {@code /reload} (server thread). */
  public static CompletableFuture<Void> reload(MinecraftServer server) {

    return server.reloadResources(new ArrayList<>(server.getPackRepository().getSelectedIds()));
  }

  /** Reloads all server data with {@code pack} selected or not, keeping the other selected packs (server thread). */
  public static CompletableFuture<Void> reloadWithPack(MinecraftServer server, String pack, boolean selected) {

    List<String> packs = new ArrayList<>(server.getPackRepository().getSelectedIds());
    packs.remove(pack);

    if (selected) {
      packs.add(pack);
    }
    return server.reloadResources(packs);
  }

  private ScriptPhases() {
  }
}
