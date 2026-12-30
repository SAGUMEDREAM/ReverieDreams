package cc.thonly.reverie_dreams.paper.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.TrialSpawner;
import org.bukkit.block.spawner.SpawnRule;
import org.bukkit.block.spawner.SpawnerEntry;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftEntitySnapshot;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.entity.TrialSpawnerSpawnEvent;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Preserve native spawn delays, nearby limits, trial tracking and the standard spawn events. */
final class NPCSpawners implements Listener {
    private static final String TAG = "rd.egg.";
    private final NPCService service;
    private final Map<String, NPCRole> roles;

    NPCSpawners(NPCService service) {
        this.service = service;
        this.roles = service.roles().stream().collect(Collectors.toUnmodifiableMap(r -> TAG + r.id(), Function.identity()));
    }

    static boolean change(Block block, NPCRole role) {
        var level = ((CraftWorld) block.getWorld()).getHandle();
        if (!level.isSpawnerBlockEnabled()
                || level.paperConfig().entities.spawning.disableMobSpawnerSpawnEggTransformation) return false;
        // Only the role goes into the spawn data. No UUID, position, inventory or signed texture is copied.
        var tag = new CompoundTag();
        tag.putString("id", "minecraft:wolf");
        var tags = new ListTag();
        tags.add(StringTag.valueOf(TAG + role.id()));
        tag.put("Tags", tags);
        var entry = new SpawnerEntry(CraftEntitySnapshot.create(tag), 1, new SpawnRule(0, 15, 0, 15));
        var state = block.getState();
        if (state instanceof CreatureSpawner ordinary) {
            ordinary.setSpawnedEntity(entry);
            // A subsequent vanilla spawn egg clears the potentials but can retain the old entity tags.
            ordinary.setPotentialSpawns(List.of(entry));
            return ordinary.update(false, false);
        }
        if (state instanceof TrialSpawner trial && level.getBlockEntity(
                new BlockPos(block.getX(), block.getY(), block.getZ())) instanceof TrialSpawnerBlockEntity tile) {
            trial.getNormalConfiguration().setSpawnedEntity(entry);
            trial.getOminousConfiguration().setSpawnedEntity(entry);
            if (!trial.update(false, false)) return false;
            var spawner = tile.getTrialSpawner();
            spawner.getStateData().reset();
            spawner.setState(level, TrialSpawnerState.INACTIVE);
            tile.setChanged();
            return true;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void ordinary(SpawnerSpawnEvent event) {
        var source = event.getSpawner();
        if (source == null || event.getEntity().getScoreboardTags().isEmpty()) return;
        prepare(event.getEntity(), !source.getPotentialSpawns().isEmpty());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void trial(TrialSpawnerSpawnEvent event) {
        prepare(event.getEntity(), true);
    }

    private void prepare(Entity entity, boolean active) {
        for (var tag : entity.getScoreboardTags()) {
            var role = roles.get(tag);
            if (role == null) continue;
            entity.removeScoreboardTag(tag);
            if (active && entity instanceof Wolf wolf) service.prepareSpawnerNPC(wolf, role);
            return;
        }
    }
}
