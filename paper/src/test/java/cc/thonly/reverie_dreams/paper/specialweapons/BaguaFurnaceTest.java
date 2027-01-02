package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.entity.misc.spark.MasterSparkCycle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaguaFurnaceTest {
    @Test void originalCycleFiresImmediatelyAndEveryTenTicksUntilExpiry() {
        var cycle = new MasterSparkCycle();
        assertEquals(600, MasterSparkCycle.LIFETIME_TICKS);
        for (int tick = 0; tick < MasterSparkCycle.LIFETIME_TICKS; tick++) {
            cycle.tick(true);
            assertEquals(tick % 10 == 0, cycle.damagePulse());
            assertEquals(1, cycle.charge());
        }
        cycle.tick(false);
        assertEquals(MasterSparkCycle.Phase.REST, cycle.phase());
        assertEquals(0, cycle.charge());
        assertFalse(cycle.damagePulse());
        cycle.tick(true);
        assertTrue(cycle.damagePulse());
        assertEquals(0, cycle.elapsed());
    }

    @Test void bowAnimationAndDurationUseItemOverrides() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        var key = "reverie_dreams:bagua_furnace";
        var data = config.getConfigurationSection("items." + key + ".data.components");
        assertNotNull(data);
        assertEquals(200, data.getInt("minecraft:max_damage"));
        assertEquals(1, data.getInt("minecraft:max_stack_size"));
        assertEquals(2, data.getDouble("minecraft:consumable.consume_seconds"));
        assertEquals("bow", data.getString("minecraft:consumable.animation"));
        assertFalse(data.getBoolean("minecraft:consumable.has_consume_particles", true));
        assertEquals(key, data.getString("minecraft:use_cooldown.cooldown_group"));
    }
}
