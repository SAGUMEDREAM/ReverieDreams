package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.npc.NPCService;
import net.kyori.adventure.text.TranslatableComponent;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/** Real local protocol dialog actions. Uses only the Mod's public example in cache-only mode. */
final class SkinSelectorChecks {
    private static final String ROLE = "reverie_dreams:motoori_kosuzu";
    private static final String CUSTOM = "reverie_dreams:test/test_custom_skin";
    private static final String NAME = "entity.reverie_dreams.test.test_custom_skin";
    private final NPCService service = ReverieDreamsPlugin.getMod().getNPC().service();
    private final PlayerSmokeChecks checks;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable done;
    private final ItemStack tool = CraftEngineItems.byId("reverie_dreams:custom_skin_selector").buildBukkitItem();
    private UUID id;
    private Entity carrier;

    SkinSelectorChecks(PlayerSmokeChecks checks, Player player, boolean restart, Runnable done) {
        this.checks = checks;
        this.player = player;
        this.restart = restart;
        this.done = done;
        actions = new ProbeActions(checks, player, restart);
    }

    void start() {
        player.getInventory().setHeldItemSlot(5);
        check(tool.getMaxStackSize() == 1 && service.skinStatus().contains("custom=1 "), "custom registry and non-stackable tool");
        actions.arrive(() -> {
            if (restart) { restore(); return; }
            id = service.spawnRole(ROLE, player.getLocation().add(1.4, 0, 0));
            carrier = Bukkit.getEntity(id);
            player.setGameMode(GameMode.CREATIVE);
            // A non-owner can inspect in creative, never commit a change.
            actions.interact(tool, carrier, 6, () -> actions.choice("skin/1", 4, this::recruit));
        });
    }

    private void recruit() {
        check(service.inspect(id).skinId().equals(ROLE) && service.inspect(id).ownerId() == null, "creative inspection is read-only");
        player.closeDialog();
        player.setGameMode(GameMode.SURVIVAL);
        check(service.recruit(id, player.getUniqueId()), "owner recruits");
        service.stay(id, player.getUniqueId());
        boolean rejected = false;
        try { service.equipOutfit(id, player.getUniqueId(), CUSTOM); }
        catch (IllegalArgumentException expected) { rejected = true; }
        check(rejected, "custom skin is not a role outfit");
        actions.interact(tool, avatar(), 5, () -> {
            player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
            actions.choice("skin/1", 4, this::far);
        });
    }

    private void far() {
        check(service.inspect(id).skinId().equals(ROLE), "changed item invalidates click");
        player.closeDialog();
        var nearby = player.getLocation();
        actions.interact(tool, carrier, 5, () -> {
            var high = nearby.clone().add(0, 70, 0);
            high.clone().subtract(0, 1, 0).getBlock().setType(Material.STONE);
            check(player.teleport(high), "leave selector range");
            actions.arrive(() -> actions.choice("skin/1", 4, () -> {
                check(service.inspect(id).skinId().equals(ROLE), "out-of-range action rejected");
                player.closeDialog();
                check(player.teleport(nearby), "return to companion");
                actions.arrive(this::choose);
            }));
        });
    }

    private void choose() {
        var inventory = player.getInventory();
        inventory.setItemInMainHand(null);
        inventory.setItemInOffHand(tool);
        actions.interact(null, avatar(), false, true, 5, () -> actions.choice("skin/1", 32, () -> {
            check(inventory.getItemInOffHand().equals(tool), "offhand tool retained");
            checkCustom();
            inventory.setItemInOffHand(null);
            done.run();
        }));
    }

    private Mannequin avatar() { return (Mannequin) Bukkit.getEntity(service.inspect(id).avatarId()); }

    private void checkCustom() {
        var npc = service.inspect(id);
        check(npc.ownerId().equals(player.getUniqueId()) && npc.roleId().equals(ROLE) && npc.skinId().equals(CUSTOM),
                "skin and role are independent " + npc.skinId());
        check(avatar().customName() instanceof TranslatableComponent name && name.key().equals(NAME)
                && !avatar().isPersistent() && avatar().getVehicle() == carrier, "custom name on temporary mannequin");
        String status = service.skinStatus();
        check(status.contains("submissions=0") && status.contains("failures=0") && !status.contains("lookups=0 "),
                "local source without network " + status);
    }

    private void restore() {
        var saved = service.loadedIds().stream().filter(key -> CUSTOM.equals(service.inspect(key).skinId())).toList();
        check(saved.size() == 1, "one custom skin after restart");
        id = saved.getFirst();
        carrier = Bukkit.getEntity(id);
        checkCustom();
        actions.interact(tool, carrier, 5, () -> actions.choice("skin/0", 6, () -> {
            var role = service.roles().stream().filter(r -> r.id().equals(ROLE)).findFirst().orElseThrow();
            check(service.inspect(id).skinId().equals(role.skinId()) && avatar().customName() instanceof TranslatableComponent n
                    && n.key().equals(role.translationKey()), "recovery restores name and role default");
            check(player.getInventory().getItemInMainHand().equals(tool), "main-hand tool retained");
            carrier.remove();
            done.run();
        }));
    }

    private void check(boolean passed, String message) { checks.check(passed, "Selector " + message); }
}
