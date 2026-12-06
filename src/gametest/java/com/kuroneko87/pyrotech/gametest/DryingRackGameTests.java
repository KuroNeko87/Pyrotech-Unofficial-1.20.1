/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest;

import com.kuroneko87.athenaeum.api.interaction.ZoneSpace;
import com.kuroneko87.athenaeum.api.recipe.inherit.InheritanceReport;
import com.kuroneko87.athenaeum.api.recipe.inherit.RecipeInheritance;
import com.kuroneko87.athenaeum.api.render.Transform;
import com.kuroneko87.athenaeum.api.stage.StageProvider;
import com.kuroneko87.athenaeum.api.stage.Stages;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.content.tech.basic.block.DryingRackBlock;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackInheritance;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A5.3: the four-slot drying rack (D-34) and its recipes inherited from the crude rack (Athenaeum inheritance engine).
 * Recipe fixtures: {@code gametest/quick} (dead bush, 40 ticks), {@code gametest/multi_output} (fern),
 * {@code gametest/no_inherit} (vine, {@code "inherit": false}).
 */
@GameTestHolder(Pyrotech.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DryingRackGameTests {

  private static final String T = "empty";
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackInheritsEveryCrudeRecipe(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    Set<ResourceLocation> expected = new TreeSet<>();
    int crudeCount = 0;

    for (CrudeDryingRecipe crude : level.getRecipeManager().getAllRecipesFor(PyrotechRegistry.CRUDE_DRYING.get())) {
      crudeCount++;
      ResourceLocation id = new ResourceLocation(crude.getId().getNamespace(), "crude_drying_rack/" + crude.getId().getPath());
      var found = level.getRecipeManager().byKey(id);

      if (!crude.inherit()) {
        check(found.isEmpty(), "\"inherit\": false must not be inherited: " + id);
        continue;
      }
      expected.add(id);
      check(found.isPresent() && found.get() instanceof DryingRecipe, "inherited recipe missing (1.12 id): " + id);
      DryingRecipe drying = (DryingRecipe) found.get();
      check(drying.inheritedFromCrude() && drying.time() == crude.time(), id + ": keeps the crude time " + crude.time() + ", got " + drying.time());
      check(ItemStack.matches(drying.result(), crude.result()), id + ": same result");
      check(Arrays.equals(Arrays.stream(drying.ingredient().getItems()).map(ItemStack::getItem).toArray(),
          Arrays.stream(crude.ingredient().getItems()).map(ItemStack::getItem).toArray()), id + ": same ingredient");
      check(drying.durationTicks() == crude.durationTicks(), id + ": default modifiers (all 1.0) give the crude duration");
    }
    Set<ResourceLocation> actual = new TreeSet<>();
    level.getRecipeManager().getAllRecipesFor(PyrotechRegistry.DRYING.get()).forEach(r -> actual.add(r.getId()));
    check(crudeCount >= 8, "5 shipped + 3 fixture crude recipes, got " + crudeCount);
    check(actual.equals(expected), "drying recipes are exactly the inherited ones: expected " + expected + ", got " + actual);

    InheritanceReport.RuleResult rule = RecipeInheritance.lastReport().rule(DryingRackInheritance.RULE_ID)
        .orElseThrow(() -> new GameTestAssertException("no report for " + DryingRackInheritance.RULE_ID));
    check(rule.state() == InheritanceReport.State.RAN && new TreeSet<>(rule.derived()).equals(expected), "report: RAN with the same ids, got " + rule);
    check(rule.excluded().contains(new ResourceLocation(Pyrotech.MOD_ID, "gametest/no_inherit")), "report lists the opted-out source");
    check(DryingRackBlockEntity.recipe(level, new ItemStack(Items.WHEAT)).map(r -> r.getId().getPath()).orElse("").equals("crude_drying_rack/crude_drying/straw"),
        "lookup over the final recipe set finds the inherited straw recipe");
    helper.succeed();
  }

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackInheritedDurationFormula(GameTestHelper helper) {

    // 1.12 INHERIT_TRANSFORMER: (int) (crude.getTimeTicks() * max(0, modifier)); DryingRackRecipe#getTimeTicks: max(1, (int) (t * base))
    check(DryingRecipe.inheritedTime(14400, 1.0) == 14400 && DryingRecipe.inheritedTime(14400, 0.5) == 7200, "modifier scales");
    check(DryingRecipe.inheritedTime(14400, -2) == 0 && DryingRecipe.durationTicks(0, 1.0) == 1, "negative modifier clamps to 0; duration at least 1");
    check(DryingRecipe.inheritedTime(CrudeDryingRecipe.durationTicks(1000, 1.5), 0.5) == 750, "crude base modifier applies first (1000 x 1.5 x 0.5)");
    check(DryingRecipe.durationTicks(750, 2.0) == 1500, "then the drying rack's own base modifier");
    helper.succeed();
  }

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackStackedStateAndLadderColumn(GameTestHelper helper) {

    place(helper, POS, Direction.NORTH);
    check(!helper.getBlockState(POS).getValue(DryingRackBlock.STACKED), "single rack: not stacked");
    check(!DryingRackBlock.isInColumn(helper.getLevel(), helper.absolutePos(POS)), "single rack: no ladder");
    place(helper, POS.above(), Direction.EAST);
    check(helper.getBlockState(POS).getValue(DryingRackBlock.STACKED), "rack below another: stacked (extra legs)");
    check(!helper.getBlockState(POS.above()).getValue(DryingRackBlock.STACKED), "top rack: not stacked");
    check(DryingRackBlock.isInColumn(helper.getLevel(), helper.absolutePos(POS)) && DryingRackBlock.isInColumn(helper.getLevel(), helper.absolutePos(POS.above())),
        "both racks of a column act as a ladder");
    helper.setBlock(POS.above(), PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState());
    check(!helper.getBlockState(POS).getValue(DryingRackBlock.STACKED) && !DryingRackBlock.isInColumn(helper.getLevel(), helper.absolutePos(POS)),
        "a crude rack above does not count (1.12: variant normal only)");
    helper.succeed();
  }

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackClimbRules(GameTestHelper helper) {

    ServerPlayer player = player(helper);
    double speed = 0.1;
    player.setDeltaMovement(0.2, -0.5, 0);
    DryingRackBlockEntity.climb(player, speed);
    check(player.getDeltaMovement().y == -speed && player.getDeltaMovement().x == 0.2, "falling is limited to the climb speed");
    player.fallDistance = 5;
    player.setDeltaMovement(0, 0, 0);
    player.horizontalCollision = true;
    player.zza = 1;
    DryingRackBlockEntity.climb(player, speed);
    check(player.getDeltaMovement().y == speed && player.fallDistance == 0, "walking into the rack climbs; fall distance reset");
    player.setShiftKeyDown(true);
    player.setDeltaMovement(0, -0.3, 0);
    DryingRackBlockEntity.climb(player, speed);
    check(player.getDeltaMovement().y == 0, "sneaking holds the player");
    AABB box = DryingRackBlockEntity.climbBox(BlockPos.ZERO);
    // tolerance: 0.5 - 0.6 is not exactly -0.1 in binary (run 20261205-164333)
    check(near(box.minX, -0.1) && near(box.maxX, 1.1) && near(box.minY, 0.3) && near(box.maxY, 0.7) && near(box.minZ, -0.1) && near(box.maxZ, 1.1),
        "1.12 reach: centre grown by (0.6, 0.2, 0.6), got " + box);
    helper.succeed();
  }

  @GameTest(template = T, batch = "drying_rack", timeoutTicks = 400)
  public static void dryingRackSlotsDryIndependently(GameTestHelper helper) {

    DryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    check(rack.slots() == 4, "four slots");
    check(rack.input().insertItem(0, new ItemStack(Items.DEAD_BUSH), false).isEmpty(), "slot 0 accepts an inherited recipe input");
    check(rack.dryTimeTotal(0) == 40, "slot 0 timer at the inherited duration (40)");
    AtomicInteger phase = new AtomicInteger();

    helper.onEachTick(() -> {
      if (phase.get() == 0 && helper.getTick() >= 15) {
        check(rack.input().insertItem(2, new ItemStack(Items.FERN), false).isEmpty(), "slot 2 accepts while slot 0 dries");
        phase.set(1);
      }
    });
    helper.succeedWhen(() -> {
      check(phase.get() == 1, "slot 2 not filled yet");
      check(rack.speed() > 0, "rack speed " + rack.speed());
      check(rack.output().getStackInSlot(0).is(Items.STICK), "slot 0 not dry yet: " + rack.dryTimeRemaining(0));
      // slot 2 started 15 ticks later: when slot 0 finishes it is still drying, and its result goes to its own output
      check(rack.output().getStackInSlot(2).isEmpty() && rack.input().getStackInSlot(2).is(Items.FERN) && rack.progress(2) < 1,
          "slot 2 must still be drying on its own timer");
      check(rack.input().getStackInSlot(1).isEmpty() && rack.output().getStackInSlot(1).isEmpty() && rack.dryTimeTotal(1) == -1
          && rack.input().getStackInSlot(3).isEmpty() && rack.dryTimeTotal(3) == -1, "slots 1 and 3 untouched");
    });
  }

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackQuadrantZonesFollowFacing(GameTestHelper helper) {

    for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST}) {
      DryingRackBlockEntity rack = place(helper, POS, facing);
      ServerPlayer player = player(helper);

      for (int slot = 0; slot < 4; slot++) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 2));
        Vec3 canonical = new Vec3((slot & 1) * 0.5 + 0.25, 12.0 / 16, ((slot >> 1) & 1) * 0.5 + 0.25);
        clickTop(helper, player, facing, canonical);
        check(rack.input().getStackInSlot(slot).is(Items.DEAD_BUSH), facing + ": quadrant " + slot + " fills slot " + slot);
        int filled = 0;
        for (int i = 0; i < 4; i++) {
          filled += rack.input().getStackInSlot(i).isEmpty() ? 0 : 1;
        }
        check(filled == slot + 1, facing + ": one click fills exactly one slot");
      }
      // the shelf's side is not a zone side (1.12: UP only)
      ServerPlayer side = player(helper);
      side.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FERN, 1));
      rack.input().extractItem(0, 1, false);
      Vec3 edge = worldPoint(helper, facing, new Vec3(0.25, 11.5 / 16, 1.0 / 16));
      Direction outward = ZoneSpace.toLocal(Direction.NORTH, facing);
      aim(side, edge, outward);
      side.gameMode.useItemOn(side, helper.getLevel(), side.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(edge, outward, helper.absolutePos(POS), false));
      check(rack.input().getStackInSlot(0).isEmpty() && side.getMainHandItem().getCount() == 1, facing + ": a side click inserts nothing");
    }
    helper.succeed();
  }

  @GameTest(template = T, batch = "drying_rack")
  public static void dryingRackDisplayTransforms(GameTestHelper helper) {

    // 1.12 TileDryingRack.Interaction: translate(x * 0.375 + 0.3125, 0.78125, z * 0.375 + 0.3125)
    for (int slot = 0; slot < 4; slot++) {
      Transform t = DryingRackBlockEntity.display(slot);
      float x = (slot & 1) * 0.375f + 0.3125f;
      float z = ((slot >> 1) & 1) * 0.375f + 0.3125f;
      check(t.translationX() == x && t.translationY() == 0.78125f && t.translationZ() == z && t.scaleX() == 0.25f && t.hasRotation(),
          "slot " + slot + " display " + t);
    }
    helper.succeed();
  }

  /** In-memory stage provider; own batch because the override is global. */
  @GameTest(template = T, batch = "rack_stages")
  public static void dryingRackStageGating(GameTestHelper helper) {

    Set<String> stages = new HashSet<>();
    Stages.overrideProviderForTests(new StageProvider() {
      public String name() { return "test"; }
      public boolean hasStage(net.minecraft.world.entity.player.Player player, String stage) { return stages.contains(stage); }
    });

    try {
      DryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
      ServerPlayer player = player(helper);
      Vec3 slot0 = new Vec3(0.25, 12.0 / 16, 0.25);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 2));
      clickTop(helper, player, Direction.NORTH, slot0);
      check(rack.input().getStackInSlot(0).isEmpty() && player.getMainHandItem().getCount() == 2, "without the stage: refused");
      check(Stages.check(player, DryingRackBlockEntity.STAGE_KEY) == Stages.Decision.DENIED, "decision DENIED");
      stages.add("pyrotech_test");
      clickTop(helper, player, Direction.NORTH, slot0);
      check(rack.input().getStackInSlot(0).is(Items.DEAD_BUSH), "with the stage: inserted");
      helper.succeed();
    } finally {
      Stages.clearTestOverride();
    }
  }

  // ------------------------------------------------------------------ helpers

  static DryingRackBlockEntity place(GameTestHelper helper, BlockPos pos, Direction facing) {

    // air first: setting another state of the same block keeps the old block entity and its items (run 20261205-164333)
    helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
    helper.setBlock(pos, PyrotechRegistry.DRYING_RACK.get().defaultBlockState().setValue(DryingRackBlock.FACING, facing));
    BlockEntity be = helper.getBlockEntity(pos);

    if (!(be instanceof DryingRackBlockEntity rack)) {
      throw new GameTestAssertException("expected a drying rack block entity, got " + be);
    }
    return rack;
  }

  private static ServerPlayer player(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    return new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "drying-rack-test"));
  }

  private static Vec3 worldPoint(GameTestHelper helper, Direction facing, Vec3 canonical) {

    BlockPos abs = helper.absolutePos(POS);
    return ZoneSpace.toLocal(canonical, facing).add(abs.getX(), abs.getY(), abs.getZ());
  }

  private static void clickTop(GameTestHelper helper, ServerPlayer player, Direction facing, Vec3 canonical) {

    Vec3 hit = worldPoint(helper, facing, canonical);
    aim(player, hit, Direction.UP);
    player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
        new BlockHitResult(hit, Direction.UP, helper.absolutePos(POS), false));
  }

  private static void aim(ServerPlayer player, Vec3 hit, Direction outward) {

    Vec3 eye = hit.add(Vec3.atLowerCornerOf(outward.getNormal()).scale(2.0));
    // look at the hit point
    Vec3 d = hit.subtract(eye);
    float yaw = (float) (Math.toDegrees(Math.atan2(-d.x, d.z)));
    float pitch = (float) (Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
  }

  private static boolean near(double a, double b) {

    return Math.abs(a - b) < 1e-9;
  }

  private static void check(boolean ok, String what) {

    if (!ok) {
      throw new GameTestAssertException(what);
    }
  }

  private DryingRackGameTests() {
  }
}
