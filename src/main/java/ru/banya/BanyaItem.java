package ru.banya;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

public class BanyaItem extends Item {
    public BanyaItem(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        } else if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        } else {
            BlockPos origin = context.getClickedPos().relative(context.getClickedFace());
            Direction forward = context.getHorizontalDirection();
            ItemStack stack = context.getItemInHand();
            if (player.mayUseItemAt(origin, context.getClickedFace(), stack) && hasRoom(level, origin, forward)) {
                build(level, origin, forward);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                return InteractionResult.CONSUME;
            } else {
                player.displayClientMessage(Component.translatable("message.banya.no_room"), true);
                return InteractionResult.FAIL;
            }
        }
    }

    private static BlockPos at(BlockPos origin, Direction forward, int right, int up, int depth) {
        return origin.relative(forward.getClockWise(), right).relative(forward, depth).above(up);
    }

    private static boolean hasRoom(Level level, BlockPos origin, Direction forward) {
        for (int right = -3; right <= 3; right++) {
            for (int up = 0; up <= 6; up++) {
                for (int depth = 0; depth <= 7; depth++) {
                    BlockPos pos = at(origin, forward, right, up, depth);
                    if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static void build(Level level, BlockPos origin, Direction forward) {
        Map<Character, BlockState> palette = new HashMap<>();
        palette.put(' ', Blocks.AIR.defaultBlockState());
        palette.put('B', Blocks.STONE_BRICKS.defaultBlockState());
        palette.put('W', Blocks.SPRUCE_PLANKS.defaultBlockState());
        palette.put('L', (BlockState)Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y));
        palette.put('R', Blocks.DARK_OAK_PLANKS.defaultBlockState());
        palette.put('r', Blocks.DARK_OAK_SLAB.defaultBlockState());
        palette.put('G', Blocks.GLASS_PANE.defaultBlockState());
        palette.put('S', Blocks.SPRUCE_SLAB.defaultBlockState());
        palette.put('I', (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        palette.put('C', Blocks.STONE_BRICK_WALL.defaultBlockState());
        palette.put('F', Blocks.DARK_OAK_FENCE.defaultBlockState());
        palette.put('P', (BlockState)Banya.STOVE.get().defaultBlockState().setValue(StoveBlock.FACING, forward.getOpposite()));
        palette.put(
            'V', (BlockState)((BlockState)Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, forward.getOpposite())).setValue(StairBlock.HALF, Half.TOP)
        );
        palette.put('E', (BlockState)((BlockState)Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, forward)).setValue(StairBlock.HALF, Half.BOTTOM));
        palette.put(
            'd',
            (BlockState)((BlockState)((BlockState)Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, forward))
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER))
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
        );
        palette.put(
            'D',
            (BlockState)((BlockState)((BlockState)Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, forward))
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER))
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
        );
        String[][] layers = new String[][]{
            {"    E    ", "BBBBBBB", "BBBBBBB", "BBBBBBB", "BBBBBBB", "BBBBBBB", "BBBBBBB", "BBBBBBB"},
            {"  F F  ", "LWWdWWL", "WS    SW", "WS    SW", "WS    SW", "W      W", "W  P  W", "LWWWWWL"},
            {"  F F  ", "LWWDWWL", "W      W", "W      G", "W      W", "W      W", "W  C  W", "LWWWWWL"},
            {"  VVV  ", "LWWWWWL", "W      W", "W  I  W", "W      W", "W      W", "W  C  W", "LWWWWWL"},
            {"         ", "RRRRRRR", "RrrrrrR", "RrrrrrR", "RrrrrrR", "RrrrrrR", "RrrCrrR", "RRRRRRR"},
            {"         ", "         ", "         ", "         ", "         ", "         ", "    C    ", "         "},
            {"         ", "         ", "         ", "         ", "         ", "         ", "    C    ", "         "}
        };

        for (int y = 0; y < layers.length; y++) {
            for (int depth = 0; depth < layers[y].length; depth++) {
                String row = layers[y][depth];

                for (int x = 0; x < row.length(); x++) {
                    char key = row.charAt(x);
                    BlockState state = palette.get(key);
                    if (state != null) {
                        int right = x - 3;
                        level.setBlock(at(origin, forward, right, y, depth), state, 3);
                    }
                }
            }
        }
    }
}
