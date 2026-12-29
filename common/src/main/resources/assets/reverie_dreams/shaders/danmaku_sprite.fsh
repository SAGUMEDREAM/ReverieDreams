#version 330

#moj_import <minecraft:fog.glsl>

uniform sampler2D Sampler0;
in vec2 texCoord;
in vec4 vertexColor;
in float sphericalDistance;
in float cylindricalDistance;
in vec2 localUV;
flat in uint threat;
flat in vec4 spriteBounds;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord);
    if (color.a < 0.1) discard;
    color *= vertexColor;
    if (threat != 0u) {
        // Sample within the current atlas tile. Keep the outline on the inside of the sprite.
        vec2 stepUV = 1.0 / vec2(textureSize(Sampler0, 0));
        vec2 low = spriteBounds.xy + stepUV * 0.5;
        vec2 high = spriteBounds.zw - stepUV * 0.5;
        float edge = min(min(texture(Sampler0, clamp(texCoord + vec2(stepUV.x, 0), low, high)).a,
                             texture(Sampler0, clamp(texCoord - vec2(stepUV.x, 0), low, high)).a),
                         min(texture(Sampler0, clamp(texCoord + vec2(0, stepUV.y), low, high)).a,
                             texture(Sampler0, clamp(texCoord - vec2(0, stepUV.y), low, high)).a));
        float core = 1.0 - smoothstep(0.07, 0.32, length(localUV - 0.5));
        color.rgb = mix(color.rgb, vec3(1.0, 0.97, 0.89), core * (threat == 12u ? 0.77 : 0.40));
        if (edge < 0.10) color.rgb = mix(color.rgb, vec3(0.12, 0.07, 0.20), 0.57);
    }
    fragColor = apply_fog(color, sphericalDistance, cylindricalDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
