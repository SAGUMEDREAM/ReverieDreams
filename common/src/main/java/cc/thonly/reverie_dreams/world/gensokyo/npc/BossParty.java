package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Short-lived invitations. A party reserves no arena until its leader confirms the roster. */
final class BossParty {
    static final int LIMIT = 4;
    private static final int RANGE = 12;
    private final MinecraftServer server;
    private final ResidentArena arena;
    private final Map<UUID, Invitation> parties = new HashMap<>();

    private record Invitation(UUID token, UUID leader, BossRoster.Entry role, BossPlan.Difficulty difficulty,
                              GlobalPos origin, int expires, Set<UUID> invited, LinkedHashSet<UUID> members) {}

    BossParty(MinecraftServer server, ResidentArena arena) {
        this.server = server;
        this.arena = arena;
    }

    private ServerPlayer online(UUID id) {
        return server.getPlayerList().getPlayer(id);
    }

    boolean waiting(UUID id) {
        return parties.values().stream().anyMatch(p -> p.members.contains(id));
    }

    private boolean nearby(ServerPlayer player, Invitation party) {
        return player != null && player.isAlive() && !player.hasDisconnected() && !player.isSpectator()
                && player.level().dimension().equals(party.origin.dimension())
                && player.blockPosition().closerThan(party.origin.pos(), RANGE)
                && BossPlan.Difficulty.fromWorld(player.level().getDifficulty()) == party.difficulty;
    }

    void invite(ServerPlayer leader, BossRoster.Entry role) {
        if (arena.busy(leader) || leader.isSpectator()) {
            leader.sendSystemMessage(message("party.busy"));
            return;
        }
        var level = leader.level();
        var party = new Invitation(UUID.randomUUID(), leader.getUUID(), role,
                BossPlan.Difficulty.fromWorld(level.getDifficulty()), GlobalPos.of(level.dimension(), leader.blockPosition()),
                server.getTickCount() + 1200, new HashSet<>(), new LinkedHashSet<>());
        party.members.add(party.leader);
        for (var other : level.players()) {
            if (other == leader || !nearby(other, party) || arena.busy(other)) {
                continue;
            }
            party.invited.add(other.getUUID());
            other.sendSystemMessage(message("party.invite",
                            leader.getGameProfile().name(), role.name(), party.difficulty.id)
                    .append(ChallengeText.command(message("party.join"), "stage party join " + party.token)));
        }
        if (party.invited.isEmpty()) {
            leader.sendSystemMessage(message("party.none"));
            return;
        }
        parties.put(party.token, party);
        roster(party);
    }

    int respond(ServerPlayer player, UUID token, boolean start) {
        var party = parties.get(token);
        if (party == null || server.getTickCount() >= party.expires || !nearby(player, party)
                || !nearby(online(party.leader), party)) {
            return fail(player, message("party.expired"));
        }
        if (!start) {
            if (!party.invited.contains(player.getUUID()) || arena.busy(player) || party.members.size() >= LIMIT) {
                return fail(player, message("party.denied"));
            }
            party.members.add(player.getUUID());
            roster(party);
            return 1;
        }
        if (!party.leader.equals(player.getUUID())) {
            return fail(player, message("party.leader"));
        }
        if (party.members.size() < 2) {
            return fail(player, message("party.wait"));
        }
        var members = party.members.stream().map(this::online).toList();
        if (members.stream().anyMatch(p -> !nearby(p, party))) {
            cancel(party, message("party.changed"));
            return 0;
        }
        parties.remove(token);
        if (arena.startParty(members, party.role, party.difficulty)) {
            return 1;
        }
        cancel(party, message("party.unavailable"));
        return 0;
    }

    private static int fail(ServerPlayer player, Component reason) {
        player.sendSystemMessage(reason);
        return 0;
    }

    private void roster(Invitation party) {
        String names = party.members.stream().map(this::online).filter(Objects::nonNull)
                .map(p -> p.getGameProfile().name()).collect(Collectors.joining("、"));
        for (var id : party.members) {
            var player = online(id);
            if (player == null) {
                continue;
            }
            var text = Component.empty().append(party.role.name()).append(" · " + party.difficulty.id + "  "
                    + party.members.size() + "/" + LIMIT + "  " + names);
            boolean leader = id.equals(party.leader);
            if (leader && party.members.size() >= 2) {
                text.append(ChallengeText.command(message("party.start"), "stage party start " + party.token));
            }
            var leave = leader ? message("party.disband") : message("party.leave");
            player.sendSystemMessage(text.append(ChallengeText.command(leave, "stage party leave " + party.token)));
        }
    }

    private void cancel(Invitation party, Component reason) {
        parties.remove(party.token);
        for (var id : party.members) {
            var member = online(id);
            if (member != null) {
                member.sendSystemMessage(reason);
            }
        }
    }

    boolean leave(UUID id, UUID token) {
        for (var party : List.copyOf(parties.values())) {
            if (token != null && !token.equals(party.token) || !party.members.contains(id)) {
                continue;
            }
            if (party.leader.equals(id)) {
                cancel(party, message("party.disbanded"));
            } else {
                party.members.remove(id);
                var member = online(id);
                if (member != null) {
                    member.sendSystemMessage(message("party.left"));
                }
                roster(party);
            }
            return true;
        }
        return false;
    }

    void tick() {
        if (server.getTickCount() % 20 != 0) return;
        for (var party : List.copyOf(parties.values())) {
            if (server.getTickCount() >= party.expires || !nearby(online(party.leader), party)) {
                cancel(party, message("party.ended"));
                continue;
            }
            for (var id : List.copyOf(party.members)) {
                if (!nearby(online(id), party)) {
                    leave(id, party.token);
                }
            }
        }
    }
}
