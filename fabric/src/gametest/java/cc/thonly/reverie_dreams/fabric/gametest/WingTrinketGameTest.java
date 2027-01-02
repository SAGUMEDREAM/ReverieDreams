package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.api.entity.PlayerEntityDataModifier;
import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.data.accessory.AccessoryCombat;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuDamageSource;
import cc.thonly.reverie_dreams.item.beverage.BeverageConsumeContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import cc.thonly.reverie_dreams.item.WingType;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import cc.thonly.reverie_dreams.api.player.Spirit;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketDropRule;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class WingTrinketGameTest {
    @GameTest
    public void passiveBonusesAndRemoval(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var inv = TrinketsApi.getAttachment(player);
        var horns = inv.getSlotAccess(Adornment.Slot.HORNS.path, 0);
        var tail = inv.getSlotAccess(Adornment.Slot.TAILS.path, 0);
        var wings = inv.getSlotAccess(WingAccessory.SLOT, 0);
        for (var piece : Adornment.ALL) {
            var slot = inv.getSlotAccess(piece.slot.path, 0);
            test.assertTrue(slot.canApplyEffects() && TrinketSlotUtils.mayPlace(slot, piece.item.createStack()),
                    "missing active slot for " + piece);
        }
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double sneak = player.getAttributeValue(Attributes.SNEAKING_SPEED);
        double jump = player.getAttributeValue(Attributes.JUMP_STRENGTH);
        double safe = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        float hp = player.getMaxHealth();
        horns.set(Adornment.STAR.item.createStack());
        tail.set(Adornment.CAT.item.createStack());
        wings.set(WingAccessory.CROW_TENGU.item().createStack());
        AccessoryEffects.tickPlayer(player);
        AccessoryEffects.tickPlayer(player);
        test.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == damage + 1, "star does not stack");
        test.assertTrue(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= .1, "star stance");
        test.assertTrue(Math.abs(player.getAttributeValue(Attributes.SNEAKING_SPEED) - 1.1 * sneak) < 1e-5, "cat sneak");
        test.assertTrue(Math.abs(player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) - .6) < 1e-5, "cat fall");
        test.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - 1.06 * speed) < 1e-5, "crow speed");
        test.assertTrue(Math.abs(AccessoryCombat.dash(player, new Vec3(1, 0, 0)).length() - 1.1) < 1e-5, "crow dash");
        wings.set(ItemStack.EMPTY);
        horns.set(Adornment.KNOTTED.item.createStack());
        tail.set(Adornment.RABBIT.item.createStack());
        AccessoryEffects.tickPlayer(player);
        test.assertTrue(player.getMaxHealth() == hp + 2 && player.getAttributeValue(Attributes.ATTACK_DAMAGE) == damage, "horn swap");
        test.assertTrue(player.getAttributeValue(Attributes.JUMP_STRENGTH) > jump && player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == safe + 2, "rabbit");
        var drink = new BeverageConsumeContext();
        drink.addTipsy(1, 400);
        drink.applyTo(test.getLevel(), player);
        test.assertTrue(player.hasEffect(MobEffects.STRENGTH), "drink");
        player.removeEffect(MobEffects.STRENGTH);
        AccessoryEffects.drink(player);
        test.assertTrue(!player.hasEffect(MobEffects.STRENGTH), "drink cooldown");
        player.setHealth(hp + 2);
        horns.set(Adornment.JADE_HORNS.item.createStack());
        tail.set(Adornment.FOX.item.createStack());
        AccessoryEffects.tickPlayer(player);
        test.assertTrue(player.getHealth() == hp && player.getMaxHealth() == hp, "health clamp");
        test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == 2 && player.getAttributeValue(Attributes.OXYGEN_BONUS) == .5, "dragon horns");
        test.assertTrue(player.getAttributeValue(Attributes.LUCK) == 1 && player.getAttributeValue(Attributes.JUMP_STRENGTH) == jump, "fox");
        horns.set(ItemStack.EMPTY);
        tail.set(Adornment.HORSE.item.createStack());
        player.setSprinting(true);
        double sprint = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int i = 0; i < 59; i++) AccessoryEffects.tickPlayer(player);
        test.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == sprint, "no early sprint");
        AccessoryEffects.tickPlayer(player);
        test.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - 1.1 * sprint) < 1e-5, "horse speed");
        player.setSprinting(false);
        AccessoryEffects.tickPlayer(player);
        test.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "horse stops");
        test.succeed();
    }

    @GameTest
    public void wingTriggers(GameTestHelper test) {
        var level = test.getLevel();
        var p = test.makeMockServerPlayerInLevel();
        var wings = TrinketsApi.getAttachment(p).getSlotAccess(WingAccessory.SLOT, 0);
        var mob = test.spawn(EntityType.HUSK, 1, 1, 1);
        p.setPos(mob.position().add(1, 0, 0));
        var source = new DanmakuDamageSource(p.registryAccess(), DamageTypes.ARROW, null, p);
        p.setHealth(7);
        wings.set(WingAccessory.FLANDRE.item().createStack());
        test.assertTrue(Math.abs(AccessoryCombat.damage(mob, source, 10) - 11.5) < 1e-5, "low HP");
        p.setHealth(8);
        test.assertTrue(AccessoryCombat.damage(mob, source, 10) == 10, "strict threshold");
        wings.set(WingAccessory.UTSUHO.item().createStack());
        mob.igniteForSeconds(2);
        test.assertTrue(Math.abs(AccessoryCombat.damage(mob, source, 10) - 10.8) < 1e-5, "burning");
        test.assertTrue(AccessoryCombat.damage(p, p.damageSources().inFire(), 10) == 7, "fire resistance");
        wings.set(WingAccessory.CIRNO.item().createStack());
        for (int i = 0; i < 200 && !mob.hasEffect(MobEffects.SLOWNESS); i++) AccessoryCombat.hit(mob, source);
        test.assertTrue(mob.hasEffect(MobEffects.SLOWNESS), "ice");
        mob.removeEffect(MobEffects.SLOWNESS);
        for (int i = 0; i < 200; i++) AccessoryCombat.hit(mob, source);
        test.assertTrue(!mob.hasEffect(MobEffects.SLOWNESS), "ice cooldown");
        wings.set(WingAccessory.LILY_WHITE.item().createStack());
        p.heal(5);
        test.assertTrue(Math.abs(p.getHealth() - 13.6) < 1e-4, "spring");
        wings.set(WingAccessory.NUE.item().createStack());
        double normal = p.getVisibilityPercent(mob);
        p.setShiftKeyDown(true);
        test.assertTrue(Math.abs(p.getVisibilityPercent(mob) - normal * .8 * .75) < 1e-5, "stealth");
        wings.set(WingAccessory.HATATE.item().createStack());
        AccessoryCombat.precise(p);
        test.assertTrue(mob.hasEffect(MobEffects.GLOWING), "precise");
        wings.set(WingAccessory.LARVA.item().createStack());
        AccessoryCombat.hit(p, mob.damageSources().mobAttack(mob));
        test.assertTrue(mob.hasEffect(MobEffects.WEAKNESS), "scales");
        mob.removeEffect(MobEffects.WEAKNESS);
        AccessoryCombat.hit(p, mob.damageSources().mobAttack(mob));
        test.assertTrue(!mob.hasEffect(MobEffects.WEAKNESS), "scales cooldown");
        wings.set(WingAccessory.CLOWNPIECE.item().createStack());
        double speed = p.getAttributeValue(Attributes.ATTACK_SPEED);
        for (int i = 0; i < 5; i++) AccessoryCombat.graze(p);
        AccessoryEffects.tickPlayer(p);
        test.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED) - speed * 1.15) < 1e-5, "frenzy");
        p.tickCount += 100;
        AccessoryEffects.tickPlayer(p);
        test.assertTrue(p.getAttributeValue(Attributes.ATTACK_SPEED) == speed, "frenzy expires");
        wings.set(WingAccessory.DAIYOUSEI.item().createStack());
        p.setHealth(10);
        AccessoryEffects.tickPlayer(p);
        p.tickCount += 199;
        AccessoryEffects.tickPlayer(p);
        test.assertTrue(p.getHealth() == 10, "no early regen");
        p.tickCount++;
        AccessoryEffects.tickPlayer(p);
        test.assertTrue(p.getHealth() == 11, "regen");
        var horns = TrinketsApi.getAttachment(p).getSlotAccess(Adornment.Slot.HORNS.path, 0);
        horns.set(Adornment.HAKUTAKU.item.createStack());
        int xp = p.totalExperience;
        new ExperienceOrb(level, 0, 0, 0, 20).playerTouch(p);
        test.assertTrue(p.totalExperience - xp == 22 || p.totalExperience - xp == 25, "orb experience");
        test.succeed();
    }

    @GameTest
    public void tradeAndMining(GameTestHelper test) {
        var level = test.getLevel();
        var player = new EffectConnection().join(level, "AccessoryTest");
        try {
            player.setGameMode(GameType.SURVIVAL);
            var tail = TrinketsApi.getAttachment(player).getSlotAccess(Adornment.Slot.TAILS.path, 0);
            var villager = test.spawn(EntityType.VILLAGER, 1, 1, 1);
            player.setPos(villager.position().add(1, 0, 0));
            var offer = new MerchantOffer(new ItemCost(Items.EMERALD, 20), new ItemStack(Items.APPLE), 4, 1, 0);
            villager.getOffers().clear();
            villager.getOffers().add(offer);
            tail.set(Adornment.TANUKI.item.createStack());
            villager.mobInteract(player, InteractionHand.MAIN_HAND);
            test.assertTrue(offer.getCostA().getCount() == 19, "tanuki discount");
            villager.setTradingPlayer(null);
            player.closeContainer();
            test.assertTrue(offer.getCostA().getCount() == 20, "no discount leak");

            tail.set(Adornment.FOX.item.createStack());
            var pos = test.absolutePos(new BlockPos(1, 2, 1));
            var pick = new ItemStack(Items.DIAMOND_PICKAXE);
            long seed = 0;
            do {
                player.getRandom().setSeed(++seed);
            } while (player.getRandom().nextFloat() >= .05F && seed < 10000);
            player.getRandom().setSeed(seed);
            Block.dropResources(Blocks.DIAMOND_ORE.defaultBlockState(), level, pos, null, player, pick);
            var gems = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos), e -> e.getItem().is(Items.DIAMOND));
            test.assertTrue(gems.stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "one extra diamond");
            var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.SILK_TOUCH);
            pick.enchant(silk, 1);
            player.getRandom().setSeed(seed);
            Block.dropResources(Blocks.DIAMOND_ORE.defaultBlockState(), level, pos, null, player, pick);
            var ores = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos), e -> e.getItem().is(Items.DIAMOND_ORE));
            test.assertTrue(ores.stream().mapToInt(e -> e.getItem().getCount()).sum() == 1, "silk touch exclusion");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest
    public void spiritTail(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var other = test.makeMockServerPlayerInLevel();
        var slot = TrinketsApi.getAttachment(player).getSlotAccess(Adornment.Slot.TAILS.path, 0);
        test.assertTrue(slot != null && !slot.slotType().isVanityOnly(), "active tail slot");
        player.getInventory().add(Adornment.NINE.item.createStack());
        test.assertTrue(Spirit.stats(player).maximum() == 100, "inventory does not confer spirit");
        test.assertTrue(slot.set(Adornment.NINE.item.createStack()), "equip nine tails");
        test.assertTrue(Spirit.stats(player).equals(new Spirit.Stats(100, 110, 3.3)), "capacity without refill");
        Spirit.restore(player, 10);
        test.assertTrue(Spirit.stats(player).current() == 110, "restore to new cap");
        test.assertTrue(slot.set(Adornment.CAT.item.createStack()), "replace with cat tail");
        test.assertTrue(Spirit.stats(player).equals(new Spirit.Stats(100, 100, 3)), "clamp on swap");
        test.assertTrue(Spirit.trySpend(player, 100) && !Spirit.trySpend(player, 1), "atomic payment");
        slot.set(Adornment.NINE.item.createStack());
        test.assertTrue(Spirit.stats(player).current() == 0, "no swap refill");
        test.assertTrue(Spirit.stats(other).equals(new Spirit.Stats(100, 100, 3)), "independent players");
        slot.set(ItemStack.EMPTY);
        test.succeed();
    }

    @GameTest
    public void legacyPlayerWingsReadTheirOriginalNbt(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var registries = test.getLevel().registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        player.saveWithoutId(output);
        var tag = output.buildResult();
        for (var type : WingType.values()) {
            tag.putString("WingType", type.getSerializedName());
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
            test.assertTrue(((PlayerEntityDataModifier) player).reverie_dreams$getWingType() == type, "legacy " + type);
        }
        tag.remove("WingType");
        player.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        test.assertTrue(((PlayerEntityDataModifier) player).reverie_dreams$getWingType() == WingType.NONE, "absent wing tag");
        test.succeed();
    }

    @GameTest
    public void wingSlot(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var attachment = TrinketsApi.getAttachment(player);
        var slot = attachment.getSlotAccess(WingAccessory.SLOT, 0);
        test.assertTrue(slot != null && !slot.slotType().isVanityOnly() && slot.inventory().getContainerSize() == 1,
                "one functional wing slot");
        test.assertTrue(!TrinketSlotUtils.mayPlace(slot, RDTenguItems.MANTLE.createStack()), "functional mantle in wing slot");
        for (var wing : WingAccessory.ALL) {
            var stack = wing.item().createStack();
            test.assertTrue(TrinketSlotUtils.mayPlace(slot, stack) && slot.set(stack), "equip " + wing);
            test.assertTrue(!stack.has(DataComponents.GLIDER) && slot.canApplyEffects() && !MountainWind.wearing(player),
                    "wings must not grant flight or lift: " + wing);
            test.assertTrue(TrinketsApi.getDropRule(stack, slot, player, false) == TrinketDropRule.DROP
                            && TrinketsApi.getDropRule(stack, slot, player, true) == TrinketDropRule.KEEP,
                    "respect keepInventory: " + wing);
        }
        test.succeed();
    }

    @GameTest
    public void equippedWingsPersistAlongsideFunctionalItems(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var attachment = TrinketsApi.getAttachment(player);
        attachment.getSlotAccess(WingAccessory.SLOT, 0).set(WingAccessory.FLANDRE.item().createStack());
        attachment.getSlotAccess(DefaultTrinketSlots.CHEST_BACK, 0).set(RDTenguItems.MANTLE.createStack());
        attachment.getSlotAccess(DefaultTrinketSlots.CHEST_CAPE, 0).set(RDItems.GRAZE_BELL.createStack());

        var registries = test.getLevel().registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        player.saveWithoutId(output);
        var loaded = test.makeMockServerPlayerInLevel();
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        var saved = TrinketsApi.getAttachment(loaded);
        var stack = saved.getSlotAccess(WingAccessory.SLOT, 0).get();
        test.assertTrue(stack.is(WingAccessory.FLANDRE.item().asItem()) && stack.getCount() == 1, "saved wing item");
        test.assertTrue(MountainWind.wearing(loaded) && saved.isEquipped(RDItems.GRAZE_BELL.asItem(), true),
                "mantle and bell should remain active after loading");
        test.succeed();
    }
}
