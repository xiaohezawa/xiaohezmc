package bck.xahz.fabricmc.demo.def.client.render;

import bck.xahz.fabricmc.demo.def.entity.QiEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders the qi entity as a cube whose six faces each use the whole
 * {@code textures/entity/qi.png} image, plus a leash to every player that is
 * currently affected by the entity.
 */
public class QiEntityRenderer extends EntityRenderer<QiEntity> {
    private static final Identifier TEXTURE =
            new Identifier("xiaohez", "textures/entity/qi.png");

    private static final float HALF_SIZE = 0.25F;
    private static final float BOTTOM = 0.0F;
    private static final float TOP = 0.5F;

    public QiEntityRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public Identifier getTexture(QiEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(
            QiEntity entity,
            float yaw,
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        renderCube(entity, matrices, vertexConsumers, light);
        renderLeashes(entity, tickDelta, matrices, vertexConsumers);
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    private void renderCube(
            QiEntity entity,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        matrices.push();

        VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f positionMatrix = entry.getPositionMatrix();
        Matrix3f normalMatrix = entry.getNormalMatrix();

        // North (-Z)
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, -HALF_SIZE, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, -HALF_SIZE, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, -HALF_SIZE, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, -HALF_SIZE, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F);

        // South (+Z)
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, HALF_SIZE, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, HALF_SIZE, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, HALF_SIZE, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, HALF_SIZE, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F);

        // West (-X)
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, -HALF_SIZE, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, -HALF_SIZE, 0.0F, 1.0F, -1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, HALF_SIZE, 1.0F, 1.0F, -1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, HALF_SIZE, 1.0F, 0.0F, -1.0F, 0.0F, 0.0F);

        // East (+X)
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, HALF_SIZE, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, HALF_SIZE, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, -HALF_SIZE, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, -HALF_SIZE, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F);

        // Up (+Y)
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, -HALF_SIZE, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, TOP, HALF_SIZE, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, HALF_SIZE, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, TOP, -HALF_SIZE, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F);

        // Down (-Y)
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, -HALF_SIZE, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, -HALF_SIZE, 1.0F, 0.0F, 0.0F, -1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                HALF_SIZE, BOTTOM, HALF_SIZE, 1.0F, 1.0F, 0.0F, -1.0F, 0.0F);
        vertex(buffer, positionMatrix, normalMatrix, light,
                -HALF_SIZE, BOTTOM, HALF_SIZE, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F);

        matrices.pop();
    }

    private void renderLeashes(
            QiEntity entity,
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers
    ) {
        NbtCompound data = entity.getDataTracker().get(QiEntity.AFFECTED_PLAYERS);
        int[] playerIds = data.getIntArray("players");

        for (int id : playerIds) {
            Entity holder = entity.getWorld().getEntityById(id);
            if (holder != null) {
                renderLeash(entity, holder, tickDelta, matrices, vertexConsumers);
            }
        }
    }

    /**
     * Vanilla-style leash rendering (mirrors MobEntityRenderer#renderLeash):
     * a rope between the block and the affected player.
     */
    private <E extends Entity> void renderLeash(
            QiEntity entity,
            E leashHolder,
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers
    ) {
        matrices.push();

        Vec3d holderPos = leashHolder.getLeashPos(tickDelta);
        double d = (double) (MathHelper.lerp(tickDelta, entity.prevBodyYaw, entity.bodyYaw) * 0.017453292F)
                + 1.5707963267948966D;
        Vec3d leashOffset = entity.getLeashOffset(tickDelta);
        double e = Math.cos(d) * leashOffset.z + Math.sin(d) * leashOffset.x;
        double f = Math.sin(d) * leashOffset.z - Math.cos(d) * leashOffset.x;
        double g = MathHelper.lerp(tickDelta, entity.prevX, entity.getX()) + e;
        double h = MathHelper.lerp(tickDelta, entity.prevY, entity.getY()) + leashOffset.y;
        double i = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ()) + f;
        matrices.translate(e, leashOffset.y, f);

        float j = (float) (holderPos.x - g);
        float k = (float) (holderPos.y - h);
        float l = (float) (holderPos.z - i);

        VertexConsumer vertexConsumer = vertexConsumers.getBuffer(RenderLayer.getLeash());
        Matrix4f positionMatrix = matrices.peek().getPositionMatrix();

        float n = MathHelper.inverseSqrt(j * j + l * l) * 0.025F / 2.0F;
        float o = l * n;
        float p = j * n;

        BlockPos blockPos = BlockPos.ofFloored(entity.getCameraPosVec(tickDelta));
        BlockPos holderBlockPos = BlockPos.ofFloored(leashHolder.getCameraPosVec(tickDelta));
        int entityBlockLight = this.getBlockLight(entity, blockPos);
        int holderBlockLight = this.getBlockLight(entity, holderBlockPos);
        int entitySkyLight = entity.getWorld().getLightLevel(LightType.SKY, blockPos);
        int holderSkyLight = entity.getWorld().getLightLevel(LightType.SKY, holderBlockPos);

        for (int piece = 0; piece <= 24; piece++) {
            renderLeashPiece(vertexConsumer, positionMatrix, j, k, l,
                    entityBlockLight, holderBlockLight, entitySkyLight, holderSkyLight,
                    0.025F, 0.025F, o, p, piece, false);
        }
        for (int piece = 24; piece >= 0; piece--) {
            renderLeashPiece(vertexConsumer, positionMatrix, j, k, l,
                    entityBlockLight, holderBlockLight, entitySkyLight, holderSkyLight,
                    0.025F, 0.0F, o, p, piece, true);
        }

        matrices.pop();
    }

    private static void renderLeashPiece(
            VertexConsumer vertexConsumer,
            Matrix4f positionMatrix,
            float x,
            float y,
            float z,
            int entityBlockLight,
            int holderBlockLight,
            int entitySkyLight,
            int holderSkyLight,
            float width,
            float height,
            float offsetX,
            float offsetZ,
            int pieceIndex,
            boolean isLeashKnot
    ) {
        float progress = (float) pieceIndex / 24.0F;
        int blockLight = (int) MathHelper.lerp(progress, (float) entityBlockLight, (float) holderBlockLight);
        int skyLight = (int) MathHelper.lerp(progress, (float) entitySkyLight, (float) holderSkyLight);
        int light = LightmapTextureManager.pack(blockLight, skyLight);

        float color = pieceIndex % 2 == (isLeashKnot ? 1 : 0) ? 0.7F : 1.0F;
        float red = 0.5F * color;
        float green = 0.4F * color;
        float blue = 0.3F * color;

        float pieceX = x * progress;
        float pieceY = y > 0.0F
                ? y * progress * progress
                : y - y * (1.0F - progress) * (1.0F - progress);
        float pieceZ = z * progress;

        vertexConsumer.vertex(positionMatrix, pieceX - offsetX, pieceY + height, pieceZ + offsetZ)
                .color(red, green, blue, 1.0F)
                .light(light)
                .next();
        vertexConsumer.vertex(positionMatrix, pieceX + offsetX, pieceY + width - height, pieceZ - offsetZ)
                .color(red, green, blue, 1.0F)
                .light(light)
                .next();
    }

    private static void vertex(
            VertexConsumer buffer,
            Matrix4f positionMatrix,
            Matrix3f normalMatrix,
            int light,
            float x,
            float y,
            float z,
            float u,
            float v,
            float normalX,
            float normalY,
            float normalZ
    ) {
        buffer.vertex(positionMatrix, x, y, z)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(normalMatrix, normalX, normalY, normalZ)
                .next();
    }
}
