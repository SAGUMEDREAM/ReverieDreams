#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec3 Normal;
uniform sampler2D Sampler2;

struct Instance { vec4 positionScale; vec4 rotation; uvec4 style; };
layout(std140) uniform DanmakuInstances { Instance instances[256]; };

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

vec3 rotate(vec4 q, vec3 v) { return v + 2.0 * cross(q.xyz, cross(q.xyz, v) + q.w * v); }

void main() {
    Instance instance = instances[gl_InstanceID];
    vec3 position = instance.positionScale.xyz + rotate(instance.rotation, Position) * instance.positionScale.w;
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(position);
    cylindricalVertexDistance = fog_cylindrical_distance(position);
    uint packedColor = instance.style.x;
    vec4 dye = vec4(float((packedColor >> 16u) & 255u), float((packedColor >> 8u) & 255u), float(packedColor & 255u), float(packedColor >> 24u)) / 255.0;
    vec4 color = mix(dye, vec4(1.0), Color.a);
    ivec2 light = ivec2(instance.style.y & 65535u, instance.style.y >> 16u);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, rotate(instance.rotation, Normal), color) * sample_lightmap(Sampler2, light);
    texCoord0 = UV0;
}
