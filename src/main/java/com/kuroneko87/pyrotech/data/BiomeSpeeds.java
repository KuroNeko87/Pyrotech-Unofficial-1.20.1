/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.data;

import com.kuroneko87.athenaeum.api.data.DataEntry;
import com.kuroneko87.athenaeum.api.data.DataRegistry;
import com.kuroneko87.pyrotech.Pyrotech;
import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Explicit base speed per biome, per device (1.12 {@code setBiomeSpeed} CraftTweaker maps, A5.4).
 *
 * <p>Data: {@code data/<ns>/pyrotech/biome_speeds/<device path>.json}, keyed by device id, e.g.
 * {@code data/pyrotech/pyrotech/biome_speeds/drying_rack.json}:
 * <pre>
 * { "minecraft:desert": 1.5, "minecraft:jungle": 0.5 }
 * </pre>
 * Precedence for one biome, highest first: script ({@code setBiomeSpeed}, added to the entry as it stands), datapack file
 * (top-most pack), the server config list {@code BIOME_SPEEDS}. Script values are rebuilt on every {@code /reload}.
 */
public final class BiomeSpeeds {

  public static final DataRegistry<Map<ResourceLocation, Float>> REGISTRY =
      DataRegistry.create(Pyrotech.MOD_ID, "biome_speeds", Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT));

  /** The config entries followed by the data entries for {@code device}, in the {@code "<biome>=<speed>"} form (last wins). */
  public static List<String> effective(ResourceLocation device, List<? extends String> config) {

    List<String> result = new ArrayList<>(config);
    REGISTRY.get(device).ifPresent(map -> new TreeMap<>(map).forEach((biome, speed) -> result.add(biome + "=" + speed)));
    return result;
  }

  /** Script override: sets one biome's speed on top of the device's current entry (datapack file and earlier calls). */
  public static void setScript(ResourceLocation device, ResourceLocation biome, float speed, String source) {

    Map<ResourceLocation, Float> map = new TreeMap<>(REGISTRY.scripts().pending(device)
        .filter(entry -> entry.status() == DataEntry.Status.PRESENT)
        .flatMap(DataEntry::value)
        .orElse(Map.of()));
    map.put(biome, speed);
    REGISTRY.scripts().set(device, Map.copyOf(map), source);
  }

  /** Creates the registry during mod construction (DataRegistry rule). */
  public static void init() {

    REGISTRY.id();
  }

  private BiomeSpeeds() {
  }
}
