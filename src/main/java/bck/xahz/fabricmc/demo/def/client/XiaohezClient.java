package bck.xahz.fabricmc.demo.def.client;

import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.block.entity.ChestBlockEntityRenderer;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.client.render.DriedStoneBoatRenderer;
import bck.xahz.fabricmc.demo.def.client.render.QiEntityRenderer;
import bck.xahz.fabricmc.demo.def.client.screen.SausageTableScreen;
import bck.xahz.fabricmc.demo.def.client.screen.CheckerScreen;
import bck.xahz.fabricmc.demo.def.client.screen.SkillTreeScreen;
import bck.xahz.fabricmc.demo.def.client.screen.WandTableScreen;
import bck.xahz.fabricmc.demo.def.network.ModPackets;
import bck.xahz.fabricmc.demo.def.network.SpellTreeData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public class XiaohezClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.QI, QiEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MHC, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.DRIED_STONE_BOAT, DriedStoneBoatRenderer::new);
        BlockEntityRendererFactories.register(ModBlocks.FUNNY_CHEST_ENTITY,
                ctx -> new ChestBlockEntityRenderer<>(ctx));
        ScreenRegistry.register(ModBlocks.SAUSAGE_TABLE_SCREEN_HANDLER, SausageTableScreen::new);
        ScreenRegistry.register(ModBlocks.WAND_TABLE_SCREEN_HANDLER, WandTableScreen::new);
        ScreenRegistry.register(ModBlocks.CHECKER_SCREEN_HANDLER, CheckerScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(ModPackets.SPELL_TREE, (client, handler, buf, sender) -> {
            SpellTreeData data = SpellTreeData.read(buf);
            client.execute(() -> client.setScreen(new SkillTreeScreen(data)));
        });
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.VOLANDO_PORTAL, RenderLayer.getTranslucent());
        WandKeys.register();
        ManaHud.register();

        // 整蛊贴图是独立的内置资源包，按配置决定要不要挂上。
        PrankResourcePack.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (PrankResourcePack.sync()) {
                client.reloadResources();
            }
        });
    }
}
