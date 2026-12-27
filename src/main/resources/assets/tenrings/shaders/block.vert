#version 150
uniform mat4 vp,model;
out vec3 P,N,local;
void main(){
    int side=gl_VertexID/6;
    vec3 n=vec3(0.);
    n[side/2]=side%2==0?1.:-1.;
    vec3 u=n.y==0.?normalize(cross(vec3(0.,1.,0.),n)):vec3(1.,0.,0.);
    vec3 v=cross(n,u);
    vec2 corners[6]=vec2[6](vec2(-1,-1),vec2(1,-1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(-1,1));
    vec2 corner=corners[gl_VertexID%6];
    local=.5*(n+u*corner.x+v*corner.y);
    N=normalize(mat3(model)*n);
    P=(model*vec4(local,1.)).xyz;
    gl_Position=vp*vec4(P,1.);
}
