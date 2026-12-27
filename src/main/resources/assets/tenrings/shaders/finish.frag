#version 150
in vec2 uv;
out vec4 color;
uniform sampler2D hdr;
uniform float frame,fade,impact;
uniform int cinema;
uniform mat4 vp;
uniform float aspect,axisY,baseY;
const vec3 sun=vec3(1.,.346,.071);
const vec3 ice=vec3(.079,.41,1.);
const vec3 gem=vec3(.026,1.,.737);
vec2 project(vec3 world){
    vec4 clip=vp*vec4(world,1.);
    return .5+.5*clip.xy/clip.w;
}
float lens(vec2 p,float scale){
    return exp(-length(p*vec2(1.,scale)));
}
float glint(float theta){
    return pow(.5+.5*cos(theta*13.+.64*sin(theta*7.)),17.)+
        .41*pow(.5+.5*sin(theta*41.+sin(theta*7.)),14.);
}
vec3 blur(float lod){
    vec2 stepUV=exp2(lod)*.45/vec2(textureSize(hdr,0));
    vec3 a=textureLod(hdr,uv+stepUV,lod).rgb+textureLod(hdr,uv-stepUV,lod).rgb;
    stepUV.x=-stepUV.x;
    return (a+textureLod(hdr,uv+stepUV,lod).rgb+textureLod(hdr,uv-stepUV,lod).rgb)*.25;
}
void main(){
    vec2 q=uv-.5;
    float t=frame-1152.;
    vec2 center=frame>1090.?project(vec3(0.,9.,-43.)):vec2(.5);
    vec2 p=(uv-center)*vec2(aspect,1.);
    float r=length(p);
    float shock=exp(-abs(r-.071*max(t-1.,0.))*42.)*smoothstep(0.,3.,t)*(1.-smoothstep(13.,25.,t));
    vec2 shift=shock*p/max(.01,r)*vec2(1./aspect,1.);
    vec3 c=textureLod(hdr,uv-.023*shift,0.).rgb;
    if(frame>=1085.&&frame<1152.){
        // The bright limbs of the two worlds are analytic edges: resolve them softly.
        vec2 px=.6/vec2(textureSize(hdr,0));
        vec4 sum=vec4(c,1.)/(1.+max(c.r,max(c.g,c.b)));
        for(int i=0;i<4;i++){
            vec3 tap=textureLod(hdr,uv+px*vec2(i<2?-1.:1.,(i&1)==0?-1.:1.),0.).rgb;
            sum+=vec4(tap,1.)/(1.+max(tap.r,max(tap.g,tap.b)));
        }
        c=sum.rgb/sum.a;
    }
    if(t>1.&&t<30.){
        vec2 zoom=(uv-center)*exp(-abs(t-6.)*.135);
        vec3 drag=vec3(0.);
        for(int j=0;j<7;j++){
            float k=float(j)/6.;
            drag+=textureLod(hdr,clamp(uv-zoom*.186*k,.001,.999),k*1.7).rgb;
        }
        c=mix(c,drag/7.,.59*smoothstep(1.,4.,t)*(1.-smoothstep(10.,30.,t)));
        c.r+=shock*.38*textureLod(hdr,uv-shift*.045,1.).r;
        c.b+=shock*.56*textureLod(hdr,uv+shift*.018,1.).b;
    }
    // Small local refractive gradient around hot filaments during growth.
    if(frame>125.&&frame<497.){
        vec2 dx=vec2(.008/aspect,0.),dy=vec2(0.,.008);
        vec3 l=vec3(.41,.48,.11);
        float gx=dot(textureLod(hdr,uv+dx,4.).rgb-textureLod(hdr,uv-dx,4.).rgb,l);
        float gy=dot(textureLod(hdr,uv+dy,4.).rgb-textureLod(hdr,uv-dy,4.).rgb,l);
        vec2 slope=vec2(gx,gy);
        float strength=smoothstep(125.,186.,frame)*(1.-smoothstep(458.,497.,frame));
        if(frame>=216.&&frame<385.)strength*=smoothstep(.39,.81,uv.y)*.47;
        vec2 bend=slope/(1.+3.*length(slope))*strength*vec2(.011/aspect,.011);
        c=textureLod(hdr,uv+bend,0.).rgb;
        c.b=textureLod(hdr,uv+bend*1.24,0.).b;
    }
    if(shock>0.){
        c.r=textureLod(hdr,uv-.034*shift,0.).r;
        c.b=textureLod(hdr,uv-.012*shift,0.).b;
    }
    vec3 soft=blur(2.)*.19+blur(3.5)*.23+blur(5.)*.31+blur(6.5)*.32;
    vec3 light=max(soft-.15,0.);
    c+=soft*.011+light*.084;
    vec3 bloom=max(blur(4.25)-.38,0.);
    c+=bloom*vec3(.058,.089,.124);
    c+=vec3(.26,.125,.06)*exp(-abs(frame-49.)*.21)+vec3(.066,.09,.16)*impact*impact;
    // Thin streaks follow the brightest parts of the image, rather than a fixed overlay.
    vec3 streak=vec3(0.);
    for(int i=1;i<=6;i++){
        vec2 offs=vec2(float(i*i)*.003,0.);
        vec3 peaks=textureLod(hdr,uv-offs,3.).rgb+textureLod(hdr,uv+offs,3.).rgb;
        streak+=max(peaks-2.2,0.)/(1.+float(i));
    }
    // The incoming slab cuts the skylight before each impact. The reflected
    // flash and a slower exposure recovery follow the displaced water.
    float shadow=smoothstep(623.,824.,frame)*(1.-smoothstep(1018.,1094.,frame));
    c*=1.-shadow*.23;
    c+=light*impact*vec3(.17,.125,.079);
    c+=streak*vec3(.036,.057,.11)*(.26+impact);
    float flash=max(0.,frame-1152.);
    float hot=smoothstep(39.,55.,frame)*(1.-smoothstep(1020.,1100.,frame));
    float swing=smoothstep(306.,385.,frame)*(1.-smoothstep(472.,530.,frame));
    c+=hot*(1.-.34*swing)*(max(soft-.084,vec3(0.))*vec3(.15,.22,.31)+bloom*vec3(.12,.16,.22));
    c*=1.+.22*hot;
    if(frame>=36.&&frame<385.){
        float storm=smoothstep(36.,46.,frame)*(1.-smoothstep(318.,374.,frame));
        // Cool the low clouds, protect the warmer point sources on top.
        float veil=storm*(1.-smoothstep(.17,.98,dot(c,vec3(.27,.58,.15))));
        float red=smoothstep(.04,.29,c.r-c.b);
        if(frame>=55.&&frame<331.){veil*=.27;red=0.;}
        c=mix(c,vec3(.49*c.r+.11*c.b,.72*c.g+.056*c.r,.74*c.b+.17*c.r),veil*.84);
        c=mix(c,vec3(.24*c.r,.49*c.r,.78*c.r),red*veil*(1.-smoothstep(.12,.46,uv.y))*.68);
    }
    if(frame>=216.&&frame<331.){
        // Navy night around the hoops, with the only bright air low behind the caster.
        float lum=dot(c,vec3(.27,.58,.15));
        float dawn=exp(-5.2*dot((uv-vec2(.04,.36))*vec2(1.1,1.9),(uv-vec2(.04,.36))*vec2(1.1,1.9)));
        c*=mix(vec3(.13,.17,.29),vec3(.97,1.,1.04),max(smoothstep(.1,.95,lum),dawn*.8));
    }
    if(frame>=497.&&frame<539.){
        float sweep=smoothstep(492.,505.,frame)*(1.-smoothstep(528.,541.,frame));
        float u=(frame-497.)/42.;
        vec2 d=uv-vec2(.44+.33*u,.49+.056*sin(u*5.));
        c+=sweep*(.23*sun+.14*ice)*exp(-4.7*length(d*vec2(1.27,1.5)))*smoothstep(.078,.28,abs(d.x));
        c+=sweep*gem*exp(-16.*abs(d.x-.47+d.y*.26))*.23;
    }
    c*=1.-.14*smoothstep(263.,382.,frame)*(1.-smoothstep(447.,509.,frame));
    if(frame>=539.&&frame<727.){
        c*=vec3(.51,.52,.59);
        // Single contact beat, then settle back into the sustained load.
        float hit=frame-628.;
        float thump=step(0.,hit)*exp(-max(hit,0.)*.16);
        float foot=length((uv-vec2(.37,.22))*vec2(aspect,1.));
        c+=thump*(.18+.79*exp(-foot*5.))*vec3(.30,.60,1.);
        c*=1.-.18*smoothstep(-11.,-1.,hit)*(1.-step(0.,hit));
        float heavy=smoothstep(589.,643.,frame);
        c*=mix(1.,.69+.34*smoothstep(.12,.78,dot(c,vec3(.24,.62,.14))),heavy);
        c+=vec3(1.,.42,.086)*.16*pow(uv.x,4.)*smoothstep(.23,.87,uv.y);
    }
    c*=1.-smoothstep(718.,899.,frame)*(1.-smoothstep(1017.,1018.,frame))*(.19+.14*impact);
    if(frame>=727.&&frame<1018.){
        float darkRoof=smoothstep(.08,.74,uv.y);
        c*=mix(vec3(.81,.68,.63),vec3(.59,.63,.78),darkRoof);
        c*=.86+.21*smoothstep(.14,1.65,dot(c,vec3(.3,.5,.2)));
        c*=vec3(.91,.89,.98);
        // Control the pressure hotspot independently of the now-visible roof.
        c*=1.-.26*smoothstep(1.5,6.,dot(c,vec3(.24,.6,.16)));
    }
    if(frame>1084.&&frame<1152.){
        float load=smoothstep(1085.,1139.,frame);
        c*=.75+.25*load;
        // Night side: only the air around the contact is lit. Dark cloud decks elsewhere.
        float far=smoothstep(.05,.56,length((p+vec2(.16,0.))*vec2(.57,1.35)));
        float grey=dot(c,vec3(.24,.62,.14));
        vec3 deck=mix(vec3(.55,.62,.78),vec3(1.05,.66,.47),smoothstep(.0,.2,p.y-.21*p.x))*grey*grey*.62;
        c=mix(c*vec3(.94,.86,1.),deck,far*.86);
        c*=1.-.62*smoothstep(.62,1.02,uv.x)*far;
    }
    if(frame>1109.&&frame<1221.){
        float fall=exp(-flash*.058);
        float prep=smoothstep(-16.,-2.,t);
        float theta=atan(p.y,p.x);
        float spikes=glint(theta+.026*sin(theta*5.+flash*.228));
        float after=smoothstep(15.,50.,t)*(1.-smoothstep(49.,63.,t));
        float beam=smoothstep(-5.,.2,t)*fall+after*(.37+.16*sin(t*.086));
        // Brief exposure dip and a two-frame etched silhouette at the instant of release.
        c*=1.-prep*(1.-smoothstep(-1.,2.,t))*.81;
        if(t>=0.&&t<1.85){
            float luminance=dot(c,vec3(.21,.71,.08));
            float etch=smoothstep(.038,.19,luminance)*(.36+.64*smoothstep(.26,.43,luminance));
            float line=exp(-abs(p.y-p.x*.21)*177.-r*1.36);
            vec3 ink=mix(vec3(.0004,.001,.004),vec3(.026,.186,.466),etch);
            ink+=vec3(.63,.88,1.)*smoothstep(.63,1.57,luminance)*1.84;
            c=ink+(sun+.24)*line*1.83+ice*spikes*exp(-r*4.)*2.4;
        }
        float burst=smoothstep(1.5,3.,t)*exp(-max(t-3.,0.)*.222);
        c+=burst*vec3(.78,.84,1.)*(.24+1.83*exp(-r*3.1));
        c+=burst*(sun+.36)*(spikes*3.7+1.1)*exp(-r*3.9);
        c+=(ice+.22)*shock*(.47+spikes*1.6);
        // Projected anamorphic streak and chromatic ghosts follow the separating worlds.
        vec3 star=mix(vec3(1.,.63,.18),vec3(.23,.72,1.),smoothstep(10.,42.,t));
        c+=star*beam*(lens(p*3.1,108.)*3.59+lens(p*4.6,13.)*.67);
        c+=beam*vec3(1.,.81,.49)*exp(-r*45.)*9.;
        c+=beam*(gem+.11)*exp(-r*9.)*(.36+.57*spikes);
        vec2 axis=(center-.5)*vec2(aspect,1.);
        vec2 ghost=p+3.8*axis;
        c+=after*(gem*exp(-length(ghost)*29.)*.11+sun*.18*exp(-abs(length(ghost)-.09)*130.));
        c+=after*ice*exp(-abs(length(p-1.57*axis)-.044)*79.)*.13;
    }
    if(frame>=1232.&&frame<1298.){
        vec2 origin=project(vec3(0.,baseY+1.,0.));
        vec2 d=(uv-origin)*vec2(aspect,1.);
        float settling=smoothstep(1232.,1269.,frame)*(1.-smoothstep(1269.,1298.,frame));
        c+=vec3(.95,.55,.22)*settling*(.19*lens(d*5.,26.)+.61*exp(-length(d)*45.));
    }
    if(frame>=1255.){
        vec2 dawnPoint=project(vec3(97.,4.,-43.));
        float align=.57*smoothstep(1310.,1410.,frame)+.43*smoothstep(1380.,1620.,frame);
        dawnPoint=mix(dawnPoint,vec2(.5),mix(align,1.,smoothstep(0.,.57,1.-fade)));
        vec2 d=(uv-dawnPoint)*vec2(aspect,1.);
        float dawn=smoothstep(1255.,1338.,frame);
        c+=vec3(1.,.48,.16)*dawn*(.26*lens(d*3.3,5.)+.30*lens(d*2.7,58.)+1.2*exp(-length(d)*34.));
        c+=dawn*vec3(1.,.81,.56)*(.028+3.8*exp(-length(d)*95.))*exp(-length(d)*3.8);
    }
    // Optical glow: a narrow hot contour plus a broad, dim shoulder.
    float live=smoothstep(155.,218.,frame)*(1.-smoothstep(1139.,1152.,frame));
    if(live>.0){
        float guard=frame>=216.&&frame<385.?smoothstep(.24,.61,uv.y):1.;
        if((frame>=497.&&frame<539.)||(frame>=1018.&&frame<1085.))guard=0.;
        vec3 halo=max(blur(2.65)-.73,0.)*.14+max(blur(4.1)-.41,0.)*.143+max(blur(6.)-.31,0.)*.092;
        vec3 shoulder=halo*vec3(.75,.96,1.28);
        c+=live*guard*shoulder*(1.-.57*(smoothstep(315.,380.,frame)-smoothstep(434.,509.,frame)));
    }
    // Scatter only hot samples along sight lines radiating from the real contact axis.
    if(frame>=385.&&frame<1138.&&!(frame>=497.&&frame<539.)&&!(frame>=1018.&&frame<1085.)){
        vec2 apex=project(vec3(0.,axisY,-43.));
        if(frame>=539.&&frame<727.)apex=project(vec3(-8.4,axisY-19.,-16.9));
        vec2 v=uv-apex;
        float radius=length(v*vec2(aspect,1.));
        vec3 shaft=vec3(0.);
        float grain=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
        for(int i=0;i<16;i++){
            float stepRay=(float(i)+grain)/16.;
            vec2 hit=uv-v*(stepRay*.61);
            vec3 source=textureLod(hdr,clamp(hit,.001,.999),2.28+stepRay).rgb;
            shaft+=min(vec3(3.),max(source-.88,0.))*(1.-stepRay*.77);
        }
        float scatter=smoothstep(.036,.31,radius)*(1.-smoothstep(.72,1.19,radius));
        float strength=frame>=727.&&frame<1018.?.011:.012;
        float gate=smoothstep(.03,.33,uv.y)*(.67+.33*smoothstep(430.,518.,frame));
        c+=vec3(.69,.91,1.18)*shaft*scatter*strength*.93*gate;
        // A fluted caustic fans out from the focus, strongest against darker mist.
        vec2 d=v*vec2(aspect,1.);
        float theta=atan(d.y,d.x);
        float u=theta+.019*sin(theta*5.+frame*.018);
        float rake=pow(.5+.5*cos(29.*u+.39*sin(frame*.032+u*8.)),18.);
        rake+=.47*pow(.5+.5*sin(63.*u-.36*sin(frame*.017+theta*13.)),11.);
        float reach=exp(-radius*3.9)*smoothstep(.018,.14,radius);
        float glow=smoothstep(512.,551.,frame)*(1.-smoothstep(1010.,1040.,frame));
        vec3 tint=mix(vec3(.11,.56,1.),vec3(1.,.66,.34),smoothstep(-.31,.46,d.x));
        c+=glow*gate*(tint+.14)*reach*rake*(.23+.011*length(shaft));
        if(frame>=727.&&frame<1018.){
            float light=pow(.5+.5*sin(frame*.025+theta),2.);
            c+=tint*(.19+.22*light)*exp(-radius*12.);
        }
    }
    c+=vec3(.075,.026,.005)*exp(-abs(frame-79.)*.32);
    if(frame>=727.&&frame<1018.){
        // Keep the individual filaments across the central overlap. Restore
        // fine structure from the unblurred buffer before the filmic curve.
        vec2 hub=project(vec3(0.,axisY,-43.));
        float strip=1.-smoothstep(.015,.205,abs(uv.x-hub.x)*aspect);
        vec3 raw=max(vec3(0.),textureLod(hdr,uv,0.).rgb);
        vec3 detail=raw/(1.+raw*.54);
        vec3 softKnee=c/(1.+.72*c);
        c=mix(c,softKnee*.42+detail*.67,strip*.98);
    }
    if(frame>420.&&frame<497.){
        vec2 hub=project(vec3(0.,axisY,-43.));
        float focus=1.-smoothstep(.013,.23,length((uv-hub)*vec2(aspect,.55)));
        float k=focus*smoothstep(420.,489.,frame);
        c/=1.+.21*k*c;
    }
    // Filmic toe only in the storm shots. Keep the horizon and high-energy
    // contours while separating the arcs from low-contrast blue haze.
    float stormGrade=smoothstep(62.,105.,frame)*(1.-smoothstep(1008.,1018.,frame));
    float actorView=(frame>=216.&&frame<385.)||(frame>=497.&&frame<539.)?1.:0.;
    float Y=dot(max(c,vec3(0.)),vec3(.24,.66,.1));
    float match=smoothstep(.045,1.12,Y);
    float low=mix(.34,.64,actorView)+(.42-.12*actorView)*(1.-smoothstep(463.,531.,frame));
    float heavy=smoothstep(528.,566.,frame);
    float exposure=mix(low,1.03,match);
    exposure*=mix(1.,.71,heavy);
    if(frame>=727.&&frame<1018.){
        exposure*=1.+.31*match;
        // Night above, salmon light low on the left and cold light on the right.
        float quiet=1.-smoothstep(.22,1.5,Y);
        c*=mix(1.,mix(.92,.4,smoothstep(.2,.95,uv.y)),quiet);
        float low=exp(-max(uv.y-.05,0.)*3.7);
        c+=quiet*low*(.3+1.9*sqrt(max(Y,0.)))*mix(vec3(.47,.2,.15),vec3(.035,.2,.56),smoothstep(-.33,.24,q.x));
    }
    c*=mix(vec3(1.),vec3(1.04,.94,.92)*exposure,stormGrade);
    c*=.81-.89*dot(q,q);
    c=mix(vec3(dot(c,vec3(.21,.71,.08))),c,1.077-.19*smoothstep(1188.,1233.,frame));
    c=max(c,vec3(0.));
    c=clamp((c*(2.51*c+.03))/(c*(2.43*c+.59)+.14),0.,1.);
    c=pow(c,vec3(.465));
    c+=.017*(fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))+frame*.023))-.5);
    // A soft sunlit dissolve reveals the actual terrain behind the film.
    float alpha=fade;
    if(frame>=1305.&&fade<1.){
        float edge=smoothstep(0.,.35,fade)*(1.-smoothstep(.65,1.,fade));
        float daylight=smoothstep(-.1,1.,uv.y+.14*uv.x);
        alpha=clamp(fade+edge*(daylight-.52)*.32,0.,1.);
        c=mix(c,vec3(.93,.88,.81),edge*(.25+.33*(1.-daylight)));
    }
    color=vec4(c,alpha);
}
