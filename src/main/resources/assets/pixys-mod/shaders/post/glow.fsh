#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 centre = texture(InSampler, texCoord);
    if (centre.a > 0.0) {
        // Sharp silhouette, as opaque as the slider says
        fragColor = centre;
        return;
    }

    // Short, round halo: strength depends on the distance to the closest silhouette pixel
    vec2 texel = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 color = vec3(0.0);
    float best = 0.0;
    for (int x = -3; x <= 3; x++) {
        for (int y = -3; y <= 3; y++) {
            vec4 near = texture(InSampler, texCoord + vec2(x, y) * texel);
            float falloff = clamp(1.0 - (length(vec2(x, y)) - 1.0) / 2.5, 0.0, 1.0);
            float strength = near.a * falloff;
            if (strength > best) {
                best = strength;
                color = near.rgb;
            }
        }
    }
    fragColor = vec4(color, best * 0.6);
}
