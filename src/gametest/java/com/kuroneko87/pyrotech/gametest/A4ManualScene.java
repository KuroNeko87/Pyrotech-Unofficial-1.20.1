/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dev-only setup for the single A4 manual session (Athenaeum A4_PLAN §5): {@code /pyrotech_dev a4_scene} builds four
 * crude drying racks around the player, one per facing, each front towards the player, and fills the inventory.
 * Lives in the gametest source set, so it is never in the released jar (verifyReleaseJar).
 *
 * <ul>
 *   <li>NORTH of you (faces SOUTH): drying plant fibers (Pyrotech item, progress particles).</li>
 *   <li>EAST of you (faces WEST): 5 straw in the output (sneak: quantity text).</li>
 *   <li>SOUTH of you (faces NORTH): empty (hold a recipe item: ghost).</li>
 *   <li>WEST of you (faces EAST): drying wheat (particles on an EAST-facing rack, D-31).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class A4ManualScene {

  @SubscribeEvent
  public static void onRegisterCommands(RegisterCommandsEvent event) {

    event.getDispatcher().register(Commands.literal("pyrotech_dev").requires(source -> source.hasPermission(2))
        .then(Commands.literal("a4_scene").executes(A4ManualScene::build)));
  }

  private static int build(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

    ServerPlayer player = context.getSource().getPlayerOrException();
    ServerLevel level = player.serverLevel();
    BlockPos centre = player.blockPosition();

    for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-3, 0, -3), centre.offset(3, 3, 3))) {
      level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }
    for (Direction facing : Direction.Plane.HORIZONTAL) {
      BlockPos pos = centre.relative(facing.getOpposite(), 2).above();
      level.setBlockAndUpdate(pos, PyrotechRegistry.CRUDE_DRYING_RACK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));

      if (level.getBlockEntity(pos) instanceof CrudeDryingRackBlockEntity rack) {
        switch (facing) {
          case SOUTH -> rack.input().insertItem(0, new ItemStack(PyrotechRegistry.PLANT_FIBERS.get()), false);
          case WEST -> rack.output().setStackInSlot(0, new ItemStack(PyrotechRegistry.STRAW.get(), 5));
          case EAST -> rack.input().insertItem(0, new ItemStack(Items.WHEAT), false);
          default -> { } // NORTH: empty, for the ghost
        }
      }
    }
    player.getInventory().clearContent();
    player.getInventory().add(new ItemStack(PyrotechRegistry.PLANT_FIBERS.get(), 16));
    player.getInventory().add(new ItemStack(Items.WHEAT, 16));
    player.getInventory().add(new ItemStack(PyrotechRegistry.PULP.get(), 4));
    player.getInventory().add(new ItemStack(Items.OAK_LOG, 8));
    player.getInventory().add(new ItemStack(Items.IRON_PICKAXE));
    player.getInventory().add(new ItemStack(Items.STICK, 4));
    level.setDayTime(6000);
    level.setWeatherParameters(120_000, 0, false, false);
    context.getSource().sendSuccess(() -> Component.literal("A4 scene: racks N (drying fibers), E (5 straw), S (empty), W (drying wheat). "
        + "See Athenaeum docs/audits/A4_MANUAL_SESSION.md"), false);
    return 1;
  }

  private A4ManualScene() {
  }
}
