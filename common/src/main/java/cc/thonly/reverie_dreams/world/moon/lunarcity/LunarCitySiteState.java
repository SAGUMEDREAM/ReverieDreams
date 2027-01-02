package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.world.moon.compat.MoonSaveUpgrade;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/** Save the first preflight decision, before the first coastal chunk is written. */
public final class LunarCitySiteState {
    private LunarCitySiteState() {}

    /** A saved, enabled city always wins. Older blocked decisions may move only to virgin terrain. */
    public static LunarCoast reserve(Path world, long seed, Stream<LunarCoast> candidates) throws IOException {
        Path file = world.resolve("data/reverie_dreams/lunar_city_v1.site");
        String saved = Files.exists(file) ? Files.readString(file).strip() : null;
        if (saved != null && (!saved.startsWith(seed + " ") ||
                !(saved.endsWith(" enabled") || saved.endsWith(" blocked-existing-chunks")))) {
            throw new IOException("Unrecognized or mismatched lunar city reservation: " + file);
        }
        Path regions = world.resolve(MoonSaveUpgrade.DIMENSION).resolve("region");
        var iterator = candidates.iterator();
        while (iterator.hasNext()) {
            LunarCoast site = iterator.next();
            String identity = seed + " " + site.x() + " " + site.z() + " " + site.turns();
            if (saved != null && saved.endsWith(" enabled")) {
                if (saved.equals(identity + " v" + LunarCoast.CURRENT_LAYOUT + " enabled")) return site;
                if (saved.equals(identity + " v4 enabled")) return site.withLayoutVersion(4);
                if (saved.equals(identity + " v3 enabled")) return site.withLayoutVersion(3);
                if (saved.equals(identity + " enabled")) return site.withLayoutVersion(2);
                continue;
            }
            if ((identity + " blocked-existing-chunks").equals(saved) || overlapsExisting(regions, site)) continue;
            Files.createDirectories(file.getParent());
            Path tmp = Files.createTempFile(file.getParent(), "lunar-city-", ".tmp");
            try {
                Files.writeString(tmp, identity + " v" + LunarCoast.CURRENT_LAYOUT + " enabled");
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(tmp);
            }
            return site;
        }
        return null;
    }

    private static boolean overlapsExisting(Path regions, LunarCoast site) throws IOException {
        if (!Files.isDirectory(regions)) return false;
        int ax = site.worldX(-1632, -1024), az = site.worldZ(-1632, -1024);
        int bx = site.worldX(368, 1024), bz = site.worldZ(368, 1024);
        int left = Math.min(ax, bx) >> 4, right = Math.max(ax, bx) >> 4;
        int north = Math.min(az, bz) >> 4, south = Math.max(az, bz) >> 4;
        for (int rx = left >> 5; rx <= right >> 5; rx++) {
            for (int rz = north >> 5; rz <= south >> 5; rz++) {
                Path region = regions.resolve("r." + rx + "." + rz + ".mca");
                if (!Files.exists(region)) continue;
                try (var in =
                        new DataInputStream(
                                new BufferedInputStream(Files.newInputStream(region)))) {
                    for (int index = 0; index < 1024; index++) {
                        int cx = rx * 32 + index % 32, cz = rz * 32 + index / 32;
                        if (in.readInt() != 0
                                && cx >= left
                                && cx <= right
                                && cz >= north
                                && cz <= south) return true;
                    }
                }
            }
        }
        return false;
    }
}
