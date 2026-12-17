package cc.thonly.reverie_dreams.world.gensokyo.data;

import cc.thonly.reverie_dreams.world.gensokyo.data.FarmlandPlan.Run;
import cc.thonly.reverie_dreams.world.gensokyo.data.FarmlandPlan.Building;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.GZIPOutputStream;

public final class FarmlandCompiler {
    private static final int RDF2=0x52444632;
    private FarmlandCompiler() {}

    public static byte[] compile(FarmlandPlan plan, GensokyoMapData map) throws IOException {
        int width = plan.size().first(), depth = plan.size().second();
        long area = (long) width * depth;
        if (width <= 0 || depth <= 0 || area > 16_000_000) {
            throw new IOException("Invalid farmland extent");
        }
        int x0 = plan.origin().first(), z0 = plan.origin().second();
        String actualSurvey = GensokyoFarmlandTerrain.fingerprint(map, x0, z0, width, depth);
        if (!plan.terrainSha256().equals(actualSurvey)) {
            throw new IOException("Farmland terrain/roads changed; review the authoring survey: expected "
                    + plan.terrainSha256() + ", actual " + actualSurvey);
        }
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeInt(RDF2);
            out.writeInt(map.mapVersion());
            out.writeInt(plan.seaLevel());
            out.writeUTF(plan.terrainSha256());
            out.writeInt(x0);
            out.writeInt(z0);
            out.writeInt(width);
            out.writeInt(depth);
            out.writeInt(plan.runs().size());
            int previousEnd = 0;
            long seaDelta = (long) map.seaLevel() - plan.seaLevel();
            for (Run run : plan.runs()) {
                long targetY = run.y() + seaDelta;
                if (run.start() < previousEnd || run.length() <= 0 || (long) run.start() + run.length() > area
                        || run.kind() < 1 || run.kind() > 7 || run.parcel() < 0 || run.parcel() > 4095
                        || run.y() < 4 || run.y() > 32767 || targetY < map.minY() + 4
                        || targetY >= map.minY() + map.worldHeight() - 40 || (run.kind() == 1 && run.parcel() == 0)) {
                    throw new IOException("Invalid farmland run at " + run.start());
                }
                out.writeInt(run.start());
                out.writeInt(run.length());
                out.writeByte(run.kind());
                out.writeShort(run.parcel());
                out.writeShort(run.y());
                previousEnd = run.start() + run.length();
            }
            out.writeInt(plan.buildings().size());
            for (Building building : plan.buildings()) {
                out.writeUTF(building.id());
                out.writeUTF(building.variant());
                out.writeInt(building.x());
                out.writeInt(building.y());
                out.writeInt(building.z());
                out.writeInt(building.rotation());
                out.writeInt(building.width());
                out.writeInt(building.depth());
            }
        }
        return bytes.toByteArray();
    }
}
