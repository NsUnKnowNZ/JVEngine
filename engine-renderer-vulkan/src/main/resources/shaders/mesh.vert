#version 450

layout(binding = 0) uniform UBO {
    mat4 view;
    mat4 projection;
    vec4 lightDir;
    vec4 ambientColor;
} ubo;

struct InstanceData {
    mat4 model;
    vec4 tint;
    vec4 uvRect;
};

layout(set = 1, binding = 0) readonly buffer InstanceBuffer {
    InstanceData instances[];
} ssbo;

layout(push_constant) uniform PushConstants {
    mat4 model;
    vec4 tint;
    vec4 uvRect;
} push;

layout(location = 0) in vec3 inPosition;
layout(location = 1) in vec3 inNormal;
layout(location = 2) in vec3 inColor;
layout(location = 3) in vec2 inTexCoord;

layout(location = 0) out vec3 fragColor;
layout(location = 1) out vec2 fragTexCoord;
layout(location = 2) out vec3 fragNormal;
layout(location = 3) flat out vec4 fragTint;

void main() {
    mat4 model;
    vec4 tint;
    vec4 uvRect;

    if (gl_InstanceIndex > 0) {
        InstanceData inst = ssbo.instances[gl_InstanceIndex];
        model = inst.model;
        tint = inst.tint;
        uvRect = inst.uvRect;
    } else {
        model = push.model;
        tint = push.tint;
        uvRect = push.uvRect;
    }

    gl_Position = ubo.projection * ubo.view * model * vec4(inPosition, 1.0);
    fragColor = inColor;
    fragTexCoord = uvRect.xy + inTexCoord * uvRect.zw;
    fragNormal = mat3(model) * inNormal;
    fragTint = tint;
}
