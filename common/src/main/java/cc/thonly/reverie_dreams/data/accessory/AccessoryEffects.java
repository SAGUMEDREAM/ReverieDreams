package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.block.CropBlock;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** Only real equipment slots grant effects. Session timers survive swapping the item. */
public final class AccessoryEffects {
    private AccessoryEffects() {}

    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    static final class State {
        KeepsakeCombat.Combat combat = new KeepsakeCombat.Combat();
        final KeepsakeTimers timers = new KeepsakeTimers();
        int lastFight = -200;
        ResourceKey<Level> lastLevel;
        int iceReady, weaknessReady, bloodReady, drinkReady, alertReady;
        int sprintTicks, healAt, frenzyUntil, grazes, lastGraze, xpRemainder;
        Set<UUID> nearby = Set.of();
        MobEffectInstance vision;
    }

    static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player, unused -> new State());
    }

    private static ItemStack worn(Player player, String path) {
        var slot = TrinketsApi.getAttachment(player).getSlotAccess(path, 0);
        return slot != null && slot.canApplyEffects() ? slot.get() : ItemStack.EMPTY;
    }

    public static boolean wearing(Player player, Adornment item) {
        return worn(player, item.slot.path).is(item.item.asItem());
    }

    public static boolean wearing(Player player, WingAccessory wing) {
        return worn(player, WingAccessory.SLOT).is(wing.item().asItem());
    }

    private enum Boost {
        DREAM_HEALTH(Attributes.MAX_HEALTH, 4, ADD_VALUE),
        STAR_ATTACK(Attributes.ATTACK_DAMAGE, 1, ADD_VALUE),
        STAR_STANCE(Attributes.KNOCKBACK_RESISTANCE, .1, ADD_VALUE),
        KNOTTED(Attributes.MAX_HEALTH, 2, ADD_VALUE),
        BRANCH_ARMOR(Attributes.ARMOR, 2, ADD_VALUE),
        BRANCH_AIR(Attributes.OXYGEN_BONUS, .5, ADD_VALUE),
        FOX(Attributes.LUCK, 1, ADD_VALUE),
        CAT_FALL(Attributes.FALL_DAMAGE_MULTIPLIER, -.4, ADD_MULTIPLIED_TOTAL),
        CAT_STEP(Attributes.SNEAKING_SPEED, .1, ADD_MULTIPLIED_TOTAL),
        RABBIT_JUMP(Attributes.JUMP_STRENGTH, .09, ADD_VALUE),
        RABBIT_FALL(Attributes.SAFE_FALL_DISTANCE, 2, ADD_VALUE),
        HORSE(Attributes.MOVEMENT_SPEED, .1, ADD_MULTIPLIED_TOTAL),
        DRAGON(Attributes.KNOCKBACK_RESISTANCE, .3, ADD_VALUE),
        CROW(Attributes.MOVEMENT_SPEED, .06, ADD_MULTIPLIED_TOTAL),
        NIGHT(Attributes.MOVEMENT_SPEED, .05, ADD_MULTIPLIED_TOTAL),
        FRENZY(Attributes.ATTACK_SPEED, .15, ADD_MULTIPLIED_TOTAL);

        final Holder<Attribute> attribute;
        final AttributeModifier modifier;

        Boost(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
            this.attribute = attribute;
            modifier = new AttributeModifier(ReverieDreams.id("accessory/" + name().toLowerCase(Locale.ROOT)), amount, operation);
        }

        void set(ServerPlayer player, boolean active) {
            var instance = player.getAttribute(attribute);
            if (instance == null || !active && instance.getModifier(modifier.id()) == null) return;
            if (active) {
                if (!modifier.equals(instance.getModifier(modifier.id()))) instance.addOrUpdateTransientModifier(modifier);
            } else if (instance.removeModifier(modifier.id()) && attribute == Attributes.MAX_HEALTH && player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    public static void tick(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) tickPlayer(player);
    }

    public static void tickPlayer(ServerPlayer player) {
        var session = state(player);
        boolean active = player.isAlive() && !player.isSpectator();
        if (session.lastLevel != player.level().dimension() || !active) {
            session.combat = new KeepsakeCombat.Combat();
            session.lastLevel = player.level().dimension();
        }
        Boost.DREAM_HEALTH.set(player, active && player.level().dimension() == RDBuiltinLevels.DREAM_WORLD
                && Keepsake.DOREMY.wornBy(player));
        if (active) {
            KeepsakeCombat.tick(player);
            KeepsakeUtility.tick(player);
        }
        var wings = worn(player, WingAccessory.SLOT);
        var horns = worn(player, Adornment.Slot.HORNS.path);
        var tail = worn(player, Adornment.Slot.TAILS.path);
        if (player.isSpectator() || !player.isAlive()) wings = horns = tail = ItemStack.EMPTY;
        var s = state(player);
        int now = player.tickCount;
        boolean star = horns.is(Adornment.STAR.item.asItem());
        boolean branch = horns.is(Adornment.JADE_HORNS.item.asItem());
        boolean cat = tail.is(Adornment.CAT.item.asItem());
        boolean rabbit = tail.is(Adornment.RABBIT.item.asItem());
        boolean night = wings.is(WingAccessory.MYSTIA.item().asItem());
        boolean frenzy = wings.is(WingAccessory.CLOWNPIECE.item().asItem());
        if (!frenzy) s.grazes = 0;
        s.sprintTicks = tail.is(Adornment.HORSE.item.asItem()) && player.isSprinting() ? Math.min(s.sprintTicks + 1, 60) : 0;

        Boost.STAR_ATTACK.set(player, star);
        Boost.STAR_STANCE.set(player, star);
        Boost.KNOTTED.set(player, horns.is(Adornment.KNOTTED.item.asItem()));
        Boost.BRANCH_ARMOR.set(player, branch);
        Boost.BRANCH_AIR.set(player, branch);
        Boost.FOX.set(player, tail.is(Adornment.FOX.item.asItem()));
        Boost.CAT_FALL.set(player, cat);
        Boost.CAT_STEP.set(player, cat);
        Boost.RABBIT_JUMP.set(player, rabbit);
        Boost.RABBIT_FALL.set(player, rabbit);
        Boost.HORSE.set(player, s.sprintTicks == 60);
        Boost.DRAGON.set(player, tail.is(Adornment.DRAGON.item.asItem()) && player.isInWater());
        Boost.CROW.set(player, wings.is(WingAccessory.CROW_TENGU.item().asItem()));
        Boost.NIGHT.set(player, night && player.level().isDarkOutside());
        Boost.FRENZY.set(player, frenzy && now < s.frenzyUntil);

        if (night || s.vision != null) vision(player, s, night && player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 7);
        if (!wings.is(WingAccessory.DAIYOUSEI.item().asItem())) s.healAt = 0;
        else if (s.healAt == 0) s.healAt = now + 200;
        else if (now >= s.healAt && player.getHealth() < player.getMaxHealth()) {
            player.heal(1);
            s.healAt = now + 120;
        }
        if (now % 100 == 0 && wings.is(WingAccessory.LILY_WHITE.item().asItem()) && player.getRandom().nextInt(4) == 0) {
            grow(player);
        }
        if (!tail.is(Adornment.WOLF.item.asItem())) s.nearby = Set.of();
        else if (now % 10 == 0) {
            Set<UUID> nearby = new HashSet<>();
            for (var enemy : enemies(player)) nearby.add(enemy.getUUID());
            if (now >= s.alertReady && !s.nearby.containsAll(nearby)) {
                player.sendOverlayMessage(Component.translatable("hud.reverie_dreams.wolf_alert"));
                s.alertReady = now + 300;
            }
            s.nearby = nearby;
        }
    }

    static List<LivingEntity> enemies(ServerPlayer player) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16),
                e -> e instanceof Enemy && e.isAlive() && !player.isAlliedTo(e) && player.distanceToSqr(e) <= 256);
    }

    private static void vision(ServerPlayer player, State s, boolean dark) {
        var current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current != s.vision || current != null && (current.isVisible() || current.getDuration() > 240 || current.isInfiniteDuration())) {
            s.vision = null;
        }
        if (!dark) {
            if (s.vision != null) player.removeEffect(MobEffects.NIGHT_VISION);
            s.vision = null;
        } else if (current == null || s.vision != null && current.endsWithin(210)) {
            var effect = new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false);
            if (player.addEffect(effect)) s.vision = player.getEffect(MobEffects.NIGHT_VISION);
        }
    }

    static void grow(ServerPlayer player) {
        var level = player.level();
        for (var pos : BlockPos.withinManhattan(player.blockPosition(), 4, 1, 4)) {
            if (!level.hasChunkAt(pos) || level.getMaxLocalRawBrightness(pos) < 9) continue;
            var block = level.getBlockState(pos);
            if (block.getBlock() instanceof CropBlock crop && !crop.isMaxAge(block) && block.canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, crop.getStateForAge(crop.getAge(block) + 1));
                return;
            }
        }
    }

    public static void drink(ServerPlayer player) {
        if (!wearing(player, Adornment.KNOTTED)) return;
        var s = state(player);
        if (player.tickCount < s.drinkReady) return;
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400));
        s.drinkReady = player.tickCount + 1800;
    }

    public static int experience(ServerPlayer player, int amount) {
        if (amount <= 0 || !wearing(player, Adornment.HAKUTAKU)) return amount;
        var s = state(player);
        boolean full = player.level().isDarkOutside() && player.level().environmentAttributes()
                .getValue(EnvironmentAttributes.MOON_PHASE, player.blockPosition()) == MoonPhase.FULL_MOON;
        long hundredths = s.xpRemainder + (long) amount * (full ? 25 : 10);
        s.xpRemainder = (int) (hundredths % 100);
        return (int) Math.min(Integer.MAX_VALUE, amount + hundredths / 100);
    }
}
