/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.block;

import com.kuroneko87.athenaeum.api.interaction.Interactions;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntityBase;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Drying rack block (1.12 {@code BlockDryingRack}, variant {@code normal}; own id per D-26 like the crude rack).
 *
 * <ul>
 *   <li>A free-standing four-legged rack; outline and collision are the shelf only, 14×1×14 px at 11..12 px (1.12
 *       {@code AABB}), so players walk between the legs and can climb a column of racks (ladder, see
 *       {@link DryingRackBlockEntity}).</li>
 *   <li>{@link #STACKED}: visual only (1.12 variant {@code stacked} from {@code getActualState}), true while another
 *       drying rack is directly above; adds the leg extensions of {@code drying_rack_stacked}. Kept up to date by
 *       {@link #updateShape}.</li>
 *   <li>Placement: facing towards the player's look, as 1.12 ({@code facing.getOpposite()} of the clicked face; top or
 *       bottom face → the player's facing).</li>
 *   <li>Flammability 150; breaking drops the rack and its contents.</li>
 * </ul>
 */
public class DryingRackBlock extends HorizontalDirectionalBlock implements EntityBlock {

  public static final BooleanProperty STACKED = BooleanProperty.create("stacked");

  private static final VoxelShape SHAPE = Block.box(1, 11, 1, 15, 12, 15);

  @SuppressWarnings("this-escape") // vanilla pattern
  public DryingRackBlock(Properties properties) {

    super(properties);
    this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(STACKED, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

    builder.add(FACING, STACKED);
  }

  @Override
  @SuppressWarnings("deprecation")
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {

    return Interactions.use(state, level, pos, player, hand, hit);
  }

  @Override
  public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {

    Direction facing = context.getClickedFace().getOpposite();

    if (facing.getAxis() == Direction.Axis.Y) {
      facing = context.getHorizontalDirection();
    }
    return this.defaultBlockState().setValue(FACING, facing)
        .setValue(STACKED, context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
  }

  @Override
  @SuppressWarnings("deprecation")
  public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {

    if (direction == Direction.UP) {
      return state.setValue(STACKED, neighbor.is(this));
    }
    return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
  }

  /** 1.12 ladder condition: another drying rack directly above or below. */
  public static boolean isInColumn(BlockGetter level, BlockPos pos) {

    BlockState self = level.getBlockState(pos);
    return level.getBlockState(pos.above()).is(self.getBlock()) || level.getBlockState(pos.below()).is(self.getBlock());
  }

  @Override
  @SuppressWarnings("deprecation")
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

    return SHAPE;
  }

  @Override
  @SuppressWarnings("deprecation")
  public BlockState rotate(BlockState state, Rotation rotation) {

    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  @SuppressWarnings("deprecation")
  public BlockState mirror(BlockState state, Mirror mirror) {

    return state.rotate(mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {

    return 150;
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {

    return new DryingRackBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {

    if (type != PyrotechRegistry.DRYING_RACK_BLOCK_ENTITY.get()) {
      return null;
    }
    if (level.isClientSide()) { // particles and the local player's climbing (1.12 ran update() on both sides)
      return (l, p, s, be) -> ((DryingRackBlockEntity) be).clientTick();
    }
    return (l, p, s, be) -> {
      ((DryingRackBlockEntityBase) be).serverTick();
      ((DryingRackBlockEntity) be).ladderTick();
    };
  }

  @Override
  @SuppressWarnings("deprecation")
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {

    if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DryingRackBlockEntityBase rack) {
      rack.dropContents();
    }
    super.onRemove(state, level, pos, newState, moved);
  }
}
