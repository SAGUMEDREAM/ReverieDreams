vec3 rd_rotate(vec4 q, vec3 p) {
    return p + 2.0 * cross(q.xyz, cross(q.xyz, p) + q.w * p);
}
void main() {
    uint at = uint(gl_InstanceID) * 12u;
    vec4 positionScale = uintBitsToFloat(uvec4(rd_data[at], rd_data[at+1u], rd_data[at+2u], rd_data[at+3u]));
    vec4 q = uintBitsToFloat(uvec4(rd_data[at+4u], rd_data[at+5u], rd_data[at+6u], rd_data[at+7u]));
    uint color = rd_data[at+8u], light = rd_data[at+9u];
    rd_iris_Position = positionScale.xyz + rd_rotate(q, iris_Position * positionScale.w);
    rd_iris_Normal = normalize(rd_rotate(q, iris_Normal));
    rd_at_tangent = vec4(normalize(rd_rotate(q, at_tangent.xyz)), at_tangent.w);
    rd_iris_Color = iris_Color.a == 0.0
        ? vec4(float((color >> 16u) & 255u), float((color >> 8u) & 255u), float(color & 255u), 255.0) / 255.0
        : iris_Color;
    rd_iris_UV1 = iris_UV1;
    rd_iris_UV2 = RD_UV2_TYPE(light & 65535u, light >> 16u);
    rd_iris_Entity = ivec3(int(rd_data[at+10u] & 65535u), int(rd_data[at+10u] >> 16u), int(rd_data[at+11u] & 65535u));
    rd_original_main();
}
