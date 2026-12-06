/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.jei;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import java.util.function.Function;

/**
 * Pyrotech's JEI category for one drying rack (1.12 {@code JEIRecipeCategoryCrudeDryingRack} /
 * {@code JEIRecipeCategoryDryingRack} with {@code PyrotechRecipeCategory} and {@code JEIRecipeWrapperTimed}; D-40).
 * Both racks share this class, as both 1.12 categories were identical apart from the recipe type.
 *
 * <p>1.12 presentation kept: the {@code textures/gui/jei9.png} background (82 × 26), the animated arrow (200 ticks,
 * from the left), the input slot at the left and the large output slot at the right, the title
 * {@code gui.pyrotech.jei.category.drying.rack} ("Drying", the same for both racks as in 1.12), the duration as mm:ss
 * in dark grey under the arrow, the recipe id handed to JEI ({@link #getRegistryName}), which JEI 15 uses for its own
 * recipe-id and mod lines in the output tooltip (1.12 Pyrotech added those itself). Added in 1.20.1: a tooltip over the arrow and duration that explains the duration and
 * keeps the environment apart from it ({@link DryingRackJeiView#tooltip}).
 *
 * <p>No recipe transfer: the racks have no menu; items go on with a right click in the world (A3).
 */
public final class DryingRackCategory<R> implements IRecipeCategory<R> {

  public static final RecipeType<CrudeDryingRecipe> CRUDE = RecipeType.create(Pyrotech.MOD_ID, "crude_drying", CrudeDryingRecipe.class);
  public static final RecipeType<DryingRecipe> DRYING = RecipeType.create(Pyrotech.MOD_ID, "drying", DryingRecipe.class);

  static final ResourceLocation TEXTURE = new ResourceLocation(Pyrotech.MOD_ID, "textures/gui/jei9.png");
  public static final int WIDTH = 82;
  public static final int HEIGHT = 40 - 14;
  /** 1.12 slot positions ({@code init(0, true, 0, 3)}, {@code init(1, false, 60, 4)}); 1.12 drew items one pixel in. */
  public static final int INPUT_X = 1;
  public static final int INPUT_Y = 4;
  public static final int OUTPUT_X = 61;
  public static final int OUTPUT_Y = 5;
  /** 1.12 {@code drawExtras}: arrow at (24, 18 - 14); {@code drawInfo}: text centred on x 36 at y 30 - 14. */
  public static final int ARROW_X = 24;
  public static final int ARROW_Y = 4;
  public static final int TIME_CENTER_X = 36;
  public static final int TIME_Y = 16;
  /** The area with the duration tooltip: the arrow and the text under it. */
  public static final int TOOLTIP_X0 = 22;
  public static final int TOOLTIP_X1 = 51;
  public static final int TOOLTIP_Y0 = 3;
  public static final int TOOLTIP_Y1 = 25;
  /** {@code java.awt.Color.DARK_GRAY}, as 1.12 drew it. */
  private static final int TIME_COLOR = 0xFF404040;

  private final RecipeType<R> type;
  private final Function<R, DryingRackJeiView.Entry> view;
  private final IDrawableStatic background;
  private final IDrawableAnimated arrow;
  private final IDrawable icon;

  public DryingRackCategory(IGuiHelper guiHelper, RecipeType<R> type, Function<R, DryingRackJeiView.Entry> view, ItemLike catalyst) {

    this.type = type;
    this.view = view;
    this.background = guiHelper.createDrawable(TEXTURE, 0, 0, WIDTH, HEIGHT);
    this.arrow = guiHelper.createAnimatedDrawable(guiHelper.createDrawable(TEXTURE, 82, 0, 24, 17), 200, IDrawableAnimated.StartDirection.LEFT, false);
    this.icon = guiHelper.createDrawableItemLike(catalyst);
  }

  /** @return the view of one recipe (also used by the JEI client check) */
  public DryingRackJeiView.Entry view(R recipe) {

    return this.view.apply(recipe);
  }

  @Override
  public RecipeType<R> getRecipeType() {

    return this.type;
  }

  @Override
  public Component getTitle() {

    return Component.translatable("gui.pyrotech.jei.category.drying.rack");
  }

  @Override
  public int getWidth() {

    return WIDTH;
  }

  @Override
  public int getHeight() {

    return HEIGHT;
  }

  @Override
  public IDrawable getIcon() {

    return this.icon;
  }

  @Override
  public void setRecipe(IRecipeLayoutBuilder builder, R recipe, IFocusGroup focuses) {

    DryingRackJeiView.Entry entry = this.view.apply(recipe);
    builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, INPUT_Y).addIngredients(entry.ingredient());
    builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y).addItemStack(entry.result());
  }

  @Override
  public void draw(R recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {

    this.background.draw(graphics);
    this.arrow.draw(graphics, ARROW_X, ARROW_Y);
    // read when drawn: SERVER config duration modifiers apply without a reload (D-37)
    String time = this.view.apply(recipe).label();
    Font font = Minecraft.getInstance().font;
    graphics.drawString(font, time, TIME_CENTER_X - font.width(time) / 2, TIME_Y, TIME_COLOR, false);
  }

  @Override
  public void getTooltip(ITooltipBuilder tooltip, R recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {

    if (inTooltipArea(mouseX, mouseY)) {
      tooltip.addAll(DryingRackJeiView.tooltip(this.view.apply(recipe)));
    }
  }

  /** @return whether the duration tooltip shows at this position (recipe coordinates) */
  public static boolean inTooltipArea(double x, double y) {

    return x >= TOOLTIP_X0 && x < TOOLTIP_X1 && y >= TOOLTIP_Y0 && y < TOOLTIP_Y1;
  }

  @Override
  public ResourceLocation getRegistryName(R recipe) {

    return this.view.apply(recipe).id();
  }
}
