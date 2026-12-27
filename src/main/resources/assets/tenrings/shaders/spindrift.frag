#version 150
// The only volume allowed in front of the solid band is spray born on this
// side of its footprint. Integrate front to back, stopping at the first surface.
in vec2 uv;
out vec4 color;
uniform mat4 inverseVP;
uniform vec3 eye,contacts;
uniform float frame,seaLevel,impact,waterline;
uniform sampler3D weather;
uniform sampler2D solid;
vec3 unproject(float z){
    vec4 p=inverseVP*vec4(uv*2.-1.,z,1.);
    return p.xyz/p.w;
}
void main(){
    vec3 ray=normalize(unproject(.45)-eye);
    float limit=distance(eye,unproject(texture(solid,uv).r*2.-1.));
    float a=contacts.z;
    vec3 pole=vec3(sin(a),0.,cos(a));
    vec3 rim=vec3(0.,seaLevel,-43.)+pole*contacts.x;
    float dst=dot(rim-eye,ray);
    float start=max(.75,dst-15.-waterline);
    float stop=min(limit-.03,dst+12.);
    // March only where there can be spray: from the sea to sixteen metres above it.
    float ya=(-.32-eye.y+rim.y)/ray.y,yb=(16.-eye.y+rim.y)/ray.y;
    start=max(start,min(ya,yb));stop=min(stop,max(ya,yb));
    if(stop<=start){color=vec4(0.);return;}
    float t=(frame-539.)/30.;
    float burst=1.14*exp(-t*.76)+1.8*impact;
    float run=smoothstep(0.,.32,t);
    float hash=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
    int steps=int(clamp(ceil((stop-start)*1.7),8.,44.));
    float stepLen=(stop-start)/float(steps);
    vec3 scatter=vec3(0.);
    float tr=1.;
    for(int i=0;i<steps;i++){
        float d=start+(float(i)+hash)*stepLen;
        vec3 p=eye+ray*d-rim;
        float h=p.y;
        if(h<-.32||h>16.)continue;
        float r=max(.001,length(p.xz));
        vec2 n=p.xz/r;
        float phi=atan(p.x,p.z);
        float tendril=.5+.5*sin(phi*9.+t*1.82+1.2*sin(phi*5.-t*.9));
        float plume=2.9+2.3*burst+6.7*tendril*tendril;
        // The most the noise below could add here. Clear air costs no texture reads.
        float most=.74*exp(-r*.18-h*.72)+.2*exp(-r*.127-h*.22)
            +.61*exp(-abs(r-4.-burst)*.22-max(0.,abs(h-1.-.65*burst)-.76)*.54)
            +.84*exp(-max(0.,abs(r-1.86-h*(.33+.18*tendril)-.8*burst)-2.46)*.61-h/plume);
        float toe=length(p.xz-pole.xz*waterline);
        most+=1.28*exp(-toe*.21-max(0.,abs(h-.76)-.8)*.78)*(1.-smoothstep(5.5,9.5,h));
        if(most*(1.-(1.-smoothstep(628.,642.,frame))*.92*smoothstep(1.3,5.8,h))<.01)continue;
        vec3 q=p-vec3(n.x*3.45,5.7,n.y*3.45)*t;
        vec3 w=textureLod(weather,q*.071+vec3(.27,.46,.72),0.).rgb;
        vec3 f=textureLod(weather,q*.213+w.gbr*.21,1.).rgb;
        float fine=textureLod(weather,q*.56+f.bgr*.34,1.).r;
        float gas=.47*w.r+.26*f.g+.14*f.r+.13*fine;
        float curl=(w.b-.5)*3.5+(f.b-.5)*1.42;
        float fan=r-1.86-h*(.33+.18*tendril)-.8*burst+curl;
        float sheet=exp(-abs(fan)*.61)*exp(-h/plume)*(1.-smoothstep(.54,1.22,h/plume));
        float bank=exp(-abs(r-4.-burst)*.22)*exp(-abs(h-1.-.65*burst+curl*.31)*.54);
        float spray=exp(-r*.127)*exp(-h*.22);
        float foam=exp(-r*.18-h*.72)*smoothstep(.28,.63,gas+fine*.12);
        float density=foam*.74+sheet*.84*smoothstep(.25,.73,gas)+bank*.61*smoothstep(.27,.72,gas)
                       +spray*(.013+.19*smoothstep(.45,.72,gas));
        density*=smoothstep(1.,4.,d)*run*(.84+.43*burst);
        // A thin corridor to the near rim makes the compressed metal
        // legible through the backlit spray at maximum load.
        float nearBand=exp(-abs(dot(p.xz,vec2(pole.z,-pole.x)))*.36);
        float last=smoothstep(594.,649.,frame);
        density*=1.-last*(.107+.36*nearBand);
        density*=.75+.42*smoothstep(.29,.71,w.g);
        // The outboard intersection moves up and away from the seat as
        // more of the hoop goes under. Its collapsing wake rolls over the toe.
        vec3 foot=p-pole*waterline;
        float roll=length(foot.xz);
        float bore=dot(foot.xz,pole.xz);
        float side=dot(foot.xz,vec2(pole.z,-pole.x));
        float arc=atan(side,bore);
        float ridge=1.36+.44*sin(arc*4.-t*3.+curl)+.62*f.g;
        float shroud=roll-ridge-.68*h;
        float height=1.6+1.74*tendril+.84*burst;
        float collar=exp(-abs(shroud+curl*.37)*1.32)*exp(-max(0.,h)/height);
        float billow=exp(-roll*.21-abs(h-.76+.32*curl)*.78);
        vec3 eddy=vec3(foot.x*.21-.19*t,h*.31-t*.49,foot.z*.18+.21*t);
        vec3 veil=textureLod(weather,eddy+f.rgb*.34,0.).rgb;
        float spew=smoothstep(.4,.75,gas*.57+fine*.15+veil.b*.37);
        float jet=exp(-abs(side-.68*sin(h*.95+t+curl))*.69-abs(bore-.67*h)*.99);
        float surge=smoothstep(0.,.17,t)*smoothstep(1.,3.,d)*(1.-smoothstep(5.5,9.5,h));
        float wash=surge*(collar*(.59+.82*spew)+billow*(.046+1.23*spew)
                        +jet*spew*exp(-h*.21)*1.7);
        wash*=smoothstep(.21,.65,veil.r+.18*w.g)*(.43+.57*smoothstep(-.1,.78,h));
        density+=wash;
        float climb=smoothstep(628.,642.,frame);
        density*=1.-(1.-climb)*.92*smoothstep(1.3,5.8,h);
        float edge=1.-exp(-stepLen*density);
        float fire=exp(-.14*r-.15*h)*(.65+burst);
        float sun=clamp((p.x+3.+curl)*.121,0.,1.);
        vec3 tint=mix(vec3(.18,.39,.78),vec3(1.,.63,.39),sun);
        float rimLight=smoothstep(.28,.86,f.b*.4+.6*w.b);
        vec3 light=mix(vec3(.052,.113,.209),vec3(.72,.88,1.),rimLight*.9);
        light+=tint*(.14+.46*rimLight+.52*fire)+vec3(.51,.86,1.)*(.24+fire)*pow(fine,3.);
        light+=vec3(.71,.89,1.)*foam*(.89+burst+2.*fine);
        float steam=smoothstep(.42,.69,w.g+.24*f.b)*smoothstep(1.,6.,h);
        light=mix(light,vec3(.093,.11,.16)+tint*rimLight*.68,steam*.54);
        light+=vec3(.46,.66,1.)*sheet*pow(fine,2.)*(.67+rimLight);
        light*=mix(vec3(.74,.82,.91),vec3(1.12,.97,.86),sun);
        light+=vec3(1.,.52,.21)*sun*rimLight*rimLight*.24;
        vec3 seaFog=mix(vec3(.011,.048,.132),vec3(.21,.45,.81),spew);
        float whitecap=pow(clamp(.35*fine+.34*veil.b+.37*veil.g+.16*f.b,0.,1.),4.);
        seaFog+=vec3(.58,.91,1.)*whitecap*(.4+burst+collar*1.8);
        seaFog+=vec3(.95,.82,.65)*smoothstep(.18,.78,f.r)*jet*1.38;
        light=mix(light,seaFog,clamp(wash/max(.001,density),0.,1.));
        scatter+=tr*edge*light;
        tr*=1.-edge;
        if(tr<.012)break;
    }
    color=vec4(scatter,1.-tr);
}
