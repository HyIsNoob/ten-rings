#version 150
in vec2 uv;
out vec4 color;
uniform sampler2D scene,depthMap;
// Carries the untouched terrain and its depth into the HDR buffer, under the smoke.
void main(){
    gl_FragDepth=texture(depthMap,uv).r;
    color=vec4(pow(max(vec3(0.),texture(scene,uv).rgb),vec3(2.2)),1.);
}
