package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * 路标石：继承原版 {@link Item}，一块石头能存多个坐标点。
 *
 * <p>用法：潜行 + 右键 = 把脚下坐标记成一个新点（记完自动选中它）；右键 = 传送到当前选中的点。
 * 点存在物品自己的 NBT 里，所以每块石头各存各的，最多 {@link #MAX_POINTS} 个，记满了就从第 1 个开始覆盖。</p>
 */
public class WaystoneItem extends Item {
    /** 坐标点列表在 NBT 里的键。 */
    public static final String POINTS_KEY = "xiaohez:waypoints";

    /** 当前选中的下标（0 起）。 */
    public static final String SELECTED_KEY = "xiaohez:waypoint_selected";

    /** 一块石头最多存几个点。 */
    public static final int MAX_POINTS = 16;

    public WaystoneItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return TypedActionResult.success(stack);
        }
        if (user.isSneaking()) {
            record(world, user, stack);
        } else {
            teleport(user, stack);
        }
        return TypedActionResult.success(stack);
    }

    /** 潜行右键：记录脚下坐标。 */
    private static void record(World world, PlayerEntity user, ItemStack stack) {
        NbtCompound nbt = stack.getOrCreateNbt();
        NbtList points = nbt.getList(POINTS_KEY, NbtElement.COMPOUND_TYPE);
        BlockPos pos = user.getBlockPos();

        NbtCompound point = new NbtCompound();
        point.putDouble("x", pos.getX() + 0.5D);
        point.putDouble("y", pos.getY());
        point.putDouble("z", pos.getZ() + 0.5D);
        point.putString("dim", world.getRegistryKey().getValue().toString());
        point.putFloat("yaw", user.getYaw());
        point.putFloat("pitch", user.getPitch());

        int index;
        if (points.size() >= MAX_POINTS) {
            index = 0;
            points.set(0, point);
        } else {
            points.add(point);
            index = points.size() - 1;
        }
        nbt.put(POINTS_KEY, points);
        nbt.putInt(SELECTED_KEY, index);
        send(user, "message.xiaohez.waystone.recorded", index + 1,
                pos.getX() + " " + pos.getY() + " " + pos.getZ());
    }

    /** 右键：传送到选中的点。 */
    private static void teleport(PlayerEntity user, ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(POINTS_KEY, NbtElement.LIST_TYPE)) {
            send(user, "message.xiaohez.waystone.none");
            return;
        }
        NbtList points = nbt.getList(POINTS_KEY, NbtElement.COMPOUND_TYPE);
        if (points.isEmpty()) {
            send(user, "message.xiaohez.waystone.none");
            return;
        }
        int index = Math.max(0, Math.min(points.size() - 1, nbt.getInt(SELECTED_KEY)));
        NbtCompound point = points.getCompound(index);

        if (!(user instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }
        MinecraftServer server = serverPlayer.getServer();
        if (server == null) {
            return;
        }
        Identifier dimensionId = Identifier.tryParse(point.getString("dim"));
        ServerWorld target = dimensionId == null ? null
                : server.getWorld(RegistryKey.of(RegistryKeys.WORLD, dimensionId));
        if (target == null) {
            target = serverPlayer.getServerWorld();
        }
        double x = point.getDouble("x");
        double y = point.getDouble("y");
        double z = point.getDouble("z");
        float yaw = point.contains("yaw") ? point.getFloat("yaw") : serverPlayer.getYaw();
        float pitch = point.contains("pitch") ? point.getFloat("pitch") : serverPlayer.getPitch();

        serverPlayer.teleport(target, x, y, z, yaw, pitch);
        send(user, "message.xiaohez.waystone.teleported", index + 1,
                (int) x + " " + (int) y + " " + (int) z);
    }

    private static void send(PlayerEntity user, String key, Object... args) {
        user.sendMessage(Text.translatable(key, args), true);
    }

}
