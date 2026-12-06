/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.scripted;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Client half of the scripted drying-rack ladder check (Athenaeum A6.3, D-A54; Pyrotech KI-18 item 8). With
 * {@code -Dpyrotech.scripted.client=true} ({@code -Ppyrotech.scripted=client}) the dev client joins the dedicated test
 * server ({@link LadderScriptedServer}) and climbs with real movement input only (forward through the player's
 * {@link Input}; no jump, no teleport), so the climbing runs in the client's own movement simulation, as for a player:
 * <ol>
 *   <li><b>climb:</b> walking into the column lifts the player more than one block, which walking and stepping cannot;</li>
 *   <li><b>hold:</b> sneaking keeps the player at that height for two seconds;</li>
 *   <li><b>climb on:</b> more than 3.2 blocks above the floor (beyond any jump);</li>
 *   <li><b>descend:</b> without input the player slides down no faster than the configured climb speed (0.1 per tick)
 *       and lands; the server then confirms the height it accepted and that no fall damage was taken.</li>
 * </ol>
 * Ends with {@code [pyrotech-scripted/client] RESULT ...} and closes the client.
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LadderScriptedClient {

  private static final boolean ENABLED = Boolean.getBoolean("pyrotech.scripted.client");
  private static final String ADDRESS = System.getProperty("pyrotech.scripted.address", "localhost:25598");
  private static final int JOIN_TIMEOUT_TICKS = 20 * 180;
  private static final double CLIMB_SPEED = 0.1; // the config default the server runs with
  private static final double FIRST_HEIGHT = 1.2;
  private static final double TOP_HEIGHT = 3.4;
  private static final int HOLD_TICKS = 40;

  private enum Phase { JOIN, CLIMB, HOLD, CLIMB_ON, DESCEND, CHECK, DONE }

  private static boolean skipOnboarding;
  private static boolean connecting;
  private static boolean connectSent;
  private static Phase phase = Phase.JOIN;
  private static int ticks;
  private static double holdY;
  private static double holdDrift;
  private static double fastestDescent;
  private static final List<String> FAILURES = new ArrayList<>();
  private static int checks;
  private static int stopIn = -1;

  @SubscribeEvent
  public static void onScreenInit(ScreenEvent.Init.Post event) {

    if (!ENABLED || connecting) {
      return;
    }
    if (event.getScreen() instanceof AccessibilityOnboardingScreen) {
      skipOnboarding = true; // fresh run folder: leave the one-time screen on the next tick
      return;
    }
    if (event.getScreen() instanceof TitleScreen) {
      connecting = true;
    }
  }

  @SubscribeEvent
  public static void onClientTick(TickEvent.ClientTickEvent event) {

    if (!ENABLED || event.phase != TickEvent.Phase.END) {
      return;
    }
    Minecraft mc = Minecraft.getInstance();

    if (skipOnboarding) {
      skipOnboarding = false;
      mc.options.onboardAccessibility = false;
      mc.options.save();
      mc.setScreen(new TitleScreen());
      return;
    }
    if (stopIn > 0 && --stopIn == 0) {
      mc.stop();
      return;
    }
    if (!connecting || stopIn >= 0) {
      return;
    }
    if (!connectSent) {
      if (mc.screen instanceof TitleScreen title) {
        connectSent = true;
        log("connecting to " + ADDRESS);
        ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(ADDRESS), new ServerData("pyrotech-scripted", ADDRESS, false), false);
      }
      return;
    }
    ticks++;
    LocalPlayer player = mc.player;

    switch (phase) {
      case JOIN -> {
        if (player != null && mc.level != null && columnVisible(mc) && player.onGround()
            && player.position().distanceToSqr(Vec3.atBottomCenterOf(LadderScriptedServer.STAND)) < 0.25) {
          log("arena visible; walking into the column");
          next(Phase.CLIMB);
          input(player).forward = true;
        } else if (ticks > JOIN_TIMEOUT_TICKS) {
          fail("not connected or the column never became visible within " + JOIN_TIMEOUT_TICKS + " ticks (screen: " + mc.screen + ")");
          finish();
        }
      }
      case CLIMB -> {
        if (height(player) >= FIRST_HEIGHT) {
          expect(true, String.format(java.util.Locale.ROOT, "climb: walking into the column lifted the player %.2f blocks (walking and stepping reach 0.6)", height(player)));
          input(player).forward = false;
          input(player).sneak = true;
          next(Phase.HOLD);
        } else if (ticks > 200) {
          fail(String.format(java.util.Locale.ROOT, "climb: still at %.2f blocks after 200 ticks of walking into the column", height(player)));
          finish();
        }
      }
      case HOLD -> {
        if (ticks == 5) { // let the last upward tick settle
          holdY = player.getY();
          holdDrift = 0;
        } else if (ticks > 5) {
          holdDrift = Math.max(holdDrift, Math.abs(player.getY() - holdY));
        }
        if (ticks >= 5 + HOLD_TICKS) {
          expect(holdDrift < 0.05 && !player.onGround(), String.format(java.util.Locale.ROOT,
              "hold: sneaking kept the player at %.2f blocks for %d ticks (drift %.3f, onGround %s)", height(player), HOLD_TICKS, holdDrift, player.onGround()));
          input(player).sneak = false;
          input(player).forward = true;
          next(Phase.CLIMB_ON);
        }
      }
      case CLIMB_ON -> {
        if (height(player) >= TOP_HEIGHT) {
          expect(true, String.format(java.util.Locale.ROOT, "climb on: %.2f blocks above the floor, beyond any jump (1.25)", height(player)));
          input(player).forward = false;
          fastestDescent = 0;
          next(Phase.DESCEND);
        } else if (ticks > 400) {
          fail(String.format(java.util.Locale.ROOT, "climb on: still at %.2f blocks after 400 ticks", height(player)));
          finish();
        }
      }
      case DESCEND -> {
        if (ticks > 1 && !player.onGround()) {
          fastestDescent = Math.max(fastestDescent, player.getY() < player.yo ? player.yo - player.getY() : 0);
        }
        if (player.onGround() && ticks > 5) {
          expect(fastestDescent <= CLIMB_SPEED + 0.01 && ticks >= (int) (TOP_HEIGHT / CLIMB_SPEED) - 2, String.format(java.util.Locale.ROOT,
              "descend: landed after %d ticks, never faster than %.3f blocks per tick (limit %.2f; a free fall takes about 14 ticks)",
              ticks, fastestDescent, CLIMB_SPEED));
          next(Phase.CHECK);
          player.connection.sendCommand("pyrotech_scripted check ladder");
        } else if (ticks > 400) {
          fail("descend: not back on the floor after 400 ticks");
          finish();
        }
      }
      case CHECK -> {
        if (ticks >= 20) { // the server logs its verdict; give it a second
          next(Phase.DONE);
          finish();
        }
      }
      case DONE -> {
      }
    }
  }

  private static boolean columnVisible(Minecraft mc) {

    for (int i = 0; i < LadderScriptedServer.COLUMN; i++) {
      if (!(mc.level.getBlockEntity(LadderScriptedServer.RACK.above(i)) instanceof DryingRackBlockEntity)) {
        return false;
      }
    }
    return true;
  }

  private static double height(LocalPlayer player) {

    return player.getY() - LadderScriptedServer.STAND.getY();
  }

  private static void next(Phase to) {

    log("phase " + to + String.format(java.util.Locale.ROOT, " at %.2f blocks", Minecraft.getInstance().player == null ? 0 : height(Minecraft.getInstance().player)));
    phase = to;
    ticks = 0;
  }

  private static ForcedInput input(LocalPlayer player) {

    if (!(player.input instanceof ForcedInput)) {
      player.input = new ForcedInput(player.input);
    }
    return (ForcedInput) player.input;
  }

  /**
   * Drives forward and sneak through the player's movement input, the source the client's movement simulation reads
   * (pressing key mappings does not work for an unfocused window, Athenaeum run 20261205-001056). Everything else comes
   * from the real input, so a person at the keyboard is not locked out.
   */
  private static final class ForcedInput extends Input {

    private final Input delegate;
    private boolean forward;
    private boolean sneak;

    private ForcedInput(Input delegate) {

      this.delegate = delegate;
    }

    @Override
    public void tick(boolean slowDown, float slowDownFactor) {

      this.delegate.tick(slowDown, slowDownFactor);
      this.up = this.delegate.up || this.forward;
      this.down = this.delegate.down;
      this.left = this.delegate.left;
      this.right = this.delegate.right;
      this.jumping = false;
      this.shiftKeyDown = this.sneak;
      this.leftImpulse = this.delegate.leftImpulse;
      this.forwardImpulse = this.forward ? 1.0f : this.delegate.forwardImpulse;
      if (slowDown) {
        this.leftImpulse *= slowDownFactor;
        this.forwardImpulse = this.forward ? slowDownFactor : this.forwardImpulse;
      }
    }
  }

  private static void expect(boolean ok, String what) {

    checks++;
    if (ok) {
      log("ok " + what);
    } else {
      FAILURES.add(what);
      log("FAIL " + what);
    }
  }

  private static void fail(String what) {

    expect(false, what);
  }

  private static void finish() {

    log("RESULT " + (FAILURES.isEmpty() ? "PASS " + checks + " checks" : "FAIL " + FAILURES.size() + "/" + checks + ": " + FAILURES));
    stopIn = 40;
  }

  private static void log(String message) {

    Pyrotech.LOGGER.info("[pyrotech-scripted/client] {}", message);
  }

  private LadderScriptedClient() {
  }
}
