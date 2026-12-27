#version 150
uniform float clearance;
uniform mat4 vp;
uniform vec3 history[49],trail[25];
uniform vec3 eye,center,U,V;
uniform float frame,rad,vertical,idx,launch,gauge,impact,strain;
uniform int layer;
uniform float current,roll,ceiling,pastAge;
out float pathU;
out float lightSide,direct;
out vec2 st;
out float face,depthFade,glint;
const float TAU=6.2831853;
float hash(float p){return fract(sin(p*31.72+idx*1.73)*1324.217);}
void main(){
    float t=frame/30.;
    direct=0.;lightSide=.5;
    int id=gl_VertexID;
    float side=float(id%2)*2.-1.;
    if(layer==13){
        // Pin both ends to real points on adjacent upper arcs. The middle
        // rises into the storm deck but cannot emerge above the surface.
        float h=float(id/2)/64.;
        float k=float(gl_InstanceID);
        float seed=hash(k+7.);
        float speed=.085+.088*hash(k+13.);
        float age=fract(t*speed+hash(k+35.));
        float slide=.18*sin(3.8*age+idx*.8+k);
        float a=mix(1.39,2.94,(k+.23+.46*seed)/14.)+slide;
        float b=a+.17*sin(k*15.+idx+age*4.);
        vec3 p=center+rad*cos(a)*U+vertical*sin(a)*V;
        vec3 next=center+rad*cos(b)*U+vertical*sin(b)*V;
        vec2 yz=next.xz+vec2(0.,43.);
        next.xz=mat2(.809017,-.587785,.587785,.809017)*yz-vec2(0.,43.);
        float tension=sin(3.141593*h);
        float drape=.28+.54*sin(age*3.141593);
        vec3 pos=mix(p,next,h);
        vec3 offset=normalize(U+vec3(0.,.7,0.));
        pos+=offset*tension*(.55+.91*sin(5.*h+age*5.+idx));
        pos.y+=tension*drape*min(ceiling-.28-pos.y,1.3+seed*4.);
        float sag=min(1.,distance(p,next)*.14);
        vec3 across=normalize(cross(eye-pos,next-p)+vec3(.00001));
        float width=(.62+1.06*seed)*(1.62-.91*tension);
        pos+=across*side*width;
        st=vec2(h,side);pathU=a;glint=seed;face=age;
        lightSide=smoothstep(-27.,27.,pos.x);
        depthFade=sag*smoothstep(.2,8.,distance(eye,pos));
        gl_Position=vp*vec4(pos,1.);
        return;
    }
    if(layer==7){
        // The field lines bend into each ring independently of the formation.
        float h=float(id/2)/64.;
        float k=float(gl_InstanceID);
        float spin=TAU*current;
        float a=idx*1.73+k*2.094+spin*.48-h*(3.63+1.4*sin(idx+k))+.4*sin(t*.65+idx+h*4.);
        float pull=smoothstep(1.24,4.6,current);
        float reach=max(.1,ceiling-center.y-.64);
        vec3 d=vec3(cos(a),0.,sin(a));
        float radius=min(11.,rad)*(.41+.61*h)+h*h*reach*.24;
        vec3 p=center+d*radius;
        p.y+=mix(.095*rad,reach,h*pull)+.08*rad*sin(a)*(1.-h);
        // A common screen axis avoids folded triangles at grazing angles.
        vec3 axis=normalize(cross(eye-center,vec3(0.,1.,0.))+vec3(.0001));
        float sweep=(.31+.78*h)*(.54*min(rad,11.)+reach*.19);
        st=vec2(h,side);face=k;pathU=a;glint=0.;
        depthFade=smoothstep(1.,12.,distance(eye,p))*(1.-smoothstep(.49,.92,h));
        depthFade*=1.-.83*smoothstep(494.,543.,frame);
        gl_Position=vp*vec4(p+axis*side*sweep,1.);
        return;
    }
    if(layer==8){
        int i=id/2;
        vec3 here=trail[i];
        vec3 delta=trail[min(i+1,24)]-trail[max(0,i-1)];
        float age=float(i)/24.;
        vec3 tangent=normalize(cross(eye-here,delta)+vec3(.000001));
        st=vec2(age,side);depthFade=1.;face=smoothstep(.025,.23,length(delta));
        pathU=age;glint=0.;
        gl_Position=vp*vec4(here+tangent*side*(.16-.09*age),1.);
        return;
    }
    float x=float(id/2)/288.;
    int particle=id/6;
    float seed=float(particle);
    float age=fract(hash(seed)+t*(.52+.44*hash(seed+77.)));
    vec2 quads[6]=vec2[6](vec2(-1,-1),vec2(-1,1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(1,-1));
    vec2 quad=quads[id%6];
    if(layer==10||layer==11){
        // Emit in world space from an ellipse, not the plane of the camera.
        bool star=layer==11;
        float life=fract(hash(seed+27.)+t*(.35+.28*hash(seed+4.)));
        float az=star?(seed+.19+idx*.032)*TAU*.25:TAU*(seed+hash(seed)*.92)/218.;
        // The outer flash follows the same moving light that traces the
        // circumference. Switch between stationary and moving glints in
        // the fragment stage, without interpolating wrapped angles.
        if(star && seed==4.)az=TAU*current;
        vec3 orbit=cos(az)*U*rad+sin(az)*V*vertical;
        vec3 surface=center+orbit;
        vec3 normal=normalize(cross(U,V));
        float drift=hash(seed+11.)*TAU;
        float scale=min(1.,rad*.074);
        vec3 direction=normal*sin(drift)+normalize(orbit)*cos(drift);
        vec3 wisp=direction*(.56+life*(1.26+1.19*hash(seed+5.)));
        wisp+=vec3(.53*sin(az*7.+life*4.+idx),life*(3.85-1.52*life),.27*cos(az*3.+life*5.));
        // On the upper arcs, cold gas curls outwards and spills down
        // the inside of the rim once the atmospheric ceiling closes in.
        float upper=smoothstep(.04,.54,sin(az))*smoothstep(492.,579.,frame);
        float curl=life*4.8+az*5.+idx;
        float plume=upper*smoothstep(-.16,.86,sin(az*9.+idx*1.87-t*.42));
        wisp+=plume*(normal*1.86*sin(curl)+normalize(orbit)*1.43*cos(curl))*life;
        wisp.y-=upper*life*(2.65+1.68*sin(drift)+plume*1.72);
        vec3 p=star?surface:surface+wisp*scale;
        if(!star) p.y=mix(p.y,min(p.y,ceiling-.96-life),upper);
        vec3 view=normalize(eye-p);
        vec3 right=normalize(cross(view,vec3(0,1.,.00001)));
        vec3 up=cross(right,view);
        float dist=distance(p,eye);
        float size=star?dist*(.087+.041*hash(seed+4.)):scale*(.57+life*2.41)*(.73+hash(seed+8.)*.54);
        if(!star){
            size*=1.+.58*plume;
            direct=upper*(.31+.69*plume);
        }
        if(star && seed==4.){
            direct=1.;
            size=dist*.068;
        }
        float depth=star?gauge*1.15:.0;
        gl_Position=vp*vec4(p+view*depth+size*(right*quad.x+up*quad.y*(star?.66:1.23)),1.);
        face=life;st=quad;pathU=az;glint=hash(seed+18.);
        lightSide=smoothstep(-31.,36.,p.x);
        depthFade=smoothstep(3.,12.,dist);
        return;
    }
    if(layer==3){
        st=quad;pathU=face=glint=0.;depthFade=1.;
        vec3 ray=normalize(center-eye);
        vec3 right=normalize(cross(ray,vec3(.0001,1.,0.)));
        vec3 up=cross(right,ray);
        float scale=clamp(distance(eye,center)*mix(.072,.047,smoothstep(79.,100.,frame)),.32,10.3);
        gl_Position=vp*vec4(center+(right*quad.x+up*quad.y)*scale,1.);
        return;
    }
    if(layer==4){
        int j=gl_InstanceID;
        float age=float(j)/48.;
        vec3 p=history[j];
        vec3 delta=history[max(0,j-1)]-history[min(48,j+1)];
        // Splat overlapping anisotropic clouds along the sampled trajectory.
        // Facing the lens prevents a ribbon from folding at a projected cusp.
        vec3 view=normalize(eye-p);
        vec3 dir=delta-view*dot(view,delta);
        float speed=length(dir);
        vec3 longAxis=speed>.0001?dir/speed:normalize(cross(view,vec3(0,1,0)));
        vec3 across=cross(view,longAxis);
        float span=(.38+.28*rad)*(.28+1.29*sin(age*2.82));
        // Thin at the hot leading point, widening in the slipstream.
        span*=mix(1.,.54+.36*age,smoothstep(365.,433.,frame)*(1.-smoothstep(497.,539.,frame)));
        span*=1.-.17*smoothstep(198.,231.,frame)*(1.-smoothstep(335.,421.,frame));
        if(frame>1184.)span=(.15+.074*rad+.009*distance(eye,p))*(.88+age*1.28);
        float w=span*.78+speed*.67;
        st=vec2(age,quad.y);pathU=quad.x;glint=0.;
        face=smoothstep(.004,.19,speed)*min(1.,.76*speed/max(w,.01));
        depthFade=smoothstep(2.,9.,length(p-eye));
        gl_Position=vp*vec4(p+across*quad.y*span+longAxis*quad.x*w,1.);
        return;
    }
    if(layer==2)x=hash(seed+21.)+current*.84;
    float a=x*TAU;
    pathU=x;
    vec3 N=normalize(cross(U,V));
    vec3 R=cos(a)*U+sin(a)*V;
    vec3 T=-sin(a)*U+cos(a)*V;
    vec3 p=center+cos(a)*U*rad+sin(a)*V*vertical;
    T=normalize(-sin(a)*U*rad+cos(a)*V*vertical);
    R=normalize(cross(T,N));
    vec3 view=normalize(eye-p);
    vec3 across=normalize(cross(view,T));
    float brewing=smoothstep(78.,102.,frame)*(1.-smoothstep(430.,535.,frame));
    float width=gauge*(1.-.60*brewing)*(1.-.34*smoothstep(438.,534.,frame)*(1.-smoothstep(1138.,1190.,frame)));
    width*=mix(.37,1.32,smoothstep(372.,538.,frame))*(1.-.2424*smoothstep(1145.,1195.,frame));
    width=mix(gauge,width,smoothstep(137.,169.,frame));
    if(frame>=727.&&frame<1018.)width*=.7;
    float tiltShot=smoothstep(331.,383.,frame)*(1.-smoothstep(467.,530.,frame));
    width*=1.-.42*tiltShot;
    float halo=(.154+rad*.244)*(1.-.63*tiltShot);
    halo+=.45*smoothstep(125.,136.,frame)*(1.-smoothstep(140.,182.,frame));
    halo*=1.-.41*smoothstep(172.,213.,frame)*(1.-smoothstep(317.,382.,frame));
    face=1.;glint=0.;
    st=vec2(x,side);
    if(layer==12){
        p+=across*side*(.34+.104*rad)*(.48+pastAge*.90)*(1.+1.5*tiltShot);
        face=pastAge;
    }else if(layer==9){
        // Wind entrained at the rim rises in five delayed, widening sheets.
        float k=float(gl_InstanceID);
        float jitter=hash(k+63.);
        float h=(k+.39+.77*jitter)/5.2;
        float born=smoothstep(.84+1.42*h,2.35+1.57*h,current)*smoothstep(181.,243.,frame);
        float pillar=born*(1.-smoothstep(355.,488.,frame));
        // Integer spatial harmonics keep both ends of each sheet coincident.
        float drift=h*4.7+jitter*2.-2.*current*TAU;
        float wind=2.*a+drift;
        float flutter=sin(wind)+.38*sin(8.*a+drift*.72-t);
        p+=R*(rad*(.072*h+.026*flutter)*pillar);
        p-=N*(rad*(h*(.43+.027*flutter)+.016*sin(3.*a+wind))*pillar);
        float arc=TAU*(pathU*2.-current*1.18+k*.2)+.74*flutter;
        float spread=gauge*(1.-.46*tiltShot)*smoothstep(372.,467.,frame)*(1.32+.6*sin(3.*a-t+k)+h*1.84);
        p+=mix(1.,.07,pillar)*spread*(R*cos(arc)+N*sin(arc));
        p+=across*side*mix(.94*gauge,rad*.176,pillar);
        face=k;glint=flutter;
    }else if(layer==0){
        // Twelve-sided swept metal with a real front, back and bevel.
        float phi=TAU*(float(gl_InstanceID)+float(id%2))/12.;
        vec3 normal=cos(phi)*N+sin(phi)*R;
        p+=width*normal;
        face=dot(view,normal);
        direct=max(0.,dot(normal,normalize(vec3(.92,.23,-.34))));
        vec3 reflectDir=reflect(-view,normal);
        glint=dot(reflectDir,normalize(vec3(.51,.66,-.55)));
        st.y=phi;
    }else if(layer==1){
        p+=across*side*halo-view*width*.12;
        face=smoothstep(.07,.6,length(cross(view,T)))*mix(.25,1.,smoothstep(.03,.17,length(eye-p)/max(rad,1.)));
    }else if(layer==2){
        float q=hash(seed+3.)*TAU;
        float size=(.011+.003*rad)*(.25+hash(seed+9.))*(1.-age*age);
        p+=age*age*halo*(cos(q)*N+sin(q)*R)*(.25+hash(seed+2.));
        p+=size*(across*quad.x+T*quad.y*(2.+6.*hash(seed+8.)));
        st=quad;
        face=1.-age;
    }else if(layer==6){
        float track=float(gl_InstanceID);
        float u=pathU-current;
        float flow=TAU*(u*2.+track/3.-t*.43)+.67*sin(a*3.-t*5.+idx*.15);
        float dust=sin(7.*a+2.*sin(t*4.-a*3.)-t*3.);
        float span=(.082+rad*.115)*(1.+.25*dust)*(.19+.81*brewing)*(1.-.36*tiltShot);
        p+=span*(R*cos(flow)+N*sin(flow));
        p+=across*side*(.35+rad*.36)*(.22+.78*brewing)*(1.-.37*tiltShot);
        face=track;
    }else if(layer==5){
        // A pair of erratic filaments spill off the compressed edge.
        float k=float(gl_InstanceID);
        float phi=(k-.5)*2.+TAU*(pathU*9.-current*3.)+idx;
        float noise=sin(a*37.+idx+t*7.+sin(a*26.-t*4.));
        float span=width*(1.32+.19*noise+.25*sin(phi*2.));
        p+=span*(R*cos(phi)+N*sin(phi));
        p+=across*side*width*.41;
        face=sin(phi*1.5+idx)*.5+.5;
    }
    lightSide=smoothstep(-31.,38.,p.x);
    depthFade=smoothstep(.03,.49,distance(p,eye));
    // Near edge-on, the two arcs overlap in screen space. Only the
    // emissive layers need compensation for that extra exposure.
    float facing=abs(dot(N,normalize(eye-center)));
    if(layer!=0)depthFade*=1.-.67*tiltShot*(1.-smoothstep(.014,.20,facing));
    // In the world a hoop can pass right over the viewer. Its veils must not become a wall.
    if(clearance>0.&&layer!=0&&rad>5.)depthFade*=smoothstep(3.,clearance,distance(p,eye));
    gl_Position=vp*vec4(p,1.);
    // Radiance occupies the volume in front of the contact. Only the metal
    // should be sharply clipped by the surface of the overhead sphere.
    if(layer==1||layer==6){
        float bias=halo*.82*smoothstep(-.19,.39,sin(a))*smoothstep(531.,632.,frame)*(1.-smoothstep(1152.,1185.,frame));
        float depth=max(.07,gl_Position.w);
        gl_Position.z-=.07*bias/max(.12,depth-bias);
    }
}
