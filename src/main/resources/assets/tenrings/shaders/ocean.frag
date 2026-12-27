#version 150
// Local ocean patch. Follow the curvature near the contact circle and flatten into the distant swell.
uniform mat4 inverseVP,vp;
uniform vec3 eye,contacts;
uniform float waterline;
uniform float frame,seaLevel,omega,impact,strain;
uniform sampler2D reflection,fields;
in vec2 uv;
out vec4 color;
const float TAU=6.2831853;
float sat(float x){return clamp(x,0.,1.);}
float sq(float x){return x*x;}
float pulse(float distanceToFront,float age){
    return smoothstep(0.,.17,age)*exp(-.44*abs(distanceToFront)-max(age,0.)*.42);
}
float shock(float d){
    float sum=0.;
    for(int i=0;i<5;i++){
        float at=i==0?539.:i==1?628.:i==2?754.:i==3?977.:1109.;
        float age=(frame-at)/30.;
        sum+=pulse(d-age*23.,age);
    }
    return sum;
}
float touched(float theta){
    float spoke=floor(theta*10./TAU+.5);
    return smoothstep(0.,5.,frame-539.);
}
vec3 swell(vec2 pos,float t){
    vec4 phase=vec4(dot(pos,vec2(.39,.54)),dot(pos,vec2(-.97,.62)),
                    dot(pos,vec2(.26,1.83)),dot(pos,vec2(-1.25,2.73)))-t*vec4(1.47,1.84,2.27,3.54);
    vec4 c=cos(phase)*vec4(.155,.075,.037,.02);
    return vec3(dot(sin(phase),vec4(.155,.075,.037,.02)),
        dot(c,vec4(.39,-.97,.26,-1.25)),dot(c,vec4(.54,.62,1.83,2.73)));
}
void main(){
    vec4 ray=inverseVP*vec4(uv*2.-1.,.4,1.);
    vec3 d=normalize(ray.xyz/ray.w-eye);
    if(d.y>=-.001)discard;
    float t=min(frame,539.)/30.;
    float dist=(seaLevel-eye.y)/d.y;
    vec2 origin=vec2(0.,-43.);
    vec2 xz=eye.xz+d.xz*dist-origin;
    float r=length(xz);
    float delta=r-contacts.x;
    float crest=shock(delta);
    vec3 wave=swell(xz,t);
    float curve=clamp((contacts.x*contacts.x-r*r)/2560.,-.75,2.6);
    float phi=atan(xz.x,xz.y)-contacts.z;
    float bank=length(vec2(delta*.68,contacts.x*.2*sin(phi*5.)));
    float lift=smoothstep(539.,580.,frame)*(1.-smoothstep(1148.,1184.,frame));
    float mound=exp(-abs(bank-3.65)*.83);
    float height=curve+.48*wave.x+.33*crest+lift*(.82*mound-.43*exp(-bank*.84));
    dist=max(.04,(seaLevel+height-eye.y)/d.y);
    if(dist>405.)discard;
    vec3 p=eye+d*dist;
    xz=p.xz-origin;
    r=length(xz);
    delta=r-contacts.x;
    float angle=atan(xz.x,xz.y)-contacts.z;
    float signedSide=sin(angle*5.)*contacts.x*.4;
    float wake=exp(-abs(delta)*.36-abs(signedSide)*.4)*touched(angle)*impact;
    float seam=length(vec2(delta-waterline,signedSide*.5));
    float foamLine=exp(-seam*.53)*lift;
    float footprint=max(foamLine,exp(-.065*delta*delta-.104*signedSide*signedSide)*touched(angle));
    crest=shock(delta);
    wave=swell(xz,t);
    vec2 flow=xz+vec2(.58,-.92)*t;
    vec4 a=texture(fields,flow*vec2(.018,.031));
    vec4 b=texture(fields,xz*vec2(.042,.09)+vec2(-.032,.054)*t+a.rb*.058);
    vec4 micro=texture(fields,xz*vec2(.094,.21)+vec2(.068,.032)*t+b.gb*.05);
    vec2 chop=.47*(a.rb-.5)+.28*(b.rg-.5)+.16*(micro.gb-.5);
    vec2 normal=-wave.yz+chop;
    normal+=xz/max(r,1.)*(.4*crest*sin(delta*1.3-t*8.)+.44*footprint*sin(delta*2.+t*8.));
    float broken=sat(.66*b.b+.49*a.r+.28*micro.r);
    float foam=smoothstep(.71,1.12,broken+.67*crest+.53*footprint+.49*wake+.48*wave.x-.32);
    foam+=.54*pow(sat((broken-.42)*1.49),5.)*smoothstep(.11,.22,wave.x);
    vec3 n=normalize(vec3(normal.x,1.,normal.y));
    vec3 refl=reflect(d,n);
    float fresnel=.036+.964*pow(sat(1.+dot(d,n)),4.);
    float gold=sat(.49+.83*d.x+.21*refl.x);
    vec3 sunset=mix(vec3(.032,.077,.21),vec3(1.1,.31,.097),gold);
    // The water mirrors the pale storm horizon until the hoops touch it.
    float storm=1.-step(497.,frame);
    sunset=mix(sunset,mix(vec3(.05,.068,.19),vec3(.74,.56,.60),gold),storm);
    vec3 sky=sunset*exp(-abs(refl.y)*5.)*.77+vec3(.008,.014,.053);
    float glare=pow(sat(dot(refl,normalize(vec3(.58,.13,-1.)))),125.);
    sky+=vec3(1.,.62,.33)*glare*6.;
    vec2 offset=normal*vec2(.033,.088)*(.38+min(dist*.022,1.9));
    vec2 coord=uv+offset+vec2(0.,.048*(wave.x+crest));
    float inside=smoothstep(.0,.042,min(min(coord.x,coord.y),min(1.-coord.x,1.-coord.y)));
    vec3 rings=texture(reflection,coord).rgb*.56;
    rings+=(texture(reflection,coord+offset*.28).rgb+texture(reflection,coord-offset*.28).rgb)*.22;
    vec3 deep=mix(vec3(.002,.008,.025),vec3(.006,.088,.126),sat(.27+wave.x+chop.y));
    vec3 water=mix(deep,sky,.21+.72*fresnel);
    water+=rings*inside*(.12+.45*fresnel)*(1.-.68*lift*footprint);
    float churn=length(vec2(delta*.68,signedSide*.5));
    float rapids=exp(-abs(churn-3.4+.45*sin(angle*38.))*.73);
    float frothing=smoothstep(.31,.78,micro.b+.26*b.g);
    water+=lift*rapids*(vec3(.04,.26,.46)+frothing*vec3(.25,.57,.75));
    foam+=lift*rapids*frothing+foamLine*(.44+frothing);
    float lit=footprint*(1.+impact)+.5*wake+.48*crest;
    vec3 surfLight=vec3(.18,.65,1.)*(.09+lit);
    float turn=.5+.5*cos(5.*angle);
    vec3 energy=mix(vec3(.032,.22,1.),vec3(.011,1.,.664),turn*turn);
    vec3 hotSpot=mix(energy,vec3(1.,.233,.03),.92*footprint);
    surfLight+=hotSpot*(.41*lit+.51*wake);
    water+=surfLight*(.09+lit*.54);
    water+=energy*exp(-abs(delta)*.175)*touched(angle)*(.061+.34*crest)*(.38+micro.r);
    vec3 froth=mix(vec3(.064,.17,.26),sunset*.75,gold)+.14+surfLight*1.34;
    water=mix(water,froth,sat(foam)*(.46+.41*micro.g));
    // Thin, broken foam fronts run outward from the actual waterline.
    float age=max(0.,frame-539.)/30.;
    float ringlet=fract(.214*seam-age*.9+.24*micro.g+.06*a.r);
    float whitecap=exp(-abs(ringlet-.54)*14.)*exp(-seam*.136);
    float currentFoam=smoothstep(.34,.76,b.r+.38*micro.b)*lift;
    water+=currentFoam*(vec3(.37,.78,1.)*whitecap*2.4+
        vec3(.47,.96,1.)*exp(-abs(seam-1.86+.67*b.g)*1.88)*1.42);
    float mist=smoothstep(46.,173.,dist);
    water=mix(water,sunset*.61+vec3(.032,.048,.096),mist);
    water*=vec3(.68,.8,.95);
    float farBank=smoothstep(126.,405.,dist);
    water=mix(water,mix(mix(vec3(.014,.068,.16),vec3(.52,.128,.044),sat(.48+1.33*d.x)),sunset*.62,storm),farBank);
    color=vec4(clamp(water,0.,18.),1.);
    vec4 clip=vp*vec4(p,1.);
    gl_FragDepth=clamp(.5+.5*clip.z/clip.w,0.,1.);
}
