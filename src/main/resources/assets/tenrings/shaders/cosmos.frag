#version 150
in vec2 uv;
out vec4 color;
uniform mat4 inverseVP, vp;
uniform vec3 eye;
uniform float omega,frame,baseY,ceiling,strain,impact;
uniform vec3 contacts;
uniform int cinema,ocean;
uniform sampler2D fields,scene,depthMap;
const vec3 amber=vec3(1.,.29,.068);
const vec3 ice=vec3(.18,.5,1.);
const vec3 rose=vec3(.75,.23,.24);
float sat(float x){return clamp(x,0.,1.);}
float hash(vec2 q){
    vec3 p=fract(q.xyx*vec3(.1031,.103,.0973));
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
float stars(vec2 p,float density){
    vec2 g=floor(p);
    vec2 r=fract(p)-.2-.6*vec2(hash(g+.19),hash(g-.41));
    float h=hash(g);
    return smoothstep(density,1.,h)*exp(-dot(r,r)*65.);
}
vec3 field(vec3 p,vec3 n){
    vec3 w=pow(abs(n),vec3(5.));w/=dot(w,vec3(1));
    return texture(fields,p.xy).rgb*w.z+texture(fields,p.xz).rgb*w.y+texture(fields,p.yz).rgb*w.x;
}
vec3 cosmos(vec3 d){
    vec3 p=d*1.25;
    p.y+=p.x*.24+.11+frame*.000065;
    vec3 a=field(p*.34,d);
    vec3 b=field(p*.56+a*.21,d);
    float cloud=pow(sat(a.x*.66+b.r*.8-.28),3.);
    float band=exp(-abs(p.y+(a.g-.5)*.68)*3.5);
    vec3 col=vec3(.0012,.0016,.006)+cloud*mix(vec3(.07,.042,.17),vec3(.085,.2,.43),b.b)*(.22+band*1.8);
    col+=pow(sat(b.g+.2*a.r),6.)*band*mix(ice,rose,a.g)*.35;
    vec2 starUV=vec2(atan(d.z,d.x),asin(clamp(d.y,-1.,1.)));
    col+=(stars(starUV*181.,.96)*.55+stars(starUV*69.,.974)*2.)*mix(ice,vec3(1.,.8,.69),a.b);
    return col;
}
// Storm sky of the film's exterior shots: near-black blue, salmon cloud, cold vapour and
// a pale horizon. core = vapour centre and falloff, band = base, tilt and height of the light.
vec3 stormSky(vec2 q,vec4 core,float vapour,vec3 band,out vec3 pale){
    float t=frame/30.;
    vec4 low=texture(fields,q*vec2(.17,.31)+vec2(.13-t*.0021,.41),2.);
    vec4 mid=texture(fields,q*vec2(.34,.55)+low.rg*.24+vec2(t*.0031,0.),2.6);
    vec4 fine=texture(fields,q*vec2(1.1,1.6)+mid.gb*.21-vec2(t*.0053,0.),2.2);
    float mass=.47*low.r+.35*mid.g+.18*fine.b;
    vec3 deep=vec3(.006,.021,.062)+vec3(.012,.071,.21)*pow(mid.b,2.)*2.;
    float corner=smoothstep(.16,.81,abs(q.x+.07));
    float puff=smoothstep(.34,.63,.66*mid.r+.34*fine.g+.07*corner);
    vec3 salmon=mix(vec3(.095,.052,.061),vec3(.61,.29,.225),smoothstep(.43,.78,mass+.13*fine.r));
    vec3 sky=mix(deep,salmon,puff*(.37+.61*corner));
    vec2 away=q-core.xy;
    float swirl=exp(-core.z*away.x*away.x-core.w*away.y*away.y);
    float strand=smoothstep(.41,.76,.61*mid.b+.39*fine.r);
    sky+=vapour*mix(vec3(.018,.14,.47),vec3(.17,.62,.94),strand*fine.g*1.6)*swirl*(.13+1.7*strand);
    float right=smoothstep(-.79,.57,q.x);
    pale=mix(vec3(.16,.155,.36),vec3(.93,.74,.79),right);
    float dawn=1.-smoothstep(-.03,band.z,q.y-band.x-band.y*q.x-.19*(mass-.5));
    return mix(sky,pale*(.72+.55*mid.r),dawn*(.48+.52*right));
}
// Rounded cumulus along the horizon. x = signed distance, y = light on the crown.
vec2 crowns(vec2 q,float scale){
    vec2 best=vec2(1.,0.);
    for(int o=0;o<4;o++){
        float w=.115*exp2(-.83*float(o));
        for(int k=-2;k<=2;k++){
            float cell=floor(q.x/w)+float(k);
            vec2 h=fract(sin(vec2(cell*17.3+float(o)*5.1,cell*31.7+float(o)*9.7))*4371.7);
            float x=(cell+.5+.55*(h.x-.5))*w;
            float hill=.008+.052*smoothstep(.12,.71,abs(x+.11))+.021*sin(x*9.+.7)+.013*sin(x*23.);
            vec2 rel=q-vec2(x,scale*hill+w*(.36*h.y-.43)+.0125*float(o));
            float ball=length(rel)-w*(.46+.21*h.y);
            if(ball<best.x)best=vec2(ball,sat(dot(rel/w,vec2(.55,.9))));
        }
    }
    return best;
}
float covered(vec2 q,float scale){
    float base=scale*(.026+.045*smoothstep(.12,.71,abs(q.x+.11)));
    return max(1.-smoothstep(-.003,.0045,crowns(q,scale).x),1.-smoothstep(-.01,.004,q.y-base));
}
vec3 cumulus(vec2 q,vec3 pale,float scale){
    vec2 c=crowns(q,scale);
    return mix(vec3(.009,.011,.024),pale*.31,c.y*c.y*exp(min(c.x,0.)*52.)*(.25+.75*smoothstep(-.79,.57,q.x)));
}
void main(){
    vec4 world=inverseVP*vec4(uv*2.-1.,.4,1.);
    vec3 d=normalize(world.xyz/world.w-eye);
    float t=frame/30.;
    float hot=smoothstep(330.,645.,frame);
    vec3 col=cosmos(d);
    float clearSky=smoothstep(1186.,1221.,frame);
    col=mix(col,col*vec3(.13,.12,.10)+vec3(.0014,.0035,.009),clearSky);
    float nearest=2e4;
    
    vec3 sun=normalize(vec3(.68,.007,-1.));
    float sunDot=max(dot(sun,d),0.);
    vec3 sunlight=vec3(1.,.39,.15);
    vec3 origin=vec3(0.,(baseY+ceiling)*.5,-43.);
    vec3 canopy=vec3(0.);
    float local=1.-smoothstep(90.,210.,distance(eye,origin));
    float dusk=(1.-hot*.85)*local*(1.-.63*smoothstep(145.,420.,frame));
    col*=1.-.81*local;
    col+=sunlight*(pow(sunDot,73.)*.54+pow(sunDot,280.)*3.)*dusk;
    gl_FragDepth=1.;
    for(int i=0;i<2;i++){
        bool upper=i==1;
        if(ocean==1&&!upper)continue;
        float R=upper?1152.:1280.;
        vec3 c=vec3(0.,upper?ceiling+R:baseY-R,-43.);
        vec3 o=eye-c;
        float b=dot(o,d);
        if(b>=0.)continue;
        float tangentFade=smoothstep(0.,62.,-b);
        float l=length(o-d*b);
        float h=l-R;
        vec3 skyTint=upper?mix(vec3(.85,.145,.044),vec3(.32,.36,1.),hot):vec3(.14,.39,1.);
        if(h>0.){
            if(-b<nearest && h<55.){
                col+=skyTint*tangentFade*(.08*exp(-h*.22)+.84*exp(-h*.96)+2.*exp(-h*3.6));
                
            }
            continue;
        }
        float hit=-b-sqrt(max(0.,R*R-l*l));
        if(hit>=nearest||hit<0.)continue;
        nearest=hit;
        vec3 p=eye+d*hit;
        vec3 n=normalize(p-c);
        float ndv=sat(dot(n,-d));
        float limb=pow(1.-ndv,3.);
        float light=sat(dot(n,normalize(vec3(.8,upper?-.17:.17,-.53)))*1.7+.24);
        // The hoops pin the surface they press. After the release relief, clouds
        // and wounds turn as one body around the axis through the contact.
        float held=min(t,19.6),turn=max(0.,frame-1152.)/30.;turn*=.009*smoothstep(0.,2.5,turn);
        mat2 spin=mat2(cos(turn),-sin(turn),sin(turn),cos(turn));
        vec3 skin=n,site=p-origin;skin.xz=spin*n.xz;site.xz=spin*site.xz;site+=origin;
        vec3 q=skin*1.28+vec3(.15+held*.001,upper?.03:.34,held*.002);
        vec3 land=field(q,skin);
        vec3 detail=field(q*3.7,skin);
        vec3 storm=field(q*1.77+vec3(.003*held,0.,0.),skin);
        float v=.76*land.b+.24*detail.g;
        float mask=smoothstep(.41,.47,v);
        float clouds=smoothstep(.39,.75,.67*storm.r+.22*storm.g+.11*detail.g);
        vec3 base=mix(vec3(.001,.004,.02),vec3(.025,.019,.051)*(.28+1.5*v),mask);
        base+=clouds*mix(vec3(.042,.065,.17),vec3(.56,.33,.26),light)*(.4+detail.g);
        vec4 faults=texture(fields,q.xz+vec2(.02,.26));
        float fire=pow(sat(faults.a*1.85),1.3)*(.1+1.9*storm.x*storm.x);
        base=base*(.22+light*1.9)+fire*vec3(1.,.16,.022)*(upper?1.48:.55);
        float contact=length(p.xz-origin.xz);
        float reach=upper?contacts.y:contacts.x;
        float press=exp(-abs(contact-reach)*.19)*smoothstep(588.,634.,frame);
        float offset=atan(site.x,site.z+43.)-contacts.z;
        float prongs=pow(.5+.5*cos(10.*offset),6.);
        float scar=fract(offset*10./6.2831853);
        float streak=exp(-scar/(abs(omega)+.044))*smoothstep(0.,.05,scar);
        base+=press*streak*(ice+fire*amber)*(.36+strain+impact);
        base+=(ice+vec3(.3,.16,.12))*(.08+prongs*3.16)*press*(.3+clouds+fire)*(1.+strain);
        float shock=0.;
        for(int j=0;j<4;j++){
            float age=(frame-(j==0?632.:(j==1?754.:(j==2?977.:1109.))))/30.;
            float delta=abs(contact-reach-age*27.+(detail.b-.5)*1.5);
            shock+=smoothstep(0.,.13,age)*exp(-delta*.87-max(age,0.)*.79);
        }
        base+=shock*mix(ice,amber,storm.g)*7.;
        base+=press*(.5+strain+impact)*fire*amber*3.8;
        float cracks=pow(max(0.,1.-abs(storm.r-.39)*17.),3.);
        base+=amber*(cracks+.16*fire)*press*(.62+strain*2.7);
        base+=press*prongs*prongs*vec3(1.8,.8,.3)*(1.+impact*5.);
        base+=skyTint*exp(-ndv*10.)*.65;
        float surge=smoothstep(610.,640.,frame)*exp(-abs(contact-reach)*.067);
        base+=surge*prongs*vec3(1.,.37,.045)*pow(sat(clouds+fire+.25),2.)*(.55+strain*1.25);
        base+=surge*ice*pow(1.-ndv,4.)*(.72+impact*3.);
        base+=surge*cracks*fire*4.*amber;
        float fracture=exp(-abs(contact-reach)*.046)*smoothstep(599.,642.,frame);
        base+=vec3(1.,.158,.024)*fracture*(.24+1.52*strain+impact)*
                (fire+cracks*.52+.68*pow(sat(detail.r),4.))*(upper?1.82:.58);
        base+=vec3(.4,.077,.022)*clouds*detail.r*(upper?2.:.18);
        base+=skyTint*limb*.44+vec3(.77,.85,1.)*pow(1.-ndv,15.)*2.6;
        // Shock racing over each world, then cooling as the two limbs part.
        float free=smoothstep(1152.,1194.,frame);
        float since=max(0.,(frame-1152.)/30.);
        float radius=36.+since*66.;
        float hotFront=exp(-abs(contact-radius+6.*(detail.g-.5))*.082);
        vec3 cool=vec3(.006,.018,.061)+clouds*(.1+light)*mix(ice,vec3(.91,.36,.16),light)*.42;
        cool+=skyTint*limb*.47+vec3(.62,.72,.99)*pow(1.-ndv,13.)*1.77;
        base=mix(base,cool,.92*free);
        base+=smoothstep(1124.,1152.,frame)*exp(-since*.98)*
          (amber*(.85+fire*3.)+ice*.36)*(1.4*hotFront+.35*exp(-contact*.019));
        base*=mix(vec3(1.),vec3(.65,.67,.86),smoothstep(390.,699.,frame));
        if(frame<36.||frame>=1085.){
            float blueHour=frame<36.?1.:1.-smoothstep(1123.,1177.,frame);
            vec3 tint=vec3(.013,.092,.41)*(.34+land.r)+vec3(.066,.31,.67)*clouds;
            tint*=.23+1.36*pow(limb,1.68);
            tint+=vec3(.096,.349,1.)*pow(limb,2.4)*1.81+vec3(.65,.87,1.)*pow(limb,6.)*4.5;
            tint+=fire*vec3(1.,.223,.073)*.77;
            base=mix(base,tint,blueHour*.83);
        }
        float eclipse=frame<36.?1.:smoothstep(1084.,1090.,frame)*(1.-smoothstep(1152.,1192.,frame));
        float shade=pow(sat(ndv*2.24),1.36);
        base*=1.-shade*eclipse*(upper?.91:.81);
        base+=eclipse*vec3(.045,.35,1.)*pow(1.-ndv,14.)*1.84;
        // Surface distance, not projected radius, carries the front around the globe.
        float worldArc=R*acos(clamp(upper?-n.y:n.y,-1.,1.));
        float timeLoad=max(0.,frame-628.);
        float front=28.+timeLoad*.384;
        float dt=max(0.,frame-1152.);
        float release=28.+dt*5.2+dt*dt*.053;
        for(int wave=0;wave<2;wave++){
            float ring=wave==0?front:release;
            float age=wave==0?timeLoad:dt;
            float spread=wave==0?5.:10.+.034*dt;
            float q=(worldArc-ring+(storm.r-.5)*spread*1.92)/spread;
            float surge=exp(-abs(q)*1.57)+.28*exp(-abs(q+2.7)*2.4)+.11*exp(-abs(q+6.)*1.6);
            vec3 light=mix(vec3(.044,.35,1.),vec3(.027,1.,.81),clouds);
            float hit=wave==0?.66*(1.-smoothstep(1152.,1210.,frame)):1.67;
            base+=(light+.15)*surge*hit*smoothstep(0.,16.,age)*(.54+1.4*detail.r);
        }
        // Grazing sunlight on a thin atmosphere and a drifting cloud deck.
        if(frame>=1184.){
            vec3 key=normalize(vec3(.34,.011,-1.));
            float daylight=smoothstep(-.06,.21,dot(n,key));
            float rimLight=pow(sat(dot(d,key)),21.);
            vec3 weather=field(q*6.8+storm.ggb*.143,skin);
            float whitecap=smoothstep(.39,.72,.57*storm.r+.29*weather.g+.14*detail.b);
            vec3 ocean=upper?vec3(.017,.027,.061):vec3(.011,.055,.10);
            vec3 bank=mix(ocean,vec3(.46,.54,.64),whitecap*(.43+weather.b));
            vec3 shade=mix(vec3(.11,.17,.29),vec3(.69,.78,.96),daylight);
            vec3 haze=mix(vec3(.07,.33,.93),vec3(1.,.45,.17),rimLight);
            vec3 worldColor=bank*shade*(.22+.81*light)+haze*(.2+1.34*rimLight)*pow(1.-ndv,5.);
            worldColor+=mix(vec3(.3,.6,1.),vec3(1.,.89,.64),rimLight)*pow(1.-ndv,24.)*(.52+rimLight*2.6);
            // Ten compressed basins in the local tangent plane. The inner
            // slope catches the sun on one side and falls into cloud shadow
            // on the other. No marks on the sky or the distant hemisphere.
            if(contact<65.){
                float az=offset-.62831853*round(offset/.62831853);
                vec2 seat=contact*vec2(cos(az),sin(az));
                // Identical physical contact points but separate weather and
                // erosion for each rim, so the two worlds retain their own relief.
                vec2 patchUV=site.xz*.031+(upper?vec2(.71,.1):vec2(.13,.65));
                vec3 wear=texture(fields,patchUV).rgb;
                float seam=offset-az;
                float strata=sin(3.*seam+(upper?1.7:4.2));
                vec2 localSeat=(seat-vec2(33.+1.8*strata,0.))/vec2(12.6+2.1*strata,6.45+1.3*cos(7.*seam));
                float r=length(localSeat)+.39*(wear.r-.5)+.093*sin(site.x*.74+site.z*.46+strata);
                float bowl=1.-smoothstep(.36,1.1,r);
                float ridge=exp(-abs(r-.95)*9.);
                float slope=dot(normalize(localSeat+vec2(.0001)),vec2(cos(offset-az),-sin(offset-az)));
                float scatter=(.58+.62*weather.b)*smoothstep(.14,.61,wear.g+.14*wear.b);
                worldColor*=1.-(.21+.43*wear.b)*bowl;
                worldColor+=scatter*.47*ridge*(vec3(.13,.17,.23)+vec3(.42,.19,.075)*max(0.,slope));
                worldColor+=vec3(.15,.042,.014)*bowl*(.24+.76*max(0.,-slope))*(1.-smoothstep(1210.,1370.,frame));
            }
            base=mix(base,worldColor,smoothstep(1184.,1246.,frame));
        }
        if(ocean==1&&upper&&frame<497.)base=mix(col,base,smoothstep(0.,.15,ndv));
        if(upper&&frame>=539.&&frame<1018.){
            // Anchor the storm deck to the actual upper sphere. Reflected
            // cold light sweeps up its cloud banks, with grazing sun at right.
            vec2 flow=(p.xz-origin.xz)*.007;
            vec3 w=texture(fields,flow+vec2(.023,.012)*t).rgb;
            vec3 tuft=texture(fields,flow*3.19+.16*w.br-vec2(.015,.004)*t).rgb;
            float bank=smoothstep(.26,.78,dot(w,vec3(.43,.21,.07))+.29*tuft.b);
            float rim=smoothstep(.34,.83,.35*w.r+.45*tuft.g+.20*detail.b);
            float day=smoothstep(-.46,.61,d.x);
            vec3 bounce=mix(vec3(.034,.19,.54),vec3(.41,.13,.079),day);
            vec3 glow=vec3(.057,.25,.69)*exp(-abs(contact-reach)*.057);
            canopy=vec3(.011,.024,.058)+bounce*(.082+.85*bank*bank)
                +rim*rim*(.24+.8*bank)*mix(vec3(.17,.32,.69),vec3(1.,.52,.24),day)
                +glow*(.26+.57*bank)*(.64+impact);
            // Radial winds shear the higher layer into amber-lit ridges.
            vec2 high=flow*1.84+vec2(.007*t,.022*t)+.19*(w.bg-.5);
            high.y*=1.78;
            vec3 cirrus=texture(fields,high).rgb;
            float relief=texture(fields,high*3.1+cirrus.rg*.21).b;
            float edge=smoothstep(.43,.68,cirrus.r*.48+tuft.b*.22+w.g*.3);
            float bright=pow(sat(1.-abs(edge-.58)*1.9),2.);
            vec3 reflected=mix(vec3(.075,.29,.64),vec3(1.,.34,.112),day);
            canopy+=reflected*(.52*edge+.86*bright)*(.16+relief*.79);
            canopy+=min(base,vec3(1.4))*(.085+.19*light);
        }
        col=base*(1.-.77*local);
        vec4 clip=vp*vec4(p,1.);
        gl_FragDepth=clamp(clip.z/clip.w*.5+.5,0.,1.);
    }
    // Suspended cloud banks, suspended dust and the backlit horizon.
    vec2 st=d.xz/(abs(d.y)+.19)*.18+.0037*t+eye.xz*.003;
    vec4 haze=texture(fields,st);
    vec4 detail=texture(fields,st*3.+haze.rg*.26);
    float layer=haze.r*.68+detail.g*.32;
    float mist=exp(-abs(d.y+.023+(layer-.51)*.48)*8.)*local;
    col+=mist*(.2+layer*layer*1.6)*mix(rose,ice,hot)*(.019+1.05*dusk*sunDot);
    col+=sunlight*pow(sunDot,15.)*dusk*(.02+mist*.33);
    col+=vec3(.78,.49,.34)*pow(sunDot,104.)*dusk*(.36+.36*detail.r);
    float storm=smoothstep(.39,.76,haze.g*.63+detail.r*.37);
    float bank=local*exp(-abs(d.y-.06)*3.4);
    col=mix(col,vec3(.004,.002,.013)+mix(vec3(.5,.094,.018),vec3(.022,.052,.16),hot)*pow(layer,3.),bank*storm*.94);
    float dust=pow(max(0.,.8*haze.r+.7*detail.g-.27),3.);
    vec3 fog=mix(vec3(1.,.19,.038),vec3(.22,.39,.97),.18+hot*.53+.22*sin(d.x*6.+t*.33));
    col+=fog*dust*local*(.018+.031*strain)*(.76+.24*sin(18.*d.y+haze.r*4.+t));
    if(ocean==1){
        float duskBand=exp(-abs(d.y)*7.);
        float sunset=sat(d.x*1.33+.48);
        vec3 backlight=mix(vec3(.009,.057,.17),vec3(1.28,.225,.054),sunset);
        float horizon=smoothstep(.01,.23,.36*layer+.28*haze.g-.16);
        col=mix(col,col*.48+backlight*(.16+2.4*horizon),duskBand*.88);
        float load=smoothstep(427.,637.,frame);
        col*=1.-.58*smoothstep(.11,.72,d.y);
        col*=mix(vec3(1.),mix(vec3(.22,.47,.81),vec3(.81,.44,.31),sunset),load);
        col+=vec3(.04,.155,.37)*load*exp(-abs(d.y-.045)*6.)*(1.-sunset);
        float air=1.-smoothstep(.0,.074,abs(d.y));
        col=mix(col,mix(vec3(.014,.068,.16),vec3(.52,.128,.044),sunset),air);
        vec2 cloudUV=d.xz*.83+vec2(d.y*2.5-t*.009,d.y*.92);
        vec4 wall=texture(fields,cloudUV);
        float wind=texture(fields,cloudUV*3.+wall.rb*.1).r;
        float edge=abs(d.y-.028-.078*(wall.b-.51))*8.8;
        float bank=smoothstep(.36,.81,.69*wall.g+.54*wind+.32-.82*edge);
        vec3 shadow=mix(vec3(.006,.017,.057),vec3(.18,.047,.024),sunset);
        col=mix(col,shadow+backlight*.28*pow(wind,2.),bank*.82);
    }
    // A low bank of backlit thunderheads frames the caster and the spreading lights.
    if(ocean==1&&frame<551.){
        float reveal=smoothstep(25.,69.,frame)*(1.-smoothstep(437.,551.,frame));
        float actor=smoothstep(180.,232.,frame)*(1.-smoothstep(324.,407.,frame));
        float h=d.y-.058;
        float x=d.x-.37+.54*actor;
        float beam=exp(-5.1*x*x-42.*h*h);
        float bright=exp(-19.*x*x-232.*h*h);
        vec3 coral=mix(vec3(.35,.14,.13),vec3(1.,.38,.125),sat(.51+x));
        float frost=smoothstep(.067,.339,d.y)*reveal;
        vec3 thunder=vec3(.013,.042,.104)*(.33+2.24*layer*layer)+vec3(.015,.23,.55)*dust;
        col=mix(col,thunder+col*vec3(.115,.23,.39),frost*.86);
        col*=mix(vec3(1.),vec3(.41,.48,.61),reveal);
        col+=reveal*(coral*beam*(.26+.89*layer)+vec3(1.,.84,.71)*bright*1.91);
        vec2 coord=vec2(atan(d.x,-d.z)*1.36,d.y*1.41)+.0019*t;
        vec4 mass=texture(fields,coord*.62);
        vec4 tuft=texture(fields,coord*2.67+mass.rg*.15);
        float fibre=texture(fields,coord*7.19+tuft.rg*.118).g;
        float storm=mass.b*.55+.27*tuft.g+.18*fibre;
        float roof=.173*(storm-.54)+.087*abs(d.x)+.041*actor;
        float edge=d.y-roof+.026;
        float cover=1.-smoothstep(-.021,.018,edge);
        vec3 rock=vec3(.003,.002,.009)+coral*(.018+beam*.21)*storm*storm;
        rock+=vec3(1.,.35,.087)*beam*pow(sat(tuft.g+fibre*.31),3.)*exp(-abs(edge)*52.);
        col=mix(col,rock,cover*reveal);
        float glow=smoothstep(.14,.47,d.y)*reveal;
        col+=glow*amber*pow(sat(1.-abs(mass.r-.58)*21.),2.)*pow(tuft.r,3.)*1.38;
    }
    if(ocean==1){
        float force=smoothstep(395.,538.,frame)*(1.-smoothstep(961.,1053.,frame));
        float night=smoothstep(36.,49.,frame)*(1.-smoothstep(318.,387.,frame));
        float grade=night*.63+force;
        float shade=smoothstep(-.09,.4,d.y);
        col*=mix(vec3(1.),vec3(.23,.47,.91),grade*shade);
        col+=grade*vec3(.004,.07,.19)*shade*pow(layer,2.);
        float sunshaft=pow(sat(dot(d,normalize(vec3(.63,.16,-1.)))),14.);
        float horizon=exp(-abs(d.y-.043)*4.7);
        col=mix(col,col*vec3(.52,.79,1.)+vec3(.046,.092,.212)*(.22+layer)*horizon,grade*.67);
        col+=sunshaft*night*vec3(.19,.105,.07)*(detail.r+.44);
        col*=1.-force*.37;
        float crush=smoothstep(518.,626.,frame)*(1.-smoothstep(1008.,1018.,frame));
        col*=mix(vec3(1.),vec3(.39,.56,.73),crush);
        float curtain=smoothstep(.052,.339,d.y)*(1.-smoothstep(474.,596.,frame));
        float skyLight=dot(col,vec3(.34,.48,.18));
        vec3 bankColor=vec3(.049,.137,.335)*skyLight+vec3(.002,.009,.032)*(.28+layer);
        bankColor+=amber*pow(sat((col.r-col.g)*2.6),3.)*.28;
        col=mix(col,bankColor+col*.29,curtain*.72);
        if(frame>=497.&&frame<539.){
            // Backlight in the mist as the two leading arcs descend either side of the ledge.
            float k=(frame-497.)/42.;
            float x=uv.x-.5;
            float beam=abs(x+.12*(uv.y-.5))-.33+.075*k+.032*(haze.g-.5);
            float beamLight=exp(-abs(beam)*14.)+.48*exp(-abs(beam-.09)*33.);
            vec3 dye=mix(vec3(1.,.312,.124),vec3(.013,.8,1.),smoothstep(-.32,.19,x));
            col=col*.58+(dye+.23)*beamLight*(.63+1.43*layer)*(.27+.54*k);
            col+=vec3(.021,.43,.61)*pow(sat(haze.b+detail.g-.49),3.)*.86;
        }
    }
    if(ocean==1){
        float shade=smoothstep(68.,116.,frame)*(1.-smoothstep(1008.,1018.,frame));
        float opening=1.-smoothstep(457.,535.,frame);
        vec3 ambient=mix(vec3(.11,.165,.21),vec3(.49,.89,.98),opening);
        col*=mix(vec3(1.),ambient,shade*smoothstep(.026,.36,d.y));
        col+=canopy*smoothstep(539.,720.,frame)*vec3(2.45,2.31,2.16)*(.84+.21*strain);
    }
    if(frame>=497.&&frame<539.){
        float sunset=1.-smoothstep(501.,519.,frame);
        vec2 delta=(uv-vec2(.34,.66))*vec2(1.26,.84);
        float mist=exp(-4.6*dot(delta,delta))*(.27+1.14*layer+.43*detail.g);
        col+=vec3(.81,.244,.12)*sunset*mist;
    }
    if(frame>=71.&&frame<331.){
        float bank=smoothstep(.02,.18,d.y);
        col*=mix(.59,.94,bank);
        if(frame>=216.)col*=mix(.37,.91,smoothstep(.08,.23,d.y));
    }
    if(frame>=36.&&frame<497.&&!(frame>=331.&&frame<385.)){
        vec2 q=vec2(atan(d.x,-d.z),d.y);
        vec3 pale;
        if(frame<71.)col=stormSky(q*vec2(.6,1.3),vec4(.05,.46,1.3,7.),.95,vec3(.025,.02,.14),pale);
        else if(frame<216.){
            float night=1.-smoothstep(150.,205.,frame)*.3;
            col=stormSky(q,vec4(-.42,.29,5.,9.),.31+.21*smoothstep(150.,216.,frame),vec3(.015,.11,.21),pale);
            vec4 roll=texture(fields,vec2(q.x*.43,.37+q.y*.09),4.);
            float bank=.009+.045*smoothstep(.02,.6,abs(q.x-.08))+.075*(roll.g-.5)+.034*(texture(fields,q*vec2(1.3,2.1),2.).r-.5);
            col=mix(col,vec3(.012,.013,.027)+pale*.13*pow(roll.b,2.),1.-smoothstep(-.017,.013,q.y-bank));
            col*=mix(1.,.55,night*smoothstep(.07,.33,q.y-.1*q.x));
        }else if(frame<331.){
            // Side view: luminous mist behind the caster and a snow peak beyond it.
            q.x+=.3;
            vec2 local=(q-vec2(-.52,0.))*vec2(-1.1,2.);
            float early=1.-smoothstep(226.,300.,frame);
            local.y+=.31*local.x;
            col=stormSky(local,vec4(-.11,.33,1.3,8.),.72,vec3(.13+.05*(1.-early),.47,.21-.05*early),pale);
            pale*=.82;
            col*=mix(1.,.5,smoothstep(.1,.27,q.y+.13*q.x+.07));
            // Blue sheets torn upwards off the swelling hoops, swept to the upper right.
            float swell=smoothstep(226.,318.,frame);
            float lift=q.y-.085-.34*(q.x+.62);
            float sheet=smoothstep(-.05,.035,lift)*exp(-max(lift,0.)*(11.-5.*swell))*smoothstep(-.74,-.4,q.x);
            float strand=texture(fields,vec2(q.x*2.1-q.y*.7+t*.012,lift*.55+.19),1.).g;
            float curl=texture(fields,vec2(lift*3.1-t*.02,q.x*.42+.4),1.).r;
            col=mix(col,vec3(.012,.05,.16)+vec3(.045,.36,1.12)*pow(strand*.62+curl*.55,2.)*1.9,sat(sheet*swell*1.05));
            float peak=.104-.34*abs(q.x+.34)+.061*(texture(fields,vec2(q.x*.9,.21),3.).g-.5)+.009*(texture(fields,vec2(q.x*2.3,.63),1.).r-.5);
            peak=max(peak,.051-.19*abs(q.x+.79)+.06*(texture(fields,vec2(q.x*1.1,.71),3.).r-.5));
            vec4 crag=texture(fields,vec2(q.x*2.9+q.y*1.6,q.y*3.7),1.);
            float snow=smoothstep(.43,.61,crag.g*.6+crag.r*.4+(q.y-peak)*1.7+.04);
            vec3 ridge=mix(vec3(.013,.016,.034),mix(vec3(.23,.24,.42),vec3(1.02,.74,.62),smoothstep(.4,.7,crag.b)),snow*.72);
            ridge=mix(ridge*1.25,vec3(.006,.007,.018)+pale*.42*smoothstep(-.45,-.85,q.x),1.-smoothstep(-.06,.045,q.y));
            col=mix(col,ridge,1.-smoothstep(-.0015,.002,q.y-peak));
        }else{
            // Locked wide shot. Cold vapour drains into the turning formation.
            col=stormSky(q,vec4(-.17,.27,2.7,9.),1.,vec3(.035,.075,.235),pale);
            col=mix(col,cumulus(q,pale,1.),covered(q,1.));
        }
    }
    if(frame>=539.&&frame<727.){
        // Low water shot: peach horizon to the right, cold light inside the hoops,
        // conifers and cloud in silhouette along the shore.
        vec2 q=vec2(atan(d.x,-d.z),d.y);
        vec3 pale;
        vec3 sky=stormSky(q,vec4(.06,.27,3.4,4.2),.86,vec3(-.03,.05,.13),pale);
        float veil=texture(fields,q*vec2(.71,1.6)+.31,2.).g;
        float ember=exp(-max(q.y-.03-.09*q.x,0.)*6.2)*smoothstep(-.21,.47,q.x);
        sky+=vec3(1.12,.49,.32)*ember*(.34+1.1*veil);
        sky=mix(sky*mix(1.,.62,smoothstep(.17,.5,q.y)),cumulus(q,vec3(1.,.5,.35),.8),covered(q,.8)*smoothstep(-.1,.16,q.x));
        float shore=0.;
        for(int o=0;o<2;o++){
            float w=.021+.013*float(o), cell=floor(q.x/w);
            float h=fract(sin(cell*91.7+float(o)*37.)*3571.3);
            float stem=1.-2.*abs(fract(q.x/w)-.5);
            float tree=(.031+.072*h*h)*smoothstep(-.19,-.47,q.x)*(.2+.8*stem*(.83+.17*sin(q.y*610.)));
            shore=max(shore,1.-smoothstep(-.0012,.0012,q.y-tree));
        }
        sky=mix(sky,vec3(.005,.009,.019),shore*smoothstep(-.13,-.2,q.x));
        col=mix(sky*1.55,col,smoothstep(712.,727.,frame)*.5);
    }
    if(cinema==0){
        float z=texture(depthMap,uv).r;
        if(z<.999999){
            vec3 rgb=texture(scene,uv).rgb;
            col=pow(rgb,vec3(2.2))*mix(vec3(.45,.25,.28),vec3(.24,.36,.62),hot);
            col+=pow(rgb,vec3(1.6))*mix(amber,ice,hot)*.38;
            gl_FragDepth=z;
        }
    }
    if(any(isnan(col))||any(isinf(col)))col=vec3(.001,.002,.006);
    color=vec4(clamp(col,0.,32.),1.);
}
