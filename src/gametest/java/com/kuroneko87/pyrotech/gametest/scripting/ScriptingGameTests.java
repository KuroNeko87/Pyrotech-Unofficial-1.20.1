/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.scripting;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.gametest.scripting.ScriptingExpectations.Phase;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A5.4 scripting checks (namespace {@code pyrotech_scripting}, enabled only in {@code -Ppyrotech.lifecycle} runs).
 * One test walks the fixtures through four data loads, rewriting the installed script files between them exactly as a
 * pack author would and reloading as {@code /reload} does:
 * <ol>
 *   <li>full scripts (as installed): every C/K case;</li>
 *   <li>reduced scripts: the full ones' effects must all be gone (script overrides removed through reload), and the
 *       reduced ones apply (CraftTweaker removes all drying recipes, KubeJS switches the rule off);</li>
 *   <li>no scripts: exactly the datapack state;</li>
 *   <li>full scripts again: identical to load 1 (repeated reloads leave nothing stale or duplicated).</li>
 * </ol>
 * With both scripting mods, the expectations are the union, which is deterministic (D-A45 / D-A46 order).
 */
@GameTestHolder("pyrotech_scripting")
@PrefixGameTestTemplate(false)
public final class ScriptingGameTests {

  @GameTest(template = "empty", timeoutTicks = 12000)
  public static void scriptingThroughReloads(GameTestHelper helper) {

    MinecraftServer server = helper.getLevel().getServer();
    String scenario = System.getProperty("pyrotech.lifecycle.scenario", "none");
    boolean ct = ModList.get().isLoaded("crafttweaker");
    boolean kjs = ModList.get().isLoaded("kubejs");

    if (ct != (scenario.equals("crafttweaker") || scenario.equals("both")) || kjs != (scenario.equals("kubejs") || scenario.equals("both"))) {
      helper.fail("scenario " + scenario + " but CraftTweaker=" + ct + ", KubeJS=" + kjs);
      return;
    }
    Pyrotech.LOGGER.info("[scripting] scenario {} (CraftTweaker={}, KubeJS={})", scenario, ct, kjs);
    AtomicReference<CompletableFuture<Void>> reload = new AtomicReference<>();
    AtomicReference<String> firstFull = new AtomicReference<>();

    helper.startSequence()
        .thenExecute(() -> {
          check(server, new ScriptingExpectations(ct, kjs, Phase.FULL));
          firstFull.set(fingerprint(server));
          ScriptPhases.install(ct, kjs, "reduced");
          reload.set(ScriptPhases.reload(server));
        })
        .thenWaitUntil(() -> await(reload.get()))
        .thenExecute(() -> {
          check(server, new ScriptingExpectations(ct, kjs, Phase.REDUCED));
          ScriptPhases.install(ct, kjs, null);
          reload.set(ScriptPhases.reload(server));
        })
        .thenWaitUntil(() -> await(reload.get()))
        .thenExecute(() -> {
          check(server, new ScriptingExpectations(ct, kjs, Phase.NONE));
          ScriptPhases.install(ct, kjs, "full");
          reload.set(ScriptPhases.reload(server));
        })
        .thenWaitUntil(() -> await(reload.get()))
        .thenExecute(() -> {
          check(server, new ScriptingExpectations(ct, kjs, Phase.FULL));
          String again = fingerprint(server);

          if (!again.equals(firstFull.get())) {
            throw new GameTestAssertException("state after 3 reloads back to the full scripts differs from the first load");
          }
          // a failure inside an earlier thenExecute does not stop the sequence (GameTest lesson)
          if (FAILURES.get() > 0) {
            throw new GameTestAssertException(FAILURES.get() + " earlier phase(s) failed; see the [scripting] errors above");
          }
          Pyrotech.LOGGER.info("[scripting] RESULT PASS scenario {}: full, reduced, none, full again", scenario);
        })
        .thenSucceed();
  }

  private static final java.util.concurrent.atomic.AtomicInteger FAILURES = new java.util.concurrent.atomic.AtomicInteger();

  private static void check(MinecraftServer server, ScriptingExpectations expected) {

    List<String> problems = expected.check(server);

    if (!problems.isEmpty()) {
      FAILURES.incrementAndGet();
      problems.forEach(p -> Pyrotech.LOGGER.error("[scripting] {}", p));
      throw new GameTestAssertException(problems.size() + " scripting problem(s), first: " + problems.get(0));
    }
    Pyrotech.LOGGER.info("[scripting] ok {}", expected.describe());
  }

  private static void await(CompletableFuture<Void> future) {

    if (future == null || !future.isDone()) {
      throw new GameTestAssertException("waiting for the data reload");
    }
    future.join(); // rethrows a failed reload
  }

  private static String fingerprint(MinecraftServer server) {

    StringBuilder text = new StringBuilder();
    server.getRecipeManager().getRecipes().stream()
        .filter(r -> r.getId().getNamespace().matches("pyrotech|crafttweaker|kubejs_test"))
        .filter(r -> r.getType() == com.kuroneko87.pyrotech.registry.PyrotechRegistry.CRUDE_DRYING.get()
            || r.getType() == com.kuroneko87.pyrotech.registry.PyrotechRegistry.DRYING.get())
        .map(r -> r.getId() + "=" + r.getType() + ":" + r.getResultItem(server.registryAccess()))
        .sorted()
        .forEach(line -> text.append(line).append('\n'));
    return text.toString();
  }

  private ScriptingGameTests() {
  }
}
