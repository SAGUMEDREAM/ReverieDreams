package cc.thonly.reverie_dreams.loot;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.world.gensokyo.adventure.ScarletAdventure;
import cc.thonly.reverie_dreams.util.item.CoinValues;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EconomyLootGameTest {
    @GameTest(setupTicks = 1, maxTicks = 80)
    public void actualDeathsPayOneTierAndBoundMaterialsAndRespectMobLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        boolean original = level.getGameRules().get(GameRules.MOB_DROPS);
        var player = helper.makeMockServerPlayerInLevel();
        var position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        var area = new AABB(position, position).inflate(4);
        player.snapTo(position.add(2, 0, 0));
        try {
            level.getGameRules().set(GameRules.MOB_DROPS, true, level.getServer());
            for (var type : java.util.List.of(EntityType.ZOMBIE, RDEntityTypes.GOBLIN.get(),
                    RDEntityTypes.RABBIT_UNIT.get(), RDEntityTypes.ONI.get(),
                    RDEntityTypes.HAIRBALL.get(), RDEntityTypes.UFO.get(),
                    RDEntityTypes.YOUSEI.get(), RDEntityTypes.ICE_FAIRY.get(), RDEntityTypes.ICE_ELEMENTAL.get())) {
                long copper = 0;
                int samples = 96;
                for (int n = 0; n < samples; n++) {
                    var mob = type.create(level, EntitySpawnReason.COMMAND);
                    mob.setNoAi(true); mob.snapTo(position); level.addFreshEntity(mob);
                    if (mob instanceof BaseNPCLikeEntity npc) {
                        npc.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 23));
                        npc.getInventory().setMainHand(new ItemStack(Items.DIAMOND_SWORD));
                    }
                    var tier = CoinDrops.tier(mob);
                    if (type == RDEntityTypes.RABBIT_UNIT.get())
                        helper.assertTrue(tier == CoinLootTier.ELITE, "rabbit units use the elite tier before the broad Yousei marker");
                    if (type == RDEntityTypes.ICE_FAIRY.get())
                        helper.assertTrue(tier == CoinLootTier.FAIRY, "ice fairies use the fairy tier even without a Yousei marker");
                    mob.hurtServer(level, level.damageSources().playerAttack(player), 10000);
                    helper.assertTrue(mob.isDeadOrDying(), "fixture must complete a real death: " + type);
                    var drops = level.getEntitiesOfClass(ItemEntity.class, area);
                    int value = 0, leather = 0, power = 0, point = 0, powder = 0;
                    for (var drop : drops) {
                        var stack = drop.getItem();
                        helper.assertFalse(stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_SWORD),
                                "authored death loot must not leak NPC inventory or permanent equipment");
                        value += value(stack);
                        if (stack.is(Items.LEATHER)) leather += stack.getCount();
                        if (stack.is(Items.GUNPOWDER)) powder += stack.getCount();
                        if (stack.is(RDItems.POWER.asItem())) power += stack.getCount();
                        if (stack.is(RDItems.POINT.asItem())) point += stack.getCount();
                        drop.discard();
                    }
                    helper.assertTrue(value <= tier.maximum, "no second currency pool: " + type + " paid " + value);
                    if (type == RDEntityTypes.RABBIT_UNIT.get()) helper.assertTrue(leather <= 2, "rabbit leather is bounded");
                    if (type == RDEntityTypes.HAIRBALL.get()) helper.assertTrue(leather <= 1, "hairball leather is bounded");
                    if (type == RDEntityTypes.UFO.get())
                        helper.assertTrue(powder >= 1 && powder <= 3 && power + point >= 2 && power + point <= 5
                                        && (power == 0 || point == 0), "UFO gets one themed power/point roll without a supplement");
                    if (type == RDEntityTypes.YOUSEI.get())
                        helper.assertTrue(power + point >= 1 && power + point <= 2 && (power == 0 || point == 0),
                                "fairy gets exactly its authored power/point roll");
                    if (type == RDEntityTypes.ICE_FAIRY.get())
                        helper.assertTrue(point == 0 && power <= 3, "ice fairy gets no extra generic points");
                    copper += value;
                    mob.discard();
                }
                var probe = type.create(level, EntitySpawnReason.COMMAND);
                var tier = CoinDrops.tier(probe); probe.discard();
                double expected = tier.chance / 100.0 * (tier.minimum + tier.maximum) / 2.0;
                helper.assertTrue(Math.abs(copper / (double) samples - expected) < Math.max(.7, expected * .45),
                        "actual death income tracks its single tier: " + type + " total=" + copper);
                System.out.println("ECONOMY_LOOT_SAMPLE " + BuiltInRegistries.ENTITY_TYPE.getKey(type)
                        + " kills=" + samples + " copper=" + copper + " expectedPerKill=" + expected);
            }
            var friendly = RDEntityTypes.GOBLIN.get().create(level, EntitySpawnReason.COMMAND);
            friendly.addTag(ScarletAdventure.FRIENDLY);
            friendly.snapTo(position); level.addFreshEntity(friendly);
            friendly.hurtServer(level, level.damageSources().playerAttack(player), 10000);
            helper.assertTrue(friendly.isDeadOrDying(), "friendly fixture actually dies"); friendly.discard();
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "friendly goblins still suppress rewards");
            var pet = RDEntityTypes.GOBLIN.get().create(level, EntitySpawnReason.COMMAND);
            pet.tame(player); pet.snapTo(position); level.addFreshEntity(pet);
            pet.hurtServer(level, level.damageSources().playerAttack(player), 10000);
            helper.assertTrue(pet.isDeadOrDying(), "tamed fixture actually dies"); pet.discard();
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "tamed NPC still supplies no authored rewards");
            var attacker = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
            var victim = RDEntityTypes.GOBLIN.get().create(level, EntitySpawnReason.COMMAND);
            victim.snapTo(position); level.addFreshEntity(victim);
            victim.hurtServer(level, level.damageSources().mobAttack(attacker), 10000);
            helper.assertTrue(victim.isDeadOrDying(), "nonplayer fixture actually dies"); victim.discard(); attacker.discard();
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, area)) {
                helper.assertTrue(value(drop.getItem()) == 0, "wild authored-loot branch still rejects nonplayer coin payouts");
                drop.discard();
            }
            level.getGameRules().set(GameRules.MOB_DROPS, false, level.getServer());
            for (var type : java.util.List.of(EntityType.ZOMBIE, EntityType.STRAY, RDEntityTypes.GOBLIN.get())) {
                for (int n = 0; n < 16; n++) {
                    Mob mob = type.create(level, EntitySpawnReason.COMMAND);
                    mob.setNoAi(true); mob.snapTo(position); level.addFreshEntity(mob);
                    mob.hurtServer(level, level.damageSources().playerAttack(player), 10000); mob.discard();
                }
            }
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                    "disabled mob loot suppresses coins and supplemental point/power/scales/seeds");
            helper.succeed();
        } finally {
            level.getGameRules().set(GameRules.MOB_DROPS, original, level.getServer());
        }
    }

    private static int value(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return CoinValues.denomination(id.getNamespace(), id.getPath()) * stack.getCount();
    }
}
