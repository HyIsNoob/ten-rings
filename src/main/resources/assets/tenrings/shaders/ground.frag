#version 150
// World-space air glow and the pressure front on the actual block surfaces.
in vec2 uv;
out vec4 color;
uniform sampler2D scene,depthMap,fields;
uniform mat4 inverseVP,inverseBody;
uniform int hero;
uniform float frame,impact,strain,baseY,ceiling;
uniform vec3 eye,contacts;
// A curved, descending sky shell. Only sky pixels see its surface.
// The contact plane and the last approach come from the actual ring solver.
vec3 skyShell(vec3 sky,vec3 ray,vec3 tint,float eclipse){
    float approach=1.-smoothstep(78.,628.,frame);
    float lift=smoothstep(1154.,1246.,frame);
    const float R=242.;
    float floorY=ceiling+157.*approach+480.*lift;
    vec3 d=eye-vec3(0.,floorY+R,-43.);
    float along=-dot(d,ray);
    float off=length(d+ray*along);
    float edge=off-R;
    float facing=smoothstep(0.,36.,along);
    float nd=clamp(ray.y,0.,1.);
    vec3 haze=mix(vec3(.012,.026,.091),vec3(.002,.004,.019),smoothstep(.02,.65,nd));
    vec3 horizon=mix(vec3(.043,.136,.44),vec3(.84,.24,.069),smoothstep(-.1,.8,ray.x));
    haze+=horizon*exp(-nd*9.5)*.28;
    vec3 col=mix(sky,haze+vec3(.003,.006,.014),eclipse);
    float arc=abs(edge);
    float wrap=1.-smoothstep(R-10.,R+1.,length(d));
    if(edge<1.&&along>0.){
        float hit=along-sqrt(max(0.,R*R-off*off));
        vec3 n=normalize(d+max(0.,hit)*ray);
        vec2 q=n.xz*1.93+vec2(.106,-.025)+frame*vec2(.000048,-.000023);
        vec3 gas=texture(fields,q).rgb;
        vec3 front=texture(fields,q*2.74+.23*gas.bg).rgb;
        vec3 ridge=texture(fields,q*8.1+.34*front.gr).rgb;
        vec3 grain=texture(fields,q*24.+.17*ridge.rg).rgb;
        float storm=smoothstep(.31,.79,dot(vec4(gas.r,front.g,ridge.r,grain.b),vec4(.34,.35,.22,.09)));
        float sun=smoothstep(-.23,.86,dot(n,vec3(.93,-.12,-.41)));
        vec3 cloud=mix(vec3(.027,.074,.206),vec3(.41,.169,.115),sun);
        vec3 crust=vec3(.0015,.003,.014)+cloud*(.045+.23*gas.b*front.r);
        crust+=cloud*storm*storm*(.34+grain.g*.64);
        float grazing=1.-clamp(-dot(n,ray),0.,1.);
        crust+=horizon*pow(grazing,3.)*.57;
        vec2 v=n.xz*R;
        float k=sin(5.*(atan(v.x,v.y)-contacts.z));
        float dist=length(vec2(length(v)-contacts.y,k*contacts.y*.23));
        float ringLight=(.32+.86*impact+.47*strain)*smoothstep(446.,628.,frame);
        crust+=(tint+.15)*exp(-dist*.078)*ringLight*(.38+storm);
        col=mix(col,crust,(1.-smoothstep(-.36,.35,edge))*eclipse*facing*(1.-wrap));
    }
    col+=eclipse*(1.-wrap)*facing*(.085*exp(-arc*.16)+.39*exp(-arc*.81)+.75*exp(-arc*3.7))*(horizon+.12);
    return col;
}
void main(){
    float z=texture(depthMap,uv).r;
    gl_FragDepth=z;
    vec3 base=pow(max(vec3(0.),texture(scene,uv).rgb),vec3(2.2));
    vec4 clip=inverseVP*vec4(uv*2.-1.,2.*z-1.,1.);
    vec3 p=clip.xyz/clip.w;
    vec3 ray=normalize(p-eye);
    vec3 hub=vec3(0.,baseY+24.,-43.);
    vec3 from=eye-hub;
    float near=clamp(-dot(ray,from),0.,distance(p,eye));
    float radial=length(from+ray*near);
    float activeLight=smoothstep(58.,145.,frame)*(1.-smoothstep(1170.,1255.,frame));
    float storm=activeLight*exp(-.000106*radial*radial)*smoothstep(1.,24.,near);
    vec3 aurora=mix(vec3(.054,.33,1.),vec3(1.,.34,.055),smoothstep(-.6,.6,ray.x));
    float eclipse=smoothstep(74.,268.,frame)*(1.-smoothstep(1160.,1254.,frame));
    float nearShadow=1.-smoothstep(130.,248.,length(eye.xz-hub.xz));
    eclipse*=nearShadow;
    vec3 shadow=mix(vec3(.34,.41,.58),vec3(.077,.108,.197),smoothstep(170.,662.,frame));
    float shade=eclipse*(.47+.53*(1.-smoothstep(52.,211.,length(p.xz-hub.xz))));
    if(z<.999996){
        vec3 lit=base;
        base*=mix(vec3(1.),shadow,shade);
        // The rings' own light keeps the caster readable under the closed sky.
        if(hero==1){
            vec4 q=inverseBody*vec4(uv*2.-1.,2.*z-1.,1.);
            float d=length(q.xyz/q.w-vec3(0.,1.05,0.));
            float glow=smoothstep(12.,70.,frame)*(1.-smoothstep(1260.,1330.,frame));
            base+=lit*glow*(shade*.62*(1.-smoothstep(1.1,2.6,d))+exp(-d*.42)*mix(vec3(.16,.36,.72),vec3(.75,.40,.16),.5+.5*sin(frame*.021)));
        }
    }
    else base=skyShell(base,ray,aurora,eclipse);
    if(z>.999996){
        vec2 wind=ray.xz/(.39+abs(ray.y))*.52+vec2(.0014,-.0008)*frame;
        vec3 gas=texture(fields,wind).rgb;
        float cloud=texture(fields,wind*3.65+.2*gas.br).b;
        base+=storm*aurora*pow(clamp(.61*gas.g+.6*cloud,0.,1.),3.)*.092;
    }else{
        vec2 q=p.xz-hub.xz;
        float r=length(q);
        float side=sin(5.*(atan(q.x,q.y)-contacts.z))*.4*contacts.x;
        float d=length(vec2(r-contacts.x,side));
        float grounded=smoothstep(518.,562.,frame)*(1.-smoothstep(1166.,1201.,frame));
        float heat=exp(-d*.23-abs(p.y-baseY)*.12)*grounded;
        float travel=max(0.,frame-1152.);
        float pulse=exp(-abs(r-2.92*travel)*.27-travel*.038)*smoothstep(0.,2.,travel);
        float edge=exp(-abs(p.y-baseY)*.064)*smoothstep(1.,6.,distance(p,eye));
        base+=(aurora+.38)*edge*(heat*(.64+1.58*impact+strain)+pulse*1.6);
    }
    color=vec4(base,1.);
}
