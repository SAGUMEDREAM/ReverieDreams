#version 330

uniform sampler2D WorldDepth;
uniform sampler2D Scene;
uniform sampler2D Gap;

layout(std140) uniform Veil {
    mat4 InverseViewProjection;
    vec4 EyeAge;       // camera relative to the eye/contact point, seconds since impact
    vec4 Edges;        // signed distances from that point to the X/Z planes, clearance, time
    vec4 TintScale;
    vec4 Phase;        // depth mode, vertical and tangential world offsets
};

in vec2 texCoord;
out vec4 fragColor;

const float TAU = 6.2831853;
const vec3 paper = vec3(1.0, .966, .88);
const vec3 red = vec3(.89, .13, .26);

float line(float d, float width) {
    return 1.0 - smoothstep(.45 * width, width, abs(d));
}

mat2 spin(float a) {
    return mat2(cos(a), sin(a), -sin(a), cos(a));
}

// A double ring, eight paper talismans and a red/white yin-yang seal.
vec3 seal(vec3 color, vec2 p, float t, float alpha) {
    float r = length(p);
    float a = atan(p.y, p.x) + .13 * t;
    float arc = .5 + .5 * cos(8.0 * a);
    color = mix(color, red, alpha * (.75 * line(r - .86, .029) + .36 * line(r - .99, .013)));
    color = mix(color, paper, alpha * (line(r - .89, .012) + line(r - .71, .014) * smoothstep(.1,.3,arc)));
    vec2 tile = vec2(r - .865, (fract(a * 8.0 / TAU + .5) - .5) * .68);
    float tag = max(abs(tile.x) / .158, abs(tile.y) / .049);
    color = mix(color, paper, alpha * (1.0 - smoothstep(.91, 1.0, tag)));
    float mark = min(abs(tile.x) + abs(tile.y), abs(abs(tile.x) - .081) + abs(tile.y));
    color = mix(color, red, alpha * (1.0 - smoothstep(.024, .036, mark)));
    vec2 q = spin(.5 * t) * p / .43;
    float lobes = length(vec2(q.x, abs(q.y) - .5));
    float side = mix(sign(q.y), sign(q.x), smoothstep(.48,.52,lobes));
    side *= 2.0 * smoothstep(.12,.17,lobes) - 1.0;
    color = mix(color, mix(red, paper, .5 + .5 * side), alpha * (1.0 - smoothstep(.415,.43,r)));
    return mix(color, paper, alpha * line(r - .465, .018));
}

vec3 reconstruct(vec2 uv, float depth) {
    vec4 v = InverseViewProjection * vec4(uv * 2.0 - 1.0, mix(depth * 2.0 - 1.0, depth, Phase.x), 1.0);
    return v.xyz / v.w;
}

void main() {
    vec3 dir = normalize(reconstruct(texCoord, .5));
    vec2 walls = Edges.xy;
    vec2 outward = sign(walls);
    vec2 hit = (walls - EyeAge.xz) / (dir.xz + vec2(1e-8));
    // One intersection even in a corner. A third-person camera may be outside the rectangle.
    if (hit.x <= 0.0 || (EyeAge.z + dir.z * hit.x - walls.y) * outward.y > 0.0) hit.x = 1e6;
    if (hit.y <= 0.0 || (EyeAge.x + dir.x * hit.y - walls.x) * outward.x > 0.0) hit.y = 1e6;
    float dist = min(hit.x, hit.y);
    if (dist > 70.0) discard;
    float depth = texture(WorldDepth, texCoord).r;
    if (depth < 1.0 && length(reconstruct(texCoord, depth)) < dist) discard;

    vec3 p = EyeAge.xyz + dir * dist;
    // Unfold adjoining faces into a single continuous horizontal coordinate.
    float u = dot(p.xz, vec2(outward.y, -outward.x));
    float nearest = min(abs(walls.x), abs(walls.y));
    float side = clamp((abs(walls.x) - abs(walls.y)) / max(.25, nearest), -1.0, 1.0);
    u += outward.x * outward.y * side * nearest;
    vec2 local = vec2(u, p.y);
    float reach = length(local);
    if (reach > 18.0) discard;
    float d = Edges.z;
    float t = Edges.w;
    float age = EyeAge.w;
    float nearVeil = 1.0 - smoothstep(.5, 13.0, d);
    float fade = (1.0 - smoothstep(7.0, 18.0, reach)) * (1.0 - smoothstep(16.0, 48.0, d));
    float strength = TintScale.a * fade;
    vec3 tint = TintScale.rgb;
    vec2 world = vec2(dot(p.xz, vec2(outward.y, -outward.x)) + Phase.z, p.y + Phase.y);
    vec2 phase = world * (TAU / 256.0);
    float wave = sin(phase.x * 24.0 + t * .65) + .48 * sin(phase.x * 59.0 - t * .86 + phase.y * 31.0);
    float flow = sin(phase.y * 45.0 + wave + t * .4);
    float breeze = sin(phase.y * 23.0 - phase.x * 10.0 + t * .51 + wave * .43);
    float thread = line(flow, .05) * pow(max(0.0, breeze), 4.0);
    float shimmer = (.5 + .5 * flow) * (.5 + .5 * breeze);

    // Use the bisector as the seal's plane at corners. Keep the actual wall
    // intersection above for depth, even where the seal spans both faces.
    float blend = smoothstep(-1.0, 1.0, side);
    vec2 normal = normalize(outward * vec2(1.0 - blend, blend));
    vec2 anchor = walls * vec2(1.0 - max(side, 0.0), 1.0 + min(side, 0.0));
    vec2 axis = vec2(normal.y, -normal.x);
    float plane = dot(anchor - EyeAge.xz, normal);
    float along = dot(dir.xz, normal);
    float travel = plane / (abs(along) < .001 ? .001 : along);
    vec3 point = EyeAge.xyz + dir * travel;
    float size = clamp(abs(plane) * .30, .09, 1.24);
    vec2 glyph = vec2(dot(point.xz - anchor, axis), point.y) / size;
    float radius = travel > 0.0 ? length(glyph) : 100.0;
    float pulse = age < 0.0 ? 0.0 : 1.0 - smoothstep(1.45, 2.4, age);
    float ring = radius - (age * 2.85 + .38);
    float ripple = pulse * line(ring, .068);
    vec2 bend = vec2(flow, wave * .62) * (.6 + shimmer) + glyph / max(.01, radius) * ripple * 3.2;
    vec2 uv = texCoord + bend * vec2(.0018, .0026) * nearVeil * strength;
    // Do not drag foreground silhouettes into the refracted scenery.
    float other = texture(WorldDepth, uv).r;
    if (other < 1.0 && length(reconstruct(uv, other)) < dist) uv = texCoord;
    vec4 scene = texture(Scene, uv);
    vec3 color = mix(scene.rgb, tint, .039 + nearVeil * (.035 + .115 * shimmer));
    color = mix(color, paper, nearVeil * thread * .36);
    color = mix(color, mix(red, paper, smoothstep(-.04,.03,ring)), .38 * ripple);
    color = mix(color, paper, .23 * pulse * line(ring + .09, .014));
    if (radius < 1.1) {
        float idle = .27 * (1.0 - smoothstep(.4, 6.0, d)) * (.78 + .22 * sin(1.7 * t));
        color = seal(color, glyph, t, max(idle, pulse * .89));
    }
    if (age >= 0.0 && age < 2.4) {
        // A few small glints orbit the rim, never the center of the player's view.
        float angle = atan(glyph.y, glyph.x) + age * .36;
        float sector = floor(angle * 9.0 / TAU + .5);
        float phaseOffset = cos(sector * TAU * 4.0 / 9.0);
        float radial = radius - 1.16 - age * (.23 + .14 * phaseOffset);
        float tangent = fract(angle * 9.0 / TAU + .5) - .5;
        float spark = 1.0 - smoothstep(.022,.041, abs(radial) * .62 + abs(tangent));
        color = mix(color, paper, spark * pulse * (.7 + .3 * sin(phaseOffset * 5.0 + age * 8.0)));
        float openAmount = smoothstep(.14, .52, age) * (1.0 - smoothstep(1.52, 2.29, age));
        vec2 slit = spin(-.13) * glyph;
        vec2 gapUv = vec2(slit.y / (.93 * max(openAmount, .001)), slit.x / 3.15) + .5;
        if (travel > 0.0 && all(greaterThan(gapUv, vec2(0.0))) && all(lessThan(gapUv, vec2(1.0)))) {
            vec4 gap = texture(Gap, gapUv);
            color = mix(color, gap.rgb, gap.a * smoothstep(0.0,.16,openAmount));
            // A single blinking eye within the existing portal's dark center.
            vec2 iris = vec2(slit.x, slit.y / max(.03, openAmount));
            float blink = smoothstep(.28, .64, age) * (1.0 - smoothstep(1.44, 1.88, age));
            float lid = abs(iris.y) + .32 * pow(abs(iris.x), 1.65);
            float almond = 1.0 - smoothstep(.152 * blink, .165 * blink + .002, lid);
            vec3 eye = mix(paper, vec3(.93,.29,.34), 1.0 - smoothstep(.124,.137,length(iris)));
            eye = mix(eye, vec3(.14,.03,.20), 1.0 - smoothstep(.062,.074,length(iris * vec2(1.45,.66))));
            eye = mix(eye, paper, 1.0 - smoothstep(.018,.028,length(iris - vec2(-.043,.052))));
            color = mix(color, eye, almond * blink);
        }
    }
    fragColor = vec4(mix(scene.rgb, color, strength), scene.a);
}
