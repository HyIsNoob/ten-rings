#version 150
uniform sampler2D fields;
uniform float frame,idx,rad,launch,strain,impact;
uniform int layer,reflected;
uniform float roll,current;
uniform vec3 eye,center;
in float pathU;
in float lightSide,direct;
in vec2 st;
in float face,depthFade,glint;
out vec4 color;
const float TAU=6.2831853;
const vec3 gold=vec3(1.,.241,.027);
const vec3 blue=vec3(.072,.365,1.);
float sat(float v){return clamp(v,0.,1.);}
float line(float d,float w){
    float soft=clamp(fwidth(d)*.64,.001,.045);
    return 1.-smoothstep(w-soft,w+soft,abs(d));
}
float noiseId(float k){return fract(sin(k*73.57+4.17)*4913.38);}
// The previous strike can still be decaying when the next one ignites.
float overload(){
    if(frame<727.||frame>=1018.)return 0.;
    // 29 discharges across the pressure shot. At most two adjacent
    // beats overlap. Consecutive events favour opposite sides of the sky.
    float clock=(frame-727.)/10.1;
    float sequence[29]=float[29](9.,2.,0.,8.,1.,6.,9.,3.,0.,7.,4.,1.,
                                  5.,8.,2.,6.,0.,4.,9.,1.,7.,3.,8.,0.,6.,2.,9.,1.,4.);
    float glow=0.;
    for(int i=0;i<2;i++){
        int eventId=int(floor(clock))-i;
        if(eventId<0)continue;
        if(abs(idx-sequence[eventId])>.25)continue;
        float u=(clock-float(eventId)-.13*noiseId(float(eventId)))*.427;
        glow+=smoothstep(0.,.116,u)*(1.-smoothstep(.265,.82,u))+
              .14*exp(-abs(u-.58)*27.);
    }
    return glow*1.31;
}
void main(){
    float t=frame/30.;
    if(layer==13){
        float h=st.x;
        float live=smoothstep(560.,680.,frame)*(1.-smoothstep(1108.,1152.,frame));
        float age=smoothstep(.01,.19,face)*(1.-smoothstep(.66,.995,face));
        float line=sin(3.14159*h);
        vec2 flow=vec2(h*.82+glint*6.4-t*.081,st.y*.164+idx*.37+pathU);
        vec3 fog=texture(fields,flow).rgb;
        vec3 curl=texture(fields,flow*3.71+fog.rb*.26).rgb;
        float y=st.y+line*(.22*sin(h*8.+face*7.+idx)+.53*(fog.g-.5)+.14*(curl.b-.5));
        float pinch=exp(-abs(y)*(3.+line*3.));
        float bead=exp(-abs(h-fract(t*.31+glint))*24.);
        float thread=exp(-abs(y)*19.)+.51*exp(-abs(y-.15*line)*31.);
        float swell=pow(1.-line,3.);
        float mask=(1.-smoothstep(.49,.99,abs(st.y)))*smoothstep(.16,.74,fog.r*.59+curl.g*.41);
        vec3 tint=mix(vec3(.055,.38,1.),vec3(1.,.52,.19),lightSide);
        tint=mix(tint,vec3(.08,.95,.8),.38*curl.b);
        float charge=.55+strain*.66+.71*overload();
        vec3 mist=tint*pinch*(.49+1.38*swell)*mask;
        vec3 silk=(tint+.33)*thread*(.18+.57*bead+.49*curl.b)*(.29+.71*mask);
        color=vec4((mist+silk)*age*live*depthFade*charge*1.38,0.);return;
    }
    if(layer==3){
        float r=length(st);
        float fire=smoothstep(48.,52.,frame)*(1.-smoothstep(125.,145.,frame));
        float split=smoothstep(79.,91.,frame);
        float flash=exp(-abs(frame-79.)*.25);
        float size=.124-.071*split+.046*flash;
        float core=1.-smoothstep(size*.51,size,r);
        float halo=exp(-r*7.5)*(1.-smoothstep(.67,1.,r));
        vec3 light=vec3(1.,.88,.52)*core*7.+vec3(1.,.31,.04)*halo*(2.65+flash*4.);
        float gain=idx<.5?1.:(1.-smoothstep(50.,54.,frame))+smoothstep(79.,88.,frame);
        light+=vec3(.012,.79,1.)*halo*split*.74*smoothstep(97.,125.,frame);
        color=vec4(light*fire*gain,0.);
        return;
    }
    if(layer==10||layer==11){
        float hot=smoothstep(1.3,3.9,current)*(1.-smoothstep(1104.,1152.,frame));
        float far=smoothstep(33.,91.,distance(eye,center));
        vec3 pearl=mix(vec3(.32,.57,1.),vec3(1.,.64,.35),lightSide);
        if(layer==11){
            float rayAngle=atan(st.y,st.x);
            float r=length(st);
            float flicker=pow(sat(.5+.5*cos(TAU*current-2.*pathU+idx*.57)),7.);
            float pass=smoothstep(361.,411.,frame)*(1.-smoothstep(497.,539.,frame));
            // Retain a few secondary glints but let the moving crest lead.
            flicker=mix(flicker,.31*pow(.5+.5*cos(TAU*current-pathU),6.),pass);
            if(direct>.5){
                float edge=smoothstep(.14,.92,abs(cos(pathU)));
                float side=.14+.86*smoothstep(-.8,.4,cos(pathU));
                float strength=pass*side*(.64+.36*edge)*(.56+.44*far);
                float core=exp(-r*12.)+1.92*exp(-r*35.);
                float haze=.18*exp(-r*4.)*(1.-smoothstep(.45,.98,r));
                color=vec4((pearl+.56)*(core+haze)*strength*depthFade*2.18,0.);
                return;
            }
            float spike=pow(abs(cos(3.*rayAngle+.48*idx)),47.);
            float needle=exp(-abs(st.y)*119.-abs(st.x)*3.);
            float beam=(.72*needle+spike*exp(-r*5.)+1.52*exp(-r*17.))*(1.-smoothstep(.58,1.,r));
            color=vec4((pearl+.36)*beam*(.044+flicker*1.46)*hot*depthFade*(.11+.89*far)*(.14+.86*smoothstep(374.,492.,frame)),0.);
            return;
        }
        float life=face;
        float radius=length(st);
        vec2 base=vec2(.43*glint+.1*idx,1.47*glint+.26*pathU);
        vec2 tex=st*.16+base-vec2(.05,.14)*life;
        vec3 echo=texture(fields,tex).rgb;
        vec3 fine=texture(fields,tex*3.2+echo.rg*.117).rgb;
        float billow=.56*echo.r+.21*echo.g+.23*fine.b;
        float soft=smoothstep(.28,.71,billow+(1.-radius)*.31-.16)*(1.-smoothstep(.31,.99,radius));
        float edge=exp(-abs(billow-.55)*21.);
        float glow=.27+.73*pow(.5+.5*cos(pathU*3.-current*TAU+idx),2.);
        float fade=sin(3.14159*life)*(1.-.54*life);
        float thick=mix(.026,.42,smoothstep(436.,533.,frame));
        vec3 fog=mix(pearl,vec3(.84,.92,1.),.54+.29*fine.r);
        vec3 smoke=fog*soft*fade*(.41+.52*glow+edge*.67)*thick*depthFade*hot;
        float billows=smoothstep(.28,.74,fine.g+.32*echo.b);
        smoke*=1.+direct*(.28+1.32*billows);
        // The denser condensate arrives only as the water shot takes over.
        smoke*=1.-.58*smoothstep(374.,441.,frame)*(1.-smoothstep(498.,539.,frame));
        color=vec4(smoke*(1.-.71*smoothstep(724.,740.,frame)+.62*overload()),0.);return;
    }
    if(layer==12){
        float u=face;
        float rise=smoothstep(351.,384.,frame)*(1.-smoothstep(512.,628.,frame));
        float gap=abs(st.y);
        // Follow the earlier crest around each previous plane.
        float behind=fract(current-pathU);
        float strand=.19*pow(sat(.5+.5*cos(TAU*behind)),3.)+
                     exp(-behind*4.9)*smoothstep(.0,.047,behind)*1.36;
        float tail=(1.-smoothstep(.46,1.,gap))*(.12*exp(-gap*3.6)+.13*exp(-gap*15.))*(.19+1.24*strand);
        vec3 shade=mix(vec3(.19,.53,1.),vec3(1.,.68,.26),lightSide);
        // Advect the vapour along the six historical ring planes. Preserve
        // discontinuities in the wake rather than drawing six solid contours.
        vec2 flow=vec2(pathU*4.-current*.12,idx*.29+u*.24+st.y*.09-t*.15);
        vec3 gust=texture(fields,flow).rgb;
        float fray=texture(fields,2.7*flow+gust.rg*.27).g;
        float sheet=smoothstep(.28,.75,.64*gust.r+.36*fray);
        float wisp=exp(-abs(st.y+.45*(gust.g-.5))*2.4)*sheet;
        float rear=1.-smoothstep(-.44,.61,dot(normalize(eye.xz+vec2(0,43)),
                    normalize(center.xz+vec2(0,43))));
        float rim=tail*(.82+.43*sheet);
        // Broad cold vapour hangs off the hoops while they turn over.
        vec3 vapour=mix(vec3(1.),vec3(.72,1.21,1.58),smoothstep(362.,391.,frame)*(1.-smoothstep(480.,530.,frame)));
        vec3 veil=mix(vec3(.12,.53,1.),shade,.38)*wisp*(.095+.174*strand);
        color=vec4(((shade+.16)*rim+veil)*rise*(1.-.76*u)*depthFade*(1.-.31*rear)*vapour,0.);return;
    }
    if(layer==9){
        float h=(face+1.)*.2;
        float wake=smoothstep(.58+1.13*h,1.03+1.19*h,current)*(1.-smoothstep(365.,486.,frame));
        float field=smoothstep(365.,493.,frame);
        vec2 coord=vec2(pathU*3.-current*.45+h*.36,st.y*.093+h*.32-t*.116);
        vec3 gap=texture(fields,coord).rgb;
        vec3 fiber=texture(fields,coord*vec2(3.,3.6)+gap.gb*.19).rgb;
        float seg=face+idx*7.;
        float time=current*(.44+.53*noiseId(seg))+noiseId(seg+1.);
        float cycle=floor(time);
        float u=fract(time);
        // The swollen hoops fill the frame here, so their streaks must rise slower than a flash.
        float attack=frame>=216.&&frame<331.?.34:.105;
        float streak=smoothstep(0.,attack,u)*(1.-smoothstep(max(.26,attack),.57+.4*noiseId(seg+cycle*2.1),u));
        float crest=fract(current-h*.23-pathU+noiseId(cycle+seg*2.75));
        float echo=streak*(1.-smoothstep(.17,.93,crest))*smoothstep(.0,.042,crest);
        float ripple=exp(-crest*4.9)*smoothstep(.0,.064,crest);
        float offset=st.y+.33*(gap.r-.5)+.21*(fiber.b-.5);
        float mist=exp(-abs(offset)*3.7)*(.18+.89*gap.g+.31*fiber.r);
        float filament=exp(-abs(offset)*27.)+exp(-abs(offset+.19)*41.)*.47;
        float hot=pow(sat(.5+.5*cos((pathU-current)*TAU*2.+face+glint)),3.);
        vec3 wind=mix(vec3(.044,.25,.82),vec3(.012,.65,.64),.5+.39*sin(idx+h+glint));
        vec3 hue=mix(vec3(1.,.46,.094),wind,smoothstep(.36,.91,h));
        float rising=smoothstep(1.64,4.1,current);
        vec3 vapor=hue*(mist*(.094*rising+1.18*echo+1.32*ripple*streak)+filament*echo*(1.1+3.3*ripple))*(1.-.61*h);
        vapor+=vec3(1.,.39,.064)*(1.-smoothstep(.39,.8,h))*exp(-abs(st.y)*23.)*echo*(4.7+6.2*ripple);
        vec3 ion=mix(vec3(.17,.52,1.),vec3(.65,.94,1.),.5+.5*sin(face+idx));
        ion=mix(ion,vec3(1.,.57,.22),.59*lightSide*lightSide);
        vec3 strand=ion*(mist*(.29+.23*strain)+filament*(.43+1.74*hot))*(.32+.76*hot);
        float cutoff=(1.-smoothstep(1120.,1152.,frame))*(1.-smoothstep(.58,1.,abs(st.y)));
        vec2 hd=normalize(eye.xz+vec2(0,43));
        float front=smoothstep(-.26,.76,dot(hd,normalize(center.xz+vec2(0,43))));
        float strength=mix(.48,1.,front)*(1.-.47*(smoothstep(330.,390.,frame)-smoothstep(465.,529.,frame)));
        vec3 flux=(wake*vapor*1.18*smoothstep(184.,243.,frame)+field*strand*.35)*cutoff*strength;
        color=vec4(flux*depthFade,0.);return;
    }
    if(layer==7){
        float h=st.x;
        vec2 q=vec2(st.y*.49+idx*.31+face*.57,h*.31+t*.17);
        vec3 gas=texture(fields,q).rgb;
        float x=st.y+.37*(gas.g-.5)+.11*sin(pathU*2.6+h*4.+t);
        vec3 dust=texture(fields,vec2(x*1.9+idx,.18*h+t*.073)).rgb;
        float folds=pow(sat(dust.b*.72+dust.g*.46),3.);
        float ray=pow(.5+.5*sin(x*99.+gas.r*6.+idx),5.);
        float sheet=exp(-abs(x)*3.5)*(.16+.92*gas.r+1.45*folds);
        sheet+=exp(-abs(x-.16)*17.)*(.44+ray)*dust.g;
        float edge=smoothstep(0.,.12,h)*(1.-smoothstep(.54,1.,h))*(1.-smoothstep(.56,1.,abs(st.y)));
        float tide=smoothstep(161.+h*20.,216.+h*26.,frame)*(1.-smoothstep(1020.,1152.,frame));
        vec3 hue=mix(vec3(.021,.158,.89),vec3(.018,.77,.95),.5+.48*sin(pathU-2.*h+face));
        float gain=mix(.30,.11,smoothstep(430.,539.,frame))*(.81+.19*sin(idx+1.2*t));
        // Attenuate grazing folds in the translucent wake, before bloom.
        float grazing=max(length(dFdx(st)),length(dFdy(st)));
        float softness=1.-smoothstep(.032,.14,grazing);
        softness*=1.-.80*smoothstep(323.,401.,frame);
        color=vec4(hue*depthFade*gain*tide*edge*softness*sheet*(.64+.36*ray),0.);
        return;
    }
    if(layer==8){
        vec3 shade=idx<0.?vec3(.15,.58,1.):vec3(1.,.38,.054);
        float a=st.x;
        float v=st.y+.17*sin(t*10.+a*13.);
        float line=exp(-abs(v)*5.8)+.67*exp(-abs(v-.29)*24.);
        float edge=exp(-abs(v+.32)*13.);
        color=vec4((shade*line+vec3(.008,.91,.65)*edge*.62)*face*(1.-a)*(1.-a)*1.43,0.);
        return;
    }
    float power=smoothstep(201.,500.,frame);
    float pressure=smoothstep(523.,648.,frame);
    float spin=(pathU-current)*TAU+idx*2.41-t*.92;
    float wave=.5+.5*sin(spin*2.+sin(spin*5.-t));
    float burst=exp(-abs(frame-49.-mod(idx,5.))*.21)+exp(-abs(frame-633.)*.07);
    float intensity=.55+.62*wave+.06*pressure+burst*1.3;
    vec3 tint=mix(gold,blue,power*(.57+.41*sin(spin+t*.8)));
    tint=mix(tint,gold,strain*wave*.32);
    float arc=st.x*TAU;
    float stress=pow(abs(sin(arc)),9.)*pressure;
    float flux=pow(sat(.5+.5*cos((pathU-current)*TAU*3.+idx)),8.);
    float sweep=fract(current*2.-2.*pathU);
    float head=exp(-min(sweep,1.-sweep)*40.);
    float pulse=smoothstep(.0,.04,sweep)*exp(-sweep*6.8);
    vec3 stream=mix(gold,vec3(.23,.77,1.),power)*(.52+impact+.52*pressure);
    intensity*=.83+.6*flux;
    tint=mix(tint,blue,.43*power);
    tint=mix(tint,gold,.66*stress*wave);
    float forming=smoothstep(46.,52.,frame)*(1.-smoothstep(481.,536.,frame));
    float chaser=fract(current-pathU);
    float flare=exp(-chaser*4.)*smoothstep(0.,.045,chaser);
    vec3 c;
    if(layer==0){
        if(face<0.||(frame>50.&&frame<175.))discard;
        if(frame>=175.&&frame<234.&&chaser>min(1.,.04+current))discard;
        // Blackened bronze, gold channels and a narrow white-blue rim.
        float pos=pathU-roll;
        float y=st.y;
        vec3 ore=texture(fields,vec2(pos*14.,.081*y+.05*sin(arc*18.))).rgb;
        float bands=abs(sin(y*2.));
        float seam=abs(fract(pos*18.)-.5);
        vec4 hammered=texture(fields,vec2(pos*7.,sin(y)*.22+.055*ore.b));
        float glyph=sin(pos*TAU*54.+1.69*cos(4.*y)+.89*hammered.g);
        float fine=line(glyph-.18,.18)*(1.-smoothstep(.012,.09,fwidth(pos*18.)));
        float braid=line(bands-.64,.055)+.58*line(bands-.84,.049);
        float wires=sat(braid+.67*fine*line(bands,.54)+line(seam-.063,.014));
        float rim=pow(sat(1.-face),2.4);
        float rough=(ore.b-.5)*.33+(ore.g-.5)*.18;
        float spec=pow(sat(glint+rough),13.)+.67*pow(sat(-glint+rough),14.);
        vec3 alloy=mix(vec3(.17,.047,.006),vec3(.013,.028,.072),power);
        c=alloy*(.34+.48*ore.r+spec*3.)+tint*(.015+ore.g*.094);
        c+=gold*hammered.a*(.62+flux)*2.1;
        c+=mix(gold,vec3(1.,.58,.22),ore.g)*wires*(.36+.94*wave+1.4*flux)*(.15+1.13*hammered.b);
        c+=vec3(.79,.88,1.)*spec*.92;
        c*=.31+.69*smoothstep(.0,.023,seam);
        c+=tint*(.041+rim*4.6+flux*.43+stress*.46)*intensity;
        c+=(tint+.14)*(1.15+stress)*(.042+.55*impact+burst*.45)*(.28+.72*ore.b);
        c*=.21+.99*pow(hammered.g,1.22)+.54*spec;
        c+=vec3(.78,.89,1.)*rim*1.8*power;
        float ferrule=line(sweep-.062,.009)+line(sweep-.089,.004);
        c+=stream*(head*(.37+1.82*wires)+pulse*(wires+.22)+ferrule*(.58+spec));
        float crack=pow(sat(1.-abs(hammered.g-.39)*18.),2.);
        c+=(gold+.1)*crack*(.375+1.75*stress+impact)*(.4+.8*wave);
    }else if(layer==1){
        float y=st.y;
        vec2 flow=vec2(st.x*3.-t*.39+idx*.234,y*.147+.07*t);
        vec3 noise=texture(fields,flow).rgb;
        vec3 fine=texture(fields,flow*vec2(3.,2.1)+noise.xy*.074).rgb;
        float d=max(0.,abs(y)-.112);
        float core=exp(-d*(rad<1.?16.:46.));
        float edge=exp(-d*14.);
        float tail=exp(-d*3.9)*(1.-smoothstep(.62,1.,d));
        float filament=line(y-(noise.r-.5)*.33,.009)+line(y+(fine.b-.5)*.49,.005);
        float vapor=pow(sat(noise.g*.72+fine.r*.77-.11),3.);
        c=tint*(core*1.52+edge*.42+tail*.075);
        c+=mix(gold,blue,power)*(tail*vapor*.69+.23*filament*noise.g)*(power+.32);
        c+=vec3(1.,.72,.46)*core*(.19+.21*pressure);
        c+=stream*(.14+1.04*stress)*(head*10.+pulse*2.3)*(.32+fine.g)*tail;
        c*=face*intensity*(.62+.8*stress+.35*flux)*(.74+.86*fine.g)*(.41+.59*launch);
    }else if(layer==2){
        c=(tint+.45)*pow(sat(1.-abs(st.x)),2.)*(1.-abs(st.y))*face*face*7.;
    }else if(layer==6){
        float z=fract(chaser+face/3.);
        vec2 q=vec2(st.x*2.-current*.61,st.y*.124+face*.36-t*.14);
        vec4 cloud=texture(fields,q);
        vec4 detail=texture(fields,q*2.3+cloud.rb*.116);
        float vapor=smoothstep(.29,.83,cloud.b*.58+detail.r*.42);
        float offset=.29*(detail.b-.5)+.47*(cloud.r-.5);
        float dst=abs(st.y-offset);
        float veil=exp(-dst*3.5)*(1.-smoothstep(.48,1.,abs(st.y)));
        float wind=exp(-z*5.)*smoothstep(.0,.043,z);
        vec3 flame=mix(vec3(1.,.47,.12),vec3(.13,.65,1.),smoothstep(208.,428.,frame)*(.57+.21*face));
        c=(flame+.12)*veil*(.032+.72*vapor)*(.12+1.7*wind)*(.24+.97*forming);
        c+=flame*exp(-dst*31.)*wind*(.41+.93*vapor);
        c*=smoothstep(79.,115.,frame)*(1.-smoothstep(1152.,1184.,frame));
    }else if(layer==5){
        float z=st.x*TAU;
        float lane=.5+.5*sin(TAU*(pathU-current)*5.+idx*2.+sin(z*8.-t*3.));
        float charge=smoothstep(.25,.82,lane)*(.11+.77*face+impact+head+2.*pulse);
        c=mix(vec3(1.,.48,.15),vec3(.43,.82,1.),wave)*charge*
            (exp(-abs(st.y)*4.)+2.9*exp(-abs(st.y)*16.))*smoothstep(360.,450.,frame);
    }else{
        float u=clamp(st.x-pathU*.026,0.,1.),y=st.y;
        vec2 flow=vec2(u*.72-t*.22+idx*.56,y*.089+.063*t);
        vec4 billow=texture(fields,flow);
        vec4 wisps=texture(fields,flow*vec2(2.34,3.17)+.137*billow.gb);
        float offset=(billow.b-.5)*.72+(wisps.g-.5)*.25;
        float d=y-offset*(.29+u);
        float fall=pow(1.-u,1.36)*smoothstep(0.,.029,u)*(1.-smoothstep(.68,1.,abs(y)));
        float plume=exp(-abs(d)*3.6)*(.16+1.1*billow.g+.42*wisps.r);
        float bright=exp(-abs(d+.07)*23.)+.41*exp(-abs(d-.19)*37.);
        float jet=exp(-abs(d+.32*billow.r)*9.)*(.45+wisps.g);
        float cool=smoothstep(95.,207.,frame);
        vec3 vapor=mix(vec3(1.,.43,.13),vec3(.038,.241,1.),cool);
        vapor=mix(vapor,vec3(.01,1.,.73),cool*.73*pow(.5+.5*cos(idx*1.8-t*1.57),4.));
        c=vapor*plume*1.15+vec3(.21,.61,1.)*jet*.41*cool+vec3(1.,.51,.17)*bright*(1.-u)*.94;
        float kata=smoothstep(188.,231.,frame)*(1.-smoothstep(335.,421.,frame));
        // Iridescent shear layer along the cool side of the plume.
        float silk=exp(-abs(d-.19-.22*billow.g)*7.8)*smoothstep(.12,.7,wisps.g+billow.r*.31);
        c+=vec3(.018,1.,.69)*silk*(.38+.33*sin(t*3.+u*7.+idx))*cool;
        c+=kata*vec3(.019,.34,1.)*exp(-abs(d+.06)*3.4)*(.48+.74*wisps.r);
        c*=.18+kata*.41+.21*smoothstep(343.,401.,frame);
        c*=1.58*(1.-smoothstep(.02,1.,abs(pathU)));
        if(frame>1184.){
            vec3 silkHome=mix(vec3(.022,.78,1.),vec3(1.,.34,.048),smoothstep(-.54,.23,d));
            c=(silkHome*plume*1.72+vec3(1.,.73,.39)*bright*1.5)*fall*face;
            c*=(1.-smoothstep(.17,1.,abs(pathU)))*(1.-smoothstep(1272.,1297.,frame));
            color=vec4(c*depthFade*smoothstep(1198.,1210.,frame),0.);
            return;
        }
        c*=fall*face*smoothstep(81.,101.,frame)*(1.-smoothstep(498.,539.,frame));
    }
    // Thin triangles may extrapolate by a fraction of a pixel. Protect the HDR mip chain.
    // Reserve the warm foreground silhouette and let distant hoops fall into mist.
    float open=smoothstep(332.,386.,frame)*(1.-smoothstep(489.,574.,frame));
    vec3 radial=vec3(center.x,0.,center.z+43.);
    float facing=dot(normalize(eye.xz+vec2(0.,43.001)),normalize(radial.xz+vec2(.0001)));
    float rear=1.-smoothstep(-.31,.58,facing);
    float local=1.-smoothstep(126.,190.,length(eye.xz+vec2(0.,43.)));
    if(layer==0){
        c=mix(c,mix(vec3(.044,.085,.155),vec3(.12,.048,.03),.5+.5*facing),
             rear*local*(.83*open+.62*pressure));
        c+=gold*open*.14*(1.-rear);
    }else{
        c*=1.-open*.19;
        c*=1.-rear*local*(.91*open+.78*pressure);
        c*=1.-pressure*.34;
    }
    float charge=smoothstep(1104.,1152.,frame)*(1.-smoothstep(1152.,1184.,frame));
    float cool=smoothstep(1156.,1210.,frame);
    c*=mix(vec3(1.),vec3(.92,.79,.69),open);
    c*=1.-.37*pressure*local;
    if(layer==0){
        c+=(gold+.08)*charge*(.62+3.7*stress)*(1.+flux);
        c=mix(c,gold*(.35+1.6*flux)+c*vec3(.64,.28,.09),cool);
    }else{
        c*=1.+charge*1.57;
        c=mix(c,c*vec3(1.4,.48,.09),cool);
    }
    if(layer==1){
        float band=exp(-abs(st.y)*9.);
        float wake=exp(-abs(st.y)*2.4);
        vec3 fire=mix(vec3(1.,.39,.075),vec3(.18,.61,1.),smoothstep(218.,397.,frame)*(.61+.36*sin(spin)));
        vec3 jet=(fire+.11)*(band*(.15+5.3*flare)+wake*flare*.52);
        jet+=vec3(1.,.76,.36)*exp(-abs(st.y)*43.)*(.28+3.7*flare);
        float cut=smoothstep(125.,147.,frame)*(1.-smoothstep(320.,420.,frame));
        vec3 blade=vec3(1.,.36,.067)*(exp(-abs(st.y)*31.)*3.78+band*.62+wake*.096);
        blade*=.065+(1.-smoothstep(.022,.49,abs(chaser-.29)))*(.68+3.5*flare);
        float trace=smoothstep(160.,218.,frame);
        blade+=trace*(vec3(.93,.67,.41)*exp(-abs(st.y)*36.)*1.6+vec3(.083,.29,1.)*band*.36);
        c=mix(c,mix(jet*(1.-rear*.14),blade,cut)*.92,forming);
        float gesture=smoothstep(197.,237.,frame)*(1.-smoothstep(321.,377.,frame));
        c+=gesture*vec3(.036,.36,1.)*exp(-abs(st.y+.29)*6.)*exp(-chaser*2.9)*smoothstep(.0,.06,chaser)*.78;
    }
    if(layer==2)c*=1.-.88*forming;
    if(layer!=4&&frame>51.&&frame<145.)c*=smoothstep(125.,134.,frame);
    if(layer==6)c*=.77-.26*forming;
    // Green exists only in travelling energy. Leave the alloy, sea pass and sky untouched.
    if(reflected==0&&layer!=0&&layer!=3&&layer!=4){
        float travel=fract(pathU-current*1.31+idx*.13);
        float emerald=smoothstep(78.,105.,frame)*(1.-smoothstep(1131.,1192.,frame));
        float surge=pow(.5+.5*cos(TAU*(idx*.1-t*.32)),2.);
        float peak=smoothstep(.0,.06,travel)*exp(-travel*3.8);
        float flash=emerald*(.095+.24*surge);
        vec3 jade=vec3(.014,1.,.648);
        if(layer==6){
            float tail=exp(-abs(st.y)*4.2)*(1.-smoothstep(.45,.92,abs(st.y)));
            float gate=face<.5?1.:.21;
            c=mix(c,jade*(dot(c,vec3(.94,.98,.68))+.88*tail*peak),flash*gate);
        }
        if(layer==1||layer==5){
            float strength=flash*peak;
            c=mix(c,jade*dot(c,vec3(.82,1.,.86)),strength*.87);
            c+=jade*strength*(.75+.85*impact)*exp(-abs(st.y)*5.);
        }
        if(layer==2)c=mix(c,jade*dot(c,vec3(.63,.78,.44)),flash*peak);
    }
    if(frame<52.)c*=1.-smoothstep(48.,52.,frame);
    // A moving emitter traces a growing arc. Only close the loop once
    // the spark has travelled around it, then keep the coloured wake.
    if(frame>95.&&frame<225.&&(layer==1||layer==6||layer==2)){
        float drawn=min(1.12,.028+current);
        // Once the tip completes its first orbit the wake fills in gradually.
        float arcFade=1.-smoothstep(.28,.79,chaser);
        c*=mix(.13+.87*arcFade,1.,smoothstep(1.3,2.6,current));
        c*=1.-smoothstep(drawn,drawn+.08,chaser);
    }
    float forged=smoothstep(395.,525.,frame)*(1.-smoothstep(1150.,1185.,frame));
    if(layer==1&&forged>0.){
        float dist=abs(st.y);
        float p=fract(pathU-current+idx*.021);
        float lane=pow(.5+.5*cos(TAU*(p*2.+.15*sin(t*2.+idx))),3.);
        float band=exp(-abs(st.y-.21-.03*sin(11.*arc+t*2.))*14.);
        float glow=exp(-dist*3.5)*(1.-smoothstep(.61,1.,dist));
        vec3 fluxLight=mix(vec3(.021,.192,1.),vec3(.009,1.,.67),lane);
        c=mix(c,c*vec3(.44,.58,.81),forged*.86);
        c+=forged*(.39+.55*stress+impact)*(
            fluxLight*(glow*(.28+lane*.72)+band*.57)+vec3(1.,.231,.028)*exp(-abs(st.y+.145)*22.)*(.24+1.29*wave));
    }
    if(layer==1||layer==5||layer==6){
        c*=1.-smoothstep(.58,.99,abs(st.y));
        if(layer==1){
            float surge=smoothstep(472.,540.,frame)*(1.-smoothstep(731.,1020.,frame));
            float side=sin(idx*2.33+frame*.043+pathU*TAU*2.);
            vec3 iridescence=mix(vec3(.025,.226,1.),vec3(.018,1.,.718),.41+.36*side);
            float wake=exp(-abs(st.y+.18)*4.8)*(1.-smoothstep(.36,.98,abs(st.y)));
            c+=surge*(.32+wave*.85+.48*impact)*iridescence*wake*(1.-rear*.88);
            c+=surge*vec3(1.,.26,.058)*exp(-abs(st.y-.13)*14.)*(.36+.85*flux);
        }
    }
    if(layer==1){
        float w=abs(st.y);
        float loaded=smoothstep(535.,708.,frame)*(1.-smoothstep(1016.,1082.,frame));
        c*=1.-loaded*(.28+.23*impact);
        c*=1.-loaded*.76*exp(-w*19.);
        c+=loaded*(1.-rear*.83)*(.25+.75*wave)*vec3(1.,.261,.038)*exp(-abs(st.y+.12)*26.);
    }
    if(layer==1||layer==6){
        float soft=smoothstep(531.,632.,frame)*(1.-smoothstep(1152.,1185.,frame));
        float mask=layer==1?smoothstep(.074,.16,abs(st.y)):.64;
        c*=mix(1.,.084+.76*mask,soft);
        c*=1.-soft*.65*rear;
        if(layer==1){
            float balance=mix(1.,.26+.65*smoothstep(.062,.195,abs(st.y)),smoothstep(469.,554.,frame)*(1.-soft));
            c*=balance;
            vec3 hues=mix(vec3(1.,.41,.089),vec3(.086,.39,1.),smoothstep(-.31,.31,sin(idx*2.74+t*.41)));
            c*=mix(vec3(1.),.52+hues*.67,soft*.78);
        }
    }
    if(frame>=1085.&&frame<1152.)c*=.49+.51*smoothstep(1128.,1152.,frame);
    // All ten castings use the same white alloy. Illumination comes from
    // the sun on world +X and cooler bounced skylight in the shadow.
    float silver=smoothstep(131.,183.,frame)*(1.-smoothstep(1173.,1228.,frame));
    vec3 skylight=vec3(.37,.54,.78);
    vec3 daylight=vec3(1.,.61,.33);
    float lumen=dot(c,vec3(.29,.53,.18));
    float facingSun=lightSide*(.43+.57*direct);
    if(layer==0){
        vec3 enamel=mix(skylight,vec3(.94,.95,1.),lightSide);
        float rim=pow(sat(1.-face),2.);
        vec3 pearl=enamel*(.084+.61*lumen+rim*.27);
        pearl+=daylight*facingSun*(.34+lumen*.49);
        pearl+=vec3(1.,.99,.95)*(.072+.26*flux+.13*impact);
        pearl*=mix(.64,1.1,lightSide)*(1.-local*rear*.55);
        pearl+=vec3(.61,.81,1.)*pulse*.64*flux+daylight*direct*.19;
        if(frame>=539.&&frame<727.){
            float golden=lightSide*lightSide;
            pearl*=.86+.19*direct;
            pearl+=vec3(1.,.53,.18)*golden*(.24+1.36*direct*direct+.43*rim);
            pearl+=vec3(.33,.59,1.)*pulse*(.25+.42*wave);
        }
        vec3 ion=mix(vec3(.27,.54,1.),vec3(1.,.71,.39),lightSide);
        float flareBand=pow(sat(.5+.5*sin(st.y*4.+arc*3.)),5.);
        vec3 plasma=ion*(.18+.29*flux+rim*.93+.092*wave)+vec3(.92,.98,1.)*(.11+.81*flareBand+.44*pulse);
        pearl=mix(pearl,plasma,.76*smoothstep(368.,498.,frame));
        c=mix(c,pearl,silver);
    }else if(layer==1||layer==5||layer==6||layer==2){
        vec3 reflectedLight=mix(vec3(.38,.56,.94),vec3(1.24,.79,.46),lightSide);
        float aura=layer==1?smoothstep(.14,.52,abs(st.y)):.4;
        float gain=layer==1?.55:.68;
        c=mix(c,(reflectedLight*lumen*(1.07+lightSide*.28)*gain),silver*(.86-.52*aura));
    }
    if(frame>1184.){
        float home=smoothstep(1220.,1279.,frame);
        if(layer!=0)c*=1.-.83*home;
        else c=mix(c,vec3(1.,.32,.057)*(.22+dot(c,vec3(.53,.6,.29))*.47),home);
    }
    if(layer==1&&frame>1230.){
        float arrive=exp(-abs(frame-1271.+mod(idx,5.)*5.)*.44);
        c+=vec3(1.,.48,.17)*arrive*3.6*exp(-abs(st.y)*6.);
    }
    float turning=smoothstep(327.,384.,frame)*(1.-smoothstep(489.,530.,frame));
    if(layer!=0)c*=1.-.61*turning;
    if(layer==1||layer==6)c*=1.-.53*turning*rear;
    if(frame>=539.&&frame<727.&&layer==1){
        float grazing=smoothstep(.14,.48,abs(dot(normalize(eye-center),vec3(.95106,0.,.30902))));
        c*=mix(.12,.49,grazing)*(.52+.48*smoothstep(.0,.29,abs(st.y)));
    }
    if(layer==1&&frame>=525.&&frame<1152.){
        float thread=exp(-abs(abs(st.y)-.073)*54.);
        c+=thread*mix(vec3(.21,.51,1.),vec3(1.,.68,.32),lightSide)*(.42+.73*wave+.78*flux);
    }
    if(frame>=727.&&frame<1018.){
        float hub=exp(-abs(cos(pathU*TAU)+1.)*8.);
        c*=1.-hub*(layer==0?.57:.69);
    }
    // The band is a continuous opaque emitter. Bloom is added after depth resolve.
    if(layer==0&&frame>=175.&&frame<1193.){
        float solidity=smoothstep(175.,222.,frame)*(1.-smoothstep(1152.,1193.,frame));
        float crest=pow(sat(face),1.8);
        vec3 shell=mix(vec3(.5,.75,1.),vec3(1.,.79,.53),lightSide);
        float engraving=pow(.5+.5*cos(6.*st.y+arc*6.),2.);
        float hotCore=.26+crest*(.73+engraving*.24+.44*flux+.56*wave);
        float mass=.64+.36*smoothstep(320.,536.,frame);
        float visible=mix(1.,.55,rear*local);
        float intensity=hotCore*mass*visible*(1.+.88*charge);
        vec3 white=mix(shell,vec3(1.,.98,.95),crest*.62);
        white=mix(vec3(1.,.44,.088),white,smoothstep(334.,397.,frame));
        vec3 radiant=white*intensity+shell*(head*.73+.24*(1.-crest));
        float helix=sin(st.y*3.+pathU*TAU*8.-current*TAU*3.+glint*.53);
        float microline=1.-smoothstep(.035,.16+min(.4,fwidth(helix)),abs(helix));
        float progress=smoothstep(420.,546.,frame);
        radiant+=progress*(.32+.78*flux)*microline*mix(vec3(.043,.76,1.),vec3(1.,.56,.19),lightSide);
        radiant+=progress*vec3(.97,.98,1.)*pow(crest,4.)*(.53+1.43*pulse+.84*head);
        if(frame>=727.&&frame<1018.){
            // Under load the light breaks into coarse grains running along the band.
            float grain=texture(fields,vec2(pathU*41.-current*3.,st.y*.31+idx*.17)).g;
            float vein=texture(fields,vec2(pathU*13.-current*1.4,st.y*.17+idx*.41)).r;
            radiant*=.34+1.25*smoothstep(.36,.71,.6*grain+.4*vein);
        }
        c=mix(c,max(c*.87,radiant)+.19*c,solidity);
        c=mix(c,c*vec3(1.,.59,.29),1.-smoothstep(314.,387.,frame));
    }
    if(layer==1||layer==6||layer==4){
        float warm=smoothstep(154.,217.,frame)*(1.-smoothstep(336.,402.,frame));
        c=mix(c,c*vec3(.78,.62,.55),warm);
    }
    if(layer==1&&frame>539.&&frame<727.)c*=.72;
    if(frame>79.&&frame<330.){
        float wind=smoothstep(.67,2.81,current)*smoothstep(156.,229.,frame);
        if(layer==6)c*=wind;
        if(layer==4)c*=mix(1.-smoothstep(123.,161.,frame)+.14*smoothstep(.6,1.01,current),.88,wind);
        if(layer==1)c*=.61+.39*wind;
    }
    if(frame>=355.&&frame<539.&&layer==1){
        // One travelling crest, aligned with the sampled spark. Its soft
        // front straddles the UV seam and leaves a cooler, longer tail.
        float hold=smoothstep(355.,391.,frame)*(1.-smoothstep(498.,539.,frame));
        float turn=fract(chaser+.075)-.075;
        float crest=exp(-abs(turn)*18.)*(1.-smoothstep(.04,.075,-turn));
        float slip=exp(-chaser*4.7)*smoothstep(.0,.075,chaser);
        float band=abs(st.y);
        float streak=exp(-band*34.);
        float halo=exp(-band*4.3)*(1.-smoothstep(.51,.97,band));
        vec3 hot=mix(vec3(.65,.86,1.),vec3(1.,.70,.29),lightSide);
        vec3 cold=mix(vec3(.048,.39,1.),vec3(.14,.86,.94),.5+.44*sin(arc+idx));
        vec3 jet=hot*(.19+1.64*crest+slip)*(.26*halo+2.15*streak);
        float textureFlow=texture(fields,vec2(pathU*3.-current*.27,idx*.31+st.y*.1)).g;
        jet+=cold*slip*(.3+.76*textureFlow)*halo;
        // A second, offset current carries the direction through the brief
        // instant the leading point is hidden behind the central crossing.
        float echo=fract(chaser+.48+.041*sin(idx*2.3));
        float glimmer=exp(-echo*6.1)*smoothstep(.0,.063,echo);
        float ribbon=abs(st.y-.19-.069*sin(arc*3.-TAU*current+idx*.4));
        jet+=mix(cold,hot,.46)*glimmer*(.34*halo+1.24*exp(-ribbon*14.));
        // Keep tangent crossings legible when ten projected rims converge.
        float outer=smoothstep(-.96,-.24,cos(arc));
        c*=1.-hold*(.36*(1.-outer)+.17*(1.-slip));
        c+=hold*jet*(1.-.71*rear)*(.22+1.27*outer);
    }
    if(frame>=727.&&frame<1018.){
        float surge=overload();
        float front=pow(.5+.5*cos(arc-frame*.34+idx),5.);
        // Pulses add light to an already incandescent ring.
        c*=1.04+surge*(.41+.66*front);
        if(layer==0)c=max(c,vec3(.16,.34,.72)*(.63+sat(face)));
        if(layer==0)c+=vec3(.28,.65,1.)*surge*2.15;
        if(layer==1)c+=vec3(.17,.48,1.)*surge*(1.61+front*4.8)*exp(-abs(st.y)*6.);
    }
    if(frame>=1215.&&frame<1305.&&layer==1){
        float time=frame-1271.+mod(idx,5.)*5.;
        vec3 energy=mix(vec3(.11,.64,1.),vec3(1.,.45,.077),.49+.41*sin(arc*2.+frame*.21));
        c+=energy*exp(-abs(st.y)*6.)*(.75+1.51*wave)*(1.-smoothstep(-9.,2.,time));
        c+=vec3(1.,.73,.44)*exp(-abs(time)*.4-abs(st.y)*4.)*5.;
    }
    float gilded=smoothstep(171.,202.,frame)*(1.-smoothstep(1106.,1186.,frame));
    float sunlight=.54+.46*lightSide;
    vec3 honey=vec3(1.,.32,.042);
    float ember=.48+.52*pow(.5+.5*cos(arc*3.-current*TAU+idx),2.);
    if(layer==0){
        float edge=1.-smoothstep(.075,.72,face);
        float luma=dot(c,vec3(.28,.57,.15));
        vec3 trim=honey*(.8+luma*1.4+.53*ember);
        c=mix(c,trim,edge*gilded*.92);
    }
    if(layer==1){
        if(frame<226.)gilded*=1.-smoothstep(.028+current,.108+current,chaser);
        float filament=exp(-abs(abs(st.y)-.095)*49.);
        float aura=exp(-abs(st.y)*8.);
        c*=mix(vec3(1.),vec3(1.,.88,.76),gilded);
        c+=honey*(filament*1.32+aura*.26)*gilded*sunlight*ember*(1.-rear*.65);
    }
    // Atmospheric separation between the near arcs and the far side.
    c*=1.-turning*rear*.83;
    // Distant silhouettes are backlit even when crossing the solar disc.
    if(layer==0)c+=turning*rear*vec3(.85,.82,.88)*(.53+.54*lightSide);
    if(layer==1)c+=turning*rear*vec3(.38,.49,.68)*exp(-abs(st.y)*13.);
    if(frame>=727.&&frame<1018.){
        // Compress the light where ten near-tangent arcs overlap.
        float focus=exp(-3.7*(cos(arc)+1.));
        if(layer==0)c=mix(c,min(c,vec3(1.30,1.55,2.24)),.88*focus);
        else c*=1.-.89*focus;
    }
    float growing=smoothstep(164.,210.,frame)*(1.-smoothstep(326.,380.,frame));
    if(layer!=0)c*=1.-.47*growing;
    else c=c*(1.-.58*growing*(1.-smoothstep(205.,290.,frame)))+growing*mix(vec3(.42,.21,.105),vec3(.98,.73,.49),smoothstep(205.,250.,frame));
    if(layer==1 && frame>126. && frame<331.){
        float tip=smoothstep(0.,.036,chaser)*(1.-smoothstep(.74,1.,chaser));
        float ember=exp(-abs(st.y)*7.)*exp(-chaser*4.2)*tip;
        float linear=smoothstep(132.,152.,frame)*(1.-smoothstep(300.,330.,frame));
        c+=vec3(1.,.52,.21)*ember*3.45*linear;
        float amberArc=smoothstep(167.,214.,frame)*linear;
        c+=vec3(1.,.64,.29)*exp(-abs(st.y)*29.)*amberArc*(.45+1.9*flare);
        c+=vec3(.02,.42,1.)*exp(-abs(st.y-.19)*4.3)*linear*exp(-chaser*3.5)*tip*.69;
    }
    // Keep the rear plane soft through the turn, with occasional highlights.
    if(layer!=0)c*=1.-.31*turning*rear;
    if(layer==0)c*=1.-.23*turning*(1.-rear);
    if(layer==1){
        // A narrow, moving gold line with a cooler evaporating wake above it.
        float swash=exp(-chaser*3.2)*smoothstep(.0,.16,chaser);
        float brush=st.y-.12-.09*sin(arc*3.+idx-current*TAU);
        c+=vec3(.022,.25,.74)*swash*exp(-abs(brush)*3.3)*growing*(1.42+.86*wave);
        c*=1.-.41*turning*smoothstep(.045,.23,abs(st.y));
    }
    if(frame>162.&&frame<385.){
        float kata=smoothstep(162.,210.,frame)*(1.-smoothstep(316.,385.,frame));
        if(layer==1){
            float rim=exp(-abs(st.y)*36.);
            c*=mix(1.,.28+.32*rim,kata);
            c+=kata*vec3(.041,.19,.43)*exp(-abs(st.y-.21)*5.)*(.16+flare*1.1);
        }else if(layer!=0)c*=1.-.23*kata;
    }
    c*=1.-turning*rear*.24;
    c*=depthFade;
    if(any(isnan(c))||any(isinf(c)))discard;
    color=vec4(clamp(c,0.,32.),1.);
}
