package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/** Daily notes belong to one press, not to a global feed. Old issues keep their own text and map id. */
public final class Newsroom {
    static final int RUN_SIZE = 4;
    public enum Event { DELIVERY, ALARM, BATTLE }
    private long edition = Long.MIN_VALUE;
    private long date = Long.MIN_VALUE;
    private int freight, alarms, battles;
    private MapId photo;
    private Component subject;
    private BlockPos location;

    static long day(ServerLevel level) {
        return Math.floorDiv(level.getOverworldClockTime(), 24000L);
    }

    static String title(long day) { return "Bunbunmaru " + (day + 1); }

    private void roll(long today) {
        if (date == today) return;
        date = today;
        freight = alarms = battles = 0;
        photo = null;
        subject = null;
        location = null;
    }

    public static void record(ServerLevel level, BlockPos pos, Event event, int amount) {
        if (amount <= 0) return;
        for (var station : TenguWork.stations(level, pos, 32)) {
            if (station.news == null) continue;
            var desk = station.news;
            desk.roll(day(level));
            switch (event) {
                case DELIVERY -> desk.freight += amount;
                case ALARM -> desk.alarms++;
                case BATTLE -> desk.battles++;
            }
            station.setChanged();
        }
    }

    boolean file(long today, MapId id, Component name, BlockPos pos) {
        if (edition >= today) return false;
        roll(today);
        if (photo != null) return false;
        photo = id;
        subject = name;
        location = pos.immutable();
        return true;
    }

    boolean published(long today) { return edition >= today; }

    private static Component text(String key, Object... values) {
        return Component.translatable("tengu.reverie_dreams.news." + key, values);
    }

    private static Component heading(String key) {
        return text(key).copy().withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
    }

    /** Player originals stay on the input side. Never copy arbitrary item components or executable book text. */
    ItemStack compose(ServerLevel level, ItemStack story, ItemStack picture, boolean automatic) {
        long today = day(level);
        roll(today);
        boolean reprint = story.is(RDTenguItems.NEWSPAPER.asItem());
        var source = story.get(DataComponents.WRITTEN_BOOK_CONTENT);
        var map = automatic ? photo : (reprint ? story : picture).get(DataComponents.MAP_ID);
        if (map != null) {
            var data = level.getMapData(map);
            if (data == null || !data.locked) return ItemStack.EMPTY;
        }
        var issue = RDTenguItems.NEWSPAPER.createStack();
        if (map != null) issue.set(DataComponents.MAP_ID, map);
        if (reprint && source != null) {
            issue.set(DataComponents.WRITTEN_BOOK_CONTENT, source);
            issue.copyFrom(DataComponents.CUSTOM_NAME, story);
            issue.copyFrom(DataComponents.LORE, story);
            return issue;
        }
        String serial = Long.toString(today+1);
        var name = text("issue", serial);
        var pages = new ArrayList<Filterable<Component>>();
        var cover = name.copy().withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        var body = Component.empty().append(cover).append("\n").append(text("edition", serial)).append("\n\n");
        String author = source == null ? "文々。新聞" : source.author();
        if (source != null) {
            body.append(Component.literal(source.title().filtered().orElse(source.title().raw())).withStyle(ChatFormatting.BOLD))
                    .append("\n").append(text("by", author)).append("\n\n");
        }
        if (map != null) {
            body.append(heading("photo")).append("\n");
            if (automatic && subject != null) body.append(text("subject", subject));
            else body.append(Component.literal(picture.getHoverName().getString()));
            if (automatic && location != null)
                body.append("\n").append(text("location", location.getX(), location.getZ()));
        }
        pages.add(Filterable.passThrough(body));
        var notes = Component.empty().append(heading("town")).append("\n\n");
        if (freight > 0) notes.append(text("freight", freight)).append("\n");
        if (alarms > 0) notes.append(text("alarm", alarms)).append("\n");
        if (battles > 0) notes.append(text("battle", battles)).append("\n");
        notes.append("\n").append(text(level.isThundering() ? "storm" : level.isRaining() ? "rain" : "fair"));
        pages.add(Filterable.passThrough(notes));
        if (source != null) {
            for (var page : source.pages())
                pages.add(page.map(c -> Component.literal(c.getString())));
        }
        issue.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(title(today)), author, 0, List.copyOf(pages), true));
        issue.set(DataComponents.CUSTOM_NAME, name);
        issue.set(DataComponents.LORE, new ItemLore(List.of(text(map == null ? "text" : "read"))));
        return issue;
    }

    /** With no camera client available, run a text edition shortly before the evening meal. */
    boolean printDaily(ServerLevel level, TenguStationEntity press) {
        long today = day(level);
        int now = Math.floorMod(level.getOverworldClockTime(), 24000);
        if (published(today) || now < 1000 || now >= 12000 || (date != today || photo == null) && now < 9500) return false;
        int paper = press.find(false, s -> s.is(Items.PAPER));
        int ink = press.find(false, s -> s.is(Items.INK_SAC));
        if (paper < 0 || ink < 0) return false;
        var issue = compose(level, ItemStack.EMPTY, ItemStack.EMPTY, true);
        int copies = Math.min(RUN_SIZE, press.getItem(paper).getCount());
        if (issue.isEmpty() || !press.insert(true, issue.copyWithCount(copies))) return false;
        press.removeItem(paper, copies);
        press.removeItem(ink, 1);
        edition = today;
        press.setChanged();
        return true;
    }

    void save(ValueOutput out) {
        out.putLong("Edition", edition);
        out.putLong("NewsDate", date);
        out.putInt("Freight", freight);
        out.putInt("Alarms", alarms);
        out.putInt("Battles", battles);
        if (photo != null) {
            out.store("NewsPhoto", MapId.CODEC, photo);
            out.store("Subject", ComponentSerialization.CODEC, subject);
            out.store("Scene", BlockPos.CODEC, location);
        }
    }

    void load(ValueInput in) {
        edition = in.getLongOr("Edition", Long.MIN_VALUE);
        date = in.getLongOr("NewsDate", Long.MIN_VALUE);
        freight = in.getIntOr("Freight", 0);
        alarms = in.getIntOr("Alarms", 0);
        battles = in.getIntOr("Battles", 0);
        subject = in.read("Subject", ComponentSerialization.CODEC).orElse(null);
        location = in.read("Scene", BlockPos.CODEC).orElse(null);
        photo = subject != null && location != null ? in.read("NewsPhoto", MapId.CODEC).orElse(null) : null;
    }
}
