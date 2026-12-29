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
const vec3 paper = vec3(1.0, .972, .91);
const vec3 red = vec3(.86, .105, .205);
const vec3 rose = vec3(1.0, .52, .53);
const vec3 plum = vec3(.32, .09, .25);

float line(float d, float width) {
    return 1.0 - smoothstep(.45 * width, width, abs(d));
}

mat2 spin(float a) {
    return mat2(cos(a), sin(a), -sin(a), cos(a));
}

// Keep thin threads visible at a distance without turning them into wide stripes.
float stroke(float d, float width, float pixel) {
    return (1.0 - smoothstep(width - pixel, width + pixel, abs(d))) * min(1.0, 2.0 * width / pixel);
}

// Shimenawa. The 8-block spans and staggered rows tile across the 256-block
// coordinate wrap. Only the strands close to the player's height light up.
vec3 cord(vec3 scene, vec2 world, float height, float t, float pixel) {
    float row = floor((world.y + 1.35) * .25);
    float x = world.x + 2.0 * row - 1.0;
    float arc = TAU * x / 8.0;
    float wind = sin(arc + t);
    float sag = .35 * cos(arc) + .07 * wind;
    float y = world.y - (4.0 * row + .65) - sag;
    float presence = 1.0 - smoothstep(.55, 3.1, abs(height - y - .65));
    if (presence <= 0.0 || y < -.88 || y > .52) return scene;

    float light = .5 + .5 * sin(arc * 2.0 - 1.5 * t);
    float trail = y + .14 * sin(arc * 2.0 + .45 * wind);
    vec3 color = mix(scene, rose, .23 * line(y, .17));
    color = mix(color, paper, (.23 + .42 * light) * stroke(trail, .009, pixel));
    float braid = smoothstep(.42, .62, sin(48.0 * arc + 64.0 * y)) * (1.0 - smoothstep(.012, .042, pixel));
    color = mix(color, mix(plum, red, .58 + .42 * braid), stroke(y, .029, pixel));
    color = mix(color, mix(rose, paper, light), stroke(y - .019, .010, pixel));

    // Small looped knots, alternating with folded paper streamers. The top
    // stays on the cord while the free end sways in the breeze.
    float knot = mod(x + 4.0, 8.0) - 4.0;
    float dx = mod(x + 1.0, 2.0) - 1.0;
    if (abs(dx) < .45) {
        float down = -y + dx * (.275 * sin(arc) - .055 * cos(arc + t));
        float u = dx - down * (.15 * wind + .18 * down);
        if (abs(knot) < .45) {
            float loop = abs(abs(dx) - .152) + 1.55 * abs(y - .38 * abs(dx)) - .149;
            float tail = abs(u) - .058 - .42 * down;
            float ties = stroke(tail, .033, pixel) * smoothstep(-.02, .02, down) *
                         (1.0 - smoothstep(.29,.32,down + .48 * tail));
            color = mix(color, red, max(stroke(loop, .027, pixel), ties));
            color = mix(color, paper, stroke(loop - .014, .008, pixel));
        } else {
            float fold = (down + .27 * u) * 7.0;
            float stepIndex = clamp(floor(fold), 0.0, 3.0);
            float edge = abs(u - .074 * mod(stepIndex, 2.0) + .026);
            float sheet = stroke(edge, .073, pixel) * smoothstep(-.02,.02,fold) *
                          (1.0 - smoothstep(3.86,4.0,fold));
            vec3 white = mix(paper, vec3(.86,.77,.85), .65 * mod(stepIndex, 2.0));
            color = mix(color, white, sheet);
            color = mix(color, red, sheet * stroke(fold - .48, .10, 7.0 * pixel));
        }
        float pin = abs(dx) + abs(y);
        color = mix(color, red, stroke(pin, .102, pixel));
        color = mix(color, paper, stroke(pin, .052, pixel));
    }
    return mix(scene, color, presence);
}

// The seal parts briefly, then reforms. The eye and the yin-yang never
// occupy the same space at the same time.
vec3 contact(vec3 color, vec2 p, float age, float pixel) {
    float r = length(p);
    vec2 q = spin(.48 - 1.8 * age) * p;
    vec2 n = q / max(.001, r);
    float sweep = abs(n.x);
    float rim = r - (.76 + .16 * n.x * n.y);
    color = mix(color, rose, .28 * line(rim, .16) * sweep);
    color = mix(color, mix(red, paper, smoothstep(-.01,.03,rim)),
                stroke(rim, .046 * sweep, pixel));
    color = mix(color, paper, stroke(r - .94, .012, pixel) * (1.0 - sweep));
    vec2 tip = abs(q) - vec2(.76, 0.0);
    color = mix(color, paper, line(abs(tip.x) + .66 * tip.y, .115));

    float part = smoothstep(.28,.58,age) * (1.0 - smoothstep(1.28,1.65,age));
    float seal = 1.0 - smoothstep(.0,.5,part);
    if (seal > 0.0) {
        vec2 orb = spin(1.35 * age - .6) * p / (.49 - .19 * part);
        float lobe = length(vec2(orb.x, abs(orb.y) - .5));
        float side = mix(sign(orb.y), sign(orb.x), smoothstep(.47,.53,lobe));
        side *= 2.0 * smoothstep(.125,.18,lobe) - 1.0;
        float edge = length(orb) - 1.0;
        vec3 disc = mix(red, paper, .5 + .5 * side);
        color = mix(color, paper, seal * stroke(edge - .026, .044, 2.0 * pixel));
        color = mix(color, disc, seal * (1.0 - smoothstep(-.04,.0,edge)));
    } else {
        float opening = smoothstep(.5,1.0,part);
        vec2 slit = spin(-.13) * p / .58;
        slit.y /= max(.01, opening);
        vec2 uv = vec2(slit.y / .93, slit.x / 3.15) + .5;
        if (all(greaterThan(uv, vec2(0.0))) && all(lessThan(uv, vec2(1.0)))) {
            vec4 gap = texture(Gap, uv);
            color = mix(color, gap.rgb, gap.a * opening);
            float lid = abs(slit.y) + .34 * pow(abs(slit.x), 1.65);
            vec3 eye = mix(red, paper, smoothstep(.127,.155,length(slit)));
            eye = mix(eye, vec3(.14,.03,.20), line(length(slit * vec2(1.5,.65)), .105));
            eye = mix(eye, paper, line(length(slit - vec2(-.043,.052)), .033));
            color = mix(color, eye, opening * (1.0 - smoothstep(.152,.185,lid)));
        }
    }
    return color;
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
    float t = Edges.w * (TAU / 6.0);
    float age = EyeAge.w;
    float nearVeil = 1.0 - smoothstep(.5, 13.0, d);
    float fade = (1.0 - smoothstep(7.0, 18.0, reach)) * (1.0 - smoothstep(16.0, 48.0, d));
    float strength = TintScale.a * fade * .72;
    vec2 world = vec2(dot(p.xz, vec2(outward.y, -outward.x)) + Phase.z, p.y + Phase.y);
    vec2 phase = world * (TAU / 256.0);
    float wave = sin(phase.x * 24.0 + t * .6) + .48 * sin(phase.x * 59.0 - t * .8 + phase.y * 31.0);
    float flow = sin(phase.y * 45.0 + wave + t * .4);
    float breeze = sin(phase.y * 23.0 - phase.x * 10.0 + t * .5 + wave * .43);
    float shimmer = (.5 + .5 * flow) * (.5 + .5 * breeze);
    // Slow, broken vertical folds catch the light at different heights.
    float strand = phase.x * 48.0 + .46 * sin(phase.y * 9.0 + t * .5) + wave * .64;
    float gauze = .5 + .5 * sin(strand + .58 * sin(2.0 * strand - t * .5));
    float thread = line(gauze, .045) * (.5 + .5 * breeze);
    vec2 bend = vec2(flow, wave * .62) * (.6 + shimmer);

    float pixel = 1.6 / float(textureSize(Scene, 0).y);
    vec2 glyph = vec2(0.0);
    float radius = 100.0;
    float pulse = 0.0;
    float ripple = 0.0;
    if (age >= 0.0) {
        // Use the bisector for the seal at corners, the actual wall for depth.
        float blend = smoothstep(-1.0, 1.0, side);
        vec2 normal = normalize(outward * vec2(1.0 - blend, blend));
        vec2 anchor = walls * vec2(1.0 - max(side, 0.0), 1.0 + min(side, 0.0));
        vec2 axis = vec2(normal.y, -normal.x);
        float plane = dot(anchor - EyeAge.xz, normal);
        float along = dot(dir.xz, normal);
        if (plane * along > .0001) {
            vec3 point = EyeAge.xyz + dir * (plane / along);
            float size = clamp(abs(plane) * .235, .07, 1.0);
            glyph = vec2(dot(point.xz - anchor, axis), point.y) / size;
            radius = length(glyph);
            pulse = 1.0 - smoothstep(1.58, 2.4, age);
            float ring = radius - (age * 3.45 + .55);
            ripple = (1.0 - smoothstep(.12, 1.15, age)) * line(ring, .155);
            bend += glyph / max(.01, radius) * ripple * 3.2;
        }
    }
    vec2 uv = texCoord + bend * vec2(.0018, .0026) * nearVeil * strength;
    // Do not drag foreground silhouettes into the refracted scenery.
    float other = texture(WorldDepth, uv).r;
    if (other < 1.0 && length(reconstruct(uv, other)) < dist) uv = texCoord;
    vec4 scene = texture(Scene, uv);
    float glow = (.6 + .4 * nearVeil) * smoothstep(.25, 2.0, dist);
    vec3 silk = mix(vec3(.79, .56, .96), TintScale.rgb, .32 + .58 * shimmer);
    vec3 color = mix(scene.rgb, silk, nearVeil * .065 + glow * (.07 + .32 * gauze) * (.38 + .62 * shimmer));
    color = mix(color, paper, glow * (.19 * thread + .12 * shimmer));

    // Rise by a whole number of 16-cell cycles before the clock wraps.
    vec2 cell = world * vec2(.5, .25) + vec2(.075 * wave, -Edges.w * (192.0 / 3600.0));
    float seed = dot(floor(cell), vec2(2.0, 5.0)) * (TAU / 16.0);
    vec2 mote = (fract(cell) - .5) * vec2(2.0, 4.0) - vec2(.58 * cos(seed), 1.5 * sin(seed));
    float twinkle = .5 + .5 * sin(seed + t * 1.5);
    float star = abs(mote.x) + abs(mote.y) * .46;
    float flare = line(star, .065) + .3 * line(length(mote), .18);
    color = mix(color, paper, glow * twinkle * min(1.0, flare));

    // Fade the world-scale thread out before it can fill the first-person view.
    float visible = smoothstep(.48, 1.65, dist);
    if (visible > 0.0) {
        float facing = abs(hit.x < hit.y ? dir.x : dir.z);
        float footprint = pixel * dist / max(.25, facing);
        color = mix(color, cord(color, world, p.y, t, footprint), visible);
    }
    if (pulse > 0.0) {
        vec2 n = glyph / max(.01, radius);
        float crest = abs(dot(n, vec2(.8, .6)));
        color = mix(color, mix(rose, paper, crest), .54 * ripple * crest);
        if (radius < 1.2) color = mix(color, contact(color, glyph, age, pixel * 3.0), pulse);
        if (radius > .98 && radius < 2.7) {
            float angle = atan(glyph.y, glyph.x) + age * .36;
            float sector = floor(angle * 9.0 / TAU + .5);
            float offset = cos(sector * TAU * 4.0 / 9.0);
            float radial = radius - 1.16 - age * (.30 + .23 * offset);
            float tangent = fract(angle * 9.0 / TAU + .5) - .5;
            float spark = line(abs(radial) * .45 + abs(tangent), .038);
            color = mix(color, paper, spark * pulse * (.7 + .3 * sin(offset * 5.0 + age * 8.0)));
        }
    }
    fragColor = vec4(mix(scene.rgb, color, strength), scene.a);
}
