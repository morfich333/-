package dev.alphaecho.world;

import dev.alphaecho.item.EchoLogItem;
import dev.alphaecho.registry.ModBlocks;
import dev.alphaecho.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 5 процедурных альфа-аномалий и лиминальных структур.
 * Безопасно ставятся на поверхность прогруженного чанка.
 */
public final class AlphaStructures {
    private static final String[] SIGN_PHRASES = {
            "не оглядывайся",
            "я слышу шаги",
            "здесь никого нет",
            "версия 1.0.16_02",
            "выход не здесь",
            "не копай глубже",
            "туман ближе",
            "ты не один"
    };

    private AlphaStructures() {}

    public static BlockPos findSurfaceNear(ServerLevel level, BlockPos center, int minDist, int maxDist, RandomSource rand) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            int dist = minDist + rand.nextInt(Math.max(1, maxDist - minDist + 1));
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            BlockPos probe = new BlockPos(x, level.getSeaLevel(), z);
            if (!level.isLoaded(probe)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 6 || y >= level.getMaxBuildHeight() - 20) continue;
            BlockPos ground = new BlockPos(x, y - 1, z);
            if (level.getBlockState(ground).getFluidState().isEmpty() && level.getBlockState(ground).isSolid()) {
                return new BlockPos(x, y, z);
            }
        }
        return null;
    }

    public static boolean spawnByName(ServerLevel level, String name, BlockPos origin, RandomSource rand) {
        return switch (name.toLowerCase()) {
            case "pyramid" -> buildBrickPyramid(level, origin, rand);
            case "tree" -> buildLeaflessTree(level, origin, rand);
            case "tunnel" -> buildStraightTunnel(level, origin, rand);
            case "door" -> buildLonelyDoor(level, origin, rand);
            case "hut" -> buildObservationHut(level, origin, rand);
            default -> false;
        };
    }

    public static boolean spawnRandom(ServerLevel level, BlockPos origin, RandomSource rand) {
        return switch (rand.nextInt(5)) {
            case 0 -> buildBrickPyramid(level, origin, rand);
            case 1 -> buildLeaflessTree(level, origin, rand);
            case 2 -> buildStraightTunnel(level, origin, rand);
            case 3 -> buildLonelyDoor(level, origin, rand);
            default -> buildObservationHut(level, origin, rand);
        };
    }

    /** 1. Полая кирпичная пирамида эпохи Alpha */
    public static boolean buildBrickPyramid(ServerLevel level, BlockPos origin, RandomSource rand) {
        int half = 5; // 11x11 основание
        BlockState brick = ModBlocks.ALPHA_BRICK.get().defaultBlockState();
        BlockState floor = ModBlocks.CORRUPTED_STONE.get().defaultBlockState();

        // Фундамент
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                level.setBlockAndUpdate(origin.offset(dx, -1, dz), floor);
                for (int dy = 0; dy <= half; dy++) {
                    level.setBlockAndUpdate(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }

        // Ступени пирамиды (полая внутри)
        for (int y = 0; y <= half; y++) {
            int r = half - y;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean edge = Math.abs(dx) == r || Math.abs(dz) == r || y == half;
                    if (edge) {
                        level.setBlockAndUpdate(origin.offset(dx, y, dz), brick);
                    }
                }
            }
        }

        // Узкий вход с южной стороны
        level.setBlockAndUpdate(origin.offset(0, 0, half), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(0, 1, half), Blocks.AIR.defaultBlockState());

        // Внутри — одинокий факел и сундук с дневником
        level.setBlockAndUpdate(origin.offset(0, 0, 0), Blocks.TORCH.defaultBlockState());
        BlockPos chestPos = origin.offset(0, 0, -2);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, EchoLogItem.withIndex(ModItems.ECHO_LOG.get(), 1));
            chest.setItem(4, new ItemStack(Items.APPLE, 1));
            if (rand.nextBoolean()) {
                chest.setItem(22, new ItemStack(ModBlocks.STATIC_BLOCK.get(), 1));
            }
        }
        return true;
    }

    /** 2. Одинокое безлиственное дерево на песке и бледном камне */
    public static boolean buildLeaflessTree(ServerLevel level, BlockPos origin, RandomSource rand) {
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        BlockState sand = Blocks.SAND.defaultBlockState();
        BlockState corrupt = ModBlocks.CORRUPTED_STONE.get().defaultBlockState();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz <= 6) {
                    level.setBlockAndUpdate(origin.offset(dx, -1, dz), (dx + dz) % 2 == 0 ? sand : corrupt);
                }
            }
        }

        int h = 5 + rand.nextInt(3);
        for (int y = 0; y < h; y++) {
            level.setBlockAndUpdate(origin.above(y), log);
        }
        // Голые ветви-крест
        level.setBlockAndUpdate(origin.offset(1, h - 2, 0), log);
        level.setBlockAndUpdate(origin.offset(-1, h - 2, 0), log);
        level.setBlockAndUpdate(origin.offset(0, h - 1, 1), log);
        level.setBlockAndUpdate(origin.offset(0, h - 1, -1), log);
        if (rand.nextInt(3) == 0) {
            placeCrypticSign(level, origin.offset(0, 0, 2), rand, 8);
        }
        return true;
    }

    /** 3. Идеально прямой тоннель 2x2 с тупиком и помехой */
    public static boolean buildStraightTunnel(ServerLevel level, BlockPos origin, RandomSource rand) {
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(rand);
        Direction right = dir.getClockWise();
        BlockState wall = ModBlocks.CORRUPTED_STONE.get().defaultBlockState();
        int len = 14 + rand.nextInt(7);
        BlockPos start = origin.below(Math.min(4, Math.max(0, origin.getY() - level.getMinBuildHeight() - 12)));

        for (int i = 0; i < len; i++) {
            BlockPos step = start.relative(dir, i);
            // Оболочка
            for (int w = -1; w <= 2; w++) {
                for (int h = -1; h <= 2; h++) {
                    boolean inside = w >= 0 && w <= 1 && h >= 0 && h <= 1;
                    BlockPos bp = step.relative(right, w).above(h);
                    level.setBlockAndUpdate(bp, inside ? Blocks.AIR.defaultBlockState() : wall);
                }
            }
            if (i % 5 == 2) {
                level.setBlockAndUpdate(step, Blocks.TORCH.defaultBlockState());
            }
        }
        BlockPos end = start.relative(dir, len);
        level.setBlockAndUpdate(end, ModBlocks.STATIC_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(end.above(), ModBlocks.STATIC_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(end.relative(right, 1), ModBlocks.STATIC_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(end.relative(right, 1).above(), ModBlocks.STATIC_BLOCK.get().defaultBlockState());
        BlockPos chestPos = start.relative(dir, len - 2).relative(right, 1);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, EchoLogItem.withIndex(ModItems.ECHO_LOG.get(), 2)); // Day3.log
        }
        placeCrypticSign(level, start.relative(dir, len - 1), rand, 0);
        return true;
    }

    /** 4. Одинокая стена с дверью посреди пустого поля */
    public static boolean buildLonelyDoor(ServerLevel level, BlockPos origin, RandomSource rand) {
        BlockState cobble = ModBlocks.ALPHA_COBBLE.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                level.setBlockAndUpdate(origin.offset(dx, dy, 0), cobble);
            }
        }
        level.setBlockAndUpdate(origin.offset(0, 3, 0), Blocks.TORCH.defaultBlockState());
        BlockState doorLower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState doorUpper = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        level.setBlockAndUpdate(origin, doorLower);
        level.setBlockAndUpdate(origin.above(), doorUpper);
        return true;
    }

    /** 5. Заброшенная альфа-комната наблюдения */
    public static boolean buildObservationHut(ServerLevel level, BlockPos origin, RandomSource rand) {
        BlockState planks = ModBlocks.ALPHA_PLANKS.get().defaultBlockState();
        BlockState cobble = ModBlocks.ALPHA_COBBLE.get().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlockAndUpdate(origin.offset(dx, -1, dz), cobble);
                for (int dy = 0; dy <= 3; dy++) {
                    boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    boolean roof = dy == 3;
                    if (roof) {
                        level.setBlockAndUpdate(origin.offset(dx, dy, dz), cobble);
                    } else if (wall) {
                        boolean win = dy == 1 && (dx == 0 || dz == 0) && !(dx == 0 && dz == 2);
                        level.setBlockAndUpdate(origin.offset(dx, dy, dz), win ? Blocks.AIR.defaultBlockState() : planks);
                    } else {
                        level.setBlockAndUpdate(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Дверной проём
        level.setBlockAndUpdate(origin.offset(0, 0, 2), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(0, 1, 2), Blocks.AIR.defaultBlockState());
        // Белая кровать + одинокий факел + табличка
        level.setBlockAndUpdate(origin.offset(-1, 0, -1), Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        level.setBlockAndUpdate(origin.offset(-1, 0, 0), Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
        level.setBlockAndUpdate(origin.offset(1, 0, -1), Blocks.TORCH.defaultBlockState());
        BlockPos hutChest = origin.offset(1, 0, 1);
        level.setBlockAndUpdate(hutChest, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(hutChest) instanceof ChestBlockEntity chest) {
            chest.setItem(13, EchoLogItem.withIndex(ModItems.ECHO_LOG.get(), rand.nextBoolean() ? 4 : 5)); // Day5.log или Day6.log
        }
        placeCrypticSign(level, origin.offset(1, 0, 0), rand, 8);
        return true;
    }

    public static boolean placeCrypticSign(ServerLevel level, BlockPos pos, RandomSource rand, int rot) {
        if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isSolid()) return false;
        BlockState signState = Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, Math.floorMod(rot, 16));
        level.setBlockAndUpdate(pos, signState);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            String phrase = SIGN_PHRASES[rand.nextInt(SIGN_PHRASES.length)];
            SignText text = sign.getFrontText()
                    .setMessage(1, Component.literal(phrase));
            sign.setText(text, true);
            sign.setChanged();
            level.sendBlockUpdated(pos, signState, signState, 3);
            return true;
        }
        return false;
    }
}
