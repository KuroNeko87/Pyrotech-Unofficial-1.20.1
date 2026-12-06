/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic;

import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;

import java.util.List;

/**
 * Drying-rack speed, exactly as 1.12 {@code TileDryingRackBase#updateSpeed}, split into a pure rule over sampled
 * {@link Conditions} (cloud-tested) and the 1.20.1 world sampling.
 *
 * <h2>1.12 → 1.20.1 mapping (DECISION_LOG D-28)</h2>
 * <ul>
 *   <li>{@code biome.canRain()} (rain enabled and not a snow biome) → precipitation at the rack is {@code RAIN}.</li>
 *   <li>{@code biome.isHighHumidity()} (rainfall &gt; 0.85) → climate {@code downfall} &gt; 0.85.</li>
 *   <li>{@code provider.isNether()} → the level is {@code minecraft:the_nether}.</li>
 *   <li>BiomeDictionary HOT/DRY/COLD/WET → biome tags {@code #forge:is_hot/is_dry/is_cold/is_wet}.</li>
 *   <li>Fire sources: 1.12 counted {@code Blocks.FIRE} and {@code isFireSource(world, pos, null)}, which was false
 *       for netherrack/magma with a null side. Forge 1.20.1's {@code isFireSource} ignores the side and is true for the
 *       dimension's infiniburn blocks, so it is not used; the block tag {@code #pyrotech:drying_rack_fire_sources}
 *       (default {@code #minecraft:fire}) decides instead.</li>
 *   <li>Explicit biome speeds came from CraftTweaker only; they are the {@code BIOME_SPEEDS} config list now.</li>
 * </ul>
 */
public final class DryingSpeed {

  public static final TagKey<Block> FIRE_SOURCES = TagKey.create(Registries.BLOCK, new ResourceLocation("pyrotech", "drying_rack_fire_sources"));

  /**
   * Environment around one rack.
   *
   * @param explicitBiomeSpeed the configured speed for this biome, or {@code null}
   */
  public record Conditions(Double explicitBiomeSpeed, boolean canRain, boolean rainingOnRack, boolean raining,
                           boolean highHumidity, boolean nether, boolean hot, boolean dry, boolean cold, boolean wet,
                           int fireSources, boolean skyVisible, long dayTime) {
  }

  /**
   * Modifier values (one rack type's config block).
   */
  public record Modifiers(double directRain, double indirectRain, double nether, double baseDerived, double derivedHot,
                          double derivedDry, double derivedCold, double derivedWet, double fireSourceBonus,
                          double daytime, double speedModifier) {

    public static Modifiers of(PyrotechServerConfig.DryingRackModifiers m, double speedModifier) {

      return new Modifiers(m.DIRECT_RAIN.get(), m.INDIRECT_RAIN.get(), m.NETHER.get(), m.BASE_DERIVED.get(),
          m.DERIVED_HOT.get(), m.DERIVED_DRY.get(), m.DERIVED_COLD.get(), m.DERIVED_WET.get(), m.FIRE_SOURCE_BONUS.get(),
          m.DAYTIME.get(), speedModifier);
    }
  }

  /**
   * The 1.12 rule, in the same order.
   */
  public static float compute(Conditions c, Modifiers m) {

    double speed;

    if (c.explicitBiomeSpeed() != null) {
      speed = c.explicitBiomeSpeed();
    } else if (c.canRain() && c.rainingOnRack()) {
      speed = m.directRain();
    } else if ((c.canRain() && c.raining()) || c.highHumidity()) {
      speed = m.indirectRain();
    } else if (c.nether()) {
      speed = m.nether();
    } else {
      speed = m.baseDerived();
      if (c.hot()) speed += m.derivedHot();
      if (c.dry()) speed += m.derivedDry();
      if (c.cold()) speed += m.derivedCold();
      if (c.wet()) speed += m.derivedWet();
    }
    // the 1.12 code accumulated the fire bonus in a float
    float fireBonus = 0;

    for (int i = 0; i < c.fireSources(); i++) {
      fireBonus += (float) m.fireSourceBonus();
    }
    speed += fireBonus;
    long time = c.dayTime() % 24000L;

    if (!c.raining() && c.skyVisible() && time > 3000 && time < 9000) {
      speed += m.daytime();
    }
    return (float) (speed * m.speedModifier());
  }

  /**
   * Samples the world around {@code pos} (server side).
   */
  public static Conditions sample(Level level, BlockPos pos, int fireRange, List<? extends String> biomeSpeeds) {

    Holder<Biome> biome = level.getBiome(pos);
    Double explicit = biome.unwrapKey().map(key -> explicitSpeed(biomeSpeeds, key.location())).orElse(null);
    boolean canRain = biome.value().getPrecipitationAt(pos) == Biome.Precipitation.RAIN;
    int fires = 0;

    for (BlockPos p : BlockPos.betweenClosed(pos.offset(-fireRange, -fireRange, -fireRange), pos.offset(fireRange, fireRange, fireRange))) {
      if (level.getBlockState(p).is(FIRE_SOURCES)) {
        fires++;
      }
    }
    return new Conditions(
        explicit,
        canRain,
        level.isRainingAt(pos.above()),
        level.isRaining(),
        biome.value().getModifiedClimateSettings().downfall() > 0.85f,
        level.dimension() == Level.NETHER,
        biome.is(Tags.Biomes.IS_HOT),
        biome.is(Tags.Biomes.IS_DRY),
        biome.is(Tags.Biomes.IS_COLD),
        biome.is(Tags.Biomes.IS_WET),
        fires,
        level.canSeeSky(pos.above()),
        level.getDayTime()
    );
  }

  /**
   * @return the speed configured for the biome in {@code "<biome id>=<speed>"} entries (last entry wins), or null
   */
  public static Double explicitSpeed(List<? extends String> entries, ResourceLocation biome) {

    Double result = null;

    for (String entry : entries) {
      int split = entry.lastIndexOf('=');

      if (split <= 0) {
        continue;
      }
      ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, split).trim());

      if (biome.equals(id)) {
        try {
          result = Double.parseDouble(entry.substring(split + 1).trim());
        } catch (NumberFormatException ignored) {
          // rejected by the config validator
        }
      }
    }
    return result;
  }

  private DryingSpeed() {
  }
}
