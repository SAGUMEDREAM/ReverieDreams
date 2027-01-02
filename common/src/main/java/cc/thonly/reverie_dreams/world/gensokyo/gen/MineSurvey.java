package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MineLedger.Card;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentAvailability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;

public final class MineSurvey {
    private static final Identifier APPRAISER = ReverieDreams.id("character/tamatsukuri_misumaru");
    private static final String FULL = "请先腾出一个背包格，再来领取。";
    private MineSurvey() {}

    private static boolean active(ServerLevel level) {
        return GensokyoWorlds.isGensokyo(level)
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                && generator.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP);
    }

    public static InteractionResult use(Player player, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || pos.getX() < 4293 || pos.getX() > 4369
                || pos.getZ() < 5980 || pos.getZ() > 6050 || player.isSpectator() || !player.isAlive()
                || !GensokyoWorlds.isGensokyo(player.level())) return InteractionResult.PASS;
        MineStation site = MineStation.at(pos);
        if (site == null || !player.getMainHandItem().isEmpty()
                && (site != MineStation.CRACK || !player.getMainHandItem().is(ItemTags.PICKAXES))
                || !player.level().getBlockState(pos).is(site.block)
                || !player.level().getBlockState(pos.below()).is(Blocks.WAXED_CHISELED_COPPER)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer visitor)) return InteractionResult.SUCCESS;
        var level = visitor.level();
        if (!active(level) || !pos.closerToCenterThan(visitor.position(), 6) || !level.mayInteract(visitor, pos))
            return InteractionResult.PASS;
        String result = inspect(visitor, site, MineLedger.get(level));
        visitor.sendSystemMessage(Component.literal("【虹龙洞】" + result));
        return InteractionResult.SUCCESS_SERVER;
    }

    private static String inspect(ServerPlayer p, MineStation site, MineLedger ledger) {
        var id = p.getUUID();
        Card card = ledger.card(id);
        var level = p.level();
        switch (site) {
            case ENTRY, FORK -> {
                if (site == MineStation.ENTRY && card.payable()) return wages(p, ledger, card);
                if (!card.has(MineLedger.SOUND) || site == MineStation.ENTRY) {
                    ledger.save(id, card.mark(MineLedger.SOUND));
                    strikes(p, site.pos, ledger.ventilated());
                }
                if (card.has(MineLedger.PAID)) return "六声，回风畅通。工钱已领。西侧旧道仍可验玉。";
                if (card.has(MineLedger.VENT)) return "南行上坡，井口试音石领取工钱。";
                if (card.has(MineLedger.CLEARED)) return "绕到采场东壁，穿过铁门，在回风室开铜阀。";
                if (card.trained()) return "从听矿房向北到采场，找出有回声的石样。";
                return (ledger.ventilated() ? "六声。请复查旧风隙。" : "敲了六下，却响了七声。")
                        + "沿坡到分风台，向西进听矿房，空手试敲南墙三个铜座上的石样。";
            }
            case ROCK, GEM, VOID -> {
                int mark = switch (site) {
                    case ROCK -> MineLedger.STONE;
                    case GEM -> MineLedger.JEWEL;
                    default -> MineLedger.HOLLOW;
                };
                Card next = card.mark(mark);
                ledger.save(id, next);
                return sound(p, site.pos, mark) + (!next.has(MineLedger.SOUND) ? " 先到分风台东侧补录试音。"
                        : next.trained() ? " 三样已齐。北去采场，西走旧道可取拓片。"
                        : " 已辨 " + Integer.bitCount(next.flags() & 14) + " / 3");
            }
            case LEFT, MIDDLE, RIGHT -> {
                int tone = site == MineStation.LEFT ? MineLedger.HOLLOW
                        : site == MineStation.RIGHT ? MineLedger.JEWEL : MineLedger.STONE;
                String result = sound(p, site.pos, tone);
                if (!p.isShiftKeyDown()) return result + " 潜行空手再敲双环样，拓下背纹。";
                if (tone != MineLedger.JEWEL) return result + " 这道纹路接不上双环，再看看另两片。";
                if (!card.trained()) return "沿旧道向南转东，先在听矿房辨齐三样，在分风台试音。";
                ledger.save(id, card.mark(MineLedger.RUBBING));
                return "拓片已记入矿簿。旧凿线在亮脉前停住，空响藏在东壁。黄昏到井口东南，潜行空手请玉造魅须丸鉴定。";
            }
            case ORE, WASTE -> {
                return sound(p, site.pos, site == MineStation.ORE ? MineLedger.JEWEL : MineLedger.STONE)
                        + " 无风，换一处铜座。";
            }
            case CRACK -> {
                if (!card.trained()) return "回到听矿房辨齐三样，别忘了在分风台试音。";
                if (p.getMainHandItem().isEmpty()) {
                    ledger.save(id, card.mark(MineLedger.FOUND));
                    return sound(p, site.pos, MineLedger.HOLLOW) + " 拿镐右击这块石样，疏通东侧的风隙。";
                }
                if (!card.has(MineLedger.FOUND)) return "先空手试敲，确认这块石头的回声。";
                if (!open(p, MineFittings.SEAM)) return "东闸尚未就绪。检查铁门和脚下的通道，再试一次。";
                ledger.save(id, card.mark(MineLedger.CLEARED));
                gust(level, site.pos);
                return "风隙已通。穿过东闸，空手扳动回风室北墙前的铜阀。";
            }
            case VALVE -> {
                if (!card.has(MineLedger.CLEARED)) return "先在采场东壁空手试敲，再持镐检查风隙。";
                if (!open(p, MineFittings.GRILLE)) return "南侧回风闸尚未就绪。检查铁门和通道，再试一次。";
                ledger.save(id, card.mark(MineLedger.VENT));
                gust(level, site.pos);
                return card.has(MineLedger.PAID) ? "回风畅通，工钱已领取。" : "气流向南。沿南廊回分风台，上坡到井口试音石选工钱。";
            }
            default -> throw new IllegalStateException("Unknown mine station " + site);
        }
    }

    private static String wages(ServerPlayer p, MineLedger ledger, Card card) {
        Card next = p.isShiftKeyDown() ? card : card.next();
        var item = switch (next.choice()) {
            case 0 -> RDItems.RED_ORB;
            case 1 -> RDItems.YELLOW_ORB;
            case 2 -> RDItems.BLUE_ORB;
            default -> RDItems.GREEN_ORB;
        };
        String name = List.of("红宝玉", "黄宝玉", "蓝宝玉", "绿宝玉").get(next.choice());
        if (!p.isShiftKeyDown()) {
            ledger.save(p.getUUID(), next);
            strikes(p, MineStation.ENTRY.pos, true);
            return "六声，余响已散。工钱 · " + name + "。空手右击换色，潜行空手右击领取。";
        }
        if (!p.getInventory().add(new ItemStack(item.asItem()))) return FULL;
        ledger.save(p.getUUID(), card.mark(MineLedger.PAID));
        return "已领取一颗" + name + "。今日的矿簿上多了一行工名。";
    }

    public static boolean appraise(ServerPlayer p, Identifier station) {
        if (!APPRAISER.equals(station) || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()
                || !p.isAlive() || p.isSpectator() || !active(p.level()) || !ResidentAvailability.EVENING.active(p.level()))
            return false;
        var ledger = MineLedger.get(p.level());
        var card = ledger.card(p.getUUID());
        if (!card.has(MineLedger.RUBBING) || card.has(MineLedger.NOTES)) return false;
        var notes = new ItemStack(Items.WRITTEN_BOOK);
        notes.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("制玉手记 · 背纹"), "玉造魅须丸", 0, List.of(
                Filterable.passThrough(Component.literal("听石\n\n废石一声，玉石两声。空岩迟半拍。\n\n纸角在动，就该换一把小镐。亮脉下的纹理，留给下一个来验玉的人。")),
                Filterable.passThrough(Component.literal("月虹市场 · 旧货签\n\n妖怪之山主峰上空\nX 4192　Z 5637\n\n货物经手数次，背面的一道浅纹，仍认得它从哪座山来。"))), true));
        if (!p.getInventory().add(notes)) p.sendSystemMessage(Component.literal(FULL));
        else {
            ledger.save(p.getUUID(), card.mark(MineLedger.NOTES));
            p.sendSystemMessage(Component.literal("拓片已鉴定，获得《制玉手记 · 背纹》。"));
        }
        return true;
    }

    private static boolean open(ServerPlayer p, BlockPos pos) {
        var level = p.level();
        if (!level.hasChunkAt(pos) || !level.mayInteract(p, pos)) return false;
        var lower = level.getBlockState(pos);
        var upper = level.getBlockState(pos.above());
        if (lower.isAir() && upper.isAir()) return true;
        if (!lower.is(Blocks.IRON_DOOR) || !upper.is(Blocks.IRON_DOOR)
                || lower.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                || upper.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER) return false;
        ((DoorBlock) Blocks.IRON_DOOR).setOpen(p, level, lower, pos, true);
        return level.getBlockState(pos).getValue(DoorBlock.OPEN);
    }

    private static void gust(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, .8F, .65F);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5,
                18, .5, .12, .45, .035);
    }

    private static String sound(ServerPlayer p, BlockPos pos, int type) {
        var level = p.level();
        boolean stone = type == MineLedger.STONE;
        level.sendParticles(stone ? ParticleTypes.POOF : ParticleTypes.END_ROD,
                pos.getX() + .5, pos.getY() + 1.1, pos.getZ() + .5, 6, .17, .045, .17, .015);
        strike(level, pos, type == MineLedger.JEWEL);
        if (!stone) later(p, pos, type == MineLedger.JEWEL ? 3 : 10, type == MineLedger.JEWEL);
        return stone ? "闷响 · 碎屑落下。" : type == MineLedger.JEWEL ? "◎ 双环 · 玉声清亮。" : "一声……又一声。风穿过了石缝。";
    }

    private static void strikes(ServerPlayer p, BlockPos pos, boolean open) {
        strike(p.level(), pos, false);
        for (int i = 1; i < 6; i++) later(p, pos, i * 5, false);
        if (!open) later(p, pos, 36, false);
    }

    private static void later(ServerPlayer p, BlockPos pos, int ticks, boolean chime) {
        var level = p.level();
        DelayedTask.create(level.getServer(), ticks, () -> {
            if (p.level() == level && !p.isRemoved() && level.hasChunkAt(pos) && pos.closerToCenterThan(p.position(), 24))
                strike(level, pos, chime);
        });
    }

    private static void strike(ServerLevel level, BlockPos pos, boolean chime) {
        level.playSound(null, pos, chime ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.NOTE_BLOCK_BASEDRUM.value(),
                SoundSource.BLOCKS, .65F, chime ? 1.3F : .75F);
    }
}
