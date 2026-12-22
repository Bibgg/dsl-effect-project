#extension GL_OES_EGL_image_external : require
precision mediump float;

uniform samplerExternalOES uCamTexture;
varying vec2 vTexCoord;

uniform int uMode;          // 0: None, 1: Mixing Light, 2: Sunlight, 3: Soft Bloom
uniform float uIntensity;
uniform float uRayStrength;
uniform vec2 uSunPos;        // normalized, draggable sunlight centre
uniform float uTime;

void main() {
    vec4 base = texture2D(uCamTexture, vTexCoord);
    if (uMode == 0 || uIntensity <= 0.001) {
        gl_FragColor = base;
        return;
    }

    vec3 col = base.rgb;
    vec2 delta = vTexCoord - uSunPos;
    float dist = length(delta);
    vec3 warm = vec3(1.0, 0.78, 0.52);

    if (uMode == 1) {
        // Mixing Light: balanced warm/cool fill with gentle contrast lift.
        float luminance = dot(col, vec3(0.299, 0.587, 0.114));
        vec3 warmFill = col * vec3(1.10, 1.045, 0.94) + vec3(0.025, 0.012, 0.0);
        vec3 coolFill = col * vec3(0.96, 1.025, 1.10) + vec3(0.0, 0.008, 0.02);
        col = mix(coolFill, warmFill, smoothstep(0.18, 0.82, luminance));
        col += vec3(0.018) * (1.0 - abs(luminance - 0.5));
    } else if (uMode == 2) {
        // Sunlight: the glow and rays follow the user-draggable sun position.
        float glow = 1.0 - smoothstep(0.02, 0.78, dist);
        float angle = atan(delta.y, delta.x);
        float rayPattern = 0.5 + 0.5 * cos(angle * 12.0 + uTime * 0.18);
        float rays = pow(rayPattern, 5.0) * (1.0 - smoothstep(0.10, 0.95, dist));
        col += warm * (glow * 0.30 + rays * uRayStrength * 0.22);
        col.r *= 1.0 + glow * 0.08;
        col.g *= 1.0 + glow * 0.035;
    } else if (uMode == 3) {
        // Soft Bloom: restrained highlight bloom without a hard sun hotspot.
        float luminance = dot(col, vec3(0.299, 0.587, 0.114));
        float highlights = smoothstep(0.48, 0.96, luminance);
        float softLift = smoothstep(0.05, 0.95, luminance);
        col = mix(col, col * vec3(1.045, 1.025, 1.015) + vec3(0.035, 0.026, 0.02),
                  0.45 + 0.25 * softLift);
        col += vec3(1.0, 0.88, 0.72) * highlights * 0.10;
    }

    gl_FragColor = vec4(mix(base.rgb, clamp(col, 0.0, 1.0), uIntensity), base.a);
}
