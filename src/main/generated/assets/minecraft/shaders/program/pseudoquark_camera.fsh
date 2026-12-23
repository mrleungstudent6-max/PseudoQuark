#version 150

uniform sampler2D DiffuseSampler;
uniform vec3 RedMatrix;
uniform vec3 GreenMatrix;
uniform vec3 BlueMatrix;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    fragColor = vec4(clamp(vec3(dot(c, RedMatrix), dot(c, GreenMatrix), dot(c, BlueMatrix)), 0.0, 1.0), 1.0);
}
