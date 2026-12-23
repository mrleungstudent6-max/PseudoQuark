#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform CameraConfig {
    vec3 RedMatrix;
    vec3 GreenMatrix;
    vec3 BlueMatrix;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    fragColor = vec4(clamp(vec3(dot(c, RedMatrix), dot(c, GreenMatrix), dot(c, BlueMatrix)), 0.0, 1.0), 1.0);
}
