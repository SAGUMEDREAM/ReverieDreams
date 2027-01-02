// The two stages must use the same footprint. Iris can share the program with
// the Overworld. Both Gensokyo dimension types have a cloud height of 1116.
#ifdef VSH
bool rdWater = mat == 10001;
vec3 rdPos = position.xyz + cameraPosition;
#else
float rdFallMix = 0.0;
bool rdWater = water > 0.5;
vec3 rdPos = worldPos + cameraPosition;
#endif
if (rdWater && abs(cloudHeight - 1116.0) < 0.5) {
    // The entire sheet, including the sloped caps of newly spread water, shares
    // one material. The inner edge follows WaterfallSpray.edge on the lake side.
    float rdX = rdPos.x - 5346.0;
    float rdLip = 4997.0 - 0.25 * min(rdX, 28.0)
                - 0.85 * clamp(rdX - 28.0, 0.0, 20.0) - max(rdX - 48.0, 0.0) / 6.0;
    float rdInset = rdLip - rdPos.z;
    // Front faces end up to 3.4 blocks downstream. Leave room for runoff
    // around an obstruction, and fade out before reaching the flat pool.
    float rdBank = max(-rdX, rdX - 75.0);
    if (rdBank < 3.0 && abs(rdInset) < 8.0 && rdPos.y > 683.88 && rdPos.y < 764.4) {
#ifdef VSH
        // Sodium insets perpendicular fluid faces by 0.001 on different axes.
        // Give both edges exactly the same camera-relative XZ before projection.
        // Leave the flow height and any non-grid geometry intact.
        vec2 rdCorner = floor(rdPos.xz + 0.5);
        if (all(lessThan(abs(rdPos.xz - rdCorner), vec2(0.002)))) {
            position.xz = rdCorner - cameraPosition.xz;
        }
#else
        float bounds = (1.0 - smoothstep(1.0, 3.0, rdBank))
                     * (1.0 - smoothstep(6.0, 8.0, abs(rdInset)))
                     * smoothstep(683.88, 684.1, rdPos.y)
                     * (1.0 - smoothstep(764.05, 764.4, rdPos.y));
        float rim = smoothstep(762.4, 763.8, rdPos.y);
        float upstream = max(rdInset, 0.0) * rim;
        // At an oblique angle, successive exposed voxel faces skip a strip of
        // texture. Sample the same continuous sheet along the horizontal view
        // ray instead. Fade the correction near tangency and on the lake.
        vec2 rdAcross = vec2(0.88, -0.42);
        float across = dot(vec2(rdX, rdPos.z - 4997.0), rdAcross);
        vec2 ray = worldPos.xz / max(length(worldPos.xz), 0.001);
        float slope = mix(0.25, 0.85, smoothstep(26.0, 30.0, rdX));
        slope = mix(slope, 1.0 / 6.0, smoothstep(46.0, 50.0, rdX));
        float incidence = dot(ray, vec2(slope, 1.0));
        float projection = smoothstep(0.10, 0.38, abs(incidence)) * (1.0 - rim);
        float offset = (rdInset + 1.6) * sign(incidence) / max(0.10, abs(incidence));
        across += dot(ray, rdAcross) * clamp(offset, -4.0, 4.0) * projection;

        // Carry the pattern across the entire flat lip before acceleration.
        float drop = max(763.9 - rdPos.y, 0.0);
        float travel = sqrt(2.0 * drop + 4.0) - 2.0 - max(rdInset + 2.4, 0.0) * rim * 0.5;
        float flow = travel - 2.4 * frameTimeCounter;
        // Solas' noise atlas has broad swells in green and fine spray in blue.
        float swell = texture2D(noisetex, vec2(across * 0.009, flow * 0.017)).g;
        float eddy = texture2D(noisetex, vec2(across * 0.036, flow * 0.082)).g;
        // Break the foam line into tongues that carry over the brink. The
        // transition depends on position, never on the individual face normal.
        float reach = 2.5 + 2.8 * swell + eddy;
        rdFallMix = bounds * (1.0 - smoothstep(0.0, reach, upstream));
        float strand = across + (swell - 0.5) * 0.84 + (eddy - 0.5) * 0.32;
        float thread = texture2D(noisetex, vec2(strand * 0.107, flow * 0.139)).g;
        vec2 grains = texture2D(noisetex, vec2(strand * 0.012, flow * 0.011)).gb;
        // Short bursts break up the long streaks, especially in the lower fall.
        vec2 spray = texture2D(noisetex, vec2(strand * 0.183, flow * 0.62)).gb;
        float froth = smoothstep(0.42, 0.78, swell * 0.26 + eddy * 0.28 + thread * 0.34 + grains.y * 0.12);
        froth += smoothstep(0.52, 0.84, spray.x * 0.58 + thread * 0.42)
               * (0.22 + spray.y * 0.32) * smoothstep(2.0, 28.0, drop);
        float impact = 1.0 - smoothstep(0.0, 4.0 + 12.0 * swell, rdPos.y - 684.0);
        float crest = 1.0 - smoothstep(0.0, 1.0 + 3.0 * eddy, drop);
        float breaker = smoothstep(0.32, 0.71, eddy * 0.52 + spray.x * 0.48);
        float foam = clamp(froth + (impact + (0.08 + 0.64 * breaker) * crest)
                          * (0.41 + 0.55 * grains.y), 0.0, 1.0);
        vec3 body = mix(vec3(0.19, 0.43, 0.63), vec3(0.53, 0.79, 0.89), swell);
        vec3 rapids = mix(body, vec3(0.93, 0.985, 1.0), foam);
        // Keep the deep, aerated sheet dense enough to diffuse the cave lamps.
        float opacity = mix(0.997 - 0.12 * rim, 1.0, foam);
        albedo = mix(albedo, vec4(rapids, opacity), rdFallMix);
        // Keep Solas' scene illumination, shadows and distance fog. A turbulent
        // sheet has one downstream-facing normal field instead of mirror facets.
        vec3 downstream = vec3(0.38 + 0.44 * (eddy - 0.5), 0.16 + 0.18 * thread, 1.0);
        downstream.y += rim * (0.45 + upstream);
        vec3 flowNormal = normalize(mat3(gbufferModelView) * downstream);
        newNormal = normalize(mix(newNormal, flowNormal, rdFallMix));
        // Sample beyond the one-block steps so adjacent faces cannot shadow each
        // other. Keep the cliff shadows, suppress the grid of per-vertex skylight.
        worldPos += vec3(0.65, 0.0, 1.5) * rdFallMix;
        lightmap.y = mix(lightmap.y, 1.0, 0.92 * rdFallMix);
        refraction = mix(refraction, vec2(0.5) + (grains - 0.5) * 0.007, rdFallMix);
#endif
    }
}
