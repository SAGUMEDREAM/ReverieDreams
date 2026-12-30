package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.block.RDLandmarkBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.landmark.MuenzukaFindFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Map;

/** Visiting hours use the ordinary resident UUID. A visit never changes the saved home. */
final class MuenzukaVisits {
    private static final Identifier HUT = ReverieDreams.id("nazrin_hut");
    private static final Identifier NAZRIN = ReverieDreams.id("character/nazrin");
    private static final Identifier RINNOSUKE = ReverieDreams.id("character/morichika_rinnosuke");
    private static final String REQUEST = "reverie_dreams.muenzuka.search";
    private static final String SETTLED = "reverie_dreams.muenzuka.delivered";

    private MuenzukaVisits() {}

    static void update(ServerLevel level, Map<Identifier, GensokyoMapData.Anchor> anchors) {
        var hut = anchors.get(HUT);
        // A map update cannot retrofit a previously generated chunk. Look for the workbench.
        boolean ready = false;
        if (hut != null && hut.scale() == 1) {
            BlockPos bench = local(hut, 10, 7);
            ready = level.hasChunkAt(bench) && level.getBlockState(bench).is(Blocks.CARTOGRAPHY_TABLE);
        }
        for (var id : new Identifier[]{NAZRIN, RINNOSUKE}) {
            var character = ResidentCharacters.get(id);
            BlockPos destination = null;
            if (ready && onDuty(id, level.getOverworldClockTime()) && character != null
                    && character.character().identifier().withPrefix("character/").equals(id)
                    && ResidentCharacters.belongsTo(level, character) && !ResidentStation.disabled(level, id)) {
                var feet = id.equals(NAZRIN) ? local(hut, 8, 6) : local(hut, 15, 10);
                if (ResidentCharacters.loaded(level, feet, character.walkRadius() + 1)
                        && ResidentCharacters.safe(level, feet)) destination = feet;
            }
            ResidentStation.visit(level, id, destination);
        }
    }

    private static BlockPos local(GensokyoMapData.Anchor hut, int x, int z) {
        return StructureTemplate.transform(new BlockPos(x, 1, z), Mirror.valueOf(hut.mirror()),
                Rotation.valueOf(hut.rotation()), BlockPos.ZERO).offset(hut.pos());
    }

    private static boolean onDuty(Identifier id, long clock) {
        int hour = Math.floorMod(clock, 24000);
        if (NAZRIN.equals(id)) return hour < 13000;
        return RINNOSUKE.equals(id) && Math.floorDiv(clock, 24000) % 2 == 0 && hour >= 3000 && hour < 11000;
    }

    private record Find(String description, int shards, int coins) {}

    private static Find identify(ItemStack held) {
        var data = held.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().getBooleanOr(MuenzukaFindFeature.OUTSIDE_FIND, false)) return null;
        if (held.is(RDItems.EMPTY_PHOTO.asItem())) return new Find("photo", 2, 3);
        if (held.is(RDItems.COPPER_COIN.asItem())) return new Find("coin", 1, 2);
        if (held.is(Items.COMPASS)) return new Find("compass", 3, 5);
        if (held.is(Items.CLOCK)) return new Find("clock", 4, 7);
        if (held.is(Items.SPYGLASS)) return new Find("spyglass", 6, 10);
        return null;
    }

    static boolean interact(ServerPlayer player, ResidentEntity entity) {
        var id = entity.stationId();
        if (!ResidentStation.visiting(player.level(), id) || !onDuty(id, player.level().getOverworldClockTime()))
            return false;
        if (player.isSpectator() || !player.isAlive() || player.distanceToSqr(entity) > 36) return true;
        boolean appraiser = NAZRIN.equals(id);
        var held = player.getMainHandItem();
        var tags = player.entityTags();
        if (held.isEmpty()) {
            if (!appraiser) tell(player, "buyer");
            else if (tags.contains(SETTLED)) tell(player, "repeat");
            else if (tags.contains(REQUEST) || player.addTag(REQUEST)) tell(player, "request");
            else tell(player, "busy");
            return true;
        }
        Find find = identify(held);
        if (find == null) {
            tell(player, "ordinary");
            return true;
        }
        int count = appraiser ? find.shards() : find.coins();
        if (!player.isShiftKeyDown()) {
            tell(player, find.description());
            tell(player, appraiser ? "offer" : "price", count);
            return true;
        }
        boolean first = appraiser && tags.contains(REQUEST) && !tags.contains(SETTLED);
        if (first && !player.addTag(SETTLED)) {
            tell(player, "busy");
            return true;
        }
        // Consume even in creative. Only the single item in the main hand is exchanged.
        held.shrink(1);
        give(player, new ItemStack(appraiser ? Items.AMETHYST_SHARD : RDItems.COPPER_COIN.asItem(), count));
        if (first) {
            player.removeTag(REQUEST);
            give(player, new ItemStack(RDLandmarkBlocks.PURPLE_CHERRY_SAPLING.asBlock()));
            tell(player, "reward");
        } else tell(player, "sold");
        return true;
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("muenzuka.reverie_dreams." + key, args), false);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.addItem(stack)) player.drop(stack, false);
    }
}
