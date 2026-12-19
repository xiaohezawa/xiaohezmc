package bck.xahz.fabricmc.demo.def.funny;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.block.entity.FunnyChestBlockEntity;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.block.Block;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 整蛊模式的地形宝箱：稀疏、概率生成，里面 27 格全是「泥土」。
 *
 * <p>生成前先看整蛊模式开没开：关着的时候这个特征直接什么都不做，新生成的地形里不会有它。</p>
 */
public class FunnyChestFeature extends Feature<DefaultFeatureConfig> {
    public static final int SLOTS = 27;
    /** 假泥土用的 custom_model_data：资源包里把它盖成泥土贴图。 */
    public static final int LOOT_CMD = 1;

    public FunnyChestFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    public static void init() {
        Registry.register(Registries.FEATURE, XiaohezMod.id("funny_chest"), new FunnyChestFeature(DefaultFeatureConfig.CODEC));
        RegistryKey<net.minecraft.world.gen.feature.PlacedFeature> key =
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, XiaohezMod.id("funny_chest"));
        BiomeModifications.create(XiaohezMod.id("funny_chest"))
                .add(ModificationPhase.ADDITIONS, BiomeSelectors.foundInOverworld(),
                        context -> context.getGenerationSettings()
                                .addFeature(GenerationStep.Feature.VEGETAL_DECORATION, key));
    }

    /** 箱子里的东西：贴图和名字都是泥土，实际 id 是下界合金锭。 */
    public static ItemStack disguisedDirt() {
        ItemStack stack = new ItemStack(Items.NETHERITE_INGOT);
        stack.getOrCreateNbt().putInt("CustomModelData", LOOT_CMD);
        stack.setCustomName(Text.translatable("block.minecraft.dirt"));
        return stack;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        if (!FunnyMode.isOn()) {
            return false;
        }
        int chance = XiaohezConfig.funny().chestChance;
        if (chance <= 0 || context.getRandom().nextInt(100) >= chance) {
            return false;
        }
        StructureWorldAccess world = context.getWorld();
        BlockPos pos = context.getOrigin();
        if (!world.getBlockState(pos).isAir() || !world.getFluidState(pos).isEmpty()) {
            return false;
        }
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        Direction facing = Direction.Type.HORIZONTAL.random(context.getRandom());
        world.setBlockState(pos, ModBlocks.FUNNY_CHEST.getDefaultState()
                .with(ChestBlock.FACING, facing)
                .with(ChestBlock.CHEST_TYPE, net.minecraft.block.enums.ChestType.SINGLE)
                .with(ChestBlock.WATERLOGGED, false), Block.NOTIFY_ALL);
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof FunnyChestBlockEntity chest) {
            for (int i = 0; i < SLOTS; i++) {
                chest.setStack(i, disguisedDirt());
            }
            chest.markDirty();
        }
        return true;
    }
}
