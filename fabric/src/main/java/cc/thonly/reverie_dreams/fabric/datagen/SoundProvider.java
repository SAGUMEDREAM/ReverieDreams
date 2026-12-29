package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.entry.SoundDefinition;
import cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractSoundProvider;
import cc.thonly.reverie_dreams.registry.content.sound.RDJukeboxSongs;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

public class SoundProvider extends AbstractSoundProvider {
    public SoundProvider(FabricPackOutput output) {
        super(output);
    }

    @Override
    public void configured() {
        SulfurAssets.read().sounds().forEach((name, sound) -> add(ReverieDreams.id(name), sound));
        DuelPatterns.soundIds().forEach(id ->
                add(id, SoundDefinition.file("sound.reverie_dreams.spell_card", id.toString())));
        this.addRecord(RDJukeboxSongs.HR01_01);
        this.addRecord(RDJukeboxSongs.HR02_08);
        this.addRecord(RDJukeboxSongs.HR03_01);
        this.addRecord(RDJukeboxSongs.MELODIC_TASTE_NIGHTMARE_BEFORE_CROSSROADS);
        this.addRecord(RDJukeboxSongs.YV_FLOWER_CLOCK_AND_DREAMS);
        this.addRecord(RDJukeboxSongs.GLOWING_NEEDLES_LITTLE_PEOPLE);
        this.addRecord(RDJukeboxSongs.COOKIE);
        this.addRecord(RDJukeboxSongs.BAD_APPLE);
        this.addRecord(RDJukeboxSongs.A_MELODY_BLOOMING_ON_THE_EARTH);
        this.addRecord(RDJukeboxSongs.SPRAWLING_EARTH);
        for (var soundEvent : RDSoundEvents.SOUND_EVENTS) {
            this.addSoundEvent(soundEvent.value());
        }
    }
}
