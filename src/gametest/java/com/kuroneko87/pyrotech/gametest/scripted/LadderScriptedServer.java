/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.scripted;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server half of the scripted drying-rack ladder check (Athenaeum A6.3, D-A54; Pyrotech KI-18 item 8): a dedicated
 * server started with {@code -Dpyrotech.scripted.server=true} ({@code -Ppyrotech.scripted=server}). On login it builds
 * a column of {@value #COLUMN} drying racks facing south and places the player in front of it, in survival. While the
 * scripted client ({@link LadderScriptedClient}) climbs, holds and lets itself down, the server records the highest
 * position its movement packets reached; {@code /pyrotech_scripted check ladder} then logs
 * {@code [pyrotech-scripted/server] CHECK ladder PASS|FAIL}: the server accepted the climb (the player stood higher
 * than any jump reaches), the player is back on the floor and took no fall damage although the descent started more
 * than three blocks up. Inactive without the property.
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID)
public final class LadderScriptedServer {

  public static final boolean ENABLED = Boolean.getBoolean("pyrotech.scripted.server");

  /** Flat world grass layer; the arena stands on it (lit, unlike the empty sky). */
  public static final int FLOOR = -61;
  /** Racks in the column: four, so that the descent starts more than three blocks up (fall damage without the ladder). */
  public static final int COLUMN = 4;
  /** The lowest rack; the others stand directly above it. */
  public static final BlockPos RACK = new BlockPos(0, FLOOR + 1, -2);
  /** Where the player starts: two blocks south of the column, facing it. */
  public static final BlockPos STAND = new BlockPos(0, FLOOR + 1, 0);

  private static double highest = Double.NEGATIVE_INFINITY;

  @SubscribeEvent
  public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {

    if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    ServerLevel level = player.serverLevel();

    for (int x = -3; x <= 3; x++) {
      for (int z = -5; z <= 3; z++) {
        level.setBlockAndUpdate(new BlockPos(x, FLOOR, z), Blocks.STONE.defaultBlockState());
        for (int y = FLOOR + 1; y <= FLOOR + COLUMN + 3; y++) {
          level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
        }
      }
    }
    for (int i = 0; i < COLUMN; i++) {
      level.setBlockAndUpdate(RACK.above(i), PyrotechRegistry.DRYING_RACK.get().defaultBlockState()
          .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
    }
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.setHealth(player.getMaxHealth());
    player.connection.teleport(STAND.getX() + 0.5, STAND.getY(), STAND.getZ() + 0.5, 180, 0);
    highest = Double.NEGATIVE_INFINITY;
    log("arena ready for " + player.getScoreboardName() + ": " + COLUMN + " drying racks at " + RACK.toShortString());
  }

  @SubscribeEvent
  public static void onPlayerTick(TickEvent.PlayerTickEvent event) {

    if (ENABLED && event.phase == TickEvent.Phase.END && !event.player.level().isClientSide()) {
      highest = Math.max(highest, event.player.getY());
    }
  }

  @SubscribeEvent
  public static void onCommands(RegisterCommandsEvent event) {

    if (!ENABLED) {
      return;
    }
    event.getDispatcher().register(Commands.literal("pyrotech_scripted")
        .then(Commands.literal("check").then(Commands.argument("case", StringArgumentType.word()).executes(context -> {
          check(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "case"));
          context.getSource().sendSuccess(() -> Component.literal("checked"), false);
          return 1;
        }))));
  }

  private static void check(ServerPlayer player, String name) {

    double risen = highest - STAND.getY();
    String state = String.format(java.util.Locale.ROOT, "risen=%.2f y=%.2f onGround=%s health=%.1f/%.1f fallDistance=%.2f",
        risen, player.getY(), player.onGround(), player.getHealth(), player.getMaxHealth(), player.fallDistance);
    boolean ok = switch (name) {
      // above any jump (1.25) and high enough that a free fall would hurt (more than 3 blocks)
      case "ladder" -> risen > 3.2 && player.onGround() && Math.abs(player.getY() - STAND.getY()) < 0.01
          && player.getHealth() == player.getMaxHealth();
      default -> false;
    };
    log("CHECK " + name + " " + (ok ? "PASS" : "FAIL") + " (" + state + ")");
  }

  private static void log(String message) {

    Pyrotech.LOGGER.info("[pyrotech-scripted/server] {}", message);
  }

  private LadderScriptedServer() {
  }
}
