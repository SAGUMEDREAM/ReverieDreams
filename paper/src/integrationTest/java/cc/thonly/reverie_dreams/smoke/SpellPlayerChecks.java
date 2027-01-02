package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuDirector;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.entity.misc.SpellDisplay;
import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Cow;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary.PRACTICE;

final class SpellPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ServerPlayer actor;
    private final ProbeActions actions;
    private final Runnable complete;
    private final DanmakuService service = DanmakuModule.service();
    // The ordinary weapons suite deliberately leaves projectiles for its restart check.
    private final Set<UUID> existing = service.snapshots().stream()
            .map(DanmakuService.BulletSnapshot::id).collect(Collectors.toSet());
    private final Location home;
    private Cow target;
    private DanmakuPatternRuntime current;

    SpellPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actor = ((CraftPlayer) player).getHandle();
        this.actions = actions;
        this.complete = complete;
        home = player.getLocation();
    }

    void start(boolean restart) {
        clean();
        for (var type : DanmakuTypes.index(service.rules()).values()) {
            var display = type.display(0x123ABC);
            if (!type.equals(DanmakuTypes.fromItem(display)) ||
                    (service.rules().type(CraftItemStack.asCraftMirror(display)) == null) != type.unlisted())
                throw new AssertionError("Wrong ammo/display mapping " + type.id());
        }
        check(DanmakuTypes.index(service.rules()).size() == 32, "27 ammo and five display-only types");
        player.getInventory().setItemInOffHand(ItemStack.empty());
        player.setRotation(0, 0);
        var first = PatternLibrary.cards().getFirst();
        if (restart) {
            var exhausted = player.getInventory().getItem(8);
            actions.use(exhausted, 4, () -> {
                check(!service.combat().armed(player) && player.getCooldown(held()) == 0
                        && first.equals(PatternItems.pattern(held())), "restored exhausted card cannot cast or lock");
                clean();
                complete.run();
            });
            return;
        }
        var blank = CraftEngineItems.byId(PatternItems.CARD).buildBukkitItem();
        actions.use(blank, 4, () -> {
            check(!service.combat().armed(player) && player.getCooldown(held()) == 0, "blank carrier not armed");
            clean();
            technique();
        });
    }

    private void technique() {
        target = cow(1.2);
        var move = PatternItems.create(SokuMoves.catalog().getFirst().id());
        actions.interact(move, target, 4, () -> {
            check(player.getCooldown(held()) > 0 && player.getCooldown(held()) <= 10
                    && service.combat().armed(player), "entity-use technique has its ten tick cooldown");
            check(target.getHealth() == 8, "overlapping strike boxes deal damage once health=" + target.getHealth());
            check(CraftItemStack.asNMSCopy(held()).getMaxDamage() == 0, "technique is reusable");
            target.remove();
            tests.next(5, this::offHand);
        });
    }

    private void offHand() {
        clean();
        player.getInventory().setItemInMainHand(ItemStack.empty());
        var move = PatternItems.create(SokuMoves.catalog().getLast().id());
        player.getInventory().setItemInOffHand(move);
        actions.useOffHand(3, () -> {
            check(player.getCooldown(move) > 0 && service.combat().armed(player), "off-hand technique");
            player.getInventory().setItemInOffHand(ItemStack.empty());
            tests.next(6, this::practice);
        });
    }

    private void practice() {
        clean();
        target = cow(3.8);
        var stack = CraftItemStack.asNMSCopy(PatternItems.create(PRACTICE));
        stack.setDamageValue(2);
        actions.use(CraftItemStack.asCraftMirror(stack), 4, () -> {
            current = active(PRACTICE);
            current.measure();
            check(damage() == 3 && held().getAmount() == 1 && !service.combat().armed(player),
                    "third use keeps collectible and disables lock");
            check(player.getCooldown(held()) > 0 && player.getCooldown(held()) <= 40, "practice cooldown floor 40");
            actions.use(PatternItems.create(PRACTICE), 3, () -> {
                check(damage() == 0 && active(PRACTICE) == current, "cooldown shared by a second copy");
                tests.next(6, () -> {
                    check(current.measure().spawned() == 5, "first practice fan emits five at tick ten");
                    tests.next(16, this::practiceHit);
                });
            });
        });
    }

    private void practiceHit() {
        check(target.getHealth() < 10 && service.recentImpacts().stream()
                .anyMatch(impact -> target.getUniqueId().equals(impact.target()) && impact.damage() > 0),
                "practice reaches target through shared collision health=" + target.getHealth());
        target.remove();
        current.stopAndClear();
        player.setCooldown(held(), 0);
        player.setGameMode(GameMode.CREATIVE);
        actions.click(PatternItems.create(PRACTICE), home.clone().add(0, -1, 1).getBlock(), 1, 4, () -> {
            check(damage() == 0 && service.combat().armed(player) && player.getCooldown(held()) > 0,
                    "creative block use casts without wear");
            current = active(PRACTICE);
            player.setGameMode(GameMode.SURVIVAL);
            realCard();
        });
    }

    private void realCard() {
        var id = PatternLibrary.cards().stream().filter(key -> {
            var pattern = PatternLibrary.find(key).orElseThrow();
            return pattern.timing().duration() > 50 && pattern.emitters().stream().anyMatch(e -> e.delay() <= 5);
        }).findFirst().orElseThrow();
        actions.use(PatternItems.create(id), 12, () -> {
            var cast = active(id);
            int duration = cast.getPattern().timing().duration();
            int cooldown = player.getCooldown(held());
            check(current != cast && !current.isDone() && cast.usesSpellFormation() && damage() == 1,
                    "concurrent practice and real card " + id);
            check(cooldown > duration - 30 && cooldown <= duration,
                    "real card cooldown follows duration " + cooldown + "/" + duration);
            var tally = cast.measure();
            check(tally.spawned() > 0 && tally.peak() <= 400,
                    "registered timeline emitted " + tally.spawned() + " peak=" + tally.peak());
            check(displays().stream().allMatch(display -> !display.isPersistent()), "transient spell displays");
            current.stopAndClear();
            cast.stopAndClear();
            actions.use(held(), 4, () -> {
                check(damage() == 1, "repeat use during cooldown never charges twice");
                clean();
                player.setCooldown(held(), 0);
                player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
                new SpellFlightChecks(tests, actor, () -> {
                    clean();
                    complete.run();
                }).start();
            });
        });
    }

    private DanmakuPatternRuntime active(Identifier id) {
        var pattern = PatternLibrary.find(id).orElseThrow();
        var casts = DanmakuDirector.view().stream().filter(c -> !c.isDone() && c.getSource() == actor
                && c.getPattern() == pattern).toList();
        check(casts.size() == 1, "one live cast " + id + " count=" + casts.size());
        return casts.getFirst();
    }

    private Cow cow(double z) {
        return home.getWorld().spawn(home.clone().add(0, 0, z), Cow.class, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
        });
    }

    private List<ItemDisplay> displays() {
        return home.getWorld().getEntitiesByClass(ItemDisplay.class).stream()
                .filter(item -> ((CraftEntity) item).getHandle() instanceof SpellDisplay).toList();
    }

    private void clean() {
        var leaked = service.snapshots().stream().filter(b -> !existing.contains(b.id())).toList();
        check(DanmakuDirector.activeCount() == 0 && displays().isEmpty() && leaked.isEmpty(),
                "cleared runtimes=" + DanmakuDirector.activeCount() + " displays=" + displays().size()
                        + " new bullets=" + leaked.size() + " existing before suite=" + existing.size());
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private int damage() { return CraftItemStack.asNMSCopy(held()).getDamageValue(); }
    private void check(boolean passed, String message) { tests.check(passed, "Spell " + message); }
}
