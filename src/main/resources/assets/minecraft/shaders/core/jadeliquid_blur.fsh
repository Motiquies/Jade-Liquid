#version 150

uniform sampler2D Sampler0;

uniform float Mode;
uniform float UvMinX;
uniform float UvMinY;
uniform float UvSizeX;
uniform float UvSizeY;
uniform float TexelX;
uniform float TexelY;
uniform float DirX;
uniform float DirY;
uniform float Step;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec2 uv = vec2(UvMinX, UvMinY) + clamp(texCoord0, 0.0, 1.0) * vec2(UvSizeX, UvSizeY);
    vec2 t = vec2(TexelX, TexelY);
    if (Mode < 0.5) {
        // 2x2 盒式降采样：主画面 -> 半分辨率
        vec3 c = texture(Sampler0, uv + t * vec2(-0.5, -0.5)).rgb
               + texture(Sampler0, uv + t * vec2(0.5, -0.5)).rgb
               + texture(Sampler0, uv + t * vec2(-0.5, 0.5)).rgb
               + texture(Sampler0, uv + t * vec2(0.5, 0.5)).rgb;
        fragColor = vec4(c * 0.25, 1.0);
    } else {
        // 9 抽头可分离高斯：沿 Dir 方向模糊
        vec2 d = vec2(DirX, DirY) * t * Step;
        vec3 acc = texture(Sampler0, uv).rgb * 0.2270270270;
        acc += (texture(Sampler0, uv + d * 1.0).rgb + texture(Sampler0, uv - d * 1.0).rgb) * 0.1945945946;
        acc += (texture(Sampler0, uv + d * 2.0).rgb + texture(Sampler0, uv - d * 2.0).rgb) * 0.1216216216;
        acc += (texture(Sampler0, uv + d * 3.0).rgb + texture(Sampler0, uv - d * 3.0).rgb) * 0.0540540541;
        acc += (texture(Sampler0, uv + d * 4.0).rgb + texture(Sampler0, uv - d * 4.0).rgb) * 0.0162162162;
        fragColor = vec4(acc, 1.0);
    }
}
