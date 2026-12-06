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
import com.kuroneko87.athenaeum.api.render.Transform;
import com.kuroneko87.athenaeum.api.stage.Stages;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.config.PyrotechClientConfig;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed;
import com.kuroneko87.pyrotech.content.tech.basic.block.DryingRackBlock;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Drying rack (1.12 {@code TileDryingRack}): four independent slots on the shared {@link DryingRackBlockEntityBase}
 * (each slot has its own input, output, timer and progress), drying-rack recipes ({@code pyrotech:drying}, mostly
 * inherited from the crude rack), the drying rack's config block (speed 1.35 by default).
 *
 * <h2>Player interaction (1.12 {@code TileDryingRack.Interaction}, through Athenaeum A3)</h2>
 * Four zones, one per quadrant of the shelf, clickable from the top only (1.12 {@code EnumFacing.UP}). Slot {@code s}
 * covers canonical {@code x ∈ [qx/2, qx/2 + 1/2]}, {@code z ∈ [qz/2, qz/2 + 1/2]}, {@code y ∈ [0, 12/16]} with
 * {@code qx = s & 1}, {@code qz = s >> 1}, rotated by the block's facing. Same insertion rule, creative policy and
 * scrolling as the crude rack.
 *
 * <h2>Client feedback (Athenaeum A4)</h2>
 * Each stored item lies flat on its quadrant ({@link #display}: 1.12 translate, rotate x -90°, scale 0.25), with the
 * ghost and sneak quantity text; progress particles over the whole shelf every 40 ticks.
 *
 * <h2>Ladder (1.12 {@code USE_AS_LADDER}, {@code CLIMB_SPEED})</h2>
 * In a column of drying racks (another directly above or below), players within 0.6 blocks horizontally and 0.2
 * vertically of the rack's centre climb as on a ladder: sneaking holds them, walking into something moves them up at
 * {@code CLIMB_SPEED}, falling is limited to {@code CLIMB_SPEED}, and fall distance is reset. Runs on both sides, like
 * 1.12, because player movement is simulated by the client.
 *
 * <p>Stage gating: requirement {@code pyrotech:drying_rack} ({@link #STAGE_KEY}).
 */
public class DryingRackBlockEntity extends DryingRackBlockEntityBase implements Interactable {

  public static final int SLOTS = 4;
  public static final Vec3 PARTICLE_POINT = new Vec3(0.5, 0.75, 0.5);
  public static final Vec3 PARTICLE_RANGE = new Vec3(0.5, 0.15, 0.5);
  public static final int PARTICLE_INTERVAL_TICKS = 40;
  public static final ResourceLocation STAGE_KEY = new ResourceLocation(Pyrotech.MOD_ID, "drying_rack");

  private static final RecipeLookup<Container, DryingRecipe> RECIPES = RecipeLookup.of(PyrotechRegistry.DRYING, DryingRecipe::ingredient);

  private final InteractionLayout<DryingRackBlockEntity> interactionLayout;

  public DryingRackBlockEntity(BlockPos pos, BlockState state) {

    super(PyrotechRegistry.DRYING_RACK_BLOCK_ENTITY.get(), pos, state, SLOTS);
    InteractionLayout.Builder<DryingRackBlockEntity> layout = InteractionLayout.builder(DryingRackBlockEntity.class);

    for (int slot = 0; slot < SLOTS; slot++) {
      final int s = slot;
      int qx = slot & 1;
      int qz = (slot >> 1) & 1;
      layout.add(InteractionZone.<DryingRackBlockEntity>builder("slot_" + slot)
          .box(qx * 0.5, 0, qz * 0.5, qx * 0.5 + 0.5, 12.0 / 16, qz * 0.5 + 0.5)
          .sides(Direction.UP)
          .build(ItemSlotInteraction.<DryingRackBlockEntity>builder(slot, this.input, this.output)
              .insertionIndex((context, held) -> context.blockEntity().insertionIndex(s, held))
              .creativePolicy(ItemSlotInteraction.CreativePolicy.KEEP)
              .display(display(slot))
              .build()));
    }
    this.interactionLayout = layout.build();
  }

  /** 1.12: translate(qx * 0.375 + 0.3125, 0.78125, qz * 0.375 + 0.3125), rotate (1, 0, 0) -90°, scale 0.25 (canonical NORTH). */
  public static Transform display(int slot) {

    int qx = slot & 1;
    int qz = (slot >> 1) & 1;
    return Transform.translate(qx * 0.375 + 0.25 + 0.0625, 0.75 + 0.03125, qz * 0.375 + 0.25 + 0.0625).rotate(1, 0, 0, -90).scale(0.25);
  }

  @Override
  public InteractionLayout<?> interactionLayout() {

    return this.interactionLayout;
  }

  @Override
  public Direction interactionFacing(BlockState state) {

    return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
  }

  /** Module enabled and, with a stage provider installed, the requirement {@code pyrotech:drying_rack} (1.12 {@code STAGES_DRYING_RACK}). */
  @Override
  public boolean canInteract(Player player) {

    return this.moduleEnabled() && Stages.allowed(player, STAGE_KEY);
  }

  public void clientTick() {

    if (this.level == null) {
      return;
    }
    this.ladderTick();

    if (this.level.getGameTime() % PARTICLE_INTERVAL_TICKS == 0 && this.speed() > 0 && this.hasInput()
        && PyrotechClientConfig.showRecipeProgressionParticles()) {
      ProgressParticles.spawn(this.level, this.worldPosition, this.interactionFacing(this.getBlockState()), PARTICLE_POINT, PARTICLE_RANGE, 1);
    }
  }

  // ------------------------------------------------------------------ ladder

  /** 1.12 {@code TileDryingRack#update} ladder part: every tick, on both sides. */
  public void ladderTick() {

    if (this.level == null || !this.moduleEnabled() || !PyrotechServerConfig.DRYING_RACK_USE_AS_LADDER.get()
        || !DryingRackBlock.isInColumn(this.level, this.worldPosition)) {
      return;
    }
    double climbSpeed = PyrotechServerConfig.DRYING_RACK_CLIMB_SPEED.get();

    for (Player player : this.level.getEntitiesOfClass(Player.class, climbBox(this.worldPosition))) {
      climb(player, climbSpeed);
    }
  }

  /** 1.12: a point at the rack's centre grown by (0.6, 0.2, 0.6). */
  public static AABB climbBox(BlockPos pos) {

    return new AABB(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5).inflate(0.6, 0.2, 0.6);
  }

  /** 1.12 {@code TileDryingRack#tryClimb} for one player. */
  public static void climb(Player player, double climbSpeed) {

    Vec3 motion = player.getDeltaMovement();

    if (player.isShiftKeyDown()) {
      player.setDeltaMovement(motion.x, 0, motion.z);
    } else if (player.horizontalCollision) {
      if (player.zza > 0 && motion.y < climbSpeed) {
        player.setDeltaMovement(motion.x, climbSpeed, motion.z);
      }
    } else if (motion.y < -climbSpeed) {
      player.setDeltaMovement(motion.x, -climbSpeed, motion.z);
    }
    player.fallDistance = 0;
  }

  // ------------------------------------------------------------------ recipes and config

  /** Indexed lookup over the final recipe set (explicit and inherited); lowest recipe id wins when several match. */
  public static Optional<DryingRecipe> recipe(Level level, ItemStack input) {

    if (input.isEmpty()) {
      return Optional.empty();
    }
    return RECIPES.find(level, input);
  }

  @Override
  protected int durationTicks(Level level, ItemStack input) {

    return recipe(level, input).map(DryingRecipe::durationTicks).orElse(-1);
  }

  @Override
  protected ItemStack result(Level level, ItemStack input) {

    return recipe(level, input).map(DryingRecipe::result).orElse(ItemStack.EMPTY);
  }

  @Override
  protected DryingSpeed.Modifiers modifiers() {

    return DryingSpeed.Modifiers.of(PyrotechServerConfig.DRYING_RACK_MODIFIERS, PyrotechServerConfig.DRYING_RACK_SPEED_MODIFIER.get());
  }

  @Override
  protected int fireSourceRange() {

    return PyrotechServerConfig.DRYING_RACK_MODIFIERS.FIRE_SOURCE_BONUS_RANGE.get();
  }

  @Override
  protected List<? extends String> biomeSpeeds() {

    return com.kuroneko87.pyrotech.data.BiomeSpeeds.effective(PyrotechRegistry.DRYING_RACK.getId(), PyrotechServerConfig.DRYING_RACK_BIOME_SPEEDS.get());
  }

  @Override
  public boolean moduleEnabled() {

    return PyrotechModules.isEnabled(PyrotechModules.TECH_BASIC);
  }
}
