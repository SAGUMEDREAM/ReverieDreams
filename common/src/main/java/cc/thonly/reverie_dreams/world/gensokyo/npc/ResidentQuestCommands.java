package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.Map;

public final class ResidentQuestCommands {
    private ResidentQuestCommands() {}
    public static LiteralArgumentBuilder<CommandSourceStack> playerCommand() {
        return Commands.literal("resident")
                .then(Commands.literal("journal").executes(context -> {
                    SettlementDialog.openJournal(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("team")
                        .then(Commands.literal("join").then(Commands.argument("team", UuidArgument.uuid()).executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            return result(context.getSource(), ResidentPrototype.get(player.level().getServer()).sharedTasks().joinTeam(player, UuidArgument.getUuid(context, "team")), "已加入准备中的队伍。", "队伍已开始、已满或你已有队伍。");
                        })))
                        .then(Commands.literal("start").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            return result(context.getSource(), ResidentPrototype.get(player.level().getServer()).sharedTasks().startTeam(player), "队伍名单已固定，开始共享任务。", "只有准备中的队长可以开始任务。");
                        }))
                        .then(Commands.literal("retry").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            return result(context.getSource(), ResidentPrototype.get(player.level().getServer()).sharedTasks().retryTeam(player), "已重新开始队伍尝试，当前计数和贡献已清除。", "只有队长可以重试尚未领取奖励的失败场次。");
                        }))
                        .then(Commands.literal("leave").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            return result(context.getSource(), ResidentPrototype.get(player.level().getServer()).sharedTasks().leaveTeam(player), "已离队；本场进度和未领取资格不会带到新队伍。", "你当前没有队伍。");
                        }))
                        .then(Commands.literal("status").executes(context -> {
                            var player = context.getSource().getPlayerOrException(); var round = ResidentPrototype.get(player.level().getServer()).sharedTasks().team(player.getUUID());
                            context.getSource().sendSuccess(() -> Component.literal(round == null ? "当前没有队伍。" : "队伍 " + round.id() + " · " + (round.started() ? "进行中" : "准备中") + " · 有效贡献 " + round.members().get(player.getUUID())), false); return 1;
                        })))
                .then(Commands.literal("claim").then(Commands.argument("round", UuidArgument.uuid()).executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    return result(context.getSource(), ResidentPrototype.get(player.level().getServer()).sharedTasks().claim(player, UuidArgument.getUuid(context, "round")), "个人奖励已结算。", "尚未达到本场贡献/完成条件，或已领取。");
                })));
    }
    static LiteralArgumentBuilder<CommandSourceStack> authorCommand() {
        return Commands.literal("tasks")
                .then(Commands.literal("inspect").executes(context -> {
                    var player = context.getSource().getPlayerOrException(); var profile = ResidentPrototype.get(player.level().getServer()).questBook().load(player);
                    if (profile == null) return result(context.getSource(), false, "", "档案无法读取，保留原文件。");
                    context.getSource().sendSuccess(() -> Component.literal("活动任务 " + profile.active().size() + " · 完成摘要 " + profile.completed().size() + " · 剧情事实 " + profile.journal().facts().size() + " · 待结算 " + profile.pending().isPresent()), false);
                    profile.active().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> context.getSource().sendSuccess(() -> Component.literal(entry.getKey() + " " + entry.getValue()), false)); return 1;
                }))
                .then(Commands.literal("why").then(Commands.argument("quest", IdentifierArgument.id()).executes(context -> {
                    var player = context.getSource().getPlayerOrException(); var id = IdentifierArgument.getId(context, "quest");
                    var book = ResidentPrototype.get(player.level().getServer()).questBook();
                    context.getSource().sendSuccess(() -> Component.literal(book.explain(player, id)), false); return 1;
                })))
                .then(Commands.literal("migrate").then(Commands.argument("quest", IdentifierArgument.id()).executes(context -> {
                    var player = context.getSource().getPlayerOrException(); var id = IdentifierArgument.getId(context, "quest");
                    var runtime = ResidentPrototype.get(player.level().getServer()); boolean changed = runtime.questBook().migrate(player, id);
                    if (changed) runtime.resetAttempt(player, id);
                    return result(context.getSource(), changed, "已按当前定义新建尝试，旧尝试计数已清除；事实和完成摘要保留。", "无法迁移：任务不存在、未接取或正在结算。");
                })))
                .then(Commands.literal("validate").executes(context -> {
                    try { ResidentContentValidator.validate(ResidentDefinition.roles(), ResidentDefinition.allQuests()); }
                    catch (RuntimeException error) { context.getSource().sendFailure(Component.literal(error.getMessage())); return 0; }
                    context.getSource().sendSuccess(() -> Component.literal("当前 NPC 快照引用、必需前置依赖、对白可达性与共享定义通过校验。"), false); return 1;
                }))
                .then(Commands.literal("reload").executes(context -> {
                    try { ResidentDefinition.reload(context.getSource().getServer().getResourceManager()); }
                    catch (RuntimeException error) { context.getSource().sendFailure(Component.literal("NPC 更新失败，仍使用上一份有效快照：" + error.getMessage())); return 0; }
                    context.getSource().sendSuccess(() -> Component.literal("NPC 定义已更新。阶段版本不兼容的尝试暂停，需明确迁移或放弃。"), false); return 1;
                }))
                .then(Commands.literal("templates").executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal("内置模板：prototype（观测/挑战）、prototype_guide + prototype_recorder（跨角色交付）、prototype_story_host（剧情/多阶段/可选奖励/机关/共享任务）。源内容由 Fabric provider 生成。"), false); return 1;
                }));
    }
    private static int result(CommandSourceStack source, boolean success, String yes, String no) {
        if (success) source.sendSuccess(() -> Component.literal(yes), false); else source.sendFailure(Component.literal(no)); return success ? 1 : 0;
    }
}
