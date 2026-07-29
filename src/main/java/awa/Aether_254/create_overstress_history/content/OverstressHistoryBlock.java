package awa.Aether_254.create_overstress_history.content;

import awa.Aether_254.create_overstress_history.CreateOverstressHistory;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class OverstressHistoryBlock extends RotatedPillarKineticBlock
    implements IBE<OverstressHistoryBlockEntity> {
    public OverstressHistoryBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OverstressHistoryBlockEntity history)
            history.showLatest(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<OverstressHistoryBlockEntity> getBlockEntityClass() {
        return OverstressHistoryBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OverstressHistoryBlockEntity> getBlockEntityType() {
        return CreateOverstressHistory.HISTORY_BLOCK_ENTITY.get();
    }
}
