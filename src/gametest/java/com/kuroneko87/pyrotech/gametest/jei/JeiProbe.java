/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import com.kuroneko87.pyrotech.integration.jei.DryingRackCategory;
import com.kuroneko87.pyrotech.integration.jei.DryingRackJeiView;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Reads what JEI actually shows for Pyrotech's drying rack categories, through JEI's runtime API: the categories
 * registered, each listed recipe in order, the ingredients JEI put in its slots (laid out by JEI, as on screen), the
 * duration label and tooltip the category draws, the catalysts, the ingredient list and recipe transfer.
 */
final class JeiProbe implements JeiCheck {

  private final IJeiRuntime runtime;

  JeiProbe(IJeiRuntime runtime) {

    this.runtime = runtime;
  }

  @Override
  public List<String> check(JeiExpected expected) {

    List<String> problems = new ArrayList<>();
    IRecipeManager recipes = this.runtime.getRecipeManager();
    Set<String> categories = recipes.createRecipeCategoryLookup().includeHidden().get()
        .map(c -> c.getRecipeType().getUid().toString()).collect(Collectors.toCollection(TreeSet::new));
    boolean crudePresent = categories.contains(DryingRackCategory.CRUDE.getUid().toString());
    boolean dryingPresent = categories.contains(DryingRackCategory.DRYING.getUid().toString());
    Collection<ItemStack> listed = this.runtime.getIngredientManager().getAllItemStacks();
    boolean crudeListed = listed.stream().anyMatch(s -> s.is(PyrotechRegistry.CRUDE_DRYING_RACK.get().asItem()));
    boolean dryingListed = listed.stream().anyMatch(s -> s.is(PyrotechRegistry.DRYING_RACK.get().asItem()));

    if (!expected.moduleOn()) {
      if (crudePresent || dryingPresent) {
        problems.add("module tech.basic off, but JEI has the categories crude=" + crudePresent + " drying=" + dryingPresent);
      }
      if (crudeListed || dryingListed) {
        problems.add("module tech.basic off, but the ingredient list still offers the racks crude=" + crudeListed + " drying=" + dryingListed);
      }
      return problems;
    }
    if (!crudePresent || !dryingPresent) {
      problems.add("categories missing: crude=" + crudePresent + " drying=" + dryingPresent + " (JEI has " + categories.size() + " categories)");
      return problems;
    }
    if (!crudeListed || !dryingListed) {
      problems.add("racks missing from the ingredient list: crude=" + crudeListed + " drying=" + dryingListed);
    }
    checkCategory(problems, "crude", recipes, DryingRackCategory.CRUDE, expected.crude(), PyrotechRegistry.CRUDE_DRYING_RACK.get().asItem());
    checkCategory(problems, "drying", recipes, DryingRackCategory.DRYING, expected.drying(), PyrotechRegistry.DRYING_RACK.get().asItem());
    return problems;
  }

  private <R extends Recipe<?>> void checkCategory(List<String> problems, String name, IRecipeManager recipes, RecipeType<R> type,
                                                    Map<ResourceLocation, JeiExpected.Want> wanted, Item catalyst) {

    IRecipeCategory<R> category = recipes.getRecipeCategory(type);

    if (!(category instanceof DryingRackCategory<R> rack)) {
      problems.add(name + ": category is " + category + ", not Pyrotech's DryingRackCategory");
      return;
    }
    String title = category.getTitle().getContents() instanceof TranslatableContents t ? t.getKey() : category.getTitle().getString();

    if (!title.equals("gui.pyrotech.jei.category.drying.rack") || category.getWidth() != 82 || category.getHeight() != 26) {
      problems.add(name + ": 1.12 presentation: title " + title + ", size " + category.getWidth() + "x" + category.getHeight() + " (want gui.pyrotech.jei.category.drying.rack, 82x26)");
    }
    // catalysts: exactly this rack
    List<Item> catalysts = recipes.createRecipeCatalystLookup(type).getItemStack().map(ItemStack::getItem).toList();

    if (!catalysts.equals(List.of(catalyst))) {
      problems.add(name + ": catalysts " + names(catalysts) + ", want " + names(List.of(catalyst)));
    }
    // no recipe transfer into the player's inventory menu (the racks have no menu)
    if (Minecraft.getInstance().player != null
        && this.runtime.getRecipeTransferManager().getRecipeTransferHandler(Minecraft.getInstance().player.inventoryMenu, category).isPresent()) {
      problems.add(name + ": a recipe transfer handler is registered; the racks are filled by right click, not through a menu");
    }
    List<R> shown = recipes.createRecipeLookup(type).get().toList();
    List<String> ids = shown.stream().map(r -> r.getId().toString()).toList();
    List<String> sorted = new ArrayList<>(ids);
    sorted.sort(String::compareTo);

    if (!ids.equals(sorted)) {
      problems.add(name + ": not listed by id text (the racks' selection order): " + ids);
    }
    Set<String> shownIds = new TreeSet<>(ids);
    Set<String> wantedIds = wanted.keySet().stream().map(ResourceLocation::toString).collect(Collectors.toCollection(TreeSet::new));

    if (!shownIds.equals(wantedIds) || shownIds.size() != ids.size()) {
      Set<String> missing = new TreeSet<>(wantedIds);
      missing.removeAll(shownIds);
      Set<String> extra = new TreeSet<>(shownIds);
      extra.removeAll(wantedIds);
      problems.add(name + ": recipes differ: missing " + missing + ", unexpected " + extra + (shownIds.size() != ids.size() ? ", duplicates listed" : ""));
    }
    // the client's synced recipes: JEI shows them all, nothing else
    Set<String> client = clientIds(type);

    if (!client.equals(shownIds)) {
      problems.add(name + ": JEI " + shownIds + " differs from the client's recipe manager " + client);
    }
    IFocusGroup noFocus = this.runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();

    for (R recipe : shown) {
      JeiExpected.Want want = wanted.get(recipe.getId());

      if (want == null) {
        continue;
      }
      String where = name + " " + recipe.getId() + ": ";
      Optional<IRecipeLayoutDrawable<R>> layout = recipes.createRecipeLayoutDrawable(category, recipe, noFocus);

      if (layout.isEmpty()) {
        problems.add(where + "JEI could not lay the recipe out");
        continue;
      }
      List<IRecipeSlotView> inputs = layout.get().getRecipeSlotsView().getSlotViews(RecipeIngredientRole.INPUT);
      List<IRecipeSlotView> outputs = layout.get().getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT);

      if (inputs.size() != 1 || outputs.size() != 1) {
        problems.add(where + inputs.size() + " input and " + outputs.size() + " output slots, want 1 and 1");
        continue;
      }
      Set<ResourceLocation> inputItems = inputs.get(0).getItemStacks().map(s -> ForgeRegistries.ITEMS.getKey(s.getItem()))
          .collect(Collectors.toCollection(TreeSet::new));

      if (!inputItems.equals(want.inputs())) {
        problems.add(where + "input slot " + inputItems + ", want " + want.inputs());
      }
      ItemStack output = outputs.get(0).getDisplayedItemStack().orElse(ItemStack.EMPTY);

      if (output.getItem() != want.result() || output.getCount() != want.count()) {
        problems.add(where + "output " + output.getCount() + " " + ForgeRegistries.ITEMS.getKey(output.getItem()) + ", want "
            + want.count() + " " + ForgeRegistries.ITEMS.getKey(want.result()));
      }
      DryingRackJeiView.Entry entry = rack.view(recipe);
      String wantLabel = DryingRackJeiView.hms(want.durationTicks());

      if (entry.durationTicks() != want.durationTicks() || !entry.label().equals(wantLabel)) {
        problems.add(where + "duration " + entry.label() + " (" + entry.durationTicks() + " ticks), want " + wantLabel + " (" + want.durationTicks() + ")");
      }
      if (!java.util.Objects.equals(entry.source(), want.source())) {
        problems.add(where + "inherited from " + entry.source() + ", want " + want.source());
      }
      if (!recipe.getId().equals(category.getRegistryName(recipe))) {
        problems.add(where + "JEI recipe id " + category.getRegistryName(recipe));
      }
      // tooltip over the arrow: the duration first, the environment apart; none elsewhere
      List<Component> over = tooltip(category, recipe, layout.get(), 36, 12);
      List<Component> beside = tooltip(category, recipe, layout.get(), 5, 5);

      if (over.isEmpty() || !over.get(0).getString().contains(wantLabel) || over.stream().noneMatch(l -> isKey(l, "gui.pyrotech.jei.drying.environment"))
          || (want.source() != null) != over.stream().anyMatch(l -> isKey(l, "gui.pyrotech.jei.drying.inherited")) || !beside.isEmpty()) {
        problems.add(where + "tooltip over the arrow " + over.stream().map(Component::getString).toList() + ", beside it " + beside.size() + " lines");
      }
    }
  }

  private static <R> List<Component> tooltip(IRecipeCategory<R> category, R recipe, IRecipeLayoutDrawable<R> layout, double x, double y) {

    Collector collector = new Collector();
    category.getTooltip(collector, recipe, layout.getRecipeSlotsView(), x, y);
    return collector.lines;
  }

  private static boolean isKey(Component line, String key) {

    return line.getContents() instanceof TranslatableContents t && t.getKey().equals(key);
  }

  private static Set<String> clientIds(RecipeType<?> type) {

    Set<String> ids = new TreeSet<>();

    if (Minecraft.getInstance().getConnection() != null) {
      Minecraft.getInstance().getConnection().getRecipeManager().getRecipes().stream()
          .filter(r -> type.getRecipeClass().isInstance(r))
          .forEach(r -> ids.add(r.getId().toString()));
    }
    return ids;
  }

  private static List<String> names(List<Item> items) {

    return items.stream().map(i -> String.valueOf(ForgeRegistries.ITEMS.getKey(i))).toList();
  }

  @Override
  public void show(boolean crude) {

    this.runtime.getRecipesGui().showTypes(List.of(crude ? DryingRackCategory.CRUDE : DryingRackCategory.DRYING));
  }

  @Override
  public String fingerprint() {

    StringBuilder text = new StringBuilder();
    IRecipeManager recipes = this.runtime.getRecipeManager();
    IFocusGroup noFocus = this.runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
    fingerprint(text, recipes, DryingRackCategory.CRUDE, noFocus);
    fingerprint(text, recipes, DryingRackCategory.DRYING, noFocus);
    return text.toString();
  }

  private static <R extends Recipe<?>> void fingerprint(StringBuilder text, IRecipeManager recipes, RecipeType<R> type, IFocusGroup noFocus) {

    if (recipes.createRecipeCategoryLookup().get().noneMatch(c -> c.getRecipeType().equals(type))) {
      text.append(type.getUid()).append(" absent\n");
      return;
    }
    IRecipeCategory<R> category = recipes.getRecipeCategory(type);

    for (R recipe : recipes.createRecipeLookup(type).get().toList()) {
      text.append(type.getUid()).append(' ').append(recipe.getId());
      recipes.createRecipeLayoutDrawable(category, recipe, noFocus).ifPresent(layout -> layout.getRecipeSlotsView().getSlotViews().forEach(slot ->
          text.append(' ').append(slot.getRole()).append('=').append(slot.getItemStacks()
              .map(s -> s.getCount() + "x" + ForgeRegistries.ITEMS.getKey(s.getItem())).sorted().toList())));
      if (category instanceof DryingRackCategory<R> rack) {
        text.append(' ').append(rack.view(recipe).label());
      }
      text.append('\n');
    }
  }

  /** Collects tooltip lines as JEI would show them (implements the interface's deprecated abstract methods too). */
  @SuppressWarnings("removal")
  private static final class Collector implements ITooltipBuilder {

    private final List<Component> lines = new ArrayList<>();

    @Override
    public void add(FormattedText line) {

      this.lines.add(line instanceof Component c ? c : Component.literal(line.getString()));
    }

    @Override
    public void addAll(Collection<? extends FormattedText> lines) {

      lines.forEach(this::add);
    }

    @Override
    public void add(TooltipComponent component) {
    }

    @Override
    public void setIngredient(ITypedIngredient<?> ingredient) {
    }

    @Override
    public List<Component> toLegacyToComponents() {

      return List.copyOf(this.lines);
    }

    @Override
    public void removeAll(List<Component> lines) {

      this.lines.removeAll(lines);
    }
  }
}
