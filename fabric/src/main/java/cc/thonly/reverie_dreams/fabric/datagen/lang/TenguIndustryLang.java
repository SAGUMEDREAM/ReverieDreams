package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

final class TenguIndustryLang {
    private TenguIndustryLang() {}

    static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add(RDTenguBlocks.VAT.asBlock(), text.get("block.washi_vat"));
        builder.add(RDTenguBlocks.RACK.asBlock(), text.get("block.washi_rack"));
        builder.add(RDTenguBlocks.PRESS.asBlock(), text.get("block.tengu_press"));
        builder.add(RDTenguBlocks.MAIL.asBlock(), text.get("block.tengu_mailbox"));
        builder.add(RDTenguBlocks.SHOGI.asBlock(), text.get("block.tengu_shogi"));
        builder.add(RDTenguBlocks.VENT.asBlock(), text.get("block.tengu_vent"));
        builder.add(RDTenguBlocks.BELL.asBlock(), text.get("block.sentry_bell"));
        builder.add(RDTenguItems.WET_PAPER.asItem(), text.get("item.wet_washi"));
        builder.add(RDTenguItems.ALBUM.asItem(), text.get("item.photo_album"));
        builder.add(RDTenguItems.SCOPE.asItem(), text.get("item.wolf_spyglass"));
        builder.add(RDTenguItems.MANTLE.asItem(), text.get("item.tengu_hagoromo"));
        builder.add(RDTenguItems.GETA.asItem(), text.get("item.tengu_geta"));
        builder.add(RDTenguItems.NEWSPAPER.asItem(), text.get("item.bunbunmaru"));
        builder.add(RDTenguBlocks.NEWSSTAND.asBlock(), text.get("block.newsstand"));
        builder.add(RDTenguItems.KITE.asItem(), text.get("item.washi_kite"));
        builder.add(RDEntityTypes.WASHI_KITE.value(), text.get("entity.washi_kite"));
        text.addGroup(builder, "tengu.", "tengu.reverie_dreams.");
    }
}
