#version 330 core
layout(location = 0) in vec3 VertexPosition;
out vec2 TextureCoord;
uniform vec4 UVRect;
void main() {
    gl_Position = vec4(VertexPosition, 1.0);
    TextureCoord = mix(UVRect.xy, UVRect.zw, vec2(VertexPosition.x * 0.5 + 0.5, 0.5 - VertexPosition.y * 0.5));
}
