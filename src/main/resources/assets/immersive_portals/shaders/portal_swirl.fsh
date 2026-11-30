#version 330
// needed for "layout(location = 0)" as of MC 26.3
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform SwirlUniforms
{
    mat4 uViewProj;
    vec4 uSprite;
    vec4 uParams;
};

uniform sampler2D BlockAtlas;

layout(location = 0) in vec2 vBlocks;

layout(location = 0) out vec4 fragColor;

void main()
{
    vec2 local = vec2(fract(vBlocks.x), 1.0 - fract(vBlocks.y));
    vec4 c = textureLod(BlockAtlas, mix(uSprite.xy, uSprite.zw, local), 0.0);
    float a = c.a * uParams.x;
    if (a < 0.004) discard;
    fragColor = vec4(c.rgb, a);
}
