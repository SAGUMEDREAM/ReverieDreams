package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.List;
import java.util.Map;

/** Shared building classifications without initializing terrain materials or Minecraft registries. */
final class TenguSettlementCatalog {
    private TenguSettlementCatalog() {}
    static final Map<TenguSettlementPlan.Role, List<String>> TEMPLATES = Map.of(
            TenguSettlementPlan.Role.FIXED, List.of("tengu_gate", "tengu_hall"),
            TenguSettlementPlan.Role.PUBLIC, List.of("tengu_office", "tengu_press", "tengu_guardhouse", "tengu_watchtower", "tengu_tavern", "tengu_sutra", "tengu_dojo", "tengu_smithy", "tengu_stage", "tengu_brewery", "tengu_studio", "tengu_observatory", "tengu_cedar", "tengu_iizuna", "tengu_bath", "tengu_drum"),
            TenguSettlementPlan.Role.HOME, List.of("tengu_house_a", "tengu_house_b", "tengu_house_c", "tengu_house_d", "tengu_house_e", "tengu_row_a", "tengu_row_b", "tengu_house_f", "tengu_house_g"),
            TenguSettlementPlan.Role.CLIFF, List.of("tengu_cliff_a", "tengu_cliff_b", "tengu_cliff_c", "tengu_teahouse"),
            TenguSettlementPlan.Role.SHOP, List.of("tengu_paper_a", "tengu_paper_b", "tengu_store_a", "tengu_store_b", "tengu_papermill", "tengu_kura"),
            TenguSettlementPlan.Role.LANDING, List.of("tengu_landing_a", "tengu_landing_b", "tengu_terrace"),
            TenguSettlementPlan.Role.YARD, List.of("tengu_board", "tengu_well", "tengu_hokora", "tengu_woodpile", "tengu_newsrack", "tengu_shogi", "tengu_roost", "tengu_stall_a", "tengu_stall_b", "tengu_maple", "tengu_pond", "tengu_garden"),
            TenguSettlementPlan.Role.PART, List.of("tengu_lantern", "tengu_walkway", "tengu_bridge", "tengu_stockade"));
}
