/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.blockentity;

import com.kuroneko87.athenaeum.api.interaction.Interactable;
import com.kuroneko87.athenaeum.api.interaction.InteractionLayout;
import com.kuroneko87.athenaeum.api.interaction.InteractionZone;
import com.kuroneko87.athenaeum.api.interaction.ItemSlotInteraction;
import com.kuroneko87.athenaeum.api.recipe.RecipeLookup;
import com.kuroneko87.athenaeum.api.render.ProgressParticles;
import com.kuroneko87.athenaeum.api.stage.Stages;
import net.minecraft.world.Container;
import com.kuroneko87.athenaeum.api.render.Transform;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.config.PyrotechClientConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

/**
 * Crude drying rack (1.12 {@code TileDryingRackCrude}): one slot, crude recipes, crude config block.
 *
 * <h2>Player interaction (1.12 {@code TileDryingRackCrude.Interaction}, through Athenaeum A3)</h2>
 * One zone, the rack's box in canonical NORTH space (1.12 {@code AABB_NORTH}), clickable from every side, rotated by
 * the block's facing. An {@code ItemSlotInteraction} over {@code [input, output]}, slot 0, with the 1.12 insertion rule
 * ({@link #insertionIndex}): empty hand takes the item; a held recipe item goes to the input, any other item to the
 * output (it simply hangs there); sneak + scroll moves one item. The handlers' own limits (one item each) and the input's
 * recipe filter apply. Creative players keep their held stack (D-30). No interaction while the module is disabled.
 *
 * <h2>Client feedback (Athenaeum A4)</h2>
 * The stored item is drawn by Athenaeum's generic renderer at {@link #DISPLAY} (registered in {@code PyrotechClientSetup}),
 * with the 1.12 ghost and sneak quantity text; progress particles come from {@link #clientTick}.
 *
 * <p>Stage gating: {@link #canInteract} (A5.2, D-07). Remaining for full parity: script surface and JEI (A5.4, A5.5).
 * See docs/audits/M3_DRYING_RACK_SLICE.md.
 */
public class CrudeDryingRackBlockEntity extends DryingRackBlockEntityBase implements Interactable {

  /** 1.12 {@code TileDryingRackCrude.Interaction}: translate (0.5, 0.5, 0.15), no rotation, scale 0.75 (canonical NORTH). */
  public static final Transform DISPLAY = Transform.translate(0.5, 0.5, 0.15).scale(0.75);
  /** 1.12 {@code displayProgressParticles} for NORTH: (0.5, 0.4, 0.25) ± (0.125, 0.125, 0.0625); rotated per facing (D-31). */
  public static final Vec3 PARTICLE_POINT = new Vec3(0.5, 0.4, 0.25);
  public static final Vec3 PARTICLE_RANGE = new Vec3(0.125, 0.125, 0.0625);
  /** 1.12: one particle every 40 ticks of world time. */
  public static final int PARTICLE_INTERVAL_TICKS = 40;
  /** Stage requirement id (data {@code data/<ns>/athenaeum/stage_requirements/crude_drying_rack.json}, or the script call). */
  public static final ResourceLocation STAGE_KEY = new ResourceLocation(Pyrotech.MOD_ID, "crude_drying_rack");

  private final InteractionLayout<CrudeDryingRackBlockEntity> interactionLayout;

  public CrudeDryingRackBlockEntity(BlockPos pos, BlockState state) {

    super(PyrotechRegistry.CRUDE_DRYING_RACK_BLOCK_ENTITY.get(), pos, state, 1);
    this.interactionLayout = InteractionLayout.builder(CrudeDryingRackBlockEntity.class)
        .add(InteractionZone.<CrudeDryingRackBlockEntity>builder("rack")
            .pixels(0, 11, 0, 16, 16, 5)
            .build(ItemSlotInteraction.<CrudeDryingRackBlockEntity>builder(0, this.input, this.output)
                .insertionIndex((context, held) -> context.blockEntity().insertionIndex(0, held))
                .creativePolicy(ItemSlotInteraction.CreativePolicy.KEEP)
                .display(DISPLAY)
                .build()))
        .build();
  }

  @Override
  public InteractionLayout<?> interactionLayout() {

    return this.interactionLayout;
  }

  @Override
  public Direction interactionFacing(BlockState state) {

    return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
  }

  /**
   * Module enabled and, when a stage provider (GameStages) is installed, the stage requirement
   * {@code pyrotech:crude_drying_rack} (D-07; 1.12 {@code CrudeDryingRack.setGameStages}). None ships by default, so
   * without data or scripts nobody is gated (1.12). Decided on the server for every click and scroll; the client uses the
   * synced requirement for its hints.
   */
  @Override
  public boolean canInteract(Player player) {

    return this.moduleEnabled() && Stages.allowed(player, STAGE_KEY);
  }

  /**
   * Client ticker: recipe-progress particles from synced state only (speed and input), as 1.12
   * {@code TileDryingRackCrude#update} on the client. No packets.
   */
  public void clientTick() {

    if (this.level != null && this.level.getGameTime() % PARTICLE_INTERVAL_TICKS == 0 && this.speed() > 0 && this.hasInput()
        && PyrotechClientConfig.showRecipeProgressionParticles()) {
      ProgressParticles.spawn(this.level, this.worldPosition, this.interactionFacing(this.getBlockState()), PARTICLE_POINT, PARTICLE_RANGE, 1);
    }
  }

  /** Indexed lookup (Athenaeum {@code RecipeLookup}): lowest recipe id wins when several match; follows every reload. */
  private static final RecipeLookup<Container, CrudeDryingRecipe> RECIPES = RecipeLookup.of(PyrotechRegistry.CRUDE_DRYING, CrudeDryingRecipe::ingredient);

  public static Optional<CrudeDryingRecipe> recipe(Level level, ItemStack input) {

    if (input.isEmpty()) {
      return Optional.empty();
    }
    return RECIPES.find(level, input);
  }

  @Override
  protected int durationTicks(Level level, ItemStack input) {

    return recipe(level, input).map(CrudeDryingRecipe::durationTicks).orElse(-1);
  }

  @Override
  protected ItemStack result(Level level, ItemStack input) {

    return recipe(level, input).map(CrudeDryingRecipe::result).orElse(ItemStack.EMPTY);
  }

  @Override
  protected DryingSpeed.Modifiers modifiers() {

    return DryingSpeed.Modifiers.of(PyrotechServerConfig.CRUDE_DRYING_RACK_MODIFIERS, PyrotechServerConfig.CRUDE_DRYING_RACK_SPEED_MODIFIER.get());
  }

  @Override
  protected int fireSourceRange() {

    return PyrotechServerConfig.CRUDE_DRYING_RACK_MODIFIERS.FIRE_SOURCE_BONUS_RANGE.get();
  }

  @Override
  protected List<? extends String> biomeSpeeds() {

    return com.kuroneko87.pyrotech.data.BiomeSpeeds.effective(PyrotechRegistry.CRUDE_DRYING_RACK.getId(), PyrotechServerConfig.CRUDE_DRYING_RACK_BIOME_SPEEDS.get());
  }

  @Override
  public boolean moduleEnabled() {

    return PyrotechModules.isEnabled(PyrotechModules.TECH_BASIC);
  }
}
