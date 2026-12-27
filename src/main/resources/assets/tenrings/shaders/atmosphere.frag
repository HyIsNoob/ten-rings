#version 150
// Depth-limited, front-to-back integration of the atmosphere shared by both worlds.
uniform mat4 inverseVP;
uniform vec3 eye,contacts;
uniform float omega,frame,baseY,ceiling,strain,impact;
uniform sampler3D weather;
uniform sampler2D solid;
in vec2 uv;
out vec4 color;
const vec3 coal=vec3(.003,.003,.012);
const vec3 sun=vec3(1.,.243,.057);
const vec3 ions=vec3(.155,.466,1.);
float sat(float v){return clamp(v,0.,1.);}
vec3 pointAt(float z){
    vec4 p=inverseVP*vec4(uv*2.-1.,z,1.);
    return p.xyz/p.w;
}
float noise(vec2 pixel){
    return fract(52.982*fract(dot(pixel,vec2(.06711056,.00583715))));
}
void main(){
    float t=frame/30.;
    float lock=smoothstep(488.,629.,frame);
    float hold=smoothstep(621.,641.,frame);
    float centreY=(baseY+ceiling)*.5;
    vec3 ro=eye-vec3(0.,centreY,-43.);
    vec3 rd=normalize(pointAt(.5)-eye);
    float hit=distance(eye,pointAt(texture(solid,uv).r*2.-1.));
    float along=-dot(ro,rd);
    float bound=sqrt(max(0.,150.*150.-dot(ro+rd*along,ro+rd*along)));
    float start=max(.24,along-bound);
    float end=min(hit,along+bound);
    if(start>=end){color=vec4(0.);return;}
    float farView=smoothstep(114.,198.,length(ro));
    float gap=ceiling-baseY;
    float sunBeam=pow(sat(dot(rd,normalize(vec3(.67,.035,-1.)))),7.);
    float phase=.5+.29*(noise(gl_FragCoord.xy)-.5);
    // In the close shots the air is a thin veil, and fewer samples carry it.
    float steps=frame>=539.&&frame<727.?20.:frame>=727.&&frame<1018.?34.:52.;
    float stepSize=(end-start)/steps;
    float trans=1.;
    vec3 fog=vec3(0.);
    float travel=max(0.,frame-(frame>=1109.?1109.:frame>=977.?977.:frame>=754.?754.:632.))/30.;
    for(int i=0;i<int(steps);i++){
        float u=(float(i)+phase)/steps;
        float dst=start+(end-start)*u*(.52+.48*u);
        float dx=stepSize*(.52+.96*u);
        vec3 p=ro+rd*dst;
        float r=length(p.xz);
        float signY=p.y>0.?1.:-1.;
        float alt=gap*.5-abs(p.y)+r*r/(p.y>0.?2304.:2560.);
        if(alt<-.3||alt>31.)continue;
        float reach=mix(contacts.x,contacts.y,step(0.,p.y));
        float d=r-reach;
        float spoke=.5+.5*cos(10.*(atan(p.x,p.z)-contacts.z+omega*(alt*.098+abs(d)*.059)));
        float plume=exp(-abs(d)*.099)*spoke*spoke*hold;
        float air=smoothstep(1.,17.,r);
        vec2 radial=p.xz/max(r,.05);
        vec3 wind=vec3(t*1.25,signY*t*.39,t*.26);
        wind.xz+=radial*(air*lock*(2.*(t-17.)+strain*19.)+2.*sin(alt*.39+t*.91));
        // Banking vapour rolls back at each compression front.
        vec3 q=p;
        q.y=alt*(1.25+.55*lock);
        q.xz+=vec2(radial.y,-radial.x)*(2.7*sin(alt*.51+t)+.7*t);
        vec4 a=textureLod(weather,(q-wind)*.0102,0.);
        vec4 b=textureLod(weather,(q+wind*.25)*.025+a.arg*.11,1.);
        float shred=textureLod(weather,(q-wind*.52)*.067+b.brg*.16,1.).b;
        float f=.41*a.r+.29*a.g+.21*b.g+.09*shred;
        // Roll a billow over the film of escaping vapour. Shift its
        // sampling position with both the polar current and the spray.
        float updraft=exp(-abs(d)*.104)*exp(-alt*.09)*smoothstep(507.,549.,frame);
        float arc=atan(p.x,p.z)-contacts.z;
        float foot=.5+.5*cos(arc*10.+omega*alt*1.45);
        float sidelong=sin(d*.36-alt*.51+t*2.31+1.44*b.g);
        float curls=0.;
        if(updraft>.013){
            vec3 eddy=vec3(p.x,alt,p.z);
            eddy.xz-=radial*(t*5.1+alt*.6+sidelong*2.64);
            eddy.y-=t*4.2+2.9*cos(.46*d-alt*.55+t*1.71);
            vec3 w=textureLod(weather,eddy*.036+a.rbg*.22,0.).rgb;
            vec3 wisps=textureLod(weather,eddy*.111+w.gbr*.105,1.).rgb;
            curls=smoothstep(.33,.72,.54*w.r+.29*wisps.g+.17*shred);
        }
        float roll=updraft*(.15+foot*.85)*curls;
        float foam=roll*smoothstep(.18,2.13,alt)*exp(-abs(alt-3.3-impact*2.7)*.154);
        float bank=(p.y>0.?12.5:8.)*(1.-.62*strain);
        bank*=.48+smoothstep(42.,99.,r)*.94;
        float thickness=bank+5.6*plume+3.1*impact+6.2*roll;
        float body=sat((f-.368)*5.-alt/max(2.,thickness)+.19+plume*.62);
        float ringFront=exp(-abs(d-travel*27.+(b.b-.5)*5.)*.42)*exp(-abs(alt)*.21)*hold;
        float haze=.00165*exp(-alt*.11);
        float density=(body*body*.19+.047*plume*body+.061*ringFront+haze)
                *smoothstep(1.1,8.,dst)*(1.-smoothstep(118.,149.,length(p)));
        if(signY<0.){
            density*=mix(.16,.68,farView);
            density*=smoothstep(.12,3.4,alt);
        }
        // Fine aerosol comes off the moving wake and dissipates above the impact zone.
        float sprayMist=exp(-abs(d)*.157)*exp(-abs(alt-2.2)*.25)*hold*
            smoothstep(.34,.66,f)*(signY<0.?1.:0.)*smoothstep(2.,6.,dst);
        density+=sprayMist*(.059+.093*impact);
        density+=foam*(.098+.096*impact);
        density*=mix(1.,.57,smoothstep(728.,789.,frame)*(1.-smoothstep(975.,1050.,frame)));
        density*=1.-smoothstep(1154.,1209.,frame);
        float pressView=smoothstep(706.,765.,frame)*(1.-smoothstep(1017.,1020.,frame));
        density*=1.-pressView*.51*(1.-.68*impact);
        if(frame>=497.&&frame<539.)density*=smoothstep(5.,17.,dst)*.74;
        // Steam from the contact zones curls inwards, with a cool, dense core.
        float convection=smoothstep(536.,582.,frame)*(1.-smoothstep(1017.,1061.,frame));
        float h=clamp((p.y+gap*.5)/gap,0.,1.);
        float vent=exp(-abs(d+3.4*h)*.16)*foot*foot*(1.-smoothstep(.13,.72,h));
        float kiln=exp(-length(p.xz+vec2(sin(t*.94+h*3.),cos(t+h*2.))*h*7.)*.115);
        float vapor=convection*(vent*.24+kiln*.29)*smoothstep(.33,.68,f+.11*b.r);
        density+=vapor*smoothstep(2.,6.,dst);
        if(frame>=71.&&frame<216.||frame>=385.&&frame<497.)density*=.45;
        if(frame>=216.&&frame<331.)density*=.03;
        if(frame>=539.&&frame<727.)density*=signY>0.?.035:mix(.4,.05,smoothstep(2.,9.,alt));
        if(density<.00004)continue;
        float opacity=1.-exp(-density*dx);
        // Approximate directional extinction with an occluding sample toward the sun.
        vec4 lit=textureLod(weather,(q-wind+vec3(2.5,3.9,-3.1))*.0102,0.);
        float rim=sat((a.r-lit.r)*2.3+.38*b.r+.14);
        float sunlight=(.2+sunBeam*1.9)*(.23+.77*smoothstep(-22.,80.,p.x));
        vec3 ambient=mix(vec3(.05,.019,.044),vec3(.008,.014,.046),lock);
        vec3 warm=sun*(.095+.84*sunlight+.16*(1.-lock));
        vec3 cold=ions*(.08+.26*lock);
        vec3 edge=mix(warm,cold,sat(.39*lock+.44-.008*p.x+.19*signY));
        float scatter=pow(rim,3.)*(.75+2.5*sunBeam);
        vec3 light=ambient+edge*(.08+scatter)+sun*(.048+.35*sunBeam)*(1.-lock);
        light=mix(light,coal,sat(body*.98+.24-rim*.41));
        light+=sun*pow(sat(b.r+.23*a.a),6.)*(.37+.46*strain);
        light+=mix(ions,sun,.32+.26*signY)*(plume*(.24+impact*.64)*(.12+.85*rim)+ringFront*(.51+1.63*impact));
        light+=ions*hold*exp(-r*.064)*(.18+.41*impact);
        float flash=pow(.5+.5*sin(5.*(atan(p.x,p.z)-contacts.z)-.36*sin(t*1.8)),2.);
        vec3 bounced=mix(vec3(.021,.19,1.),vec3(.014,1.,.674),flash);
        light+=bounced*(.27+.57*rim)*plume*(.55+impact)*exp(-alt*.12);
        light+=sprayMist*(.32+rim*.97)*vec3(.48,.79,1.);
        vec3 tinge=mix(vec3(1.,.23,.028),vec3(.048,.28,1.),smoothstep(-.61,.65,sin(arc*5.)));
        vec3 glimmer=mix(tinge,bounced,.38+.43*curls);
        light+=foam*(glimmer+.23)*(.41+2.2*rim+impact*.65);
        light+=updraft*(glimmer+.058)*(.21+1.33*pow(rim,2.87))*(.44+shred);
        light+=glimmer*pow(sat(1.-abs(curls-.52)*2.4),3.)*updraft*(.49+.61*impact);
        float column=exp(-r*.12)*smoothstep(902.,918.,frame)*(1.-smoothstep(1011.,1040.,frame));
        light+=column*mix(sun,ions,sat(.5+.04*p.x))*(.14+rim);
        float storm=smoothstep(35.,51.,frame)*(1.-smoothstep(440.,548.,frame));
        float above=smoothstep(.05,.372,rd.y);
        float hue=storm*(.52+.48*above);
        float heat=pow(sat(b.r+.23*a.a),6.);
        vec3 dusk=vec3(.004,.013,.041)+vec3(.018,.122,.316)*(.079+scatter)*(.36+.9*b.g);
        dusk+=vec3(.214,.046,.013)*heat*(.36+2.37*rim);
        dusk+=mix(vec3(.067,.19,.54),vec3(1.,.48,.26),smoothstep(-.31,.53,rd.x))*
            (.03+.54*sunBeam)*(1.-above)*(.45+scatter);
        // Low angled sunlight catches the banks of cloud beyond the turning rings.
        float dawn=smoothstep(132.,223.,frame)*(1.-smoothstep(458.,515.,frame));
        float backlight=pow(sat(1.-abs(rd.y-.22)),6.)*sunBeam;
        dusk+=dawn*(.3+rim)*(vec3(.68,.30,.14)*backlight+
            vec3(.047,.112,.21)*pow(sat(b.g+.43*shred),3.));
        light=mix(light,dusk,hue*.94);
        if(frame>=36.&&frame<385.){
            // Exterior storm shots: cool the haze and keep the upper sky dark.
            float grey=dot(light,vec3(.36,.5,.14));
            vec3 lilac=grey*mix(vec3(.72,.86,1.36),vec3(1.06,.98,1.16),smoothstep(-.4,.5,rd.x));
            light=mix(light,lilac,.86)*(1.-.52*smoothstep(.06,.33,rd.y));
        }
        vec3 silverSteam=mix(vec3(.034,.047,.077),vec3(.67,.8,1.),sat(.11+rim*.85+shred*.21));
        silverSteam+=vec3(.95,.38,.072)*sunBeam*rim;
        light=mix(light,silverSteam,smoothstep(.009,.112,vapor)*.86);
        float stormSky=smoothstep(76.,148.,frame)*(1.-smoothstep(1008.,1018.,frame));
        vec3 skylight=mix(vec3(.93,1.28,1.49),vec3(.22,.29,.36),smoothstep(455.,539.,frame));
        light*=mix(vec3(1.),skylight,stormSky*smoothstep(-.075,.46,rd.y));
        if(signY>0.){
            float openSky=pressView*smoothstep(.16,.67,rd.y);
            opacity*=1.-.39*openSky;
            light+=mix(vec3(.018,.072,.24),vec3(.32,.09,.033),smoothstep(-.24,.62,rd.x))
                    *openSky*(.38+.93*rim);
        }
        fog+=light*(trans*opacity);
        trans*=1.-opacity;
        if(trans<.016)break;
    }
    float visibility=mix(1.,.44,farView);
    if(any(isnan(fog))||any(isinf(fog)))fog=vec3(0.);
    color=vec4(fog,1.-trans)*visibility;
}
