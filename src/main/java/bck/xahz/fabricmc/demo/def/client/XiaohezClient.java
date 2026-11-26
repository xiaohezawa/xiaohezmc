package bck.xahz.fabricmc.demo.def.client;

import bck.xahz.fabricmc.demo.def.client.render.QiEntityRenderer;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class XiaohezClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.QI, QiEntityRenderer::new);
    }
}
