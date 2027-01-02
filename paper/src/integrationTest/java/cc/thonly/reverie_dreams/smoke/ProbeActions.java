package cc.thonly.reverie_dreams.smoke;

import com.google.gson.JsonObject;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Send a test request to the local protocol client, never to the production plugin. */
final class ProbeActions {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final String stage;
    private int sequence;

    ProbeActions(PlayerSmokeChecks tests, Player player, boolean restart) {
        this.tests = tests;
        this.player = player;
        this.stage = restart ? "restart" : "initial";
    }

    void use(ItemStack stack, int ticks, Runnable after) {
        use(stack, false, ticks, after);
    }

    void useOffHand(int ticks, Runnable after) {
        use(null, true, ticks, after);
    }

    private void use(ItemStack stack, boolean offHand, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "use");
        command.addProperty("offHand", offHand);
        command.addProperty("yaw", player.getYaw());
        command.addProperty("pitch", player.getPitch());
        request(stack, command, ticks, after);
    }

    /** Await the client's actual teleport confirmation before testing a block at the new position. */
    void arrive(Runnable after) {
        var location = player.getLocation();
        var command = new JsonObject();
        command.addProperty("action", "arrive");
        command.addProperty("x", location.getX());
        command.addProperty("y", location.getY());
        command.addProperty("z", location.getZ());
        request(null, command, 3, after);
    }

    void input(String action, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", action);
        request(null, command, ticks, after);
    }

    void choice(String option, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "dialog");
        command.addProperty("option", option);
        request(null, command, ticks, after);
    }

    void stopVideo(boolean guest, boolean wrongId, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "stop_video");
        command.addProperty("guest", guest);
        command.addProperty("wrongId", wrongId);
        request(null, command, ticks, after);
    }

    void guestUse(Player guest, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "use");
        command.addProperty("guest", true);
        command.addProperty("yaw", guest.getYaw());
        command.addProperty("pitch", guest.getPitch());
        request(null, command, ticks, after);
    }

    void steer(String motion, float yaw, float pitch, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "ride");
        command.addProperty("motion", motion);
        command.addProperty("yaw", yaw);
        command.addProperty("pitch", pitch);
        request(null, command, ticks, after);
    }

    void interact(ItemStack stack, Entity target, int ticks, Runnable after) {
        interact(stack, target, false, ticks, after);
    }

    void interact(ItemStack stack, Entity target, boolean guest, int ticks, Runnable after) {
        interact(stack, target, guest, false, ticks, after);
    }

    void interact(ItemStack stack, Entity target, boolean guest, boolean offHand, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "entity");
        command.addProperty("offHand", offHand);
        command.addProperty("target", target.getEntityId());
        command.addProperty("sneaking", !guest && player.isSneaking());
        command.addProperty("guest", guest);
        request(stack, command, ticks, after);
    }

    void click(ItemStack stack, Block target, int face, int ticks, Runnable after) {
        click(stack, target, face, false, ticks, after);
    }

    void click(ItemStack stack, Block target, int face, boolean offHand, int ticks, Runnable after) {
        clickAt(stack, target, face, offHand, null, ticks, after);
    }

    void clickAt(ItemStack stack, Block target, int face, boolean offHand, Vector cursor, int ticks, Runnable after) {
        var command = new JsonObject();
        command.addProperty("action", "block");
        command.addProperty("offHand", offHand);
        if (cursor != null) {
            command.addProperty("cursorX", cursor.getX());
            command.addProperty("cursorY", cursor.getY());
            command.addProperty("cursorZ", cursor.getZ());
        }
        command.addProperty("x", target.getX());
        command.addProperty("y", target.getY());
        command.addProperty("z", target.getZ());
        command.addProperty("face", face);
        request(stack, command, ticks, after);
    }

    private void request(ItemStack stack, JsonObject command, int ticks, Runnable after) {
        if (stack != null) player.getInventory().setItemInMainHand(stack);
        command.addProperty("seq", ++sequence);
        var file = Path.of("probe-action-" + stage + "-" + sequence + ".json");
        var pending = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(pending, command.toString());
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        waitForSend(Path.of("probe-sent-" + stage + "-" + sequence), 160, ticks, after);
    }

    private void waitForSend(Path file, int remaining, int ticks, Runnable after) {
        if (Files.isRegularFile(file)) tests.next(ticks, after);
        else if (remaining <= 0) throw new AssertionError("Missing protocol receipt " + sequence);
        else tests.next(1, () -> waitForSend(file, remaining - 1, ticks, after));
    }
}
