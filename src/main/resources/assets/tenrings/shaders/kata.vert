#version 150
// Air moved by the form itself: discs under the steps, ribbons around the body, lifted dust.
uniform mat4 vp;
uniform vec3 eye;
uniform float frame;
uniform int kind;
out vec2 st;
out float power;
flat out float idx;
float hash(float n){return fract(sin(n*91.7+1.3)*43758.5453);}
void main(){
    float env=smoothstep(14.,60.,frame)*(1.-smoothstep(1240.,1330.,frame));
    float load=smoothstep(560.,700.,frame)*(1.-smoothstep(1152.,1190.,frame));
    float t=frame/30.;
    vec2 quads[6]=vec2[6](vec2(-1,-1),vec2(-1,1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(1,-1));
    idx=float(gl_InstanceID);
    vec3 p;
    if(kind==0){
        st=quads[gl_VertexID%6]*(11.+3.*load);
        p=vec3(st.x,.035,st.y);power=env;
    }else if(kind==1){
        float u=float(gl_VertexID/2)/56.,side=float(gl_VertexID%2)*2.-1.;
        float speed=.33+.05*idx+.10*load,phase=idx*2.399;
        float life=fract(t*(.19+.017*idx)+hash(idx)),climb=u*.55;
        float a=phase+6.28318*(u*.62-t*speed);
        float h=mix(-.1,3.1+1.4*load,life)+climb;
        float r=(1.15+.42*hash(idx+4.)+.75*life)*(1.+.16*sin(a*2.+t))*(1.+.35*load);
        p=vec3(sin(a)*r,h,cos(a)*r);
        float w=(.035+.055*hash(idx+7.))*(1.+.8*load)*sin(3.14159*u);
        p.y+=side*w;p.xz+=side*w*.35*vec2(sin(a),cos(a));
        st=vec2(u,side);
        // Fade where a ribbon turns end-on, instead of folding into a bright stub.
        float turn=length(cross(normalize(eye-p),vec3(cos(a),0.,-sin(a))));
        power=env*smoothstep(0.,.22,life)*(1.-smoothstep(.55,1.,life))*(.55+.75*load)*smoothstep(.12,.62,turn);
    }else{
        float k=float(gl_VertexID/6),u=fract(t*(.22+.3*hash(k))+hash(k+3.));
        st=quads[gl_VertexID%6];
        float a=6.28318*hash(k+1.)+t*(.5+hash(k+5.))*1.2,r=mix(.7,4.2,hash(k+2.))*(1.-.25*u);
        p=vec3(sin(a)*r,u*u*(1.4+3.6*hash(k+8.))*(1.+load),cos(a)*r);
        vec3 view=normalize(eye-p),side=normalize(cross(vec3(0.,1.,0.),view)),up=cross(view,side);
        p+=(.014+.028*hash(k+6.))*(side*st.x+up*st.y);
        idx=k;power=env*smoothstep(0.,.1,u)*(1.-u)*(.6+load);
    }
    gl_Position=vp*vec4(p,1.);
}
