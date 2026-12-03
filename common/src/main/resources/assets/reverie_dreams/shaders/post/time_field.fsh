#version 330

uniform sampler2D WorldDepth;
layout(std140) uniform TimeField {
    mat4 InverseViewProjection;
    vec4 CenterRadius;
    vec4 StrengthAndDepthMode;
};
in vec2 texCoord;
out vec4 fragColor;

void main() {
    float depth = texture(WorldDepth, texCoord).r;
    if (depth >= 1.0) discard;
    float clipZ = mix(depth * 2.0 - 1.0, depth, StrengthAndDepthMode.y);
    vec4 world = InverseViewProjection * vec4(texCoord * 2.0 - 1.0, clipZ, 1.0);
    vec3 delta = abs(world.xyz / world.w - CenterRadius.xyz);
    float distanceToCenter = max(max(delta.x, delta.z), delta.y);
    if (distanceToCenter >= CenterRadius.w) discard;
    float strength = (1.0 - smoothstep(0.75 * CenterRadius.w, CenterRadius.w, distanceToCenter)) * StrengthAndDepthMode.x;
    fragColor = vec4(vec3(strength), 1.0);
}
