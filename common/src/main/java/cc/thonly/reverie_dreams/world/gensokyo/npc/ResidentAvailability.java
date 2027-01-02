package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.server.level.ServerLevel;

import java.util.Locale;

/** Appointment hours in the shared world clock, without pretending to simulate seasons. */
public enum ResidentAvailability implements StringRepresentable {
    ALWAYS, DAY, EVENING, NIGHT, COLD_MEETING, SPRING_MEETING, CASTLE_MEETING, HELL_VISITOR, ROOF_STORY;

    public static final Codec<ResidentAvailability> CODEC = StringRepresentable.fromEnum(ResidentAvailability::values);

    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public boolean active(long clock) {
        int time = Math.floorMod(clock, 24000);
        return switch (this) {
            case ALWAYS -> true;
            case DAY -> time < 12000;
            case EVENING -> time >= 12000 && time < 18000;
            case NIGHT -> time >= 13000 && time < 23000;
            // A clock alone cannot invent a season or open a player-requested invitation.
            case COLD_MEETING, SPRING_MEETING, CASTLE_MEETING, HELL_VISITOR, ROOF_STORY -> false;
        };
    }

    public boolean active(ServerLevel level) {
        var event = meetingKind();
        return event == null ? active(level.getOverworldClockTime()) : ResidentMeetingEvents.active(level, event);
    }

    ResidentMeetingEvents.Kind meetingKind() {
        return switch (this) {
            case COLD_MEETING -> ResidentMeetingEvents.Kind.COLD;
            case SPRING_MEETING -> ResidentMeetingEvents.Kind.SPRING;
            case CASTLE_MEETING -> ResidentMeetingEvents.Kind.CASTLE;
            case HELL_VISITOR -> ResidentMeetingEvents.Kind.HELL_VISITOR;
            case ROOF_STORY -> ResidentMeetingEvents.Kind.ROOF_STORY;
            default -> null;
        };
    }
}
