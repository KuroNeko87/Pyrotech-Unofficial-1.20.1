/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.jei;

import com.kuroneko87.athenaeum.api.recipe.RecipeIds;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackInheritance;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What the drying rack JEI categories show for one recipe, without any JEI type (A5.5, Pyrotech D-40). The categories
 * draw from it, and GameTests and the JEI client check read it, so the numbers are computed in one place.
 *
 * <ul>
 *   <li><b>Duration</b>: the recipe's own {@code durationTicks()}, the same call the rack makes when an item goes on it
 *       (D-37: the written or inherited time with the current SERVER config duration modifiers). It is read when drawn,
 *       so a config change shows without a reload. Shown as 1.12 did ({@code StringHelper.ticksToHMS}: mm:ss, or
 *       hh:mm:ss from one hour).</li>
 *   <li><b>Environment</b>: the rack's speed (biome, rain, nearby fire, daylight, the device's {@code SPEED_MODIFIER})
 *       is not part of the duration. The tooltip names it separately and gives the time in neutral conditions, which
 *       is the duration divided by the neutral speed ({@code BASE_DERIVED × SPEED_MODIFIER}).</li>
 *   <li><b>Inherited</b> drying recipes name their crude source (the derived id without {@code crude_drying_rack/},
 *       {@link DryingRackInheritance}).</li>
 * </ul>
 */
public final class DryingRackJeiView {

  /** Ticks per second, as 1.12 {@code ticksToHMS}. */
  private static final int TICKS_PER_SECOND = 20;

  /** The two devices. */
  public enum Device {
    CRUDE,
    DRYING;

    /** @return the rack's speed in neutral conditions: no explicit biome speed, rain, fire or daylight bonus */
    public double neutralSpeed() {

      return DryingSpeed.compute(NEUTRAL, this.modifiers());
    }

    public double speedModifier() {

      return this == CRUDE ? PyrotechServerConfig.CRUDE_DRYING_RACK_SPEED_MODIFIER.get() : PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get();
    }

    private DryingSpeed.Modifiers modifiers() {

      return this == CRUDE
          ? DryingSpeed.Modifiers.of(PyrotechServerConfig.CRUDE_DRYING_RACK_MODIFIERS, PyrotechServerConfig.CRUDE_DRYING_RACK_SPEED_MODIFIER.get())
          : DryingSpeed.Modifiers.of(PyrotechServerConfig.DRYING_RACK_MODIFIERS, PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get());
    }
  }

  private static final DryingSpeed.Conditions NEUTRAL = new DryingSpeed.Conditions(null, false, false, false, false, false,
      false, false, false, false, 0, false, 0L);

  /**
   * One recipe as displayed.
   *
   * @param id            recipe id (JEI shows it in advanced tooltips)
   * @param ingredient    the input slot
   * @param result        the output slot
   * @param writtenTime   the time in the recipe (an inherited recipe: its crude source's)
   * @param durationTicks the duration shown, the device's own computation
   * @param source        the crude recipe an inherited drying recipe came from, or null
   * @param modifiers     the SERVER config duration modifiers applied, in order
   */
  public record Entry(Device device, ResourceLocation id, Ingredient ingredient, ItemStack result, int writtenTime,
                      int durationTicks, ResourceLocation source, List<Modifier> modifiers) {

    public boolean inherited() {

      return this.source != null;
    }

    /** @return the duration as drawn under the arrow (1.12 format) */
    public String label() {

      return hms(this.durationTicks);
    }
  }

  /**
   * A SERVER config duration modifier.
   *
   * @param key   short name for the tooltip (translation key suffix)
   * @param value the configured value
   */
  public record Modifier(String key, double value) {
  }

  public static Entry crude(CrudeDryingRecipe recipe) {

    return new Entry(Device.CRUDE, recipe.getId(), recipe.ingredient(), recipe.result(), recipe.time(), recipe.durationTicks(), null,
        List.of(new Modifier("crude_base", PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get())));
  }

  public static Entry drying(DryingRecipe recipe) {

    List<Modifier> modifiers = new ArrayList<>();
    ResourceLocation source = null;

    if (recipe.inheritedFromCrude()) {
      source = sourceOf(recipe.getId()).orElse(null);
      modifiers.add(new Modifier("crude_base", PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get()));
      modifiers.add(new Modifier("inherited", PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get()));
    }
    modifiers.add(new Modifier("base", PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get()));
    return new Entry(Device.DRYING, recipe.getId(), recipe.ingredient(), recipe.result(), recipe.time(), recipe.durationTicks(), source, modifiers);
  }

  /**
   * @return the crude recipe id a derived drying recipe id came from ({@code ns:crude_drying_rack/path} → {@code ns:path})
   */
  public static Optional<ResourceLocation> sourceOf(ResourceLocation derived) {

    String prefix = DryingRackInheritance.PARENT + "/";

    if (!derived.getPath().startsWith(prefix) || derived.getPath().length() == prefix.length()) {
      return Optional.empty();
    }
    return Optional.of(new ResourceLocation(derived.getNamespace(), derived.getPath().substring(prefix.length())));
  }

  /**
   * @return the recipes in the order JEI lists them: by id as text ({@link RecipeIds#ORDER}), the order the racks
   * choose in when several recipes take the same input (Athenaeum D-A47), so the first one listed for an input is the
   * one the rack uses
   */
  public static <R extends Recipe<?>> List<R> displayOrder(Collection<R> recipes) {

    List<R> list = new ArrayList<>(recipes);
    list.sort(Comparator.comparing(Recipe::getId, RecipeIds.ORDER));
    return list;
  }

  /** 1.12 {@code StringHelper.ticksToHMS}. */
  public static String hms(int ticks) {

    int totalSeconds = ticks / TICKS_PER_SECOND;
    int hours = totalSeconds / 3600;
    int minutes = (totalSeconds % 3600) / 60;
    int seconds = totalSeconds % 60;
    return hours > 0 ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds) : String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
  }

  /**
   * @return ticks the rack needs at {@code speed} (the timer advances by the speed each tick, carrying fractions), or -1
   * when it does not dry at that speed
   */
  public static int ticksAtSpeed(int durationTicks, double speed) {

    if (speed <= 0) {
      return -1;
    }
    return (int) Math.ceil(durationTicks / speed);
  }

  /**
   * The tooltip over the arrow and the duration: the configured duration (white), how it was computed (grey), and the
   * environment kept apart from it (grey italic; dark grey was hard to read on JEI's tooltip background, run 20261205-201655).
   */
  public static List<Component> tooltip(Entry entry) {

    List<Component> lines = new ArrayList<>();
    String prefix = "gui.pyrotech.jei.drying.";
    lines.add(Component.translatable(prefix + "duration", entry.label(), entry.durationTicks()));

    if (entry.inherited()) {
      lines.add(Component.translatable(prefix + "inherited", String.valueOf(entry.source())).withStyle(ChatFormatting.GRAY));
    }
    lines.add(Component.translatable(prefix + "written", entry.writtenTime()).withStyle(ChatFormatting.GRAY));

    for (Modifier modifier : entry.modifiers()) {
      lines.add(Component.translatable(prefix + "modifier." + modifier.key(), number(modifier.value())).withStyle(ChatFormatting.GRAY));
    }
    lines.add(Component.translatable(prefix + "environment").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    double neutral = entry.device().neutralSpeed();
    int neutralTicks = ticksAtSpeed(entry.durationTicks(), neutral);
    lines.add(neutralTicks < 0
        ? Component.translatable(prefix + "neutral.never", number(neutral)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
        : Component.translatable(prefix + "neutral", hms(neutralTicks), number(neutral), number(entry.device().speedModifier())).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    return lines;
  }

  /** @return {@code value} with up to 3 decimals and no trailing zeros ({@code 1.35}, {@code 2}) */
  public static String number(double value) {

    String text = String.format(Locale.ROOT, "%.3f", value);
    text = text.replaceAll("0+$", "");
    return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
  }

  private DryingRackJeiView() {
  }
}
