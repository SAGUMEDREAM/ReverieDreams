package cc.thonly.reverie_dreams.client.registry;

import cc.thonly.reverie_dreams.client.renderer.entity.ArenaOpponentRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.BaguaFurnaceRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.BaseNPCLikeEntityRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.CuisineAquaticRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.CursedDecoyRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.DanmakuFamiliarRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.DanmakuLaserRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.DanmakuLikeRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.DreamCocoonRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.EmptyRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.ForestYoukaiRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.GapPortalRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.GensokyoFairyRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.HairballRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.HeavenDwellerRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.HeavenFaunaRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.HumanEntityRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.IceFairyLikeEntityRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.KappaRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.LunarLanderRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.LunarianRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.MagicBroomRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.MushroomMonsterRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.NPCFishingHookRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.NetherSpiritRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.OldCapitalResidentRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.OniRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.OreEspRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.RabbitUnitRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.ResidentRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.RopewayCabinRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.ScarecrowRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.TenguRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.ThrownGungnirRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.ThrownNueTridentRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.UfoRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.VillagerSellerRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.WashiKiteRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.WheelchairRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.WildPigRenderer;
import cc.thonly.reverie_dreams.client.renderer.entity.YoukaiRabbitRenderer;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.aquatic.AquaticSpecies;
import cc.thonly.reverie_dreams.registry.content.entity.RDAquaticEntities;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleRedirectEntity;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.world.entity.EntityType;

public class RDEntityRenderers {
    public static void initialize() {
        EntityRendererRegistry.register(RDEntityTypes.NIGHTMARE_GUARDIAN, SkeletonRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.GENSOKYO_NPC, ResidentRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.NPC_PROTOTYPE_TARGET, ArenaOpponentRenderer::new);
        // EmptyRenderer
        for (NPCRoleType npcRole : BuiltInRegistryProviders.NPC_ROLE_TYPE) {
            RegistrySupplier<EntityType<NPCSimpleRedirectEntity>> entityType = npcRole.getEntityType();
            EntityRendererRegistry.register(entityType, EmptyRenderer::new);
        }
        // Projectile
        // NueTrident / Gungnir 使用独立的投掷物实体类型，不覆盖原版三叉戟。
        EntityRendererRegistry.register(RDEntityTypes.THROWN_NUE_TRIDENT, ThrownNueTridentRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_GUNGNIR, ThrownGungnirRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.DANMAKU, DanmakuLikeRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.KNIFE, DanmakuLikeRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.DANMAKU_FAMILIAR, DanmakuFamiliarRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.DANMAKU_LASER, DanmakuLaserRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WASHI_KITE, WashiKiteRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.FISHING_BOBBER, NPCFishingHookRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_CUISINE_ITEM, ThrownItemRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_EXORCISM_PAPER, ThrownItemRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_SEALING_OFUDA, ThrownItemRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.BAGUA_FIREBALL, ThrownItemRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_ICE_BLOCK, ThrownItemRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.THROWN_ICE_SNOWBALL, ThrownItemRenderer::new);

        // LivingEntity
        EntityRendererRegistry.register(RDEntityTypes.YOUKAI_CAT, ForestYoukaiRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.YOUKAI_TANUKI, ForestYoukaiRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.YOUKAI_FOX, ForestYoukaiRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WILD_PIG, WildPigRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WAGYU, CowRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.KILLER_BEE, BeeRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.BAGUA_FURNACE, BaguaFurnaceRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.HAIRBALL, HairballRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.UFO, UfoRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.SCARECROW, ScarecrowRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.MUSHROOM_MONSTER, MushroomMonsterRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.FUMO_SELLER_VILLAGER, VillagerSellerRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.TAVERN_VILLAGER, VillagerSellerRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.YOUKAI_RABBIT, YoukaiRabbitRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.LEGACY_MOON_RABBIT, YoukaiRabbitRenderer::new);

        for (var species : AquaticSpecies.values()) {
            EntityRendererRegistry.register(RDAquaticEntities.type(species),
                    context -> new CuisineAquaticRenderer<>(context, species));
        }

        // Misc
        EntityRendererRegistry.register(RDEntityTypes.ORE_ESP, OreEspRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.GAP_PORTAL, GapPortalRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.DREAM_COCOON, DreamCocoonRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.CURSED_DECOY, CursedDecoyRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.LUNAR_LANDER,
                LunarLanderRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.ROPEWAY_CABIN, RopewayCabinRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.MAGIC_BROOM, MagicBroomRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WHEEL_CHAIR, WheelchairRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.SEAT, EmptyRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.CUSHION_SEAT, EmptyRenderer::new);

        // NPCLike
        EntityRendererProvider<BaseNPCLikeEntity> slimNPCLikeRendererProvider = context -> new BaseNPCLikeEntityRenderer<>(context, true);
        EntityRendererProvider<BaseNPCLikeEntity> wideNPCLikeRendererProvider = context -> new BaseNPCLikeEntityRenderer<>(context, false);
        EntityRendererRegistry.register(RDEntityTypes.NPC_SIMPLE_ENTITY, slimNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.HUMAN, HumanEntityRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.MOONBOW_MERCHANT, HumanEntityRenderer::new);
        // EntityRendererRegistry.register(RDEntityTypes.GHOST, slimNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.GARDEN_WISP, NetherSpiritRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.RETURNING_BUTTERFLY, NetherSpiritRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.FERRY_SPIRIT, NetherSpiritRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.GRAVE_LANTERN, NetherSpiritRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.YOUSEI, GensokyoFairyRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.MAID_YOUSEI, GensokyoFairyRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.SUNFLOWER_YOUSEI, GensokyoFairyRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.ICE_FAIRY, IceFairyLikeEntityRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.GOBLIN, wideNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.RABBIT_UNIT, RabbitUnitRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.LUNAR_RABBIT, RabbitUnitRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.KAPPA, KappaRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.HEAVEN_DWELLER, HeavenDwellerRenderer::new);
        RDEntityTypes.HEAVEN_FAUNA.forEach((species, type) -> EntityRendererRegistry.register(type,
                context -> new HeavenFaunaRenderer<>(context, species)));
        EntityRendererRegistry.register(RDEntityTypes.LUNARIAN, LunarianRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WATER_ELEMENTAL, wideNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.FIRE_ELEMENTAL, wideNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.ICE_ELEMENTAL, wideNPCLikeRendererProvider);
        EntityRendererRegistry.register(RDEntityTypes.ONI, OniRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.OLD_CAPITAL_RESIDENT, OldCapitalResidentRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.WHITE_WOLF_TENGU, TenguRenderer::new);
        EntityRendererRegistry.register(RDEntityTypes.CROW_TENGU, TenguRenderer::new);
    }
}
