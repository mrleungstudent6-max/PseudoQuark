#version 110

uniform sampler2D DiffuseSampler;
uniform vec3 RedMatrix;
uniform vec3 GreenMatrix;
uniform vec3 BlueMatrix;

varying vec2 texCoord;

void main() {
    vec3 c = texture2D(DiffuseSampler, texCoord).rgb;
    gl_FragColor = vec4(clamp(vec3(dot(c, RedMatrix), dot(c, GreenMatrix), dot(c, BlueMatrix)), 0.0, 1.0), 1.0);
}
