package cc.thonly.reverie_dreams.world.region;

/**
 * Immutable XZ polygon with an optional Euclidean outward buffer, including its boundary.
 * Construction/storage are O(N); queries allocate nothing and reject outside the AABB in O(1).
 */
public final class Polygon2D {
    private final double[] ax, az, dx, dz, lengths, bufferedCross;
    private final double minX, maxX, minZ, maxZ, bufferSquared;

    public Polygon2D(double[] xs, double[] zs, double buffer) {
        if (xs.length < 3 || xs.length != zs.length || !Double.isFinite(buffer) || buffer < 0)
            throw new IllegalArgumentException("A polygon needs at least three XZ vertices and a finite nonnegative buffer");
        int n = xs.length;
        ax = xs.clone();az = zs.clone();dx = new double[n];dz = new double[n];lengths = new double[n];bufferedCross = new double[n];
        double x0 = Double.POSITIVE_INFINITY, x1 = Double.NEGATIVE_INFINITY;
        double z0 = Double.POSITIVE_INFINITY, z1 = Double.NEGATIVE_INFINITY, area = 0;
        bufferSquared = buffer * buffer;
        for (int i = 0; i < n; i++) {
            int j = (i+1)%n;
            if (!Double.isFinite(xs[i]) || !Double.isFinite(zs[i])) throw new IllegalArgumentException("Non-finite polygon vertex");
            x0 = Math.min(x0,xs[i]);x1 = Math.max(x1,xs[i]);z0 = Math.min(z0,zs[i]);z1 = Math.max(z1,zs[i]);
            dx[i] = xs[j]-xs[i];dz[i] = zs[j]-zs[i];lengths[i] = dx[i]*dx[i]+dz[i]*dz[i];
            bufferedCross[i] = bufferSquared*lengths[i];
            area += (xs[i]-xs[0])*(zs[j]-zs[0])-(xs[j]-xs[0])*(zs[i]-zs[0]);
        }
        if (!Double.isFinite(area) || area == 0) throw new IllegalArgumentException("Degenerate polygon");
        minX = x0-buffer;maxX = x1+buffer;minZ = z0-buffer;maxZ = z1+buffer;
    }

    public boolean contains(double x, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(z) || x<minX || x>maxX || z<minZ || z>maxZ) return false;
        boolean inside = false;
        for (int i = 0; i < ax.length; i++) {
            double px = x-ax[i], pz = z-az[i], cross = dx[i]*pz-dz[i]*px;
            double dot = px*dx[i]+pz*dz[i];
            // Endpoint/segment distances use dot and cross products, without division or square roots.
            if (dot <= 0) {
                if (px*px+pz*pz <= bufferSquared) return true;
            } else if (dot >= lengths[i]) {
                double ex = px-dx[i], ez = pz-dz[i];
                if (ex*ex+ez*ez <= bufferSquared) return true;
            } else if (cross*cross <= bufferedCross[i]) return true;
            if ((az[i]>z)!=(az[i]+dz[i]>z) && (dz[i]>0 ? cross>0 : cross<0)) inside=!inside;
        }
        return inside;
    }
}
