/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest;

import com.kuroneko87.pyrotech.GameTestAccess;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.block.CrudeDryingRackBlock;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Crude drying rack (first Pyrotech device on Athenaeum A2): registration, placement, datapack recipes, processing,
 * persistence (save/load, real chunk unload/reload, server restart), sync state, item-loss fixes, filtering, no
 * automation, module disabling, and the speed rules that GameTests can control (fire sources). Player clicks (A3) and
 * rendering (A4) are not testable yet; see docs/audits/M3_DRYING_RACK_SLICE.md.
 *
 * <p>Fixture recipes (gametest source set only): {@code pyrotech:gametest/quick} dead bush → stick in 40 ticks and
 * {@code pyrotech:gametest/multi_output} fern → 3 sticks in 40 ticks.
 */
@GameTestHolder(Pyrotech.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrudeDryingRackGameTests {

  private static final String T = "empty";
  private static final BlockPos POS = new BlockPos(1, 1, 1);
  static final BlockPos UNLOAD_POS = new BlockPos(24_040, 100, 24_040);
  static final BlockPos RESTART_POS = new BlockPos(-24_040, 100, 24_040);

  @GameTest(template = T, batch = "rack")
  public static void rackRegisteredWithBlockEntityAndLootDrop(GameTestHelper helper) {

    helper.assertTrue(PyrotechRegistry.CRUDE_DRYING_RACK.get().asItem() != Items.AIR, "block item registered");
    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    helper.assertTrue(rack.getType() == PyrotechRegistry.CRUDE_DRYING_RACK_BLOCK_ENTITY.get(), "block entity type");
    helper.assertTrue(rack.slots() == 1, "one slot");
    helper.assertTrue(helper.getBlockState(POS).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE), "mineable with axe");
    helper.succeed();
  }

  /**
   * 1.12 placement rules: face the clicked block; top/bottom clicks use the player's facing; a rack placed against a
   * crude rack copies its facing.
   */
  @GameTest(template = T, batch = "rack")
  public static void rackPlacementFacingRules(GameTestHelper helper) {

    CrudeDryingRackBlock block = PyrotechRegistry.CRUDE_DRYING_RACK.get();
    BlockPos wall = helper.absolutePos(new BlockPos(1, 1, 1));
    helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
    Player player = helper.makeMockPlayer();
    player.setYRot(180f); // looking north

    BlockState side = block.getStateForPlacement(context(player, wall, Direction.EAST));
    helper.assertTrue(side != null && side.getValue(CrudeDryingRackBlock.FACING) == Direction.WEST, "clicked east face -> faces west (towards the wall): " + side);
    BlockState top = block.getStateForPlacement(context(player, wall, Direction.UP));
    helper.assertTrue(top != null && top.getValue(CrudeDryingRackBlock.FACING) == player.getDirection(), "top click -> player's facing: " + top);

    helper.setBlock(new BlockPos(1, 1, 1), block.defaultBlockState().setValue(CrudeDryingRackBlock.FACING, Direction.EAST));
    BlockState copied = block.getStateForPlacement(context(player, wall, Direction.SOUTH));
    helper.assertTrue(copied != null && copied.getValue(CrudeDryingRackBlock.FACING) == Direction.EAST, "against a crude rack -> copies its facing: " + copied);
    helper.succeed();
  }

  /**
   * The five 1.12 default recipes load from the datapack with their ingredients (ore dictionary → tags) and times.
   */
  @GameTest(template = T, batch = "rack")
  public static void rackDefaultRecipesFromDatapack(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    Map<String, Integer> times = Map.of("straw", 14400, "plant_fibers_dried", 9600, "plant_fibers_dried_from_sapling", 12000, "sponge", 9600, "paper", 6000);
    times.forEach((name, ticks) -> {
      var recipe = level.getRecipeManager().byKey(new ResourceLocation(Pyrotech.MOD_ID, "crude_drying/" + name)).orElseThrow(() -> new GameTestAssertException("missing recipe crude_drying/" + name));
      helper.assertTrue(recipe instanceof CrudeDryingRecipe r && r.time() == ticks, name + ": time " + ticks);
    });
    expectResult(helper, new ItemStack(Items.WHEAT), PyrotechRegistry.STRAW.get().getDefaultInstance());
    expectResult(helper, new ItemStack(PyrotechRegistry.PLANT_FIBERS.get()), PyrotechRegistry.PLANT_FIBERS_DRIED.get().getDefaultInstance());
    expectResult(helper, new ItemStack(Items.OAK_SAPLING), PyrotechRegistry.PLANT_FIBERS_DRIED.get().getDefaultInstance());
    expectResult(helper, new ItemStack(Items.WET_SPONGE), new ItemStack(Items.SPONGE));
    expectResult(helper, new ItemStack(PyrotechRegistry.PULP.get()), new ItemStack(Items.PAPER));
    helper.assertTrue(CrudeDryingRackBlockEntity.recipe(level, new ItemStack(Items.STONE)).isEmpty(), "stone has no recipe");
    helper.assertTrue(level.getRecipeManager().byKey(new ResourceLocation(Pyrotech.MOD_ID, "crude_drying_rack")).isPresent(), "crafting recipe for the rack loaded");
    helper.succeed();
  }

  @GameTest(template = T, batch = "rack", timeoutTicks = 600)
  public static void rackDriesInputIntoResult(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    helper.assertTrue(rack.input().insertItem(0, new ItemStack(Items.DEAD_BUSH), false).isEmpty(), "input accepted");
    helper.assertTrue(rack.dryTimeTotal(0) == 40 && rack.dryTimeRemaining(0) == 40, "timer started at the recipe duration (modifier 1)");
    AtomicInteger sawProgress = new AtomicInteger();

    helper.succeedWhen(() -> {
      if (rack.speed() <= 0 && helper.getTick() > 25) {
        throw new GameTestAssertException("rack speed is " + rack.speed() + " (raining in the test world?)");
      }
      if (rack.progress(0) > 0 && rack.progress(0) < 1) {
        sawProgress.set(1);
      }
      if (!rack.output().getStackInSlot(0).is(Items.STICK)) {
        throw new GameTestAssertException("not dry yet: remaining " + rack.dryTimeRemaining(0) + "/" + rack.dryTimeTotal(0) + " speed " + rack.speed());
      }
      helper.assertTrue(rack.input().getStackInSlot(0).isEmpty(), "input consumed");
      helper.assertTrue(rack.dryTimeTotal(0) == -1, "timer reset");
      helper.assertTrue(sawProgress.get() == 1, "progress was reported between 0 and 1");
    });
  }

  @GameTest(template = T, batch = "rack", timeoutTicks = 600)
  public static void rackResultIsNeverTruncated(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    rack.input().insertItem(0, new ItemStack(Items.FERN), false);
    helper.succeedWhen(() -> {
      ItemStack out = rack.output().getStackInSlot(0);
      if (out.isEmpty()) {
        throw new GameTestAssertException("not dry yet");
      }
      helper.assertTrue(out.is(Items.STICK) && out.getCount() == 3, "whole result kept (1.12 lost 2 of 3): " + out);
    });
  }

  /**
   * A save whose input no longer has a recipe (e.g. removed by a reload) completes without deleting the item.
   */
  @GameTest(template = T, batch = "rack", timeoutTicks = 100)
  public static void rackKeepsInputWhoseRecipeDisappeared(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    CompoundTag tag = rack.saveWithoutMetadata();
    CompoundTag items = new CompoundTag();
    net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
    CompoundTag stone = new ItemStack(Items.STONE).save(new CompoundTag());
    stone.putInt("Slot", 0);
    list.add(stone);
    tag.getCompound("AthenaeumData").put("input", list);
    tag.putIntArray("dryTimeTotal", new int[]{1});
    tag.putIntArray("dryTimeRemaining", new int[]{1});
    rack.load(tag);
    helper.assertTrue(rack.input().getStackInSlot(0).is(Items.STONE) && rack.dryTimeRemaining(0) == 1, "state loaded");
    helper.succeedWhen(() -> {
      if (!rack.input().getStackInSlot(0).isEmpty()) {
        throw new GameTestAssertException("not completed yet");
      }
      helper.assertTrue(rack.output().getStackInSlot(0).is(Items.STONE), "input moved to the output unchanged, not deleted");
    });
  }

  @GameTest(template = T, batch = "rack", timeoutTicks = 100)
  public static void rackSaveLoadMidProgress(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    rack.input().insertItem(0, new ItemStack(Items.WET_SPONGE), false);

    helper.startSequence()
        .thenIdle(30)
        .thenExecute(() -> {
          helper.assertTrue(rack.dryTimeRemaining(0) < 9600 && rack.dryTimeRemaining(0) > 0, "progressing: " + rack.dryTimeRemaining(0));
          CompoundTag tag = rack.saveWithFullMetadata();
          BlockEntity loaded = BlockEntity.loadStatic(rack.getBlockPos(), rack.getBlockState(), tag);
          helper.assertTrue(loaded instanceof CrudeDryingRackBlockEntity, "loadStatic");
          assertSameState(helper, rack, (CrudeDryingRackBlockEntity) loaded, "after save/load");
        })
        .thenSucceed();
  }

  /**
   * What a client receives with the chunk: contents, speed and progress.
   */
  @GameTest(template = T, batch = "rack", timeoutTicks = 100)
  public static void rackUpdateTagCarriesSyncedState(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    rack.input().insertItem(0, new ItemStack(Items.WET_SPONGE), false);

    helper.startSequence()
        .thenIdle(25)
        .thenExecute(() -> {
          CrudeDryingRackBlockEntity client = new CrudeDryingRackBlockEntity(rack.getBlockPos(), rack.getBlockState());
          client.handleUpdateTag(rack.getUpdateTag());
          helper.assertTrue(client.input().getStackInSlot(0).is(Items.WET_SPONGE), "input synced");
          helper.assertTrue(client.speed() == rack.speed() && rack.speed() != 0, "speed synced: " + client.speed());
          helper.assertTrue(client.progress(0) == rack.progress(0) && rack.progress(0) > 0, "progress synced: " + client.progress(0));
        })
        .thenSucceed();
  }

  @GameTest(template = T, batch = "rack")
  public static void rackInputFilterAndLimit(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    helper.assertTrue(rack.input().insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1, "no recipe -> input refuses");
    helper.assertTrue(rack.input().insertItem(0, new ItemStack(Items.WHEAT, 5), false).getCount() == 4, "limit 1: 4 of 5 returned");
    helper.assertTrue(rack.input().insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1, "full");
    helper.succeed();
  }

  /**
   * The click-zone rule A3 will call (1.12 getInsertionIndex).
   */
  @GameTest(template = T, batch = "rack")
  public static void rackInsertionIndexRules(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    helper.assertTrue(rack.insertionIndex(0, new ItemStack(Items.WHEAT)) == 0, "empty rack + recipe item -> input");
    helper.assertTrue(rack.insertionIndex(0, new ItemStack(Items.STONE)) == 1, "empty rack + other item -> output (display)");
    rack.output().setStackInSlot(0, new ItemStack(Items.STONE));
    helper.assertTrue(rack.insertionIndex(0, new ItemStack(Items.WHEAT)) == 1, "occupied output keeps the slot for the output");
    rack.output().setStackInSlot(0, ItemStack.EMPTY);
    rack.input().insertItem(0, new ItemStack(Items.WHEAT), false);
    helper.assertTrue(rack.insertionIndex(0, new ItemStack(Items.STONE)) == 0, "occupied input keeps the slot for the input");
    helper.succeed();
  }

  /**
   * The 1.12 rack had no item capability: no face offers one, hoppers move nothing, and the unsided view is read only.
   */
  @GameTest(template = T, batch = "rack", timeoutTicks = 120)
  public static void rackHasNoAutomation(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    for (Direction side : Direction.values()) {
      helper.assertFalse(rack.getCapability(ForgeCapabilities.ITEM_HANDLER, side).isPresent(), "no item capability on " + side);
    }
    rack.output().setStackInSlot(0, new ItemStack(Items.STICK));
    IItemHandler unsided = rack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElseThrow();
    helper.assertTrue(unsided.getStackInSlot(1).is(Items.STICK), "unsided view shows contents");
    helper.assertTrue(unsided.extractItem(1, 1, false).isEmpty() && unsided.insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1, "unsided view read only");

    helper.setBlock(POS.above(), Blocks.HOPPER.defaultBlockState().setValue(BlockStateProperties.FACING_HOPPER, Direction.DOWN));
    helper.setBlock(POS.below(), Blocks.HOPPER.defaultBlockState());
    ((HopperBlockEntity) helper.getBlockEntity(POS.above())).setItem(0, new ItemStack(Items.WHEAT, 4));

    helper.runAfterDelay(100, () -> {
      helper.assertTrue(rack.input().getStackInSlot(0).isEmpty(), "hopper above inserted nothing");
      helper.assertTrue(rack.output().getStackInSlot(0).is(Items.STICK), "hopper below extracted nothing");
      helper.assertTrue(((HopperBlockEntity) helper.getBlockEntity(POS.above())).getItem(0).getCount() == 4, "feeder kept its wheat");
      helper.succeed();
    });
  }

  @GameTest(template = T, batch = "rack_module", timeoutTicks = 200)
  public static void rackModuleDisabledFreezesAndHides(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    rack.input().insertItem(0, new ItemStack(Items.WET_SPONGE), false);
    AtomicInteger frozenAt = new AtomicInteger();

    helper.startSequence()
        .thenIdle(25)
        .thenExecute(() -> {
          GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, false);
          frozenAt.set(rack.dryTimeRemaining(0));
          helper.assertFalse(rack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent(), "no capability while the module is disabled");
        })
        .thenIdle(40)
        .thenExecute(() -> {
          int now = rack.dryTimeRemaining(0);
          GameTestAccess.overrideModule(PyrotechModules.TECH_BASIC, null);
          helper.assertTrue(now == frozenAt.get(), "no progress while disabled: " + frozenAt.get() + " -> " + now);
          helper.assertTrue(rack.input().getStackInSlot(0).is(Items.WET_SPONGE), "contents kept while disabled");
        })
        .thenIdle(5)
        .thenExecute(() -> helper.assertTrue(rack.dryTimeRemaining(0) < frozenAt.get(), "progress resumes when re-enabled"))
        .thenSucceed();
  }

  /**
   * Fire sources in range add FIRE_SOURCE_BONUS each (soul fire on soul sand stays lit; #minecraft:fire).
   */
  @GameTest(template = T, batch = "rack_speed", timeoutTicks = 200)
  public static void rackFireSourceBonus(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    AtomicReference<Float> before = new AtomicReference<>();

    helper.startSequence()
        .thenIdle(25)
        .thenExecute(() -> {
          before.set(rack.speed());
          helper.setBlock(new BlockPos(2, 0, 2), Blocks.SOUL_SAND);
          helper.setBlock(new BlockPos(2, 1, 2), Blocks.SOUL_FIRE);
        })
        .thenIdle(25)
        .thenExecute(() -> {
          double expected = PyrotechServerConfig.CRUDE_DRYING_RACK_MODIFIERS.FIRE_SOURCE_BONUS.get() * PyrotechServerConfig.CRUDE_DRYING_RACK_SPEED_MODIFIER.get();
          float delta = rack.speed() - before.get();
          helper.assertTrue(Math.abs(delta - expected) < 1e-4, "one fire source adds " + expected + ", got " + delta + " (" + before.get() + " -> " + rack.speed() + ")");
        })
        .thenSucceed();
  }

  @GameTest(template = T, batch = "rack")
  public static void rackBreakDropsRackAndContents(GameTestHelper helper) {

    CrudeDryingRackBlockEntity rack = place(helper, POS, Direction.NORTH);
    rack.input().insertItem(0, new ItemStack(Items.WHEAT), false);
    rack.output().setStackInSlot(0, new ItemStack(Items.STICK, 3));
    BlockPos abs = helper.absolutePos(POS);
    helper.getLevel().destroyBlock(abs, true);
    List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2));
    int racks = 0, wheat = 0, sticks = 0;

    for (ItemEntity drop : drops) {
      ItemStack s = drop.getItem();
      if (s.is(PyrotechRegistry.CRUDE_DRYING_RACK.get().asItem())) racks += s.getCount();
      if (s.is(Items.WHEAT)) wheat += s.getCount();
      if (s.is(Items.STICK)) sticks += s.getCount();
    }
    helper.assertTrue(racks == 1 && wheat == 1 && sticks == 3, "drops rack=" + racks + " wheat=" + wheat + " sticks=" + sticks);
    drops.forEach(ItemEntity::discard);
    helper.succeed();
  }

  @GameTest(template = T, batch = "rack_unload", timeoutTicks = 2400)
  public static void rackRealChunkUnloadReload(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    ChunkPos chunk = new ChunkPos(UNLOAD_POS);
    AtomicReference<CrudeDryingRackBlockEntity> original = new AtomicReference<>();
    AtomicReference<int[]> saved = new AtomicReference<>();

    helper.startSequence()
        .thenExecute(() -> {
          level.setBlock(UNLOAD_POS, PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState().setValue(CrudeDryingRackBlock.FACING, Direction.EAST), 3);
          CrudeDryingRackBlockEntity rack = (CrudeDryingRackBlockEntity) level.getBlockEntity(UNLOAD_POS);
          rack.input().insertItem(0, new ItemStack(Items.WET_SPONGE), false);
          original.set(rack);
        })
        // wait for the real unload of the rack itself (hasChunk is not a loaded check here; Athenaeum run 20261204-141422)
        .thenWaitUntil(() -> {
          if (!original.get().isRemoved()) {
            throw new GameTestAssertException("waiting for chunk " + chunk + " to unload");
          }
        })
        .thenExecute(() -> {
          CrudeDryingRackBlockEntity old = original.get();
          helper.assertTrue(old.isRemoved(), "unloaded rack marked removed");
          saved.set(new int[]{old.dryTimeTotal(0), old.dryTimeRemaining(0)});
          BlockEntity reloaded = level.getBlockEntity(UNLOAD_POS);
          if (!(reloaded instanceof CrudeDryingRackBlockEntity rack)) {
            throw new GameTestAssertException("after reload: expected the rack, got " + reloaded + " (block " + level.getBlockState(UNLOAD_POS) + ")");
          }
          // same instance = revived from memory before the chunk was dropped; new instance = read from disk (both valid)
          if (rack == old) {
            helper.assertFalse(rack.isRemoved(), "revived rack is no longer removed");
            Pyrotech.LOGGER.info("[unload] chunk {} revived from memory (same block entity instance)", chunk);
          } else {
            Pyrotech.LOGGER.info("[unload] chunk {} reloaded from disk (new block entity instance)", chunk);
          }
          helper.assertTrue(rack.input().getStackInSlot(0).is(Items.WET_SPONGE), "input kept");
          helper.assertTrue(rack.dryTimeTotal(0) == saved.get()[0] && rack.dryTimeRemaining(0) == saved.get()[1], "progress kept: " + rack.dryTimeRemaining(0) + "/" + rack.dryTimeTotal(0));
          helper.assertTrue(level.getBlockState(UNLOAD_POS).getValue(CrudeDryingRackBlock.FACING) == Direction.EAST, "facing kept");
          rack.input().setStackInSlot(0, ItemStack.EMPTY);
          level.setBlock(UNLOAD_POS, Blocks.AIR.defaultBlockState(), 3 | 32); // flag 32: no drops of the rack item
        })
        .thenSucceed();
  }

  /**
   * Two-run check (see the Athenaeum counterpart): the verify script requires "[restart] VERIFIED crude drying rack" in
   * the second GameTest run.
   */
  @GameTest(template = T, batch = "rack_restart", timeoutTicks = 200)
  public static void rackServerRestartPersistence(GameTestHelper helper) {

    ServerLevel level = helper.getLevel();
    BlockEntity existing = level.getBlockEntity(RESTART_POS);

    if (existing instanceof CrudeDryingRackBlockEntity rack) {
      helper.assertTrue(rack.input().getStackInSlot(0).is(Items.WET_SPONGE), "input after restart: " + rack.input().getStackInSlot(0));
      helper.assertTrue(rack.output().getStackInSlot(0).isEmpty(), "output after restart");
      // the rack may have ticked before its chunk was saved (unticketed far chunks normally do not tick): progress can
      // only have advanced from the written 4321, never reset or been lost
      helper.assertTrue(rack.dryTimeTotal(0) == 9600 && rack.dryTimeRemaining(0) > 0 && rack.dryTimeRemaining(0) <= 4321,
          "timer after restart: " + rack.dryTimeRemaining(0) + "/" + rack.dryTimeTotal(0));
      helper.assertTrue(level.getBlockState(RESTART_POS).getValue(CrudeDryingRackBlock.FACING) == Direction.WEST, "facing after restart");
      Pyrotech.LOGGER.info("[restart] VERIFIED crude drying rack state written by a previous server run at {}", RESTART_POS);
      rack.input().setStackInSlot(0, ItemStack.EMPTY);
    } else {
      Pyrotech.LOGGER.info("[restart] first run: no crude drying rack at {} (found {}); writing it for the next run", RESTART_POS, existing);
    }
    level.setBlock(RESTART_POS, Blocks.AIR.defaultBlockState(), 3 | 32);
    level.setBlock(RESTART_POS, PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState().setValue(CrudeDryingRackBlock.FACING, Direction.WEST), 3);
    CrudeDryingRackBlockEntity rack = (CrudeDryingRackBlockEntity) level.getBlockEntity(RESTART_POS);
    // a known mid-progress state, written through the rack's own load path
    CompoundTag tag = rack.saveWithoutMetadata();
    net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
    CompoundTag sponge = new ItemStack(Items.WET_SPONGE).save(new CompoundTag());
    sponge.putInt("Slot", 0);
    list.add(sponge);
    tag.getCompound("AthenaeumData").put("input", list);
    tag.putIntArray("dryTimeTotal", new int[]{9600});
    tag.putIntArray("dryTimeRemaining", new int[]{4321});
    rack.load(tag);
    rack.setChanged();
    helper.succeed();
  }

  // ------------------------------------------------------------------ helpers

  static CrudeDryingRackBlockEntity place(GameTestHelper helper, BlockPos pos, Direction facing) {

    helper.setBlock(pos, PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState().setValue(CrudeDryingRackBlock.FACING, facing));
    BlockEntity be = helper.getBlockEntity(pos);

    if (!(be instanceof CrudeDryingRackBlockEntity rack)) {
      throw new GameTestAssertException("expected a crude drying rack block entity, got " + be);
    }
    return rack;
  }

  static BlockPlaceContext context(Player player, BlockPos clicked, Direction face) {

    Vec3 hit = Vec3.atCenterOf(clicked).relative(face, 0.5);
    return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(PyrotechRegistry.CRUDE_DRYING_RACK.get()), new BlockHitResult(hit, face, clicked, false));
  }

  static void expectResult(GameTestHelper helper, ItemStack input, ItemStack expected) {

    ItemStack result = CrudeDryingRackBlockEntity.recipe(helper.getLevel(), input).map(CrudeDryingRecipe::result).orElse(ItemStack.EMPTY);
    helper.assertTrue(ItemStack.matches(result, expected), input + " -> " + result + ", expected " + expected);
  }

  static void assertSameState(GameTestHelper helper, CrudeDryingRackBlockEntity a, CrudeDryingRackBlockEntity b, String when) {

    helper.assertTrue(ItemStack.matches(a.input().getStackInSlot(0), b.input().getStackInSlot(0)), when + ": input");
    helper.assertTrue(ItemStack.matches(a.output().getStackInSlot(0), b.output().getStackInSlot(0)), when + ": output");
    helper.assertTrue(a.dryTimeTotal(0) == b.dryTimeTotal(0) && a.dryTimeRemaining(0) == b.dryTimeRemaining(0), when + ": timer " + b.dryTimeRemaining(0) + "/" + b.dryTimeTotal(0));
    helper.assertTrue(a.speed() == b.speed(), when + ": speed");
  }

  private CrudeDryingRackGameTests() {
  }
}
