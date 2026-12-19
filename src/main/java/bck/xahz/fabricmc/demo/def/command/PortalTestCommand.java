package bck.xahz.fabricmc.demo.def.command;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.world.VolandoGeneration;
import bck.xahz.fabricmc.demo.def.world.VolandoPortal;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 临时测试台：无客户端时用命令验证门框识别 / 填充 / 维度是否加载。 */
public final class PortalTestCommand {
    private static final Logger LOGGER = LoggerFactory.getLogger("xiaohez/test");
    private static BlockPos interior;

    private PortalTestCommand() {
    }

    public static LiteralArgumentBuilder<ServerCommandSource> node() {
        return CommandManager.literal("xhzportal")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("build").executes(context -> {
                    ServerWorld world = context.getSource().getWorld();
                    BlockPos base = BlockPos.ofFloored(context.getSource().getPosition()).add(0, 0, 10);
                    // 造一个立在地上的岩浆框：空腔 3×3，外圈 5×5，底边就是地面（故意不铺岩浆）
                    for (int y = 0; y <= 4; y++) {
                        for (int z = -1; z <= 3; z++) {
                            BlockPos p = base.add(0, y, z);
                            boolean border = y == 0 || y == 4 || z == -1 || z == 3;
                            world.setBlockState(p, border ? Blocks.MAGMA_BLOCK.getDefaultState()
                                    : Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        }
                    }
                    // 底边换成石头：验证「搭在地上也能点着」
                    BlockPos below = base.add(0, 0, 1);
                    world.setBlockState(below, Blocks.STONE.getDefaultState(), Block.NOTIFY_ALL);
                    interior = base.add(0, 1, 1);
                    LOGGER.info("[TEST] frame built, interior center={}, below={}", interior, world.getBlockState(below));
                    return 1;
                }))
                .then(CommandManager.literal("light").executes(context -> {
                    ServerWorld world = context.getSource().getWorld();
                    if (interior == null) {
                        LOGGER.info("[TEST] run build first");
                        return 0;
                    }
                    boolean opened = VolandoPortal.open(world, interior);
                    LOGGER.info("[TEST] open()={} state={}", opened, world.getBlockState(interior));
                    return 1;
                }))
                .then(CommandManager.literal("check").executes(context -> {
                    ServerWorld world = context.getSource().getWorld();
                    if (interior != null) {
                        LOGGER.info("[TEST] after ticks: state={} isPortal={}", world.getBlockState(interior),
                                world.getBlockState(interior).isOf(ModBlocks.VOLANDO_PORTAL));
                    }
                    ServerWorld volando = context.getSource().getServer().getWorld(VolandoGeneration.VOLANDO_KEY);
                    LOGGER.info("[TEST] volandoWorld={}", volando);
                    if (volando != null) {
                        VolandoGeneration.onPlayerEnter(volando, null);
                        LOGGER.info("[TEST] volando platform={} exitPortal={}",
                                volando.getBlockState(new BlockPos(0, VolandoGeneration.PLATFORM_Y, 0)),
                                volando.getBlockState(new BlockPos(6, VolandoGeneration.PLATFORM_Y + 2, 0)));
                    }
                    return 1;
                }));
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(node()));
    }
}
