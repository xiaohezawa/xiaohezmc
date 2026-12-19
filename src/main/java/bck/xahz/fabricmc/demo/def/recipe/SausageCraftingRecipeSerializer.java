package bck.xahz.fabricmc.demo.def.recipe;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import com.google.gson.JsonObject;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.util.Identifier;

import java.util.Locale;

/** {@link SausageCraftingRecipe} 的序列化器，JSON 里只有 {@code type} 和 {@code mode} 两个字段。 */
public class SausageCraftingRecipeSerializer implements RecipeSerializer<SausageCraftingRecipe> {
    @Override
    public SausageCraftingRecipe read(Identifier id, JsonObject json) {
        String raw = json.has("mode") ? json.get("mode").getAsString() : "golden";
        SausageCraftingRecipe.Mode mode = SausageCraftingRecipe.Mode.valueOf(raw.toUpperCase(Locale.ROOT));
        XiaohezMod.LOGGER.info("loaded recipe {} as xiaohez:sausage_crafting mode={}", id, mode);
        return new SausageCraftingRecipe(id, mode);
    }

    @Override
    public SausageCraftingRecipe read(Identifier id, PacketByteBuf buf) {
        return new SausageCraftingRecipe(id, SausageCraftingRecipe.Mode.values()[buf.readVarInt()]);
    }

    @Override
    public void write(PacketByteBuf buf, SausageCraftingRecipe recipe) {
        buf.writeVarInt(recipe.getMode().ordinal());
    }
}
