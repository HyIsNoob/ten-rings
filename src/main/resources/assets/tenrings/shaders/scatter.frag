#version 150
uniform sampler2D banks;
// The share of the target that this volume was drawn into.
uniform vec2 part;
in vec2 uv;
out vec4 color;
void main(){
    vec2 px=1./vec2(textureSize(banks,0)),d=.56*px,p=uv*part,last=part-.5*px;
    color=.48*texture(banks,min(p,last))+.13*(texture(banks,min(p+d,last))+texture(banks,min(p-d,last))
        +texture(banks,min(p+vec2(d.x,-d.y),last))+texture(banks,min(p+vec2(-d.x,d.y),last)));
}
