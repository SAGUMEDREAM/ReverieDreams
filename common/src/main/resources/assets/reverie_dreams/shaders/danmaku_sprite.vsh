#version 330

#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Origin;
layout(location = 1) in vec3 EdgeU;
layout(location = 2) in vec3 EdgeV;
layout(location = 3) in vec4 Uv01;
layout(location = 4) in vec4 Uv23;
layout(location = 5) in uint Tint;
layout(location = 6) in uint Light;
layout(location = 7) in uint Flags;
uniform mat4 View;
uniform sampler2D Sampler2;

out vec2 texCoord;
out vec4 vertexColor;
out float sphericalDistance;
out float cylindricalDistance;
out vec2 localUV;
flat out uint threat;
flat out vec4 spriteBounds;

void main() {
    vec2 corner = vec2(gl_VertexID & 1, gl_VertexID >> 1);
    localUV = corner;
    threat = Flags & 12u;
    spriteBounds = vec4(min(Uv01.xy, Uv23.xy), max(Uv01.xy, Uv23.xy));
    vec3 position = Origin + EdgeU * corner.x + EdgeV * corner.y;
    gl_Position = ProjMat * View * vec4(position, 1.0);
    texCoord = gl_VertexID == 0 ? Uv01.xy : gl_VertexID == 1 ? Uv01.zw : gl_VertexID == 2 ? Uv23.zw : Uv23.xy;
    vec4 color = vec4(float((Tint >> 16u) & 255u), float((Tint >> 8u) & 255u), float(Tint & 255u), float(Tint >> 24u)) / 255.0;
    vec3 normal = normalize(cross(EdgeU, EdgeV)) * ((Flags & 2u) == 0u ? 1.0 : -1.0);
    // The compressed plane replaces both item faces; shade the side facing the camera.
    if (dot(normal, Origin + (EdgeU + EdgeV) * 0.5) > 0.0) normal = -normal;
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normal, color)
        * sample_lightmap(Sampler2, ivec2(Light & 65535u, Light >> 16u));
    sphericalDistance = length(position);
    cylindricalDistance = max(length(position.xz), abs(position.y));
}
