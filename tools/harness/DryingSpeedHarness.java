import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed.Conditions;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed.Modifiers;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Cloud checks of the drying-rack speed rule against hand-computed values from 1.12 TileDryingRackBase#updateSpeed
 * (default crude modifiers). World sampling is covered by GameTests. Needs assets/minecraft/lang/en_us.json ("{}") and
 * ASM on the classpath for the vanilla bootstrap (cloud pre-check).
 */
public class DryingSpeedHarness {
  static int pass, fail;
  static void check(String n, boolean ok) { if (ok) { pass++; System.out.println("ok   " + n); } else { fail++; System.out.println("FAIL " + n); } }
  static void near(String n, float actual, double expected) { check(n + " (got " + actual + ", expected " + expected + ")", Math.abs(actual - expected) < 1e-5); }

  // defaults: DIRECT_RAIN -1, INDIRECT_RAIN 0.25, NETHER 2, BASE_DERIVED 1, HOT 0.2, DRY 0.2, COLD -0.2, WET -0.2, FIRE 0.2, DAYTIME 0.2
  static final Modifiers M = new Modifiers(-1, 0.25, 2, 1, 0.2, 0.2, -0.2, -0.2, 0.2, 0.2, 1.0);

  static Conditions c(Double explicit, boolean canRain, boolean rainOnRack, boolean raining, boolean humid, boolean nether,
                      boolean hot, boolean dry, boolean cold, boolean wet, int fires, boolean sky, long time) {
    return new Conditions(explicit, canRain, rainOnRack, raining, humid, nether, hot, dry, cold, wet, fires, sky, time);
  }

  public static void main(String[] args) {
    net.minecraft.SharedConstants.tryDetectVersion();
    net.minecraft.server.Bootstrap.bootStrap(); // DryingSpeed holds a block TagKey
    near("plain biome, night, no sky: base derived", DryingSpeed.compute(c(null, true, false, false, false, false, false, false, false, false, 0, false, 18000), M), 1.0);
    near("hot+dry desert at noon under sky: 1+0.2+0.2+0.2", DryingSpeed.compute(c(null, false, false, false, false, false, true, true, false, false, 0, true, 6000), M), 1.6);
    near("cold+wet: 1-0.2-0.2", DryingSpeed.compute(c(null, true, false, false, false, false, false, false, true, true, 0, false, 0), M), 0.6);
    near("rained on directly: -1 (no daytime bonus while raining)", DryingSpeed.compute(c(null, true, true, true, false, false, true, false, false, false, 0, true, 6000), M), -1.0);
    near("raining elsewhere, biome can rain: 0.25", DryingSpeed.compute(c(null, true, false, true, false, false, false, false, false, false, 0, true, 6000), M), 0.25);
    near("raining but snowy biome (cannot rain): derived 1, no daytime (raining)", DryingSpeed.compute(c(null, false, true, true, false, false, false, false, true, false, 0, true, 6000), M), 0.8);
    near("high humidity, no rain, noon under sky: 0.25 + 0.2", DryingSpeed.compute(c(null, false, false, false, true, false, false, false, false, false, 0, true, 6000), M), 0.45);
    near("nether: 2 (derived modifiers ignored)", DryingSpeed.compute(c(null, false, false, false, false, true, true, true, false, false, 0, false, 0), M), 2.0);
    near("3 fire sources add 0.6 (float accumulation)", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 3, false, 0), M), 1.0 + 3 * 0.2f);
    near("explicit biome speed replaces the base (even when rained on), fire still applies", DryingSpeed.compute(c(1.5, true, true, true, false, false, true, false, false, false, 1, true, 6000), M), 1.5 + 0.2f);
    near("explicit biome speed + fire + daytime when dry", DryingSpeed.compute(c(1.5, true, false, false, false, false, true, false, false, false, 1, true, 6000), M), 1.5 + 0.2f + 0.2);
    near("daytime window excludes 3000", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, true, 3000), M), 1.0);
    near("daytime window includes 3001", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, true, 3001), M), 1.2);
    near("daytime window excludes 9000", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, true, 9000), M), 1.0);
    near("day time wraps (day 5 at 05:00 -> 24000*5+5000)", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, true, 24000L * 5 + 5000), M), 1.2);
    near("no sky -> no daytime bonus", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, false, 6000), M), 1.0);
    Modifiers fast = new Modifiers(-1, 0.25, 2, 1, 0.2, 0.2, -0.2, -0.2, 0.2, 0.2, 1.35);
    near("speed modifier multiplies everything (1.35 x 1.2)", DryingSpeed.compute(c(null, false, false, false, false, false, false, false, false, false, 0, true, 6000), fast), 1.2 * 1.35);

    List<String> entries = List.of("minecraft:desert=1.5", "bad entry", "minecraft:plains=0.5", "minecraft:desert=2");
    check("explicit speed: last entry wins", Double.valueOf(2.0).equals(DryingSpeed.explicitSpeed(entries, new ResourceLocation("minecraft", "desert"))));
    check("explicit speed: other biome", Double.valueOf(0.5).equals(DryingSpeed.explicitSpeed(entries, new ResourceLocation("minecraft", "plains"))));
    check("explicit speed: none configured -> null", DryingSpeed.explicitSpeed(entries, new ResourceLocation("minecraft", "forest")) == null);

    System.out.println("PASS " + pass + " FAIL " + fail);
    System.exit(fail == 0 ? 0 : 1);
  }
}
