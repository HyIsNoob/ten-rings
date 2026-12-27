#version 150
in vec3 point,norm;
in vec2 tex;
uniform mat4 vp;
out vec3 pos,n;
out vec2 skinUV;
void main(){
    pos=point;n=norm;skinUV=tex;
    gl_Position=vp*vec4(pos,1.);
}
