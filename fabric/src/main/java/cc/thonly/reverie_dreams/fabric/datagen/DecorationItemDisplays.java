package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.mojang.serialization.Codec;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import java.util.Map;

/** Keep dyeItem-only transforms after datagen without changing any placed block model. */
final class DecorationItemDisplays {
    private record Manifest(Map<String, Identifier> replacements) {
        private static final Codec<Manifest> CODEC = Codec.unboundedMap(Codec.STRING, Identifier.CODEC)
                .fieldOf("replacements").codec().xmap(Manifest::new, Manifest::replacements);
    }

    private static final Manifest MANIFEST = DataProviderHelper.readResource(DecorationItemDisplays.class,
            "/reverie_dreams/datagen/decoration_item_displays.json", Manifest.CODEC);

    private static Identifier replacement(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals("reverie_dreams")) return null;
        return MANIFEST.replacements().get(id.getPath());
    }
    static ItemModelOutput wrap(ItemModelOutput delegate) {
        return new ItemModelOutput() {
            @Override public void accept(Item item, ItemModel.Unbaked model, ClientItem.Properties properties) {
                var target = replacement(item);
                delegate.accept(item, target == null ? model : ItemModelUtils.plainModel(target), properties);
            }
            @Override public void copy(Item donor, Item acceptor) {
                var target = replacement(acceptor);
                if (target == null) delegate.copy(donor, acceptor);
                else delegate.accept(acceptor, ItemModelUtils.plainModel(target));
            }
        };
    }
    private DecorationItemDisplays() {}
}
