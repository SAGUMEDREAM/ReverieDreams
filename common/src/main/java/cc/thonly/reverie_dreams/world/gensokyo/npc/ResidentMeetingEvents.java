package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Shared, explicitly requested meetings. These are not a season calendar or quest rewards. */
final class ResidentMeetingEvents extends SavedData {
    static final long DURATION = 24000;

    enum Kind implements StringRepresentable {
        COLD("cirno", "letty_whiterock", "寒冷主题会面", "雾之湖阴凉湖岸", "这是由玩家发起的寒冷主题活动，不代表世界已模拟进入冬季。"),
        SPRING("kawasiro_nitori", "lily_white", "报春主题会面", "妖怪山脚临时会面点", "这是报春主题巡游的停留会面，不代表世界已模拟进入春季，也不指定莉莉白的住宅。"),
        CASTLE("sukuna_shinmyoumaru", "kijin_seijia", "辉针城临时会面", "辉针城西侧外缘木台", "这是事件后的项目会面窗口，不认定正邪日常住在城里。"),
        HELL_VISITOR("clownpiece", "hecatia_lapislazuli", "地狱来客短访", "博丽神社屋外访客位", "皮丝引介的地上短访。赫卡提亚三界身体共用身份；这里不是她的常住地，也不表示其归阎魔管辖。"),
        ROOF_STORY("morichika_rinnosuke", "bairin_fairy", "梅霖短篇再访", "香霖堂门前林缘", "沿用梅霖妖精的通称作短篇再访；不编造正式个体姓名，也不将其设为店员。");

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        final ResourceKey<NPCRoleType> host;
        final ResourceKey<NPCRoleType> guest;
        final String title, place, caution;

        Kind(String host, String guest, String title, String place, String caution) {
            this.host = ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, ReverieDreams.id(host));
            this.guest = ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, ReverieDreams.id(guest));
            this.title = title;
            this.place = place;
            this.caution = caution;
        }

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    record Window(long ends, long nextOpening) {
        static final Codec<Window> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_LONG.fieldOf("ends").forGetter(Window::ends),
                ExtraCodecs.NON_NEGATIVE_LONG.fieldOf("next_opening").forGetter(Window::nextOpening)
        ).apply(i, Window::new));

        Window {
            if (ends < 0 || nextOpening < ends) throw new IllegalArgumentException("Invalid meeting window");
        }

        boolean active(long now) { return ends > 0 && now >= 0 && now < ends; }
        boolean canOpen(long now) { return now >= nextOpening; }
    }

    enum Result { OPENED, ACTIVE, COOLDOWN }

    static final Codec<ResidentMeetingEvents> CODEC = Codec.unboundedMap(Kind.CODEC, Window.CODEC)
            .xmap(ResidentMeetingEvents::new, state -> state.windows);
    static final SavedDataType<ResidentMeetingEvents> TYPE = new SavedDataType<>(
            ReverieDreams.id("npc_meeting_events"), ResidentMeetingEvents::new, CODEC, DataFixTypes.LEVEL);
    private final Map<Kind, Window> windows = new EnumMap<>(Kind.class);

    ResidentMeetingEvents() {}
    ResidentMeetingEvents(Map<Kind, Window> windows) { this.windows.putAll(windows); }

    private static ResidentMeetingEvents of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    static boolean active(ServerLevel level, Kind kind) {
        return of(level).window(kind).active(level.getServer().overworld().getGameTime());
    }

    static Window window(ServerLevel level, Kind kind) { return of(level).window(kind); }
    Window window(Kind kind) { return windows.getOrDefault(kind, new Window(0, 0)); }

    static Result request(ServerLevel level, Kind kind) {
        return of(level).open(kind, level.getServer().overworld().getGameTime());
    }

    Result open(Kind kind, long now) {
        if (now < 0) throw new IllegalArgumentException("Negative world time for meeting");
        var current = window(kind);
        if (current.active(now)) return Result.ACTIVE;
        if (!current.canOpen(now)) return Result.COOLDOWN;
        windows.put(kind, new Window(Math.addExact(now, DURATION), Math.addExact(now, 2 * DURATION)));
        setDirty();
        return Result.OPENED;
    }
}
