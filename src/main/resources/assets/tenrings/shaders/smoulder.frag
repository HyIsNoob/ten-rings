#version 150
// Dust thrown up by the rifts, then smoke that thins out while the glow below fades.
uniform mat4 inverseVP;
uniform vec3 eye;
uniform float age,clock,front,force,daylight;
uniform sampler3D weather;
uniform sampler2D solid,wound;
in vec2 uv;
out vec4 color;
const float SIZE=305.;
vec3 pointAt(float z){vec4 p=inverseVP*vec4(uv*2.-1.,z,1.);return p.xyz/p.w;}
float dither(vec2 q){return fract(52.982*fract(dot(q,vec2(.06711056,.00583715))));}
void main(){
    color=vec4(0.);
    vec3 rd=normalize(pointAt(.5)-eye);
    float end=distance(eye,pointAt(texture(solid,uv).r*2.-1.));
    float rush=exp(-age*.42),gone=1.-smoothstep(30.,46.,age);
    float top=18.+66.*(1.-exp(-age*.4));
    // Slab and cylinder around the wound.
    float ya=(-46.-eye.y)/rd.y,yb=(top-eye.y)/rd.y;
    float near=max(0.,min(ya,yb)),far=min(end,max(ya,yb));
    float A=max(1e-5,dot(rd.xz,rd.xz)),B=dot(eye.xz,rd.xz),C=dot(eye.xz,eye.xz)-158.*158.,D=B*B-A*C;
    if(D<=0.)return;
    near=max(near,(-B-sqrt(D))/A);far=min(far,(-B+sqrt(D))/A);
    if(far<=near)return;
    const int STEPS=26;
    float dt=(far-near)/float(STEPS),t=near+dt*dither(gl_FragCoord.xy);
    vec3 light=vec3(0.);float pass=1.;
    vec3 dust=mix(vec3(.05,.055,.085),vec3(.52,.45,.38),daylight);
    for(int i=0;i<STEPS;i++,t+=dt){
        vec3 p=eye+rd*t;
        float r=length(p.xz);
        vec2 drift=p.xz-vec2(1.3,.6)*clock*max(0.,p.y+4.)*.035;
        vec4 m=textureLod(wound,(drift+.5+152.)/SIZE,0.);
        // The front of the collapse outruns the dust behind it.
        float reach=smoothstep(0.,14.,max(front*(1.-smoothstep(118.,170.,front)),170.*(1.-exp(-age*.75)))-r);
        float h=8.+38.*(1.-exp(-age*.6))*(1.15-r/170.);
        vec4 n=textureLod(weather,p*vec3(.0125,.0155,.0125)+vec3(.004,-.021,.002)*clock,0.);
        float puff=smoothstep(.42,.70,.62*n.g+.38*n.b+.12*exp(-max(0.,p.y)*.05));
        float body=m.a*reach*puff*exp(-max(0.,p.y)/h);
        // Black columns keep pouring from the crater after the pale dust has settled.
        float column=m.r*exp(-max(0.,p.y)/46.)*smoothstep(.40,.62,n.r*.5+n.g*.5)*smoothstep(1.,6.,age);
        float rho=(body*(.21*rush+.05*exp(-age*.06))+column*.085*exp(-age*.03))*gone*min(force,1.);
        float curl=(1.-exp(-age*3.))*exp(-abs(r-9.-150.*(1.-exp(-age*.75)))*.09)*exp(-max(0.,p.y)*.12)*step(-2.,p.y);
        rho+=curl*puff*.075*exp(-age*.55);
        float a=1.-exp(-rho*dt);
        vec3 lit=dust*mix(1.,.33,clamp(column*3.,0.,1.))*(.42+.58*exp(-rho*22.));
        light+=pass*a*lit;
        pass*=1.-a;
        if(pass<.02)break;
    }
    color=vec4(light,1.-pass);
}
