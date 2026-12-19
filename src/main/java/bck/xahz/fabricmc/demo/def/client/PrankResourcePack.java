package bck.xahz.fabricmc.demo.def.client;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.util.Identifier;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 整蛊贴图（原木、煤炭、鸡蛋这些假外观）现在装在一个内置资源包里，
 * 只有整蛊模式开着的时候才会被启用。
 *
 * <p>资源包本身用 Fabric 的内置包接口注册，名字固定是 {@code xiaohez:prank}；
 * 开关状态直接从配置里读，改完配置再调一次 {@link #syncAndReload()} 就行。</p>
 */
public final class PrankResourcePack {
    public static final Identifier ID = XiaohezMod.id("prank");
    private static final String PROFILE = "xiaohez:prank";

    private PrankResourcePack() {
    }

    /** 必须在资源加载之前调用（客户端初始化时）。 */
    public static void register() {
        ResourceManagerHelper.registerBuiltinResourcePack(ID,
                FabricLoader.getInstance().getModContainer("xiaohez").orElseThrow(),
                "resourcepacks/prank",
                ResourcePackActivationType.NORMAL);
    }

    /** 按当前配置调整资源包开关；返回是否真的发生了变化。 */
    public static boolean sync() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return false;
        }
        Set<String> enabled = new LinkedHashSet<>();
        for (ResourcePackProfile profile : client.getResourcePackManager().getEnabledProfiles()) {
            enabled.add(profile.getName());
        }
        boolean want = XiaohezConfig.funny().enabled;
        boolean has = enabled.contains(PROFILE);
        if (want == has) {
            return false;
        }
        if (want) {
            enabled.add(PROFILE);
        } else {
            enabled.remove(PROFILE);
        }
        try {
            client.getResourcePackManager().setEnabledProfiles(enabled);
        } catch (RuntimeException error) {
            // 资源包名字没被管理器认出来时不要连累客户端启动，顶多这一版贴图不生效。
            XiaohezMod.LOGGER.warn("调整整蛊贴图资源包失败：{}", error.toString());
            return false;
        }
        return true;
    }

    /** 配置界面里点了保存之后调用：开关变了就重载一次资源。 */
    public static void syncAndReload() {
        if (sync()) {
            MinecraftClient.getInstance().reloadResources();
        }
    }
}
