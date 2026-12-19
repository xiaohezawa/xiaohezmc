package bck.xahz.fabricmc.demo.def.block;

import bck.xahz.fabricmc.demo.def.block.entity.CheckerBlockEntity;
import bck.xahz.fabricmc.demo.def.block.entity.FunnyChestBlockEntity;
import bck.xahz.fabricmc.demo.def.screen.CheckerScreenHandler;
import net.minecraft.block.Blocks;
import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.entity.SausageTableBlockEntity;
import bck.xahz.fabricmc.demo.def.block.entity.WandTableBlockEntity;
import bck.xahz.fabricmc.demo.def.screen.WandTableScreenHandler;
import bck.xahz.fabricmc.demo.def.screen.SausageTableScreenHandler;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import bck.xahz.fabricmc.demo.def.item.DriedStoneBlockItem;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.BlockSoundGroup;

public final class ModBlocks {
    /**
     * 香肠制作台：熔炉式可交互方块，同时也是肉棒阿姨的工作站点。
     *
     * <p>注意：注册 id 一直是 {@code xiaohez:sausage_table}，改显示名不会影响已放置的方块和存档。
     */
    public static final Block SAUSAGE_TABLE = new SausageTableBlock(
            AbstractBlock.Settings.create().strength(2.5F, 2.5F).sounds(BlockSoundGroup.WOOD));

    public static final BlockEntityType<SausageTableBlockEntity> SAUSAGE_TABLE_ENTITY =
            BlockEntityType.Builder.create(SausageTableBlockEntity::new, SAUSAGE_TABLE).build(null);

    /** 施法台：贴图借用原版锻造台。 */
    public static final Block WAND_TABLE = new WandTableBlock(
            AbstractBlock.Settings.create().strength(3.0F, 3.0F).sounds(BlockSoundGroup.WOOD));

    public static final BlockEntityType<WandTableBlockEntity> WAND_TABLE_ENTITY =
            BlockEntityType.Builder.create(WandTableBlockEntity::new, WAND_TABLE).build(null);

    /** 炽焰界传送门：岩浆框点着之后填的就是它，外观动画与地狱门相同。 */
    public static final Block VOLANDO_PORTAL = new VolandoPortalBlock(
            AbstractBlock.Settings.create().noCollision().ticksRandomly().strength(-1.0F)
                    .luminance(state -> 11).sounds(BlockSoundGroup.GLASS).dropsNothing());

    /** 验证台：模型借原版砂轮，打开后能给施法杖看技能树。 */
    public static final Block CHECKER = new CheckerBlock(
            AbstractBlock.Settings.create().strength(3.5F, 3.5F)
                    .sounds(BlockSoundGroup.STONE).nonOpaque());

    public static final BlockEntityType<CheckerBlockEntity> CHECKER_ENTITY =
            BlockEntityType.Builder.create(CheckerBlockEntity::new, CHECKER).build(null);

    public static final ScreenHandlerType<CheckerScreenHandler> CHECKER_SCREEN_HANDLER =
            new ExtendedScreenHandlerType<>((syncId, playerInventory, buf) -> CheckerScreenHandler.fromBuf(syncId, playerInventory, buf));

    /** 整蛊模式地形里的宝箱：外观原版箱子，打开全是「泥土」（真身是下界合金锭）。 */
    public static final Block FUNNY_CHEST = new FunnyChestBlock(AbstractBlock.Settings.copy(Blocks.CHEST));

    /**
     * 脱水石块：一个圆石 + 一张纸（无形状）就能搓出来，放下去是一整块石头。
     *
     * <p>贴图借原版「平滑石英」（1.20.1 里就是 {@code minecraft:block/quartz_block_bottom}），
     * 挖掘掉落由 {@code data/xiaohez/loot_tables/blocks/dried_stone.json} 控制：
     * 没有精准采集只掉圆石。方块物品在 {@link #init()} 里建好后放进 {@link #DRIED_STONE_ITEM}。</p>
     */
    public static final Block DRIED_STONE = new Block(AbstractBlock.Settings.create()
            .strength(1.5F, 6.0F).requiresTool().sounds(BlockSoundGroup.STONE));

    /** 脱水石块的方块物品（方块本身没有 id 之外的额外状态）。 */
    public static Item DRIED_STONE_ITEM;

    public static final BlockEntityType<FunnyChestBlockEntity> FUNNY_CHEST_ENTITY =
            BlockEntityType.Builder.create(FunnyChestBlockEntity::new, FUNNY_CHEST).build(null);

    public static final ScreenHandlerType<WandTableScreenHandler> WAND_TABLE_SCREEN_HANDLER =
            new ExtendedScreenHandlerType<>((syncId, playerInventory, buf) -> WandTableScreenHandler.fromBuf(syncId, playerInventory, buf));

    /**
     * 界面类型。原版 {@link ScreenHandlerType} 的构造器是私有的，模组要登记自己的界面容器
     * 只能借 Fabric 提供的 {@link ExtendedScreenHandlerType}。
     */
    public static final ScreenHandlerType<SausageTableScreenHandler> SAUSAGE_TABLE_SCREEN_HANDLER =
            new ExtendedScreenHandlerType<>((syncId, playerInventory, buf) -> new SausageTableScreenHandler(syncId, playerInventory));

    private ModBlocks() {
    }

    public static void init() {
        Registry.register(Registries.BLOCK, XiaohezMod.id("dried_stone"), DRIED_STONE);
        DRIED_STONE_ITEM = new DriedStoneBlockItem(DRIED_STONE, new Item.Settings());
        Registry.register(Registries.ITEM, XiaohezMod.id("dried_stone"), DRIED_STONE_ITEM);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(entries -> entries.add(DRIED_STONE_ITEM));
        Registry.register(Registries.BLOCK, XiaohezMod.id("sausage_table"), SAUSAGE_TABLE);
        BlockItem item = new BlockItem(SAUSAGE_TABLE, new Item.Settings());
        Registry.register(Registries.ITEM, XiaohezMod.id("sausage_table"), item);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(item));
        Registry.register(Registries.BLOCK_ENTITY_TYPE, XiaohezMod.id("sausage_table"), SAUSAGE_TABLE_ENTITY);
        Registry.register(Registries.SCREEN_HANDLER, XiaohezMod.id("sausage_table"), SAUSAGE_TABLE_SCREEN_HANDLER);
        Registry.register(Registries.BLOCK, XiaohezMod.id("wand_table"), WAND_TABLE);
        Registry.register(Registries.ITEM, XiaohezMod.id("wand_table"), new BlockItem(WAND_TABLE, new Item.Settings()));
        Registry.register(Registries.BLOCK_ENTITY_TYPE, XiaohezMod.id("wand_table"), WAND_TABLE_ENTITY);
        Registry.register(Registries.BLOCK, XiaohezMod.id("funny_chest"), FUNNY_CHEST);
        Registry.register(Registries.ITEM, XiaohezMod.id("funny_chest"),
                new BlockItem(FUNNY_CHEST, new Item.Settings()));
        Registry.register(Registries.BLOCK_ENTITY_TYPE, XiaohezMod.id("funny_chest"), FUNNY_CHEST_ENTITY);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(FUNNY_CHEST));
        Registry.register(Registries.SCREEN_HANDLER, XiaohezMod.id("wand_table"), WAND_TABLE_SCREEN_HANDLER);
        Registry.register(Registries.BLOCK, XiaohezMod.id("volando_portal"), VOLANDO_PORTAL);
        Registry.register(Registries.BLOCK, XiaohezMod.id("checker"), CHECKER);
        BlockItem checkerItem = new BlockItem(CHECKER, new Item.Settings());
        Registry.register(Registries.ITEM, XiaohezMod.id("checker"), checkerItem);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(checkerItem));
        Registry.register(Registries.BLOCK_ENTITY_TYPE, XiaohezMod.id("checker"), CHECKER_ENTITY);
        Registry.register(Registries.SCREEN_HANDLER, XiaohezMod.id("checker"), CHECKER_SCREEN_HANDLER);
    }
}
