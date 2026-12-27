#version 150
uniform sampler2D fields;
uniform float frame;
uniform int kind;
in vec2 st;
in float power;
flat in float idx;
out vec4 color;
// Weight lands on these frames of the form.
const float BEATS[10]=float[10](34.,71.,216.,265.,331.,385.,497.,628.,1152.,1273.);
void main(){
    vec3 cool=vec3(.10,.46,1.15),warm=vec3(1.2,.62,.18),c=vec3(0.);
    if(kind==0){
        float r=length(st),a=atan(st.x,st.y);
        vec3 n=texture(fields,st*.041+vec2(.0009,-.0006)*frame).rgb;
        for(int i=0;i<10;i++){
            float d=frame-BEATS[i];
            if(d<0.||d>46.)continue;
            float hit=i==8?2.4:i==7?1.7:1.;
            float at=.5+10.8*(1.-exp(-d*.075));
            float line=exp(-abs(r-at-.7*(n.r-.5))*(3.4-.03*d));
            c+=mix(warm,cool,clamp(d/26.,0.,1.))*line*exp(-d*.085)*hit*(.35+1.1*n.g);
            c+=warm*.6*exp(-r*.9)*exp(-d*.2)*hit;
        }
        float swirl=pow(.5+.5*sin(3.*a+5.2*log(r+.4)-frame*.10+4.*n.b),7.);
        c+=mix(cool,warm,n.r)*swirl*smoothstep(.45,1.3,r)*exp(-r*.62)*.55*power*(.3+n.g);
        c*=1.-smoothstep(8.,11.,r);
    }else if(kind==1){
        float n=texture(fields,vec2(st.x*.7-frame*.004,idx*.17)).g;
        float core=exp(-st.y*st.y*5.);
        c=mix(cool,warm,mod(idx,3.)<1.?.85:.08)*core*(.25+1.3*n)*power*smoothstep(0.,.25,st.x)*(1.-smoothstep(.8,1.,st.x))*1.15;
    }else{
        float d=dot(st,st);
        if(d>1.)discard;
        c=mix(cool,warm,mod(idx,4.)<2.?1.:0.)*exp(-d*3.5)*power*1.5;
    }
    color=vec4(c,1.);
}
