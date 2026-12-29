package cc.thonly.reverie_dreams.registry.content.sound;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

public final class RDSulfurSounds {
    public static final SoundType SULFUR = type("sulfur"), POTENT = type("potent_sulfur"), SPIKE = type("sulfur_spike");

    private RDSulfurSounds() {
    }

    private static SoundType type(String name) {
        return new SoundType(1, 1, register(name, "break"), register(name, "step"), register(name, "place"), register(name, "hit"), register(name, "fall"));
    }

    private static SoundEvent register(String block, String action) {
        String path = "block." + block + "." + action;
        var event = SoundEvent.createVariableRangeEvent(ReverieDreams.id(path));
        MCBuiltInRegistries.SOUND_EVENT.register(path, () -> event);
        return event;
    }
}
