#version 450

layout(binding = 0) uniform UBO {
    mat4 view;
    mat4 projection;
    vec4 lightDir;
    vec4 ambientColor;
} ubo;

layout(binding = 1) uniform sampler2D texSampler;

layout(location = 0) in vec3 fragColor;
layout(location = 1) in vec2 fragTexCoord;
layout(location = 2) in vec3 fragNormal;
layout(location = 3) flat in vec4 fragTint;

layout(location = 0) out vec4 outColor;

void main() {
    vec4 texColor = texture(texSampler, fragTexCoord);
    vec4 baseColor = texColor * vec4(fragColor, 1.0) * fragTint;

    vec3 N = normalize(fragNormal);
    vec3 L = normalize(-ubo.lightDir.xyz);
    float diff = max(dot(N, L), 0.0) * ubo.lightDir.w;
    vec3 lighting = ubo.ambientColor.rgb + vec3(diff);

    outColor = vec4(baseColor.rgb * lighting, baseColor.a);
}
