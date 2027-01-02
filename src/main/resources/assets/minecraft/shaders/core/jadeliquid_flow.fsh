#version 150

in vec2 vLocal;

uniform float SizeX;
uniform float SizeY;
uniform float PxScale;
uniform float Radius;
uniform float Time;
uniform float Alpha;
uniform float Hover;
uniform float Band;
uniform float Edge;
uniform float Speed;

uniform float PaperR;
uniform float PaperG;
uniform float PaperB;
uniform float Paper2R;
uniform float Paper2G;
uniform float Paper2B;
uniform float LineR;
uniform float LineG;
uniform float LineB;
uniform float GlowR;
uniform float GlowG;
uniform float GlowB;

out vec4 fragColor;

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    vec2 size = vec2(max(SizeX, 1.0), max(SizeY, 1.0));
    vec2 c = size * 0.5;
    vec2 p = vLocal;
    float r = min(Radius, min(c.x, c.y));
    float d = sdRoundBox(p - c, c, r);
    float aa = 1.0 / max(PxScale, 1.0);
    float inside = 1.0 - smoothstep(-aa, 0.0, d);
    if (inside <= 0.002) {
        discard;
    }

    vec3 paper = vec3(PaperR, PaperG, PaperB);
    vec3 paper2 = vec3(Paper2R, Paper2G, Paper2B);
    vec3 line = vec3(LineR, LineG, LineB);
    vec3 glow = vec3(GlowR, GlowG, GlowB);

    // 纸面：自上而下的轻微渐变
    float v = clamp(p.y / size.y, 0.0, 1.0);
    vec3 col = mix(paper, paper2, 0.55 * v);

    // 斜向流动光带：沿 -20 度方向推进，速度以像素每秒计
    float diag = p.x * 0.94 + p.y * 0.34;
    float span = size.x * 0.94 + size.y * 0.34;
    float period = span + 180.0;
    float u = mod(diag - Time * Speed, period);
    float wide = smoothstep(0.0, 46.0, u) * (1.0 - smoothstep(46.0, 150.0, u));
    float narrow = smoothstep(170.0, 196.0, u) * (1.0 - smoothstep(196.0, 232.0, u));
    float crest = smoothstep(196.0, 208.0, u) * (1.0 - smoothstep(208.0, 220.0, u));
    float band = (wide * 0.26 + narrow * 0.42 + crest * 0.34) * Band;
    col = mix(col, glow, clamp(band, 0.0, 0.85));

    // 描边与沿周长流动的流光
    float ring = 1.0 - smoothstep(0.0, aa * 1.2, abs(d + 0.5 * aa));
    float ang = atan(p.y - c.y, p.x - c.x) / 6.2831853 + 0.5;
    float phase = fract(ang * 2.0 - Time * 0.18);
    float head = smoothstep(0.0, 0.30, phase) * (1.0 - smoothstep(0.30, 0.85, phase));
    float edgeAmt = clamp(head * Edge, 0.0, 1.0);
    col = mix(col, mix(line, glow, edgeAmt), ring * (0.75 + 0.25 * edgeAmt));

    // 流光在边缘内侧的一圈辉光
    float halo = (1.0 - smoothstep(0.0, 7.0, -d)) * edgeAmt * 0.42;
    col = mix(col, glow, clamp(halo, 0.0, 1.0));

    col += vec3(Hover * 0.035);

    // 底面按 Alpha 透明；光带、辉光与描边更实，透明面板上流动依然清楚
    float a = Alpha;
    a = min(1.0, a + clamp(band, 0.0, 0.85) * 0.35);
    a = min(1.0, a + halo * 0.6);
    a = mix(a, min(1.0, a + 0.45), ring);

    fragColor = vec4(col, a * inside);
}
