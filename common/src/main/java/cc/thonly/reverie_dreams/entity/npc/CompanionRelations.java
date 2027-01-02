package cc.thonly.reverie_dreams.entity.npc;

import cc.thonly.reverie_dreams.data.npc.RoleType;
import cc.thonly.reverie_dreams.entity.ai.YoukaiRelations;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Explicit social affiliations; unmapped/addon roles never silently become human or yokai. */
public final class CompanionRelations {
    private CompanionRelations() {}

    public static Faction faction(RoleType role) {
        if (matches(role, NPCRoleTypes.REIMU, NPCRoleTypes.MARISA, NPCRoleTypes.SAKUYA)) return Faction.HUMAN;
        if (matches(role, NPCRoleTypes.CIRNO, NPCRoleTypes.DAIYOUSEI, NPCRoleTypes.SUNNY, NPCRoleTypes.LUNAR, NPCRoleTypes.STAR)) return Faction.FAIRY;
        if (matches(role, NPCRoleTypes.RUMIA, NPCRoleTypes.REMILIA, NPCRoleTypes.FLANDRE)) return Faction.YOKAI;
        if (matches(role, NPCRoleTypes.YASAKA_KANAKO, NPCRoleTypes.MORIYA_SUWAKO)) return Faction.DEITY;
        if (matches(role, NPCRoleTypes.SUIKA, NPCRoleTypes.HOSHIGUMA_YUGI)) return Faction.ONI;
        if (matches(role, NPCRoleTypes.KAKU_SEIGA, NPCRoleTypes.TOYOSATOMIMI_NO_MIKO)) return Faction.IMMORTAL;
        if (matches(role, NPCRoleTypes.TENSHI)) return Faction.CELESTIAL;
        if (matches(role, NPCRoleTypes.WATATSUKI_TOYOHIME, NPCRoleTypes.WATATSUKI_YORIHIME)) return Faction.LUNARIAN;
        if (matches(role, NPCRoleTypes.REISEN, NPCRoleTypes.ERIN)) return Faction.HOUSE_OF_ETERNITY;
        return null;
    }

    private static boolean matches(RoleType role, RoleType... candidates) {
        return role != null && List.of(candidates).stream().anyMatch(candidate -> candidate.isIdentify(role));
    }

    public static void fed(ServerPlayer player, NPCSimpleEntity npc) {
        if (player.hasInfiniteMaterials() || !npc.isOwnedBy(player)) return;
        long day = Math.floorDiv(player.level().getOverworldClockTime(), 24000L);
        if (YoukaiRelations.reputation(player).acceptCompanionFeeding(day, faction(npc.getRoleType()))) {
            npc.getFavorabilityContainer().add(player.getUUID(), npc.getRandom().nextInt(1, 8));
            YoukaiRelations.invalidatePeacePlayers();
        }
    }
}
