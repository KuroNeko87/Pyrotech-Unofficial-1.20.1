/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.integration.jei.DryingRackJeiView;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A5.5: what the JEI categories show ({@link DryingRackJeiView}, JEI-free, so it runs here without JEI) is what the
 * racks do. With non-default SERVER config duration modifiers, for every crude and drying recipe of the final recipe
 * set: the displayed duration equals an independent computation of the 1.12 formulas and the timer a real rack starts;
 * inherited recipes name their crude source; the tooltip keeps the environment apart. The JEI client check
 * (JeiClientDriver) then compares JEI itself with these values.
 */
@GameTestHolder(Pyrotech.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JeiViewGameTests {

  private static final double CRUDE_BASE = 0.5;
  private static final double INHERITED = 0.75;
  private static final double DRYING_BASE = 2.0;
  private static final double DRYING_SPEED = 1.5;

  /** Attempts before the test gives up on Forge's config file watcher; each waits {@link #SETTLE_TICKS}. */
  private static final int ATTEMPTS = 6;
  private static final int SETTLE_TICKS = 40;

  @GameTest(template = "empty", batch = "jei_view", timeoutTicks = ATTEMPTS * SETTLE_TICKS + 100)
  public static void jeiViewMatchesTheRacks(GameTestHelper helper) {

    // Setting a config value saves its file, and Forge's config file watcher then reloads the file on another thread,
    // which can bring back an older value of any of the four keys (runs 20261205-224334 and 20261206-131656, the latter
    // after the A6.1 fix: "inherited" read back as 1.0). So: set, wait, and when the watcher has reverted a value (or
    // changes one during the checks) set the values again and retry; restore the originals at the end.
    List<Runnable> restore = new ArrayList<>();
    applyModifiers(restore);
    attempt(helper, restore, 1);
  }

  private static void applyModifiers(List<Runnable> restore) {

    set(restore, PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER, CRUDE_BASE);
    set(restore, PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER, INHERITED);
    set(restore, PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER, DRYING_BASE);
    set(restore, PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER, DRYING_SPEED);
  }

  private static void attempt(GameTestHelper helper, List<Runnable> restore, int attempt) {

    helper.runAfterDelay(SETTLE_TICKS, () -> {
      boolean asSet = modifiersAsSet();
      boolean stable = false;
      try {
        if (asSet) {
          checkWithModifiers(helper);
          stable = modifiersAsSet(); // a reload during the checks invalidates them
        }
      } catch (GameTestAssertException e) {
        if (modifiersAsSet()) {
          restore.forEach(Runnable::run);
          throw e; // a genuine mismatch, with the modifiers in effect throughout
        }
      }
      if (stable) {
        restore.forEach(Runnable::run);
        if (attempt > 1) Pyrotech.LOGGER.info("[jei_view] config values settled after {} attempts", attempt);
        helper.succeed();
      } else if (attempt < ATTEMPTS) {
        applyModifiers(new ArrayList<>()); // set again; the originals are already recorded in restore
        attempt(helper, restore, attempt + 1);
      } else {
        restore.forEach(Runnable::run);
        throw new GameTestAssertException("config values never stayed as set for " + ATTEMPTS + " attempts of "
            + SETTLE_TICKS + " ticks (Forge config file watcher): crude base "
            + PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() + ", inherited "
            + PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get() + ", drying base "
            + PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() + ", drying speed "
            + PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get());
      }
    });
  }

  private static boolean modifiersAsSet() {

    return PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() == CRUDE_BASE
        && PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get() == INHERITED
        && PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get() == DRYING_BASE
        && PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get() == DRYING_SPEED;
  }

  /** Runs within one tick, with the modifiers above in effect. */
  private static void checkWithModifiers(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    int crudeCount = 0;
    int inheritedCount = 0;

    for (CrudeDryingRecipe r : level.getRecipeManager().getAllRecipesFor(PyrotechRegistry.CRUDE_DRYING.get())) {
      DryingRackJeiView.Entry e = DryingRackJeiView.crude(r);
      int expected = (int) Math.max(1, r.time() * CRUDE_BASE);
      check(e.durationTicks() == expected, r.getId() + ": crude duration " + e.durationTicks() + ", expected " + expected);
      check(e.label().equals(hms(expected)), r.getId() + ": label " + e.label() + ", expected " + hms(expected));
      checkSame(e, r.getId(), r.ingredient(), r.result());
      check(!e.inherited(), r.getId() + ": crude recipes have no source");
      crudeCount++;
    }
    for (DryingRecipe r : level.getRecipeManager().getAllRecipesFor(PyrotechRegistry.DRYING.get())) {
      DryingRackJeiView.Entry e = DryingRackJeiView.drying(r);
      int expected;

      if (r.inheritedFromCrude()) {
        int crude = (int) Math.max(1, r.time() * CRUDE_BASE);
        expected = (int) Math.max(1, (int) (crude * INHERITED) * DRYING_BASE);
        ResourceLocation source = new ResourceLocation(r.getId().getNamespace(), r.getId().getPath().substring("crude_drying_rack/".length()));
        check(source.equals(e.source()), r.getId() + ": source " + e.source() + ", expected " + source);
        check(level.getRecipeManager().byKey(source).filter(s -> s instanceof CrudeDryingRecipe).isPresent(), r.getId() + ": its source exists");
        check(keys(e).equals(List.of("duration", "inherited", "written", "modifier.crude_base", "modifier.inherited", "modifier.base", "environment", "neutral")),
            r.getId() + ": inherited tooltip lines " + keys(e));
        inheritedCount++;
      } else {
        expected = (int) Math.max(1, r.time() * DRYING_BASE);
        check(!e.inherited(), r.getId() + ": explicit recipe has no source");
        check(keys(e).equals(List.of("duration", "written", "modifier.base", "environment", "neutral")), r.getId() + ": explicit tooltip lines " + keys(e));
      }
      check(e.durationTicks() == expected && e.durationTicks() == r.durationTicks(), r.getId() + ": drying duration " + e.durationTicks() + ", expected " + expected);
      check(e.label().equals(hms(expected)), r.getId() + ": label " + e.label() + ", expected " + hms(expected));
      checkSame(e, r.getId(), r.ingredient(), r.result());
    }
    check(crudeCount >= 8 && inheritedCount >= 6, "recipes checked: crude " + crudeCount + ", inherited " + inheritedCount);

    // the rack starts exactly the displayed duration (the same call)
    BlockPos crudePos = new BlockPos(1, 1, 1);
    BlockPos dryingPos = new BlockPos(3, 1, 1);
    helper.setBlock(crudePos, Blocks.AIR.defaultBlockState()); // fresh racks on a retry (attempt)
    helper.setBlock(dryingPos, Blocks.AIR.defaultBlockState());
    helper.setBlock(crudePos, PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState());
    helper.setBlock(dryingPos, PyrotechRegistry.DRYING_RACK.get().defaultBlockState());
    CrudeDryingRackBlockEntity crudeRack = (CrudeDryingRackBlockEntity) helper.getBlockEntity(crudePos);
    DryingRackBlockEntity dryingRack = (DryingRackBlockEntity) helper.getBlockEntity(dryingPos);
    check(crudeRack.input().insertItem(0, new ItemStack(Items.WHEAT), false).isEmpty(), "crude rack takes wheat");
    check(dryingRack.input().insertItem(0, new ItemStack(Items.WHEAT), false).isEmpty(), "drying rack takes wheat");
    int crudeShown = CrudeDryingRackBlockEntity.recipe(level, new ItemStack(Items.WHEAT)).map(r -> DryingRackJeiView.crude(r).durationTicks()).orElse(-2);
    int dryingShown = DryingRackBlockEntity.recipe(level, new ItemStack(Items.WHEAT)).map(r -> DryingRackJeiView.drying(r).durationTicks()).orElse(-2);
    check(crudeRack.dryTimeTotal(0) == crudeShown, "crude rack timer " + crudeRack.dryTimeTotal(0) + " = shown " + crudeShown);
    check(dryingRack.dryTimeTotal(0) == dryingShown, "drying rack timer " + dryingRack.dryTimeTotal(0) + " = shown " + dryingShown);
    check(crudeShown == 7200 && dryingShown == 10800, "straw: crude 14400 x 0.5 = 7200; inherited 7200 x 0.75 x 2 = 10800, got " + crudeShown + ", " + dryingShown);

    // environment kept apart: neutral speed = BASE_DERIVED x SPEED_MODIFIER, not part of the duration
    double neutral = DryingRackJeiView.Device.DRYING.neutralSpeed();
    double expectedNeutral = PyrotechServerConfig.DRYING_RACK_MODIFIERS.BASE_DERIVED.get() * DRYING_SPEED;
    check(Math.abs(neutral - expectedNeutral) < 1e-6, "neutral drying speed " + neutral + ", expected " + expectedNeutral);
    check(DryingRackJeiView.ticksAtSpeed(1000, 1.35) == 741 && DryingRackJeiView.ticksAtSpeed(1000, 0) == -1
        && DryingRackJeiView.ticksAtSpeed(1000, -1) == -1, "time at a speed: ceil(duration / speed); never at speed <= 0");

    // 1.12 StringHelper.ticksToHMS
    check(DryingRackJeiView.hms(14400).equals("12:00") && DryingRackJeiView.hms(72000).equals("01:00:00") && DryingRackJeiView.hms(19).equals("00:00")
        && DryingRackJeiView.hms(1210).equals("01:00"), "mm:ss and hh:mm:ss as 1.12");
    check(DryingRackJeiView.number(1.35).equals("1.35") && DryingRackJeiView.number(2.0).equals("2") && DryingRackJeiView.number(0.5).equals("0.5"), "numbers");
    check(DryingRackJeiView.sourceOf(new ResourceLocation("a:crude_drying_rack/b/c")).map(ResourceLocation::toString).orElse("").equals("a:b/c")
        && DryingRackJeiView.sourceOf(new ResourceLocation("a:other/b")).isEmpty()
        && DryingRackJeiView.sourceOf(new ResourceLocation("a:crude_drying_rack/")).isEmpty(), "source ids");
  }

  @GameTest(template = "empty", batch = "jei_view")
  public static void jeiOrderIsTheSelectionOrder(GameTestHelper helper) {

    // listing order = the racks' choice among overlapping recipes (Athenaeum RecipeIds.ORDER: full id text)
    List<DryingRecipe> shuffled = new ArrayList<>(helper.getLevel().getRecipeManager().getAllRecipesFor(PyrotechRegistry.DRYING.get()));
    java.util.Collections.reverse(shuffled);
    List<String> listed = DryingRackJeiView.displayOrder(shuffled).stream().map(r -> r.getId().toString()).toList();
    List<String> sorted = new ArrayList<>(listed);
    sorted.sort(String::compareTo);
    check(listed.equals(sorted), "listed by id text: " + listed);
    helper.succeed();
  }

  private static void checkSame(DryingRackJeiView.Entry e, ResourceLocation id, Ingredient ingredient, ItemStack result) {

    check(e.id().equals(id), id + ": id " + e.id());
    check(Arrays.equals(Arrays.stream(e.ingredient().getItems()).map(ItemStack::getItem).toArray(),
        Arrays.stream(ingredient.getItems()).map(ItemStack::getItem).toArray()), id + ": ingredient");
    check(ItemStack.matches(e.result(), result), id + ": result " + e.result() + ", expected " + result);
  }

  private static List<String> keys(DryingRackJeiView.Entry e) {

    List<String> keys = new ArrayList<>();

    for (Component line : DryingRackJeiView.tooltip(e)) {
      if (line.getContents() instanceof TranslatableContents t) {
        keys.add(t.getKey().substring("gui.pyrotech.jei.drying.".length()));
      }
    }
    return keys;
  }

  private static String hms(int ticks) {

    int s = ticks / 20;
    return s >= 3600 ? String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s % 3600 / 60, s % 60) : String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60);
  }

  private static void set(List<Runnable> restore, ForgeConfigSpec.DoubleValue value, double v) {

    double old = value.get();
    value.set(v);
    restore.add(() -> value.set(old));
  }

  private static void check(boolean ok, String what) {

    if (!ok) {
      throw new GameTestAssertException(what);
    }
  }

  private JeiViewGameTests() {
  }
}
