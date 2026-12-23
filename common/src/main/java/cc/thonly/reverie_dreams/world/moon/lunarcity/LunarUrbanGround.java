package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Land-use materials for areas between buildings and dedicated streets. */
final class LunarUrbanGround {
    private LunarUrbanGround() {}

    /** A brass-edged moon in the central crossing, with flush kerbs at each shop. */
    static Block artisanPaving(int u, int v) {
        if (u < 15 || u > 76 || v < 72 || v > 121) return null;
        if (v >= 94 && v <= 100) {
            int x = Math.abs(u - 46), z = Math.abs(v - 97);
            int radius = x * x + z * z;
            if (radius <= 5) return Blocks.SMOOTH_QUARTZ;
            if (radius <= 10) return Blocks.WAXED_EXPOSED_CUT_COPPER;
            if (z == 3) {
                int offset = v == 94 ? Math.min(Math.abs(u - 26), Math.abs(u - 65))
                                     : Math.min(Math.abs(u - 24), Math.abs(u - 66));
                if (offset < 2) return Blocks.POLISHED_DIORITE;
                if (offset == 2) return Blocks.SEA_LANTERN;
                return Blocks.POLISHED_TUFF;
            }
            if (z == 2) return Blocks.STONE_BRICKS;
        } else if (v == 72 || v == 74 || v == 119 || v == 121) {
            return Blocks.POLISHED_TUFF;
        } else if (u == 55 || u == 56) {
            return Blocks.STONE_BRICKS;
        }
        return null;
    }

    static Block surface(int u, int v, long seed) {
        if (sampleGarden(u, v)) {
            if (sampleBeds(u, v)) return Blocks.ROOTED_DIRT;
            return v == 87 || u == 100 || u == 125 ? Blocks.STONE_BRICKS : Blocks.TUFF_BRICKS;
        }
        if (estateWalk(u, v)) {
            int distance = Math.abs(u);
            if (v == -191 || distance == 37 || distance == 52) return Blocks.STONE_BRICKS;
            if (v >= -195 && v <= -187 || distance <= 43) return Blocks.PACKED_MUD;
            return Blocks.MOSS_BLOCK;
        }
        if (instrumentTerrace(u, v)) {
            if (u == 245 || v == -18 || v == 28) return Blocks.POLISHED_DEEPSLATE;
            if (u == 221 || u == 240 || v == -15 || v == 25) return Blocks.WAXED_OXIDIZED_CUT_COPPER;
            return u >= 218 && u <= 244 ? Blocks.TUFF_BRICKS : Blocks.COARSE_DIRT;
        }
        // Paving follows the activity in each court, with the public road drawn above it.
        if (surveyYard(u, v)) {
            int compass = Math.abs(u - 109) + Math.abs(v + 61);
            if (compass == 5 || u == 109 && v <= -53 || u == 94 && v >= -51)
                return Blocks.WAXED_EXPOSED_CUT_COPPER;
            if (u == 90 || u == 99 && v >= -51 || v == -68 || u == 123)
                return Blocks.POLISHED_DEEPSLATE;
            return Blocks.TUFF_BRICKS;
        }
        if (marketYard(u, v)) {
            if (u == -79 || v == 208 || v == 183) return Blocks.POLISHED_DEEPSLATE;
            if (v == 202 || u == -66 || u == -48) return Blocks.STONE_BRICKS;
            // Lay out loading bays on both sides of the pedestrian aisle.
            if (v >= 198 && (u <= -69 || u >= -36)) {
                if (v == 198 || v == 206 || u == -69 || u == -36) return Blocks.ANDESITE;
                if (v != 202) return Blocks.SPRUCE_PLANKS;
            }
            return Blocks.PACKED_MUD;
        }
        if (herbGarden(u, v)) {
            if (herbPlot(u, v)) return Blocks.ROOTED_DIRT;
            return Blocks.TUFF_BRICKS;
        }
        if (landingShoulder(u, v)) return Blocks.DARK_OAK_PLANKS;
        if (Math.abs(u) < 57 && Math.abs(v+4) < 48) {
            // Two gravel courts continue the axial approach above the reflecting pools.
            return Math.abs(u) <= 9 || Math.abs(v-8) <= 3
                    ? Blocks.SMOOTH_STONE : Blocks.GRAVEL;
        }
        if (u >= 10 && u <= 77 && v >= 68 && v <= 132) {
            if (v >= 74 && v <= 115) return Blocks.PACKED_MUD;
            // Packing yards and tea gardens are separated by stone paths to
            // the rear gates. Small planted courts frame the public seats.
            if (streetGarden(u,v)) return Blocks.MOSS_BLOCK;
            if (v == 72 || v == 120) return Blocks.STONE_BRICKS;
            return Blocks.GRAVEL;
        }
        if (u >= -183 && u <= -152 && Math.abs(v) < 190) {
            return Math.abs(u+157) <= 6 ? Blocks.STONE_BRICKS : Blocks.COARSE_DIRT;
        }
        if (u >= 88 && u < 184 && v > -194 && v < 60) {
            // A measured stone sighting court sits next to the observatory.
            if (Math.abs(u-141) < 24 && Math.abs(v+15) < 22) {
                int axis = Math.abs(u-141);
                return axis == 0 || axis == 12 || Math.abs(v+15) == 15
                        ? Blocks.POLISHED_ANDESITE : Blocks.TUFF_BRICKS;
            }
            if (Math.abs(u-140) < 31 && Math.abs(v+105) < 19) return Blocks.COARSE_DIRT;
            if (Math.abs(u-110) < 19 && Math.abs(v+167) < 24
                    || Math.abs(u-111) < 19 && Math.abs(v-31) < 24) return Blocks.MOSS_BLOCK;
            return null;
        }
        if (u >= 88 && u < 187 && v > 68 && v < 209) {
            if (medicineBed(u,v)) return Blocks.ROOTED_DIRT;
            if (Math.abs(u-112) < 16 && Math.abs(v-115) < 15
                    || Math.abs(u-161) < 16 && Math.abs(v-174) < 15) return Blocks.GRAVEL;
            return null;
        }
        // The peach grove and the scholar gardens have bounded planting beds.
        if (v >= 218 && v <= 253 && u > -146 && u < 168) return Blocks.ROOTED_DIRT;
        if (Math.abs(u+36) <= 24 && Math.abs(v-106) < 25
                || Math.abs(u-47) <= 21 && Math.abs(v+92) <= 24
                || Math.abs(u+48) <= 21 && Math.abs(v+99) <= 22
                || Math.abs(u+113) <= 22 && Math.abs(v-30) <= 23
                || Math.abs(u-38) <= 23 && Math.abs(v-170) <= 24
                || Math.abs(u+44) <= 16 && Math.abs(v+189) <= 24) return Blocks.MOSS_BLOCK;
        if (u > 196 && u < 218 && v > -209 && v < 212)
            return Math.abs(u-204) < 12 ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT;
        if (u > -146 && u < -122 && v > -187 && v < 185) return Blocks.COARSE_DIRT;
        if (u > -71 && u < -9 && v > 140 && v < 164) return Blocks.PACKED_MUD;
        if (u > -225 && u < -194 && (Math.abs(v+151)<34 || Math.abs(v-147)<34))
            return Blocks.ANDESITE;
        return null;
    }

    /**
     * Ground-level connections between designed parcels and streets.
     * Applied only on the terrace outside lot, road, canal and ravine deck columns.
     */
    static Block publicApron(int u, int v) {
        // Match the herb-garden curb at the artisan lane and the two approaches to the apothecary.
        if (u >= 83 && u <= 136 && v >= 66 && v <= 105
                || u >= 100 && u <= 140 && v >= 104 && v <= 129
                || u >= 103 && u <= 136 && v >= 135 && v <= 158) {
            return v == 68 || v == 131 || u == 101 || u == 134
                    ? Blocks.STONE_BRICKS : Blocks.TUFF_BRICKS;
        }
        // Give the landward side of the observatory and the outdoor instrument court one stone edge.
        if (u >= 82 && u <= 128 && v >= -70 && v <= -30) {
            return u == 84 || v == -69 || v == -33 ? Blocks.POLISHED_ANDESITE : Blocks.TUFF_BRICKS;
        }
        // Continue the market approach up to the loading-yard curb and around the stalls.
        if (u >= -86 && u <= -33 && v >= 185 && v <= 212) {
            return v == 187 || v == 210 || u == -82
                    ? Blocks.ANDESITE : Blocks.PACKED_MUD;
        }
        // Use a dark gravel margin between the tiled instrument terrace and exposed moon rock.
        if (u >= 246 && u <= 250 && v >= -18 && v <= 28) {
            return u == 246 ? Blocks.POLISHED_DEEPSLATE : Blocks.TUFF;
        }
        return null;
    }

    private static boolean streetGarden(int u,int v) {
        return v >= 69 && v <= 73 && (u >= 19 && u <= 31 || u >= 52 && u <= 62)
                || v >= 117 && v <= 121 && (u >= 22 && u <= 30 || u >= 53 && u <= 69);
    }

    private static boolean sampleGarden(int u, int v) {
        return u >= 89 && u <= 136 && v >= 69 && v <= 103
                && (u <= 129 || v >= 74 && v <= 97);
    }

    private static boolean sampleBeds(int u, int v) {
        return (u >= 90 && u <= 98 || u >= 103 && u <= 110 || u >= 124 && u <= 134)
                && (v >= 72 && v <= 76 || v >= 80 && v <= 84 || v >= 89 && v <= 92 || v >= 100);
    }

    private static boolean estateWalk(int u, int v) {
        int distance = Math.abs(u);
        return distance >= 35 && v >= -197 && v <= -129
                && (distance <= 54 || distance <= 76 && v <= -177);
    }

    private static boolean instrumentTerrace(int u, int v) {
        return u >= 213 && u <= 245 && v >= -18 && v <= 28
                || u >= 224 && u <= 243 && v < -18 && v >= -52;
    }

    private static boolean medicineBed(int u,int v) {
        return u >= 91 && u <= 109 && (v >= 88 && v <= 91 || v >= 100 && v <= 103)
                || u >= 142 && u <= 160 && (v >= 151 && v <= 154 || v >= 158 && v <= 161)
                || u >= 119 && u <= 135 && (v >= 179 && v <= 182 || v >= 186 && v <= 189);
    }

    private static boolean surveyYard(int u, int v) {
        return u >= 90 && u <= 123 && v >= -68 && v <= -53
                || u >= 90 && u <= 99 && v >= -52 && v <= -31;
    }

    private static boolean marketYard(int u, int v) {
        return u >= -79 && u <= -22 && v >= 198 && v <= 208
                || u >= -79 && u <= -58 && v >= 183 && v < 198;
    }

    private static boolean herbGarden(int u, int v) {
        return u >= 89 && u <= 99 && v >= 104 && v <= 130
                || u >= 92 && u <= 116 && v >= 141 && v <= 158
                || u >= 152 && u <= 183 && v >= 189 && v <= 205;
    }

    private static boolean herbPlot(int u, int v) {
        if (v >= 104 && v <= 130)
            return u >= 91 && u <= 97 && v > 104 && v < 130 && v != 117;
        if (v <= 158)
            return (u >= 94 && u <= 102 || u >= 106 && u <= 114)
                    && (v >= 143 && v <= 147 || v >= 152 && v <= 156);
        return (u >= 155 && u <= 164 || u >= 170 && u <= 180)
                && (v >= 191 && v <= 195 || v >= 199 && v <= 203);
    }

    private static boolean landingShoulder(int u, int v) {
        int side = LunarCoast.landingDistance(v);
        return u >= -251 && u <= -244 && side >= 6 && side <= 7;
    }

    static Block planting(int u, int v, long seed) {
        if (sampleGarden(u, v) && sampleBeds(u, v) && Math.floorMod(u, 3) != 0 && (v & 1) == 0)
            return v % 4 == 0 ? Blocks.FERN : Blocks.FLOWERING_AZALEA;
        if (instrumentTerrace(u, v) && u == 245 && Math.floorMod(v, 9) == 0) return Blocks.END_ROD;
        if (landingShoulder(u, v) && LunarCoast.landingDistance(v) == 7
                && (u == -251 || u == -247)) return Blocks.DARK_OAK_FENCE;
        if (marketYard(u, v) && (v == 199 || v == 205) && (u == -73 || u == -61 || u == -29))
            return Blocks.LOOM;
        if (herbGarden(u, v) && herbPlot(u, v) && Math.floorMod(u, 3) != 0 && (v & 1) == 0)
            return v % 4 == 0 ? Blocks.FERN : Blocks.FLOWERING_AZALEA;
        if (surveyYard(u, v) && v == -66 && (u == 94 || u == 120)) return Blocks.POTTED_FERN;
        Block ground = surface(u,v,seed);
        if (ground != Blocks.MOSS_BLOCK && ground != Blocks.ROOTED_DIRT) return null;
        if (estateWalk(u, v) && Math.floorMod(u + v, 8) == 0 && Math.floorMod(v, 5) <= 1)
            return Blocks.FLOWERING_AZALEA;
        if (streetGarden(u,v)) {
            if (Math.floorMod(u,5) == 0 && Math.floorMod(v,3) == 0) return Blocks.FLOWERING_AZALEA;
            if (Math.floorMod(u,3) == 0 && Math.floorMod(v,3) == 1) return Blocks.PINK_PETALS;
        }
        if (medicineBed(u,v) && Math.floorMod(u,3) != 0 && Math.floorMod(v,2) == 0) {
            return u < 115 ? Blocks.FERN : Blocks.FLOWERING_AZALEA;
        }
        if (v > 225 || u < -85 || Math.abs(u) < 74 && v > 123) {
            // Low underplanting along the orchard runs, with clear gaps for paths.
            int row = Math.floorMod(u + Math.floorDiv(v, 19)*3, 13);
            int bed = Math.floorMod(v, 19);
            if ((row == 1 || row == 2) && bed > 3 && bed < 9) {
                return bed == 4 || bed == 8 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA;
            }
        }
        return null;
    }

    static Block foundation(LunarTemplate type, int u, int v, long seed) {
        Block parcel = surface(u,v,seed);
        if (parcel != null) return parcel;
        return switch (type) {
            case MIRROR_POOL, CRANE_POND -> Blocks.TUFF_BRICKS;
            case SCREEN_WALL, CEREMONIAL -> Blocks.STONE_BRICKS;
            default -> RDBlocks.MOON_STONE.block().asBlock();
        };
    }

    /** Leave the formal terrace on a three-wide rock path at the natural top. */
    static boolean outerTrail(int u, int v) {
        if (v < 345 || v > 381) return false;
        int center = 34 + (v - 345) / 5 + (int)Math.round(3*Math.sin((v-345)/8.0));
        return Math.abs(u-center) <= 1;
    }

    static boolean roadStep(LunarCoast coast, int u, int v) {
        int y = coast.grade(u,v);
        return coast.grade(u-1,v) > y || coast.grade(u+1,v) > y
                || coast.grade(u,v-1) > y || coast.grade(u,v+1) > y;
    }
}


