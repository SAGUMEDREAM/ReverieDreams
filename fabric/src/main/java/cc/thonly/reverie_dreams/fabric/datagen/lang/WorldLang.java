package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gen.biome.MapleForestRegion;
import cc.thonly.reverie_dreams.world.gensokyo.bamboo.BambooForestBootstrap;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.util.Util;

import java.util.List;

public final class WorldLang {
    private WorldLang() {}

    public static void add(TranslationBuilder builder) {
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.DREAM.identifier()), "梦境");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.NIGHTMARE.identifier()), "黯梦");
        builder.add(Util.makeDescriptionId("biome", MapleForestRegion.MAPLE_FOREST.identifier()), "枫树森林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_PLAINS.identifier()), "幻想乡平原");
        builder.add("biome.reverie_dreams.gensokyo_forest", "幻想乡森林");
        builder.add("biome.reverie_dreams.gensokyo_jungle", "幻想乡丛林");
        builder.add("biome.reverie_dreams.gensokyo_birch_forest", "幻想乡白桦林");
        builder.add("biome.reverie_dreams.gensokyo_taiga", "幻想乡针叶林");
        builder.add("biome.reverie_dreams.gensokyo_cherry_grove", "幻想乡樱花林");
        builder.add("biome.reverie_dreams.gensokyo_dark_forest", "幻想乡黑森林");
        builder.add("biome.reverie_dreams.gensokyo_magic_forest", "魔法森林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.MAGIC_FOREST.identifier()), "主世界魔法森林");
        builder.add("biome.reverie_dreams.gensokyo_maple_forest", "幻想乡枫树林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.THE_MOON.identifier()), "月面高地");
        builder.add(Util.makeDescriptionId("biome", MoonBiomes.BASALT_MARE.identifier()), "玄武月海");
        builder.add(Util.makeDescriptionId("biome", MoonBiomes.SHADOW_ICE_CRATER.identifier()), "阴影冰坑");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.MOON_SEA.identifier()), "月海境界");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_PHANTOM_MEADOW.identifier()), "幻草原");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_MUENZUKA.identifier()), "无缘塚");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_GARDEN_OF_THE_SUN.identifier()), "太阳花田");
        builder.add(Util.makeDescriptionId("biome", BambooForestBootstrap.BIOME.identifier()), "迷途竹林");
    }

    public static void addPreset(TranslationBuilder builder, TranslationTable text) {
        text.addGroup(builder, "castle_storm.", "castle_storm.reverie_dreams.");
        text.addGroup(builder, "tengu.", "reverie_dreams.tengu.");
        text.addGroup(builder, "settings.", "reverie_dreams.settings.");
        text.addGroup(builder, "combat.", "reverie_dreams.combat.");
        text.addGroup(builder, "config.", "reverie_dreams.config.");
        text.addGroup(builder, "autoconfig.", "text.autoconfig.reverie_dreams.option.");
        builder.add("reverie_dreams.radio.disabled_hint", text.get("radio.disabled_hint"));
        builder.add("reverie_dreams.fumo.audio.title", text.get("fumo.audio.title"));
        addGameRules(builder, text);
        builder.add("generator.reverie_dreams.gensokyo", text.get("generator.gensokyo"));
        builder.add("item.reverie_dreams.boundary_ofuda.already_home", text.get("boundary_ofuda.already_home"));
    }

    private static void addGameRules(TranslationBuilder builder, TranslationTable text) {
        for (var rule : List.of(
                RDBuiltInGameRules.DO_GHOST,
                RDBuiltInGameRules.DO_FAIRY_SPAWNING,
                RDBuiltInGameRules.DO_AQUATIC_SPAWNING,
                RDBuiltInGameRules.DO_GENSOKYO_NPCS,
                RDBuiltInGameRules.PROTECT_GENSOKYO_BUILDINGS,
                RDBuiltInGameRules.ALLOW_MULTIPLAYER_TIME_STOP,
                RDBuiltInGameRules.MAX_UPGRADED_HEALTH,
                RDBuiltInGameRules.MAX_NPC_UPGRADED_HEALTH,
                RDBuiltInGameRules.ALLOW_MANUAL_CUSTOMER_MODE,
                RDBuiltInGameRules.NPC_CLAIM_EMPTY_CHESTS,
                RDBuiltInGameRules.NPC_AUTO_LOGISTICS,
                RDBuiltInGameRules.FREE_CHOICE_OF_ROLE,
                RDBuiltInGameRules.PROTECT_GENSOKYO_FROM_CREEPERS)) {
            String key = "rule." + rule.unwrapKey().orElseThrow().identifier().getPath();
            String title = rule.value().getDescriptionId();
            builder.add(title, text.get(key));
            builder.add(title + ".description", text.get(key + ".description"));
        }
    }
}
