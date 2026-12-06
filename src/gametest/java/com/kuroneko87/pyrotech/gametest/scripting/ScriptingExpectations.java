/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.scripting;

import com.kuroneko87.athenaeum.api.recipe.inherit.InheritanceReport;
import com.kuroneko87.athenaeum.api.recipe.inherit.RecipeInheritance;
import com.kuroneko87.athenaeum.api.stage.StageRequirement;
import com.kuroneko87.athenaeum.api.stage.Stages;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackInheritance;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.data.BiomeSpeeds;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The exact expected crude and drying recipe sets, stage requirements and biome speeds for each scripting scenario
 * (CraftTweaker / KubeJS installed) and phase of {@code src/lifecycle} (full, reduced, none). Fixture cases are numbered
 * as in the scripts: C1..C7 (CraftTweaker), K1..K6 (KubeJS).
 */
public final class ScriptingExpectations {

  public enum Phase { FULL, REDUCED, NONE }

  /** Crude recipes of the shipped datapack and the GameTest source set: path -> result item. */
  private static final Map<String, Item> BASE_CRUDE = Map.of(
      "pyrotech:crude_drying/straw", PyrotechRegistry.STRAW.get(),
      "pyrotech:crude_drying/plant_fibers_dried", PyrotechRegistry.PLANT_FIBERS_DRIED.get(),
      "pyrotech:crude_drying/plant_fibers_dried_from_sapling", PyrotechRegistry.PLANT_FIBERS_DRIED.get(),
      "pyrotech:crude_drying/sponge", Items.SPONGE,
      "pyrotech:crude_drying/paper", Items.PAPER,
      "pyrotech:gametest/quick", Items.STICK,
      "pyrotech:gametest/multi_output", Items.STICK,
      "pyrotech:gametest/no_inherit", Items.PAPER);

  private final boolean ct;
  private final boolean kjs;
  private final Phase phase;

  public ScriptingExpectations(boolean ct, boolean kjs, Phase phase) {

    this.ct = ct;
    this.kjs = kjs;
    this.phase = phase;
  }

  private boolean full() {

    return this.phase == Phase.FULL;
  }

  // ------------------------------------------------------------------ expected state

  /** id -> result item of every crude recipe */
  public SortedMap<String, Item> crude() {

    SortedMap<String, Item> crude = new TreeMap<>(BASE_CRUDE);

    if (this.ct && full()) {
      crude.put("crafttweaker:ct_inherited", Items.BONE_MEAL);   // C1
      crude.put("crafttweaker:ct_crude_only", Items.CHARCOAL);   // C2
      crude.put("crafttweaker:ct_replaced", Items.WHITE_DYE);    // C5
      crude.remove("pyrotech:crude_drying/sponge");              // C3
    }
    if (this.kjs && full()) {
      crude.put("kubejs_test:kjs_inherited", Items.DRIED_KELP);  // K1
      crude.put("kubejs_test:kjs_crude_only", Items.GREEN_DYE);  // K2
      crude.remove("pyrotech:crude_drying/plant_fibers_dried_from_sapling"); // K3
    }
    return crude;
  }

  /** id -> "result|time|derived" of every drying recipe (derived recipes keep the crude time) */
  public SortedMap<String, String> drying(Map<String, Integer> crudeTimes) {

    SortedMap<String, String> drying = new TreeMap<>();

    if (this.phase == Phase.REDUCED && (this.ct || this.kjs)) {
      return drying; // CraftTweaker DryingRack.removeAllRecipes(), KubeJS "enabled": false: nothing at all
    }
    Set<String> notInherited = Set.of("pyrotech:gametest/no_inherit", "crafttweaker:ct_crude_only", "kubejs_test:kjs_crude_only");

    for (Map.Entry<String, Item> source : crude().entrySet()) {
      if (notInherited.contains(source.getKey())) {
        continue;
      }
      if (this.ct && full() && source.getValue() == PyrotechRegistry.PLANT_FIBERS_DRIED.get()) {
        continue; // C7 DryingRack.removeRecipes(<item:pyrotech:plant_fibers_dried>) also hits inherited copies
      }
      ResourceLocation id = ResourceLocation.tryParse(source.getKey());
      String derived = id.getNamespace() + ":crude_drying_rack/" + id.getPath();

      if (this.ct && full() && derived.equals("pyrotech:crude_drying_rack/gametest/multi_output")) {
        continue; // C4 excluded by script, source kept
      }
      if (this.kjs && full() && derived.equals("pyrotech:crude_drying_rack/crude_drying/paper")) {
        continue; // K4/K6 excluded by data, source kept
      }
      drying.put(derived, key(source.getValue(), crudeTimes.get(source.getKey()), true));
    }
    if (this.ct && full()) {
      drying.put("crafttweaker:crude_drying_rack/ct_replaced", key(Items.DIAMOND, 7, false)); // C5 replaces the derived one
      drying.put("crafttweaker:ct_overlap", key(Items.GOLD_NUGGET, 5, false));                // C6
    }
    if (this.kjs && full()) {
      drying.put("pyrotech:crude_drying_rack/gametest/quick", key(Items.EMERALD, 3, false)); // K5 replaces the derived one
      drying.put("pyrotech:drying/kjs_pulp", key(Items.MAP, 9, false));                       // K6
    }
    return drying;
  }

  public static String key(Item result, Integer time, boolean derived) {

    return ForgeRegistries.ITEMS.getKey(result) + "|" + time + "|" + (derived ? "derived" : "explicit");
  }

  public Optional<StageRequirement> dryingRackStages() {

    if (this.ct && full()) {
      return Optional.of(StageRequirement.allOf(StageRequirement.stage("ct_stage_a"), StageRequirement.not(StageRequirement.stage("ct_stage_b"))));
    }
    if (this.kjs && full()) {
      return Optional.of(StageRequirement.allOf("kjs_stage"));
    }
    return Optional.of(StageRequirement.allOf("pyrotech_test")); // GameTest data file
  }

  public Optional<StageRequirement> crudeRackStages() {

    return Optional.of(this.ct && full() ? StageRequirement.anyOf("ct_crude") : StageRequirement.allOf("pyrotech_test"));
  }

  public Map<ResourceLocation, Float> dryingBiomeSpeeds() {

    Map<ResourceLocation, Float> map = new TreeMap<>();

    if (this.kjs && full()) {
      map.put(new ResourceLocation("minecraft:plains"), 2.0f);
      map.put(new ResourceLocation("minecraft:jungle"), 3.0f);
    }
    if (this.ct && full()) { // script over data
      map.put(new ResourceLocation("minecraft:plains"), 0.5f);
      map.put(new ResourceLocation("minecraft:forest"), 0.5f);
    }
    return map;
  }

  public Map<ResourceLocation, Float> crudeBiomeSpeeds() {

    return this.ct && full() ? Map.of(new ResourceLocation("minecraft:desert"), 1.5f) : Map.of();
  }

  public String describe() {

    return (this.ct ? "CraftTweaker " : "") + (this.kjs ? "KubeJS " : "") + (this.ct || this.kjs ? "" : "no scripting mod ") + "phase " + this.phase;
  }

  // ------------------------------------------------------------------ check

  /** @return problems; empty when the server state is exactly the expected one */
  public List<String> check(MinecraftServer server) {

    List<String> problems = new ArrayList<>();
    String where = "[" + (this.ct ? "CT " : "") + (this.kjs ? "KJS " : "") + this.phase + "] ";

    SortedMap<String, Item> actualCrude = new TreeMap<>();
    Map<String, Integer> crudeTimes = new TreeMap<>();
    Map<String, Boolean> crudeInherit = new TreeMap<>();

    for (CrudeDryingRecipe r : server.getRecipeManager().getAllRecipesFor(PyrotechRegistry.CRUDE_DRYING.get())) {
      actualCrude.put(r.getId().toString(), r.result().getItem());
      crudeTimes.put(r.getId().toString(), r.time());
      crudeInherit.put(r.getId().toString(), r.inherit());
    }
    if (!actualCrude.equals(crude())) {
      problems.add(where + "crude recipes: expected " + crude() + ", got " + actualCrude);
    }
    SortedMap<String, String> actualDrying = new TreeMap<>();

    for (DryingRecipe r : server.getRecipeManager().getAllRecipesFor(PyrotechRegistry.DRYING.get())) {
      actualDrying.put(r.getId().toString(), key(r.result().getItem(), r.time(), r.inheritedFromCrude()));
    }
    SortedMap<String, String> expectedDrying = drying(crudeTimes);

    if (!actualDrying.equals(expectedDrying)) {
      problems.add(where + "drying recipes: expected " + expectedDrying + ", got " + actualDrying + "; first difference: "
          + firstDifference(expectedDrying, actualDrying));
    }
    if (this.ct && full() && !Boolean.FALSE.equals(crudeInherit.get("crafttweaker:ct_crude_only"))) {
      problems.add(where + "C2: CrudeDryingRack.addRecipe without 'inherited' must write \"inherit\": false");
    }
    // the rule's report agrees with the recipe manager (what JEI will show)
    InheritanceReport.RuleResult rule = RecipeInheritance.lastReport().rule(DryingRackInheritance.RULE_ID).orElse(null);
    InheritanceReport.State expectedState = this.kjs && this.phase == Phase.REDUCED ? InheritanceReport.State.DISABLED_BY_DATA : InheritanceReport.State.RAN;

    if (rule == null || rule.state() != expectedState) {
      problems.add(where + "inheritance rule state: expected " + expectedState + ", got " + rule);
    } else {
      Set<String> derived = new TreeSet<>();
      rule.derived().forEach(id -> derived.add(id.toString()));
      Set<String> expectedDerived = new TreeSet<>();
      expectedDrying.forEach((id, value) -> {
        if (value.endsWith("|derived")) {
          expectedDerived.add(id);
        }
      });
      if (!derived.equals(expectedDerived)) {
        problems.add(where + "report derived ids: expected " + expectedDerived + ", got " + derived);
      }
    }
    // selection by recipe id where different ids take the same input (D-A47, D-38)
    if (this.phase == Phase.FULL) {
      expectLookup(problems, where, server, Items.WHEAT, this.ct ? "crafttweaker:ct_overlap" : "pyrotech:crude_drying_rack/crude_drying/straw");
      expectLookup(problems, where, server, PyrotechRegistry.PULP.get(), this.kjs ? "pyrotech:drying/kjs_pulp" : "pyrotech:crude_drying_rack/crude_drying/paper");
      expectLookup(problems, where, server, Items.DEAD_BUSH, "pyrotech:crude_drying_rack/gametest/quick");
    }
    Optional<StageRequirement> drying = Stages.REQUIREMENTS.get(DryingRackBlockEntity.STAGE_KEY);
    Optional<StageRequirement> crude = Stages.REQUIREMENTS.get(com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity.STAGE_KEY);

    if (!drying.equals(dryingRackStages())) {
      problems.add(where + "drying rack stages: expected " + dryingRackStages() + ", got " + drying);
    }
    if (!crude.equals(crudeRackStages())) {
      problems.add(where + "crude rack stages: expected " + crudeRackStages() + ", got " + crude);
    }
    Map<ResourceLocation, Float> dryingSpeeds = new TreeMap<>(BiomeSpeeds.REGISTRY.get(PyrotechRegistry.DRYING_RACK.getId()).orElse(Map.of()));
    Map<ResourceLocation, Float> crudeSpeeds = new TreeMap<>(BiomeSpeeds.REGISTRY.get(PyrotechRegistry.CRUDE_DRYING_RACK.getId()).orElse(Map.of()));

    if (!dryingSpeeds.equals(dryingBiomeSpeeds())) {
      problems.add(where + "drying rack biome speeds: expected " + dryingBiomeSpeeds() + ", got " + dryingSpeeds);
    }
    if (!crudeSpeeds.equals(new TreeMap<>(crudeBiomeSpeeds()))) {
      problems.add(where + "crude rack biome speeds: expected " + crudeBiomeSpeeds() + ", got " + crudeSpeeds);
    }
    return problems;
  }

  private static void expectLookup(List<String> problems, String where, MinecraftServer server, Item input, String expected) {

    String got = DryingRackBlockEntity.recipe(server.overworld(), new ItemStack(input)).map(r -> r.getId().toString()).orElse("none");

    if (!got.equals(expected)) {
      problems.add(where + "drying rack recipe for " + ForgeRegistries.ITEMS.getKey(input) + ": expected " + expected + ", got " + got);
    }
  }

  private static String firstDifference(SortedMap<String, String> a, SortedMap<String, String> b) {

    Set<String> keys = new TreeSet<>(a.keySet());
    keys.addAll(b.keySet());

    for (String k : keys) {
      if (!java.util.Objects.equals(a.get(k), b.get(k))) {
        return k + ": expected " + a.get(k) + ", got " + b.get(k);
      }
    }
    return "none";
  }
}
