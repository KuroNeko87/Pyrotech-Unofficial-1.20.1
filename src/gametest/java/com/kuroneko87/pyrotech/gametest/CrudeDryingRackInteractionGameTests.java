/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest;

import com.kuroneko87.athenaeum.api.interaction.InteractionType;
import com.kuroneko87.athenaeum.api.interaction.Interactions;
import com.kuroneko87.athenaeum.api.stage.StageProvider;
import com.kuroneko87.athenaeum.api.stage.Stages;
import com.kuroneko87.athenaeum.api.interaction.ZoneHit;
import com.kuroneko87.athenaeum.api.interaction.ZoneSpace;
import com.kuroneko87.athenaeum.internal.interaction.InteractionExecutor;
import com.kuroneko87.pyrotech.GameTestAccess;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;
import java.util.UUID;

/**
 * A3.5: the crude drying rack's own interaction rules, through Athenaeum's framework and the vanilla click path
 * ({@code ServerPlayerGameMode#useItemOn}). Zone geometry, ordering, validation, scroll networking and item safety are
 * Athenaeum's and verified there (verification policy: reuse verified infrastructure); this class covers the rack's
 * configuration: its zone under four facings, 1.12 routing between input and output, the one-item handlers, removal,
 * scroll ±1, creative (D-30), module gating, the drying timer starting on a click, and no item placed against it.
 * Dead bush is the fast GameTest recipe (dead bush → stick); stone and dirt have no recipe.
 */
@GameTestHolder(Pyrotech.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrudeDryingRackInteractionGameTests {

  private static final String T = "empty";
  private static final String BATCH = "rack_interaction";
  private static final BlockPos POS = new BlockPos(1, 1, 1);
  /** A point on the rack's open (canonical south) face: canonical x 0.5, y 13.5 px, z 5 px. */
  private static final Vec3 OPEN_FACE = new Vec3(0.5, 13.5 / 16, 5.0 / 16);

  @GameTest(template = T, batch = BATCH)
  public static void rackZoneFollowsFacing(GameTestHelper helper) {

    ServerPlayer player = player(helper);

    for (Direction facing : Direction.Plane.HORIZONTAL) {
      CrudeDryingRackBlockEntity rack = CrudeDryingRackGameTests.place(helper, POS, facing);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH));
      InteractionResult result = click(helper, player, facing, OPEN_FACE);
      check(rack.input().getStackInSlot(0).is(Items.DEAD_BUSH) && player.getMainHandItem().isEmpty(), facing + ": click on the rack's open face inserts");
      check(result == InteractionResult.CONSUME, facing + ": consumed, got " + result);
      Optional<ZoneHit> pick = Interactions.pick(helper.getLevel(), helper.absolutePos(POS), player.getEyePosition(), worldPoint(helper, facing, OPEN_FACE),
          InteractionHand.MAIN_HAND, InteractionType.USE);
      check(pick.isPresent() && pick.get().zone().id().equals("rack"), facing + ": the outline marks the rack zone");
      rack.input().setStackInSlot(0, ItemStack.EMPTY);
    }
    helper.succeed();
  }

  @GameTest(template = T, batch = BATCH)
  public static void rackRoutingAndRemoval(GameTestHelper helper) {

    ServerPlayer player = player(helper);
    CrudeDryingRackBlockEntity rack = CrudeDryingRackGameTests.place(helper, POS, Direction.NORTH);

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 3));
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.input().getStackInSlot(0).getCount() == 1 && player.getMainHandItem().getCount() == 2, "recipe item: one goes to the input");
    check(rack.dryTimeTotal(0) > 0 && rack.dryTimeRemaining(0) == rack.dryTimeTotal(0), "the click started the drying timer");

    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.input().getStackInSlot(0).getCount() == 1 && player.getMainHandItem().getCount() == 2, "occupied: nothing more goes in");

    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.input().getStackInSlot(0).isEmpty() && count(player, Items.DEAD_BUSH) == 1 && rack.dryTimeTotal(0) == -1,
        "empty hand takes the item back; the timer resets");

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 2));
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.output().getStackInSlot(0).is(Items.DIRT) && rack.output().getStackInSlot(0).getCount() == 1
        && player.getMainHandItem().getCount() == 1, "other item: one hangs in the output (1.12)");

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH));
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.input().getStackInSlot(0).isEmpty() && player.getMainHandItem().getCount() == 1, "output occupied: the recipe item is refused");

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 4));
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(player.getMainHandItem().getCount() == 4 && helper.getLevel().getBlockState(helper.absolutePos(POS).relative(Direction.SOUTH)).isAir(),
        "refused item is not placed against the rack");

    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.output().getStackInSlot(0).isEmpty() && count(player, Items.DIRT) == 1, "empty hand takes the output item");
    helper.succeed();
  }

  @GameTest(template = T, batch = BATCH)
  public static void rackScrollCreativeAndModule(GameTestHelper helper) {

    ServerPlayer player = player(helper);
    CrudeDryingRackBlockEntity rack = CrudeDryingRackGameTests.place(helper, POS, Direction.NORTH);

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 2));
    scroll(helper, player, InteractionType.SCROLL_UP);
    check(rack.input().getStackInSlot(0).getCount() == 1 && player.getMainHandItem().getCount() == 1, "scroll up hangs one");
    scroll(helper, player, InteractionType.SCROLL_DOWN);
    check(rack.input().getStackInSlot(0).isEmpty() && count(player, Items.DEAD_BUSH) == 2, "scroll down takes one");

    player.getAbilities().instabuild = true;
    click(helper, player, Direction.NORTH, OPEN_FACE);
    check(rack.input().getStackInSlot(0).getCount() == 1 && player.getMainHandItem().getCount() == 2, "creative: rack filled, held stack kept (D-30)");
    player.getAbilities().instabuild = false;
    rack.input().setStackInSlot(0, ItemStack.EMPTY);

    try {
      GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, false);
      InteractionResult result = click(helper, player, Direction.NORTH, OPEN_FACE);
      check(rack.input().getStackInSlot(0).isEmpty() && player.getMainHandItem().getCount() == 2, "module disabled: no interaction");
      check(result == InteractionResult.CONSUME, "module disabled: the click is still consumed (1.12), got " + result);
    } finally {
      GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, null);
    }
    helper.succeed();
  }

  // ------------------------------------------------------------------ helpers

  /**
   * A5.2: stage gating through the vanilla click path with an in-memory provider (no GameStages in this run). The
   * requirement comes from this source set's data ({@code pyrotech_test}); own batch because the override is global.
   */
  @GameTest(template = T, batch = "rack_stages")
  public static void rackStageGating(GameTestHelper helper) {

    java.util.Set<String> stages = new java.util.HashSet<>();
    Stages.overrideProviderForTests(new StageProvider() {
      public String name() { return "test"; }
      public boolean hasStage(net.minecraft.world.entity.player.Player player, String stage) { return stages.contains(stage); }
    });

    try {
      ServerPlayer player = player(helper);
      CrudeDryingRackBlockEntity rack = CrudeDryingRackGameTests.place(helper, POS, Direction.NORTH);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 2));
      click(helper, player, Direction.NORTH, OPEN_FACE);
      check(rack.input().getStackInSlot(0).isEmpty() && player.getMainHandItem().getCount() == 2, "without the stage: refused, nothing moves");
      check(Stages.check(player, CrudeDryingRackBlockEntity.STAGE_KEY) == Stages.Decision.DENIED, "decision DENIED");
      stages.add("pyrotech_test");
      click(helper, player, Direction.NORTH, OPEN_FACE);
      check(rack.input().getStackInSlot(0).is(Items.DEAD_BUSH) && player.getMainHandItem().getCount() == 1, "with the stage: inserted");
      Stages.overrideProviderForTests(null);
      check(Stages.check(player, CrudeDryingRackBlockEntity.STAGE_KEY) == Stages.Decision.ALLOWED_NO_PROVIDER, "without a provider: allowed (1.12)");
      helper.succeed();

    } finally {
      Stages.clearTestOverride();
    }
  }

  private static ServerPlayer player(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    return new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "rack-test"));
  }

  private static Vec3 worldPoint(GameTestHelper helper, Direction facing, Vec3 canonical) {

    BlockPos abs = helper.absolutePos(POS);
    return ZoneSpace.toLocal(canonical, facing).add(abs.getX(), abs.getY(), abs.getZ());
  }

  /** Clicks the canonical point from 2 blocks out along the canonical south side, through the vanilla path. */
  private static InteractionResult click(GameTestHelper helper, ServerPlayer player, Direction facing, Vec3 canonical) {

    Vec3 hit = worldPoint(helper, facing, canonical);
    Direction side = ZoneSpace.toLocal(Direction.SOUTH, facing);
    aim(player, hit, side);
    return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
        new BlockHitResult(hit, side, helper.absolutePos(POS), false));
  }

  /** Test-only use of Athenaeum's server executor: the scroll network path is verified in Athenaeum (A3.3, A3.4). */
  private static void scroll(GameTestHelper helper, ServerPlayer player, InteractionType type) {

    Vec3 hit = worldPoint(helper, Direction.NORTH, OPEN_FACE);
    aim(player, hit, Direction.SOUTH);
    InteractionExecutor.run(player, helper.getLevel(), helper.absolutePos(POS), helper.getBlockState(POS), InteractionHand.MAIN_HAND, type, hit);
  }

  private static void aim(ServerPlayer player, Vec3 hit, Direction outward) {

    Vec3 eye = hit.add(Vec3.atLowerCornerOf(outward.getNormal()).scale(2.0));
    player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, 0, 0);
  }

  private static int count(ServerPlayer player, Item item) {

    int n = 0;
    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
      ItemStack stack = player.getInventory().getItem(i);
      if (stack.is(item)) {
        n += stack.getCount();
      }
    }
    return n;
  }

  private static void check(boolean ok, String what) {

    if (!ok) {
      throw new GameTestAssertException(what);
    }
  }

  private CrudeDryingRackInteractionGameTests() {
  }
}
