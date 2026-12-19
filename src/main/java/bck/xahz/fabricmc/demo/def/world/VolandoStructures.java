package bck.xahz.fabricmc.demo.def.world;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;
import java.util.Random;

/**
 * 炽焰界里「照搬原版」的结构：末地船、村庄房屋、大岛上的村庄以及通向岛外的木板小道。
 *
 * <p>一律走原版 {@link StructureTemplate} 这套：直接读原版 jar 自带的 nbt 结构文件，
 * 不复制任何原版生成实现，所以屋子里的箱子、战利品表、门、床、田地都是原版那一套，
 * 末地船的潜影盒、鞘翅展示框也一并带过来。</p>
 */
public final class VolandoStructures {
    /** 原版末地船（末地城旁边的那个）。 */
    public static final Identifier END_SHIP = new Identifier("minecraft", "end_city/ship");

    /** 平原村庄的单间小屋：长宽都是个位数，用来当碎岛上的「孤零零一间屋」。 */
    private static final Identifier[] PLAINS_SMALL_HOUSES = {
            id("village/plains/houses/plains_small_house_1"),
            id("village/plains/houses/plains_small_house_2"),
            id("village/plains/houses/plains_small_house_3"),
            id("village/plains/houses/plains_small_house_4"),
            id("village/plains/houses/plains_small_house_5"),
            id("village/plains/houses/plains_small_house_6"),
            id("village/plains/houses/plains_small_house_7"),
            id("village/plains/houses/plains_small_house_8")
    };

    /** 大岛村庄用的房屋池：小屋 + 中屋 + 几间带职业箱子的功能屋。 */
    private static final Identifier[] PLAINS_VILLAGE = {
            id("village/plains/houses/plains_small_house_1"),
            id("village/plains/houses/plains_small_house_2"),
            id("village/plains/houses/plains_small_house_3"),
            id("village/plains/houses/plains_small_house_4"),
            id("village/plains/houses/plains_small_house_5"),
            id("village/plains/houses/plains_small_house_6"),
            id("village/plains/houses/plains_small_house_7"),
            id("village/plains/houses/plains_small_house_8"),
            id("village/plains/houses/plains_medium_house_1"),
            id("village/plains/houses/plains_medium_house_2"),
            id("village/plains/houses/plains_library_2"),
            id("village/plains/houses/plains_tool_smith_1"),
            id("village/plains/houses/plains_weaponsmith_1"),
            id("village/plains/houses/plains_masons_house_1"),
            id("village/plains/houses/plains_shepherds_house_1"),
            id("village/plains/houses/plains_tannery_1")
    };

    private static final BlockRotation[] ROTATIONS = BlockRotation.values();
    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    private VolandoStructures() {
    }

    private static Identifier id(String path) {
        return new Identifier("minecraft", path);
    }

    /** 在碎岛顶上停一艘原版末地船。 */
    public static boolean placeEndShip(ServerWorld world, BlockPos pos, Random random) {
        return place(world, END_SHIP, pos, ROTATIONS[random.nextInt(ROTATIONS.length)]);
    }

    /** 碎岛上孤零零的一间原版村庄小屋（箱子里就是普通村庄战利品）。 */
    public static boolean placeHut(ServerWorld world, BlockPos pos, Random random) {
        if (!isClear(world, pos, 8, 7)) {
            return false;
        }
        Identifier house = PLAINS_SMALL_HOUSES[random.nextInt(PLAINS_SMALL_HOUSES.length)];
        return place(world, house, pos, ROTATIONS[random.nextInt(ROTATIONS.length)]);
    }

    /**
     * 大岛上的村庄：先把一小片地推平长草，再摆几间原版村庄房屋，
     * 然后按概率朝岛外甩一条木板小道（像主世界大陆村庄顺着河岸往外长那样）。
     */
    public static int placeVillage(ServerWorld world, BlockPos center, Random random) {
        int radius = 12;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                BlockPos above = center.add(dx, 0, dz);
                for (int i = 0; i < 10; i++) {
                    BlockPos p = above.up(i);
                    if (!world.getBlockState(p).isAir()) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
                BlockPos ground = above.down();
                if (world.getBlockState(ground).isAir() && !world.getBlockState(ground.down(2)).isAir()) {
                    world.setBlockState(ground, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        int want = 3 + random.nextInt(3);
        int placed = 0;
        for (int attempt = 0; attempt < 18 && placed < want; attempt++) {
            int dx = random.nextInt(17) - 8;
            int dz = random.nextInt(17) - 8;
            if (dx * dx + dz * dz < 16) {
                continue;
            }
            BlockPos at = center.add(dx, 0, dz);
            if (!isClear(world, at, 7, 6)) {
                continue;
            }
            Identifier house = PLAINS_VILLAGE[random.nextInt(PLAINS_VILLAGE.length)];
            if (place(world, house, at, ROTATIONS[random.nextInt(ROTATIONS.length)])) {
                placed++;
            }
        }
        if (random.nextInt(100) < 70) {
            buildWalkway(world, center, random);
        }
        return placed;
    }

    /** 从村口朝岛外铺一条 3 格宽的木板小道，两侧立栅栏，下面是支撑柱。 */
    private static void buildWalkway(ServerWorld world, BlockPos center, Random random) {
        Direction dir = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
        Direction side = dir.rotateYClockwise();
        int length = 18 + random.nextInt(10);
        int y = center.getY() - 1;
        BlockPos start = center.offset(dir, 7);
        for (int i = 0; i < length; i++) {
            BlockPos base = start.offset(dir, i);
            for (int k = -1; k <= 1; k++) {
                BlockPos p = base.offset(side, k).withY(y);
                world.setBlockState(p, Blocks.OAK_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                BlockPos up = p.up();
                if (world.getBlockState(up).isAir() && k != 0) {
                    world.setBlockState(up, Blocks.OAK_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
                } else if (world.getBlockState(up).isAir() && k == 0) {
                    world.setBlockState(up, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
            if (i % 4 == 0) {
                for (int d = 1; d <= 6; d++) {
                    BlockPos below = base.withY(y - d);
                    if (!world.getBlockState(below).isAir()) {
                        break;
                    }
                    world.setBlockState(below, Blocks.OAK_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    /** 放一个原版结构模板，放之前把覆盖到的区块都加载好。 */
    private static boolean place(ServerWorld world, Identifier id, BlockPos pos, BlockRotation rotation) {
        Optional<StructureTemplate> found = world.getServer().getStructureTemplateManager().getTemplate(id);
        if (found.isEmpty()) {
            return false;
        }
        StructureTemplate template = found.get();
        StructurePlacementData data = new StructurePlacementData()
                .setRotation(rotation)
                .setMirror(BlockMirror.NONE)
                .setIgnoreEntities(false)
                .setUpdateNeighbors(false)
                .setPlaceFluids(false);
        BlockBox box = template.calculateBoundingBox(data, pos);
        int minChunkX = box.getMinX() >> 4;
        int maxChunkX = box.getMaxX() >> 4;
        int minChunkZ = box.getMinZ() >> 4;
        int maxChunkZ = box.getMaxZ() >> 4;
        if ((maxChunkX - minChunkX + 1) * (maxChunkZ - minChunkZ + 1) > 36) {
            return false;
        }
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    return false;
                }
            }
        }
        boolean placed = template.place(world, pos, pos, data,
                net.minecraft.util.math.random.Random.create(world.random.nextLong()), Block.NOTIFY_LISTENERS);
        if (placed) {
            // 模板里带的拼图方块/结构方块在原版是靠拼图生成时消掉的，这里手动清一遍，免得屋里留隐形方块
            for (int x = box.getMinX(); x <= box.getMaxX(); x++) {
                for (int y = box.getMinY(); y <= box.getMaxY(); y++) {
                    for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                        BlockPos p = new BlockPos(x, y, z);
                        Block block = world.getBlockState(p).getBlock();
                        if (block == Blocks.JIGSAW || block == Blocks.STRUCTURE_BLOCK) {
                            world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }
        return placed;
    }

    /** 目标区域上方是不是全是空气（放房子前用它避免埋进地形）。 */
    private static boolean isClear(ServerWorld world, BlockPos origin, int width, int height) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < width; dz++) {
                for (int dy = 0; dy < height; dy++) {
                    if (!world.getBlockState(origin.add(dx, dy, dz)).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
