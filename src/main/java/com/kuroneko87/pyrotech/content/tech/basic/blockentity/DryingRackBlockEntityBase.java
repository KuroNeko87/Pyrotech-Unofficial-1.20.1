/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.blockentity;

import com.kuroneko87.athenaeum.api.blockentity.SyncedBlockEntity;
import com.kuroneko87.athenaeum.api.blockentity.data.SyncedFloat;
import com.kuroneko87.athenaeum.api.blockentity.data.SyncedItemHandler;
import com.kuroneko87.athenaeum.api.capability.CapabilityLayout;
import com.kuroneko87.athenaeum.api.capability.ItemAccess;
import com.kuroneko87.athenaeum.api.inventory.CombinedItemHandler;
import com.kuroneko87.athenaeum.api.inventory.FilteredItemHandler;
import com.kuroneko87.athenaeum.api.inventory.ItemHandlers;
import com.kuroneko87.athenaeum.api.inventory.ObservableItemHandler;
import com.kuroneko87.pyrotech.content.tech.basic.DryingSpeed;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

/**
 * Shared drying-rack logic (1.12 {@code TileDryingRackBase} + the {@code TileEntityDataWorkerBase} parts it used).
 *
 * <h2>Preserved 1.12 behaviour</h2>
 * <ul>
 *   <li>Per slot: an input (limit 1) and an output (limit 1). Inserting into the input starts that slot's timer at
 *       the recipe's duration; the timer advances by the rack speed each server tick with fractional carry, runs
 *       backwards at negative speed (direct rain) without exceeding the total, and on reaching 0 the input becomes the
 *       recipe result in the output.</li>
 *   <li>Speed is re-evaluated every 20 ticks, immediately on the first tick ({@link DryingSpeed}).</li>
 *   <li>Saved: inputs, outputs, {@code dryTimeTotal}, {@code dryTimeRemaining}, speed. Synced: inputs, outputs, speed
 *       and per-slot progress (every 20 ticks at most, as 1.12 {@code TileDataFloat(0, 20)}). The fractional carry is
 *       transient, as in 1.12.</li>
 *   <li>Breaking the rack drops its contents.</li>
 *   <li>No automation: the 1.12 rack exposed no item capability. Only a read-only unsided view is offered, for
 *       display mods (DECISION_LOG D-27).</li>
 * </ul>
 *
 * <h2>Deliberate fixes (no item loss, D-27)</h2>
 * <ul>
 *   <li>1.12 inserted the result into a 1-item output slot, so a result count above 1 lost the rest; the result is now
 *       placed whole.</li>
 *   <li>1.12 deleted the input when its recipe had disappeared (e.g. removed by a reload) by the time drying finished;
 *       the input now moves to the output unchanged, where non-recipe items sit anyway.</li>
 *   <li>If the output slot is unexpectedly occupied, the result is dropped on top of the rack instead of being lost.</li>
 *   <li>Loading a save whose per-slot arrays have the wrong length no longer breaks the rack.</li>
 * </ul>
 */
public abstract class DryingRackBlockEntityBase extends SyncedBlockEntity {

  private static final int SPEED_CHECK_INTERVAL_TICKS = 20;

  protected final FilteredItemHandler input;
  protected final ObservableItemHandler output;
  private final SyncedFloat speed;
  private final SyncedFloat[] progress;
  private final int slots;
  private int[] dryTimeTotal;
  private int[] dryTimeRemaining;
  private final float[] partialTicks;
  private int speedCheckCounter = SPEED_CHECK_INTERVAL_TICKS; // 1.12 TickCounter(20, 20): first tick checks
  private boolean loading;

  @SuppressWarnings("this-escape") // listeners only run after construction
  protected DryingRackBlockEntityBase(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {

    super(type, pos, state);
    this.slots = slots;
    this.input = new FilteredItemHandler(slots, 1, (slot, stack) -> this.level != null && this.durationTicks(this.level, stack) > 0);
    this.output = new ObservableItemHandler(slots, 1);
    this.dryTimeTotal = new int[slots];
    this.dryTimeRemaining = new int[slots];
    this.partialTicks = new float[slots];
    Arrays.fill(this.dryTimeTotal, -1);
    Arrays.fill(this.dryTimeRemaining, -1);

    this.data.add("input", new SyncedItemHandler(this.input));
    this.data.add("output", new SyncedItemHandler(this.output));
    this.speed = this.data.add("speed", new SyncedFloat(0f, 20));
    this.progress = new SyncedFloat[slots];

    for (int i = 0; i < slots; i++) {
      this.progress[i] = this.data.add("progress_" + i, new SyncedFloat(0f, 20));
    }
    this.input.addListener((handler, slot) -> {
      if (!this.loading && this.level != null && !this.level.isClientSide()) {
        this.initSlotDryTime(slot, this.dryTimeFor(handler.getStackInSlot(slot)));
      }
    });

    this.exposeCapabilities(CapabilityLayout.builder()
        .unsidedItems(ItemAccess.readOnly(CombinedItemHandler.of(this.input, this.output)))
        .build()
    ).enabledWhen(this::moduleEnabled);
  }

  // ------------------------------------------------------------------ device specifics

  /**
   * @return the recipe duration for this input after the device's duration modifier, or -1 without a recipe
   */
  protected abstract int durationTicks(Level level, ItemStack input);

  /**
   * @return the recipe result for this input, or empty without a recipe
   */
  protected abstract ItemStack result(Level level, ItemStack input);

  protected abstract DryingSpeed.Modifiers modifiers();

  protected abstract int fireSourceRange();

  protected abstract java.util.List<? extends String> biomeSpeeds();

  public abstract boolean moduleEnabled();

  // ------------------------------------------------------------------ accessors

  public FilteredItemHandler input() {

    return this.input;
  }

  public ObservableItemHandler output() {

    return this.output;
  }

  public int slots() {

    return this.slots;
  }

  public float speed() {

    return this.speed.get();
  }

  /**
   * @return progress in [0, 1] (synced)
   */
  public float progress(int slot) {

    return this.progress[slot].get();
  }

  public int dryTimeTotal(int slot) {

    return this.dryTimeTotal[slot];
  }

  public int dryTimeRemaining(int slot) {

    return this.dryTimeRemaining[slot];
  }

  public boolean hasInput() {

    return !ItemHandlers.isEmpty(this.input);
  }

  /**
   * Drops inputs and outputs (block removal). Empties the handlers, so this can never drop twice.
   */
  public void dropContents() {

    if (this.level != null) {
      ItemHandlers.dropContents(this.level, this.worldPosition, this.input, this.output);
    }
  }

  // ------------------------------------------------------------------ worker

  public void serverTick() {

    if (this.level == null || this.level.isClientSide() || !this.moduleEnabled()) {
      return;
    }
    boolean dirty = false;

    if (++this.speedCheckCounter >= SPEED_CHECK_INTERVAL_TICKS) {
      this.speedCheckCounter = 0;
      this.speed.set(DryingSpeed.compute(DryingSpeed.sample(this.level, this.worldPosition, this.fireSourceRange(), this.biomeSpeeds()), this.modifiers()));
    }
    float currentSpeed = this.speed.get();

    for (int slot = 0; slot < this.slots; slot++) {
      ItemStack stack = this.input.getStackInSlot(slot);

      if (stack.isEmpty()) {
        continue;
      }
      if (this.dryTimeRemaining[slot] > 0) {
        this.partialTicks[slot] += currentSpeed;
        double fullTicks = Math.floor(this.partialTicks[slot]);

        if (Math.abs(fullTicks) > 0) {
          this.partialTicks[slot] -= (float) fullTicks;
          this.dryTimeRemaining[slot] -= (int) fullTicks;
          this.dryTimeRemaining[slot] = Math.max(0, this.dryTimeRemaining[slot]);
          this.dryTimeRemaining[slot] = Math.min(this.dryTimeTotal[slot], this.dryTimeRemaining[slot]);
          dirty = true;
        }
      }
      if (this.dryTimeRemaining[slot] == 0) {
        this.complete(slot);
        dirty = true;
      }
    }
    for (int slot = 0; slot < this.slots; slot++) {
      this.progress[slot].set(this.calculateProgress(slot));
    }
    if (dirty) {
      this.setChanged();
    }
  }

  private void complete(int slot) {

    this.initSlotDryTime(slot, -1);
    ItemStack dried = this.input.extractItem(slot, 64, false);

    if (dried.isEmpty()) {
      return;
    }
    ItemStack result = this.result(this.level, dried);
    // no recipe any more (e.g. removed by a reload): keep the item instead of deleting it (1.12 deleted it)
    this.placeInOutput(slot, result.isEmpty() ? dried : result);
  }

  private void placeInOutput(int slot, ItemStack stack) {

    ItemStack existing = this.output.getStackInSlot(slot);

    if (existing.isEmpty()) {
      this.output.setStackInSlot(slot, stack); // bypasses the 1-item limit on purpose: results are never truncated
    } else if (ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
      this.output.setStackInSlot(slot, existing.copyWithCount(existing.getCount() + stack.getCount()));
    } else {
      BlockPos pos = this.worldPosition;
      Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, stack);
    }
  }

  private float calculateProgress(int slot) {

    if (this.dryTimeTotal[slot] == -1) {
      return 0;
    }
    return 1 - (this.dryTimeRemaining[slot] / (float) this.dryTimeTotal[slot]);
  }

  private void initSlotDryTime(int slot, int dryTimeTicks) {

    this.dryTimeTotal[slot] = dryTimeTicks;
    this.dryTimeRemaining[slot] = dryTimeTicks;
    this.partialTicks[slot] = 0;
  }

  private int dryTimeFor(ItemStack stack) {

    if (stack.isEmpty() || this.level == null) {
      return -1;
    }
    int duration = this.durationTicks(this.level, stack);
    return duration > 0 ? Math.max(1, duration) : -1;
  }

  // ------------------------------------------------------------------ persistence

  @Override
  protected void saveAdditional(CompoundTag tag) {

    super.saveAdditional(tag);
    tag.putIntArray("dryTimeTotal", this.dryTimeTotal);
    tag.putIntArray("dryTimeRemaining", this.dryTimeRemaining);
  }

  @Override
  public void load(CompoundTag tag) {

    this.loading = true;

    try {
      super.load(tag);
    } finally {
      this.loading = false;
    }
    if (tag.contains("dryTimeTotal")) {
      this.dryTimeTotal = resized(tag.getIntArray("dryTimeTotal"), this.slots);
      this.dryTimeRemaining = resized(tag.getIntArray("dryTimeRemaining"), this.slots);
    }
  }

  private static int[] resized(int[] values, int length) {

    int[] result = new int[length];
    Arrays.fill(result, -1);
    System.arraycopy(values, 0, result, 0, Math.min(length, values.length));
    return result;
  }

  /**
   * Interaction helper for the A3 click zone (1.12 {@code TileDryingRackCrude.Interaction#getInsertionIndex}): which
   * handler a held item goes to for this slot. 0 = input, 1 = output. An occupied input or output keeps the slot for
   * that handler; otherwise items with a recipe go to the input and anything else is placed in the output.
   */
  public int insertionIndex(int slot, ItemStack held) {

    if (!this.input.getStackInSlot(slot).isEmpty()) {
      return 0;
    }
    if (!this.output.getStackInSlot(slot).isEmpty()) {
      return 1;
    }
    return this.level != null && this.durationTicks(this.level, held) > 0 ? 0 : 1;
  }
}
