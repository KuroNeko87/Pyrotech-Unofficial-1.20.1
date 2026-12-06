/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import com.kuroneko87.pyrotech.GameTestAccess;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.gametest.scripting.ScriptPhases;
import com.kuroneko87.pyrotech.gametest.scripting.ScriptingExpectations;
import com.kuroneko87.pyrotech.gametest.scripting.ScriptingExpectations.Phase;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A5.5 JEI client check (dev only, {@code -Ppyrotech.jei=true}, usually with {@code -Ppyrotech.lifecycle=<scenario>};
 * verify step {@code pyrotech-jei}). It creates a fresh flat world from the title screen and, through JEI's runtime
 * ({@link JeiProbe}), compares the two drying rack categories with the exact expected content in each phase:
 * <ol>
 *   <li>initial state (full scripts if a scripting mod is installed), default config; screenshots of both categories;</li>
 *   <li>non-default SERVER config duration modifiers, no reload: durations change on screen; screenshot;</li>
 *   <li>(scripting mods) reduced scripts, then no scripts, each through a reload;</li>
 *   <li>a test datapack: a crude recipe removed, an inherited recipe excluded, one replaced by an explicit recipe with
 *       its id, an explicit drying recipe and a new inherited one added; then the pack removed again;</li>
 *   <li>module {@code tech.basic} off (reload): no categories, catalysts or rack items;</li>
 *   <li>module on, full scripts again (reload): identical to phase 2 (no stale or duplicated recipes).</li>
 * </ol>
 * Content means identity, not counts: recipe ids and their order, the input slot's items, the output item and count,
 * the duration label (computed here independently from the recipe time and the config), the inheritance source, the
 * tooltip, catalysts, and that JEI shows exactly the client's synced recipes. The report goes to
 * {@code <run dir>/pyrotech-jei/client-<scenario>.txt}, screenshots to {@code <run dir>/screenshots/a5_jei_*.png}.
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JeiClientDriver {

  public static final String WORLD = "pyrotech_jei";
  private static final boolean ENABLED = Boolean.getBoolean("pyrotech.jei.client");
  private static final boolean EXIT_WHEN_DONE = Boolean.getBoolean("pyrotech.jei.exitWhenDone");
  private static final int TIMEOUT_TICKS = 20 * 120;
  private static final int SETTLE_TICKS = 20;
  private static final String LOG = "[jei/client] ";

  /** Non-default SERVER config values for phases from 2 on. */
  private static final double CRUDE_BASE = 0.5;
  private static final double INHERITED = 0.75;
  private static final double DRYING_BASE = 2.0;
  private static final double DRYING_SPEED = 1.5;

  private static volatile JeiCheck jei;
  private static volatile int generation;
  private static volatile int lastRuntimeTick;
  private static int tick;

  private static boolean started;
  private static boolean skipOnboarding;
  private static boolean done;
  private static boolean failed;
  private static int exitCountdown = -1;
  private static final List<String> report = new ArrayList<>();
  private static final Deque<Stage> stages = new ArrayDeque<>();
  private static Stage stage;
  private static int stageStart;
  private static int stageGeneration;
  private static volatile CompletableFuture<Void> reload;
  /** the phase is over (checked or failed) */
  private static boolean passed;
  /** the phase's checks passed */
  private static boolean ok;
  private static List<String> lastProblems = List.of();
  private static int nextCheck;
  private static final Deque<Shot> shots = new ArrayDeque<>();
  private static Shot shot;
  private static int shotStart;
  private static String modifiedFingerprint;

  private record Shot(boolean crude, String name) {
  }

  /**
   * One phase: an action (may reload), what JEI must show afterwards, screenshots once it does.
   */
  private record Stage(String name, Runnable action, boolean reloads, Supplier<JeiExpected> expected, List<Shot> shots, Runnable afterPass) {
  }

  /** Called by {@link PyrotechTestJeiPlugin} each time JEI's runtime becomes available. */
  static void onRuntime(JeiCheck check) {

    jei = check;
    generation++;
    lastRuntimeTick = tick;
  }

  static void onRuntimeGone() {

    jei = null;
  }

  @SubscribeEvent
  public static void onScreenInit(ScreenEvent.Init.Post event) {

    if (!ENABLED || started) {
      return;
    }
    if (event.getScreen() instanceof AccessibilityOnboardingScreen) {
      // first launch in a fresh run folder (no options.txt): skip the one-time accessibility screen (next tick, not
      // from inside this screen's init)
      skipOnboarding = true;
      return;
    }
    if (!(event.getScreen() instanceof TitleScreen)) {
      return;
    }
    started = true;
    line("scenario " + scenario() + " (CraftTweaker=" + ct() + ", KubeJS=" + kjs() + ")");
    deleteWorld(FMLPaths.GAMEDIR.get().resolve("saves").resolve(WORLD));
    LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
    Minecraft.getInstance().createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
        access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    plan();
  }

  private static void plan() {

    boolean scripts = ct() || kjs();
    Phase first = scripts ? Phase.FULL : Phase.NONE;
    stages.add(new Stage("initial state, default config", () -> {
    }, false, () -> expected(first, false, true), List.of(new Shot(true, "a5_jei_crude"), new Shot(false, "a5_jei_drying")), () -> {
    }));
    stages.add(new Stage("SERVER config duration modifiers changed, no reload", JeiClientDriver::setModifiers, false,
        () -> expected(first, false, true), List.of(new Shot(false, "a5_jei_drying_modified")),
        () -> modifiedFingerprint = jei.fingerprint()));

    if (scripts) {
      stages.add(new Stage("reduced scripts (reload)", () -> {
        ScriptPhases.install(ct(), kjs(), "reduced");
        reload(() -> ScriptPhases.reload(server()));
      }, true, () -> expected(Phase.REDUCED, false, true), List.of(), () -> {
      }));
      stages.add(new Stage("no scripts (reload)", () -> {
        ScriptPhases.install(ct(), kjs(), null);
        reload(() -> ScriptPhases.reload(server()));
      }, true, () -> expected(Phase.NONE, false, true), List.of(), () -> {
      }));
    }
    stages.add(new Stage("test datapack on (reload): removal, exclusion, replacement by id, additions", () ->
        reload(() -> ScriptPhases.reloadWithPack(server(), JeiTestPack.ID, true)), true,
        () -> expected(Phase.NONE, true, true), List.of(new Shot(false, "a5_jei_drying_datapack")), () -> {
    }));
    stages.add(new Stage("test datapack off (reload)", () ->
        reload(() -> ScriptPhases.reloadWithPack(server(), JeiTestPack.ID, false)), true,
        () -> expected(Phase.NONE, false, true), List.of(), () -> {
    }));
    stages.add(new Stage("module tech.basic off (reload)", () -> {
      GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, false);
      reload(() -> ScriptPhases.reload(server()));
    }, true, () -> expected(Phase.NONE, false, false), List.of(), () -> {
    }));
    stages.add(new Stage("module on, " + (scripts ? "full scripts" : "datapack state") + " again (reload)", () -> {
      GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, null);

      if (scripts) {
        ScriptPhases.install(ct(), kjs(), "full");
      }
      reload(() -> ScriptPhases.reload(server()));
    }, true, () -> expected(first, false, true), List.of(), () -> {
      String again = jei.fingerprint();

      if (modifiedFingerprint == null) {
        fail("round trip not compared: phase 2 did not pass");
      } else if (!again.equals(modifiedFingerprint)) {
        fail("after the reloads JEI differs from phase 2 (same scripts and config):\n" + diff(modifiedFingerprint, again));
      } else {
        line("PASS round trip: JEI content identical to phase 2 (" + again.lines().count() + " recipes)");
      }
    }));
  }

  @SubscribeEvent
  public static void onClientTick(TickEvent.ClientTickEvent event) {

    if (!ENABLED || event.phase != TickEvent.Phase.END) {
      return;
    }
    tick++;

    if (skipOnboarding) {
      skipOnboarding = false;
      Minecraft mc = Minecraft.getInstance();
      mc.options.onboardAccessibility = false;
      mc.options.save();
      mc.setScreen(new TitleScreen());
      return;
    }

    if (exitCountdown > 0 && --exitCountdown == 0) {
      Minecraft.getInstance().stop();
      return;
    }
    if (!started || done || Minecraft.getInstance().level == null || server() == null) {
      return;
    }
    if (shot != null || !shots.isEmpty()) {
      tickShots();
      return;
    }
    if (stage == null || passed) {
      if (stage != null && ok) {
        stage.afterPass().run();
      }
      nextStage();
      return;
    }
    if (tick - stageStart > TIMEOUT_TICKS) {
      fail(stage.name() + ": timeout; last problems: " + (jei == null ? "JEI runtime not available" : String.join(" | ", lastProblems)));
      passed = true; // go on with the next phase: one failure should not hide the others
      return;
    }
    if (!ready()) {
      return;
    }
    if (tick < nextCheck) {
      return;
    }
    nextCheck = tick + SETTLE_TICKS;

    if (modifiersSet && !modifiersAsSet()) {
      // setting a value saves the config file and Forge's file watcher reloads it on another thread: wait until the
      // values read back as set (run 20261205-224334 showed such a reload in a GameTest)
      lastProblems = List.of("config values not (yet) as set: the file watcher may still be reloading");
      return;
    }
    JeiExpected expected = stage.expected().get();
    List<String> problems = jei.check(expected);

    if (problems.isEmpty()) {
      line("PASS " + stage.name() + ": " + summary(expected));
      passed = true;
      ok = true;
      shots.addAll(stage.shots());
    } else {
      lastProblems = problems; // JEI may restart more than once per reload: retry until the phase times out
    }
  }

  private static boolean ready() {

    if (jei == null || generation == 0 || tick - lastRuntimeTick < SETTLE_TICKS) {
      return false;
    }
    if (!stage.reloads()) {
      return true;
    }
    if (reload == null || !reload.isDone() || generation <= stageGeneration) {
      return false;
    }
    if (reload.isCompletedExceptionally()) {
      fail(stage.name() + ": data reload failed: " + reload.handle((v, t) -> String.valueOf(t)).join());
      passed = true;
      return false;
    }
    return true;
  }

  private static void nextStage() {

    stage = stages.poll();
    passed = false;
    ok = false;
    lastProblems = List.of();

    if (stage == null) {
      finish();
      return;
    }
    stageStart = tick;
    stageGeneration = generation;
    nextCheck = 0;
    reload = null;
    line("phase: " + stage.name());
    stage.action().run();
  }

  private static void tickShots() {

    Minecraft mc = Minecraft.getInstance();

    if (shot == null) {
      shot = shots.poll();
      shotStart = tick;
      JeiCheck current = jei;

      if (current == null) {
        fail("screenshot " + shot.name() + ": JEI runtime not available");
        shot = null;
      } else {
        current.show(shot.crude());
      }
      return;
    }
    if (tick - shotStart == 40) {
      String name = shot.name();
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> line("screenshot " + name));
    }
    if (tick - shotStart >= 50) {
      mc.setScreen(null);
      shot = null;
    }
  }

  // ------------------------------------------------------------------ expectations

  /**
   * The exact JEI content for a phase: identities from {@link ScriptingExpectations} (the A5.4 scripting fixtures) and
   * the test datapack, inputs and times from the client's synced recipes, durations computed here from the config.
   */
  private static JeiExpected expected(Phase phase, boolean pack, boolean moduleOn) {

    ScriptingExpectations se = new ScriptingExpectations(ct(), kjs(), phase);
    RecipeManager client = Minecraft.getInstance().getConnection().getRecipeManager();
    Map<String, CrudeDryingRecipe> crudeRecipes = new HashMap<>();
    client.getAllRecipesFor(PyrotechRegistry.CRUDE_DRYING.get()).forEach(r -> crudeRecipes.put(r.getId().toString(), r));
    Map<String, DryingRecipe> dryingRecipes = new HashMap<>();
    client.getAllRecipesFor(PyrotechRegistry.DRYING.get()).forEach(r -> dryingRecipes.put(r.getId().toString(), r));
    Map<String, Integer> crudeTimes = new TreeMap<>();
    crudeRecipes.forEach((id, r) -> crudeTimes.put(id, r.time()));

    SortedMap<String, Item> crude = se.crude();
    SortedMap<String, String> drying = se.drying(crudeTimes);

    if (pack) {
      crude.remove("pyrotech:crude_drying/sponge");                                                        // removed by data
      crude.put("pyrotech_jei:crude_kelp", Items.DRIED_KELP);                                               // added
      drying.remove("pyrotech:crude_drying_rack/crude_drying/sponge");                                      // its descendant goes too
      drying.remove("pyrotech:crude_drying_rack/crude_drying/paper");                                       // excluded by data
      drying.put("pyrotech:crude_drying_rack/crude_drying/straw", ScriptingExpectations.key(Items.HAY_BLOCK, 600, false)); // replaced by id
      drying.put("pyrotech_jei:bone_meal", ScriptingExpectations.key(Items.BONE_MEAL, 100, false));         // explicit
      drying.put("pyrotech_jei:crude_drying_rack/crude_kelp", ScriptingExpectations.key(Items.DRIED_KELP, 200, true)); // new inherited
    }
    SortedMap<ResourceLocation, JeiExpected.Want> crudeWant = new TreeMap<>();
    SortedMap<ResourceLocation, JeiExpected.Want> dryingWant = new TreeMap<>();

    if (moduleOn) {
      double crudeBase = PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get();
      double inherited = PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get();
      double dryingBase = PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get();

      crude.forEach((id, item) -> {
        CrudeDryingRecipe r = crudeRecipes.get(id);
        int time = r == null ? -1 : r.time();
        crudeWant.put(new ResourceLocation(id), new JeiExpected.Want(item, r == null ? 1 : r.result().getCount(),
            (int) Math.max(1, time * crudeBase), null, r == null ? Set.of() : items(r.ingredient())));
      });
      drying.forEach((id, value) -> {
        String[] parts = value.split("\\|");
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(parts[0]));
        int time = Integer.parseInt(parts[1]);
        boolean derived = parts[2].equals("derived");
        ResourceLocation rid = new ResourceLocation(id);
        ResourceLocation source = derived ? new ResourceLocation(rid.getNamespace(), rid.getPath().substring("crude_drying_rack/".length())) : null;
        int duration = derived
            ? (int) Math.max(1, (int) ((int) Math.max(1, time * crudeBase) * Math.max(0, inherited)) * dryingBase)
            : (int) Math.max(1, time * dryingBase);
        // inputs: an inherited recipe shows its crude source's input; an explicit one its own
        Ingredient input = derived
            ? (crudeRecipes.containsKey(source.toString()) ? crudeRecipes.get(source.toString()).ingredient() : null)
            : (dryingRecipes.containsKey(id) ? dryingRecipes.get(id).ingredient() : null);
        DryingRecipe actual = dryingRecipes.get(id);
        dryingWant.put(rid, new JeiExpected.Want(item, actual == null ? 1 : actual.result().getCount(), duration, source,
            input == null ? Set.of() : items(input)));
      });
      // fixed inputs, independent of the recipe objects
      expectInput(crudeWant, "pyrotech:crude_drying/straw", Items.WHEAT);
      expectInput(dryingWant, "pyrotech:crude_drying_rack/crude_drying/straw", Items.WHEAT);
      expectInput(dryingWant, "crafttweaker:ct_overlap", Items.WHEAT);
      expectInput(dryingWant, "pyrotech:drying/kjs_pulp", PyrotechRegistry.PULP.get());
      expectInput(dryingWant, "pyrotech_jei:bone_meal", Items.BONE);
      expectInput(dryingWant, "pyrotech_jei:crude_drying_rack/crude_kelp", Items.KELP);
    }
    String name = phase + (pack ? " + test datapack" : "") + (moduleOn ? "" : ", module off");
    return new JeiExpected(name, moduleOn, crudeWant, dryingWant);
  }

  private static void expectInput(Map<ResourceLocation, JeiExpected.Want> wants, String id, Item item) {

    JeiExpected.Want want = wants.get(new ResourceLocation(id));

    if (want != null && !want.inputs().contains(ForgeRegistries.ITEMS.getKey(item))) {
      wants.put(new ResourceLocation(id), new JeiExpected.Want(want.result(), want.count(), want.durationTicks(), want.source(),
          Set.of(ForgeRegistries.ITEMS.getKey(item)))); // the recipe object disagrees: let the check report it
    }
  }

  private static Set<ResourceLocation> items(Ingredient ingredient) {

    return Arrays.stream(ingredient.getItems()).map(ItemStack::getItem).map(ForgeRegistries.ITEMS::getKey).collect(Collectors.toCollection(TreeSet::new));
  }

  private static String summary(JeiExpected expected) {

    return expected.phase() + (expected.moduleOn()
        ? ", crude " + expected.crude().size() + " and drying " + expected.drying().size() + " recipes with ids, inputs, outputs, durations, sources, tooltips, catalysts"
        : ", no categories, catalysts or rack items");
  }

  private static boolean modifiersSet;

  private static boolean modifiersAsSet() {

    return PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() == CRUDE_BASE
        && PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get() == INHERITED
        && PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() == DRYING_BASE
        && PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get() == DRYING_SPEED;
  }

  private static void setModifiers() {

    modifiersSet = true;

    set(PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER, CRUDE_BASE);
    set(PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER, INHERITED);
    set(PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER, DRYING_BASE);
    set(PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER, DRYING_SPEED);
    line("config: crude base " + CRUDE_BASE + ", inherited " + INHERITED + ", drying base " + DRYING_BASE + ", drying speed " + DRYING_SPEED);
  }

  private static void set(ForgeConfigSpec.DoubleValue value, double v) {

    value.set(v);
  }

  // ------------------------------------------------------------------ plumbing

  private static void reload(Supplier<CompletableFuture<Void>> start) {

    IntegratedServer server = server();
    server.execute(() -> reload = start.get());
  }

  private static IntegratedServer server() {

    return Minecraft.getInstance().getSingleplayerServer();
  }

  private static boolean ct() {

    return ModList.get().isLoaded("crafttweaker");
  }

  private static boolean kjs() {

    return ModList.get().isLoaded("kubejs");
  }

  private static String scenario() {

    return System.getProperty("pyrotech.lifecycle.scenario", "dev");
  }

  private static String diff(String a, String b) {

    List<String> left = a.lines().toList();
    List<String> right = b.lines().toList();
    List<String> out = new ArrayList<>();
    left.stream().filter(l -> !right.contains(l)).limit(5).forEach(l -> out.add("  only before: " + l));
    right.stream().filter(l -> !left.contains(l)).limit(5).forEach(l -> out.add("  only after:  " + l));
    return String.join("\n", out);
  }

  private static void fail(String message) {

    failed = true;
    line("FAIL " + message);
  }

  private static void line(String text) {

    report.add(text);
    Pyrotech.LOGGER.info(LOG + "{}", text);
  }

  private static void finish() {

    done = true;
    GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, null);
    String result = failed ? "RESULT FAIL" : "RESULT PASS";
    report.add(result);
    Path out = FMLPaths.GAMEDIR.get().resolve("pyrotech-jei").resolve("client-" + scenario().toLowerCase(Locale.ROOT) + ".txt");

    try {
      Files.createDirectories(out.getParent());
      Files.write(out, report);
    } catch (IOException e) {
      Pyrotech.LOGGER.error(LOG + "could not write {}", out, e);
    }
    Pyrotech.LOGGER.info(LOG + "report written to {}", out);
    // logged last: the verification script stops the client as soon as it sees this line
    Pyrotech.LOGGER.info(LOG + "{}", result);

    if (EXIT_WHEN_DONE) {
      exitCountdown = 40;
    }
  }

  private static void deleteWorld(Path dir) {

    if (!Files.isDirectory(dir)) {
      return;
    }
    try (Stream<Path> walk = Files.walk(dir)) {
      for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(p);
      }
    } catch (IOException e) {
      Pyrotech.LOGGER.warn(LOG + "could not delete the old test world {}", dir, e);
    }
  }

  private JeiClientDriver() {
  }
}
