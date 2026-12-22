#extension GL_OES_EGL_image_external : require
precision mediump float;

uniform samplerExternalOES uCamTexture;
varying vec2 vTexCoord;

uniform int uMode;          // 0: None, 1: Pleasant Glow, 2: Sunlight Golden, 3: Sunlight Rays
uniform float uIntensity;     // 0.0 .. 1.0
uniform float uRayStrength;   // 0.0 .. 1.0
uniform vec2 uSunPos;       // normalized coordinates
uniform float uTime;

void main() {
    vec4 base = texture2D(uCamTexture, vTexCoord);

    if (uMode == 0 || uIntensity <= 0.001) {
        gl_FragColor = base;
        return;
    }

    vec3 col = base.rgb;

    // Warm pleasant base grade
    col.r = clamp(col.r * 1.08 + 0.02, 0.0, 1.0);
    col.g = clamp(col.g * 1.03 + 0.01, 0.0, 1.0);
    col.b = clamp(col.b * 0.88, 0.0, 1.0);

    vec2 delta = vTexCoord - uSunPos;
    float dist = length(delta);
    vec3 sunTint = vec3(1.0, 0.78, 0.42);

    if (uMode >= 2) {
        // Golden hour directional glow
        float glow = smoothstep(0.95, 0.0, dist);
        col = 1.0 - (1.0 - col) * (1.0 - sunTint * glow * 0.45);
    }

    if (uMode == 3) {
        // Subtle animated sunlight rays
        float angle = atan(delta.y, delta.x);
        float rays = 0.5 + 0.5 * sin(angle * 14.0 + uTime * 0.4);
        float rayMask = smoothstep(0.85, 0.05, dist) * pow(rays, 3.0);
        col += sunTint * rayMask * uRayStrength * 0.35;
    }

    // Highlight bloom
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col += sunTint * smoothstep(0.68, 1.0, luma) * (0.10 + uRayStrength * 0.12);

    vec3 outRgb = mix(base.rgb, clamp(col, 0.0, 1.0), uIntensity);
    gl_FragColor = vec4(outRgb, base.a);
}
