package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayConstruction.Cut;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayConstruction.Mark;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side construction tools. The clicked blocks, not the player's feet, are the anchors. */
final class RopewayBuilder implements AutoCloseable {
    private static final int OWNER_LIMIT = 8;
    private static final int ACTIVE_SURVEYS = 2;
    private final RopewayService service;
    private final RopewayNetwork network;
    private final Map<UUID, RopewayConstruction> drafts = new HashMap<>();
    private final Map<UUID, Cut> cuts = new HashMap<>();
    private final Map<UUID, Long> nextSurvey = new HashMap<>();
    private final Map<UUID, Inspection> inspections = new HashMap<>();

    private record Inspection(RopewayLine line, RopewayLoads loads, long releaseAt) {}

    RopewayBuilder(RopewayService service, RopewayNetwork network) {
        this.service = service;
        this.network = network;
    }

    void cancel(ServerPlayer player) {
        drafts.remove(player.getUUID());
        cuts.remove(player.getUUID());
        nextSurvey.remove(player.getUUID());
        release(player.getUUID());
    }

    private void release(UUID owner) {
        var old = inspections.remove(owner);
        if (old != null) old.loads().close();
    }

    @Override public void close() {
        for (var inspection : inspections.values()) inspection.loads().close();
        inspections.clear();
    }

    /** Only resume the read-only quote. Installation always needs a new physical click. */
    void tick(ServerLevel level) {
        if (inspections.isEmpty()) return;
        long now = level.getGameTime();
        for (var owner : List.copyOf(inspections.keySet())) {
            var check = inspections.get(owner);
            var draft = drafts.get(owner);
            var player = level.getServer().getPlayerList().getPlayer(owner);
            if (player == null || player.level() != level
                    || !player.isAlive() || player.isSpectator() || !player.mayBuild()
                    || draft == null || !draft.complete()) {
                release(owner);
                continue;
            }
            if (check.releaseAt() != 0) {
                if (now >= check.releaseAt()) release(owner);
                continue;
            }
            var state = check.loads().state();
            if (state == RopewayLoads.State.PENDING) continue;
            if (!draft.line(check.line().id(), owner).equals(check.line())) {
                release(owner);
                continue;
            }
            if (state == RopewayLoads.State.FAILED) {
                release(owner);
                error(player, "沿线区块加载失败。材料未扣除，请稍后用拴绳再点终点。");
                continue;
            }
            inspections.put(owner, new Inspection(check.line(), check.loads(), now + 400));
            nextSurvey.remove(owner);
            survey(player, draft, false);
        }
    }

    private boolean loaded(ServerPlayer player, RopewayLine line, RopewayPath path) {
        var owner = player.getUUID();
        var current = inspections.get(owner);
        if (current != null) return current.releaseAt() != 0;
        var level = player.level();
        var chunks = RopewayLoads.surveyChunks(line, path);
        chunks.removeIf(pos -> level.getChunkSource().getChunkNow(pos.x(), pos.z()) != null);
        if (chunks.isEmpty()) return true;
        if (inspections.size() >= ACTIVE_SURVEYS || chunks.size() > 64) {
            error(player, "暂时无法加载整条线路，请稍后再试或请同伴靠近远端站台。");
            return false;
        }
        inspections.put(owner, new Inspection(line, RopewayLoads.loadSurvey(level, chunks), 0));
        hint(player, "正在检查远端区块。完成后会显示报价，材料尚未扣除。");
        return false;
    }

    boolean surveying(ServerPlayer player) {
        return drafts.containsKey(player.getUUID());
    }

    private static void error(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED), true);
    }

    private static void hint(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.AQUA), true);
    }

    void use(ServerPlayer player, BlockPos block, boolean wheel) {
        var key = player.getUUID();
        var tool = player.getMainHandItem();
        var draft = drafts.get(key);
        if (!player.mayBuild() || !service.available(player)
                || !block.closerToCenterThan(player.position(), 6) || !player.mayInteract(player.level(), block)) {
            error(player, "请在有建造权限的位置下车，关闭容器后再操作。");
            return;
        }
        if (tool.is(Items.SHEARS)) {
            if (draft != null) unhook(player, draft, block);
            else dismantle(player, block);
            return;
        }
        cuts.remove(key);
        if (tool.is(Items.MINECART)) {
            if (draft == null || draft.editing()) {
                hint(player, "新建索道时，先拿拴绳依次右击两站的錾制铜块，再用矿车点终点。");
                return;
            }
            confirm(player, draft, block);
            return;
        }
        if (!tool.is(Items.LEAD)) return;
        if (wheel) {
            if (draft != null) addWheel(player, draft, block);
            return;
        }
        if (player.isShiftKeyDown()) {
            if (draft == null) inspect(player, block);
            else if (draft.editing()) confirm(player, draft, block);
            else hint(player, "用拴绳普通右击终点看报价，拿矿车右击终点装车。");
            return;
        }
        if (!RopewaySurvey.installed(player.level(), block)) {
            error(player, "站台錾制铜块上方需要两格空气。");
            return;
        }
        var mark = new Mark(block, player.getDirection());
        if (draft == null) {
            var old = service.lineAt(block);
            if (old != null && (!old.owner().equals(key) || old.supports().contains(block))) {
                error(player, "这个位置已被索道占用，只能从自己的车站开始改线。");
                return;
            }
            draft = new RopewayConstruction(old == null ? 0 : old.id(), mark);
            drafts.put(key, draft);
            player.sendSystemMessage(Component.literal((old == null ? "开始架设索道。" : "改建索道 #" + old.id() + "，原线保留到确认。")
                    + "面朝车道，用拴绳依次点砂轮和终点錾制铜块。车位在面前 4 格。剪刀点起点可取消。"));
        } else if (service.reserved(block, draft.lineId())) {
            error(player, "这个位置已被其他索道占用。");
            return;
        } else {
            draft.station(mark);
        }
        mark(player, mark);
        if (draft.complete()) survey(player, draft, false);
        else hint(player, "起点已挂绳 · 可直接连接终点，也可以先点沿线砂轮。");
    }

    private void inspect(ServerPlayer player, BlockPos block) {
        var line = service.lineAt(block);
        if (line == null) {
            hint(player, "面向车道，用拴绳普通右击本站开始拉绳，车位在前方 4 格。");
            return;
        }
        if (line.supports().contains(block)) {
            hint(player, "这里原是索道 #" + line.id() + " 的支点，请放回砂轮。");
            return;
        }
        if (!canPreview(player)) return;
        show(player, line.path(), line);
        var other = line.button(line.start().equals(block));
        player.sendSystemMessage(Component.literal("索道 #" + line.id() + " · 对站 " + other.toShortString()
                + (line.owner().equals(player.getUUID()) ? "。拴绳点本站重新拉线，剪刀点本站查看拆除返还。" : "。空手右击站台乘车。")));
    }

    private void addWheel(ServerPlayer player, RopewayConstruction draft, BlockPos block) {
        if (service.reserved(block, draft.lineId()) || draft.startsAt(block) || draft.endsAt(block)) {
            error(player, "砂轮位置已被占用。");
            return;
        }
        var mark = new Mark(block, player.getDirection());
        if (!draft.wheel(mark)) {
            error(player, "最多 8 个砂轮。用剪刀右击已选砂轮可取下拴绳。");
            return;
        }
        mark(player, mark);
        hint(player, "已挂接 " + draft.wheelCount() + " 个砂轮 · 继续拉绳或点终点。");
        if (draft.complete()) survey(player, draft, false);
    }

    private void unhook(ServerPlayer player, RopewayConstruction draft, BlockPos block) {
        if (draft.startsAt(block) || player.isShiftKeyDown()) {
            cancel(player);
            hint(player, "已收回拴绳，原有索道和材料不变。");
        } else if (draft.unhook(block)) {
            release(player.getUUID());
            hint(player, "已取下该点的拴绳。再用拴绳点终点可重新报价。");
        } else {
            hint(player, "剪刀点已选砂轮或终点可取下拴绳。潜行使用剪刀可取消本次施工。");
        }
    }

    private static void mark(ServerPlayer player, Mark mark) {
        SoundEventPlayUtils.playUISound(player, SoundEvents.CHAIN_PLACE, .7f, 1.1f);
        marker(player, mark.dock());
    }

    private static void marker(ServerPlayer player, BlockPos point) {
        player.level().sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false, point.getX() + .5,
                point.getY() + .1, point.getZ() + .5, 12, .25, .1, .25, 0);
    }

    private static void show(ServerPlayer player, RopewayPath path, RopewayLine line) {
        for (var point : line.nodes()) marker(player, point);
        for (double s = 0; s < path.length(); s += 1.5) {
            var v = path.cable(s);
            player.level().sendParticles(player, ParticleTypes.END_ROD, true, false, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
    }

    private void confirm(ServerPlayer player, RopewayConstruction draft, BlockPos block) {
        if (!draft.canConfirm(block, player.hasInfiniteMaterials())) {
            error(player, "请先用拴绳普通右击终点查看报价，再在同一终点确认。");
            return;
        }
        survey(player, draft, true);
    }

    private boolean canPreview(ServerPlayer player) {
        long tick = player.level().getGameTime();
        if (tick < nextSurvey.getOrDefault(player.getUUID(), 0L)) {
            hint(player, "请稍候再检查线路。");
            return false;
        }
        nextSurvey.put(player.getUUID(), tick + 5);
        return true;
    }

    private void survey(ServerPlayer player, RopewayConstruction draft, boolean commit) {
        UUID owner = player.getUUID();
        var line = draft.line(network.next(), owner);
        var current = inspections.get(owner);
        if (current != null && !current.line().equals(line)) release(owner);
        int id = line.id();
        var old = network.get(id);
        if (draft.editing() && (old == null || !owner.equals(old.line().owner()))) {
            error(player, "原线路不存在或不属于你。");
            return;
        }
        if (old == null && (id == Integer.MAX_VALUE || network.all().size() >= RopewayNetwork.LIMIT ||
                network.all().stream().filter(entry -> owner.equals(entry.line().owner())).count() >= OWNER_LIMIT)) {
            error(player, "已达建线数量上限，每人 8 条，全图 64 条。");
            return;
        }
        for (var anchor : line.checkpoints()) {
            if (service.reserved(anchor, id)) {
                error(player, "车站或砂轮已被其他线路使用。位置 " + anchor.toShortString());
                return;
            }
        }
        String problem = line.anchorError();
        if (problem != null) {
            error(player, problem);
            return;
        }
        if (commit && service.busy(id)) {
            error(player, "车辆正在运行或有人在车内，请等候停稳。");
            return;
        }
        if (!commit && !canPreview(player)) return;
        var path = line.path();
        if (!loaded(player, line, path)) {
            draft.invalidateQuote();
            return;
        }
        var cost = RopewayMaterials.plan(player, old, line);
        String shortage = cost.shortage(player);
        if (commit && shortage != null) {
            error(player, shortage);
            return;
        }
        if (!commit) {
            show(player, path, line);
            player.sendSystemMessage(Component.literal("沿索约 " + Math.round(path.length()) + " 格。 " + cost.summary()));
        }
        problem = RopewaySurvey.check(player.level(), player, line, path, service.except(id), service.protectedExits(id));
        if (problem != null) {
            draft.invalidateQuote();
            release(owner);
            error(player, problem);
            return;
        }
        if (!commit) {
            draft.quoted(player.hasInfiniteMaterials());
            player.sendSystemMessage(Component.literal("线路净空检查通过。" + (draft.editing()
                    ? "潜行并用拴绳右击终点确认改线。" : "用矿车右击终点装车。")).withStyle(ChatFormatting.GREEN));
            if (shortage != null) player.sendSystemMessage(Component.literal(shortage).withStyle(ChatFormatting.GOLD));
            return;
        }
        cost.settle(player);
        service.replace(id, cost.result(), path);
        cancel(player);
        SoundEventPlayUtils.playUISound(player, SoundEvents.ANVIL_USE, .55f, 1.25f);
        player.sendSystemMessage(Component.literal("索道 #" + id + " 已通车。吊厢停在起点，空手右击铜块叫车或上车。 " + cost.summary()));
    }

    private void dismantle(ServerPlayer player, BlockPos block) {
        UUID owner = player.getUUID();
        var line = service.lineAt(block);
        if (line == null || !owner.equals(line.owner()) || line.supports().contains(block)) {
            error(player, "只能在自己的索道车站拆线。");
            return;
        }
        int id = line.id();
        var cost = RopewayMaterials.plan(player, network.get(id), null);
        long tick = player.level().getGameTime();
        if (!player.isShiftKeyDown()) {
            cuts.put(owner, new Cut(line, block.immutable(), tick + 200));
            player.sendSystemMessage(Component.literal("拆除 #" + id + " 的缆绳和车厢，保留铜块与砂轮。 " + cost.summary()
                    + "。10 秒内潜行并用剪刀右击本站确认。").withStyle(ChatFormatting.GOLD));
            return;
        }
        var cut = cuts.remove(owner);
        if (cut == null || !cut.matches(line, block, tick)) {
            error(player, "请先松开潜行，用剪刀右击本站查看拆除返还。");
            return;
        }
        if (service.busy(id)) {
            error(player, "车辆正在运行或有人在车内，暂时无法拆除。");
            return;
        }
        service.replace(id, null, null);
        cost.settle(player);
        SoundEventPlayUtils.playUISound(player, SoundEvents.CHAIN_BREAK, .7f, 1f);
        player.sendSystemMessage(Component.literal("索道 #" + id + " 已拆除。 " + cost.summary()));
    }
}
