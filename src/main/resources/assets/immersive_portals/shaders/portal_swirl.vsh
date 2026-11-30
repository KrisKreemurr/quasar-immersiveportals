#version 330
// needed for "layout(location = 0)" as of MC 26.3
#extension GL_ARB_separate_shader_objects : require
// Quasar MC: a nether portal that isn't showing a live view, drawn like the vanilla portal block: the animated swirl
// from the block atlas, one tile per block, full bright. Position is camera-relative; UV0 is in blocks across the
// portal (x along its width, y along its height).

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;

layout(std140) uniform SwirlUniforms
{
    mat4 uViewProj;
    vec4 uSprite;  // the swirl's rectangle in the block atlas (u0, v0, u1, v1)
    vec4 uParams;  // x = opacity (fades out toward the render distance)
};

layout(location = 0) out vec2 vBlocks;

void main()
{
    vBlocks = UV0;
    gl_Position = uViewProj * vec4(Position, 1.0);
}
