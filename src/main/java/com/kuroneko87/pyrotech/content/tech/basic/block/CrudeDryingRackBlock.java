/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.block;

import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntityBase;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.kuroneko87.athenaeum.api.interaction.Interactions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Crude drying rack block (1.12 {@code BlockDryingRack}, variant {@code crude}; own id per DECISION_LOG D-26).
 *
 * <ul>
 *   <li>A thin rack hung on the side of a block: 16×5×5 px at the top of the cell against the facing side
 *       (1.12 {@code AABB_NORTH/SOUTH/EAST/WEST}), used for both outline and collision as in 1.12.</li>
 *   <li>Placement: the facing points at the clicked block; clicking a top or bottom face uses the player's facing; a
 *       rack placed against another crude rack copies its facing (1.12 {@code getStateForPlacement}).</li>
 *   <li>Flammability 150 (1.12 {@code getFlammability}); fire spread speed default (0), as in 1.12.</li>
 *   <li>Breaking drops the rack (loot table) and its contents.</li>
 *   <li>Player interaction: {@code use} forwards to Athenaeum's interaction framework; the click zone and its rules
 *       are the block entity's ({@link CrudeDryingRackBlockEntity}).</li>
 * </ul>
 */
public class CrudeDryingRackBlock extends HorizontalDirectionalBlock implements EntityBlock {

  @Override
  @SuppressWarnings("deprecation")
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {

    return Interactions.use(state, level, pos, player, hand, hit);
  }

  private static final VoxelShape SHAPE_NORTH = Block.box(0, 11, 0, 16, 16, 5);
  private static final VoxelShape SHAPE_SOUTH = Block.box(0, 11, 11, 16, 16, 16);
  private static final VoxelShape SHAPE_EAST = Block.box(11, 11, 0, 16, 16, 16);
  private static final VoxelShape SHAPE_WEST = Block.box(0, 11, 0, 5, 16, 16);

  @SuppressWarnings("this-escape") // vanilla pattern
  public CrudeDryingRackBlock(Properties properties) {

    super(properties);
    this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH)); // 1.12 default
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

    builder.add(FACING);
  }

  @Override
  public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {

    Direction clicked = context.getClickedFace();
    Direction facing = clicked.getOpposite();

    if (facing.getAxis() == Direction.Axis.Y) {
      facing = context.getHorizontalDirection();
    }
    BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(clicked.getOpposite()));

    if (against.is(this)) {
      facing = against.getValue(FACING);
    }
    return this.defaultBlockState().setValue(FACING, facing);
  }

  @Override
  @SuppressWarnings("deprecation")
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

    return switch (state.getValue(FACING)) {
      case NORTH -> SHAPE_NORTH;
      case EAST -> SHAPE_EAST;
      case WEST -> SHAPE_WEST;
      default -> SHAPE_SOUTH;
    };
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

    return new CrudeDryingRackBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {

    if (type != PyrotechRegistry.CRUDE_DRYING_RACK_BLOCK_ENTITY.get()) {
      return null;
    }
    if (level.isClientSide()) { // display only: progress particles (A4)
      return (l, p, s, be) -> ((CrudeDryingRackBlockEntity) be).clientTick();
    }
    return (l, p, s, be) -> ((DryingRackBlockEntityBase) be).serverTick();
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
