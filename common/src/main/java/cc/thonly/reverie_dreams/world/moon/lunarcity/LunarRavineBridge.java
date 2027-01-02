package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.world.moon.MoonCaves;

import java.util.ArrayList;

/**
 * Survey a real lunar carver crossing perpendicular to an avenue. Keep its banks clear of
 * buildings.
 */
public record LunarRavineBridge(int u, int v, int first, int last) {
    static LunarRavineBridge survey(LunarCoast coast, int[] avenues) {
        var rows = new ArrayList<Integer>();
        for (int road : avenues) rows.add(road);
        // If a through street misses the local ravines, survey the outer orchards.
        for (int dz = 232; dz <= 280; dz += 8) {
            rows.add(dz);
            rows.add(-dz);
        }
        for (int v : rows) {
            for (int u = -130; u <= 208; u += 8) {
                if ((Math.abs(v) < 230 && Math.abs(u) < 96)
                        || (Math.abs(v) >= 230 && Math.abs(u) < 32)
                        || Math.abs(u - 190) < 22
                        || Math.abs(u - 141) < 32 && Math.abs(v + 15) < 45) continue;
                int wx = coast.worldX(u, v), wz = coast.worldZ(u, v);
                for (var passage :
                        MoonCaves.passages(
                                coast.seed(), wx >> 4, wz >> 4, (x, z) -> coast.grade(coast.localX(x, z), coast.localZ(x, z)))) {
                    if (!passage.ravine()) continue;
                    var middle = passage.cut(wx, wz, coast.grade(u, v), true);
                    if (middle == null || middle.top() - middle.bottom() < 8) continue;
                    int left = u, right = u;
                    for (int x = u - 22; x <= u + 22; x++) {
                        for (int z = v - 4; z <= v + 4; z++) {
                            if (passage.cut(
                                            coast.worldX(x, z),
                                            coast.worldZ(x, z),
                                            coast.grade(x, z),
                                            true)
                                    != null) {
                                left = Math.min(left, x);
                                right = Math.max(right, x);
                            }
                        }
                    }
                    if (coast.grade(left-3,v) == coast.grade(right+3,v)
                            && left > u - 20
                            && right < u + 20
                            && right - left <= 28
                            && left > -146
                            && right < 224) return new LunarRavineBridge(u, v, left - 2, right + 2);
                }
            }
        }
        return null;
    }

    public boolean opens(int x, int z) {
        double du = (x - u) / 23.0, dv = (z - v) / 28.0;
        return du * du + dv * dv < 1;
    }

    boolean deck(int x, int z) {
        return x >= first && x <= last && Math.abs(z - v) <= 3;
    }
}
