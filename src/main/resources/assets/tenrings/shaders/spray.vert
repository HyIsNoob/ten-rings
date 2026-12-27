#version 150
uniform mat4 vp;
uniform vec3 eye,contacts;
uniform float frame,seaLevel,impact,strain,omega;
uniform int droplets;
uniform float waterline;
uniform vec3 past[33]; // unwrapped angle, radius and emitted energy every 2 frames
out vec2 st;
out vec4 state;
const float TAU=6.2831853;
float hash(float p){
    vec3 q=fract(vec3(p)*vec3(.1031,.103,.0973));
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
vec3 history(float f){
    float u=clamp(f*.5,0.,31.999);
    int j=int(u);
    return mix(past[j],past[j+1],fract(u));
}
float strike(float age){
    return 2.15*exp(-.049*max(age,0.))+step(89.,age)*1.65*exp(-.072*max(age-89.,0.));
}
void main(){
    int id=gl_VertexID;
    int emitter=droplets>0?id/6:gl_InstanceID;
    int index=emitter%10;
    float since=frame-539.;
    float seed=float(emitter)+(droplets==2?12419.:0.);
    float a=hash(seed+.81),b=hash(seed+71.),c=hash(seed+208.),e=hash(seed+11.3);
    float time=frame/30.;
    float age=fract(a+time*(.54+.53*e));
    float lag=age*30./(.54+.53*e);
    float rise=(float((emitter/10)%7)+float(id%2))/7.;
    if(droplets==0)lag=rise*9.;
    vec3 old=history(lag);
    // The ring skims sideways until the overhead contact at 628.
    // Use birth time so airborne spray never changes velocity mid-flight.
    float lockJet=smoothstep(628.,636.,frame-lag);
    float energy=old.z+strike(since-lag);
    float drift=(old.x-history(lag+1.).x)*30.;
    float nearFoot=index==0?smoothstep(524.,543.,frame)*(1.-smoothstep(727.,764.,frame)):0.;
    float closeup=step(539.,frame)*(1.-step(727.,frame));
    energy+=nearFoot*(.94+.43*impact);
    float heading=old.x+float(index)*TAU*.1;
    vec3 axis=vec3(sin(heading),0.,cos(heading));
    vec3 tangent=vec3(axis.z,0.,-axis.x);
    float collar=nearFoot*step(.43,hash(floor(seed/10.)+421.));
    if(droplets==0)collar=nearFoot*step(3.5,float(emitter/70));
    vec3 pole=vec3(0.,seaLevel,-43.)+axis*(old.y+collar*max(0.,waterline-1.4));
    vec3 up=vec3(0.,1.,0.);
    vec3 vertex;
    float alpha=smoothstep(-.3,1.4,since-lag);
    alpha*=mix(1.,index==0?.64:.17,closeup);
    if(droplets==3){
        // Short-lived foam rolls at the moving air/water boundary. Backtrace
        // horizontal advection so older rolls spill toward the original seat.
        vec2 corners[6]=vec2[6](vec2(-1,-1),vec2(-1,1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(1,-1));
        st=corners[id%6];
        vec3 forward=vec3(sin(contacts.z),0.,cos(contacts.z));
        vec3 across=vec3(forward.z,0.,-forward.x);
        float phi=TAU*b;
        vec3 outward=forward*cos(phi)+across*sin(phi);
        float life=fract(a+time*(.9+.52*c));
        float center=contacts.x+waterline;
        float ht=life*(1.-life)*(2.5+11.*pow(e,3.))-.14;
        vec3 p=vec3(0.,seaLevel,-43.)+forward*(center-life*.64+c*.88);
        p+=outward*(.38+life*(2.8+2.1*b))+up*ht;
        vec3 view=normalize(eye-p);
        vec3 right=normalize(cross(view,up));
        float width=(.35+.81*e)*(.67+.95*life);
        vec3 q=p+width*(right*st.x+cross(right,view)*st.y*(1.4-.63*life));
        float power=smoothstep(0.,.23,life)*(1.-smoothstep(.45,1.,life));
        state=vec4(power*smoothstep(.0,6.,since-life*6.),life,a,b);
        gl_Position=vp*vec4(q,1.);
        return;
    }
    if(droplets==0){
        // Segmented curling sheets along both sides of the moving hoop.
        float along=float(id/2)/64.;
        float phi=TAU*(float(emitter/70)+along)*.125;
        vec3 jet=axis*cos(phi)+tangent*sin(phi);
        float freq=phi*6.+index*2.8;
        float curl=rise*3.8+sin(time*2.3)*.56;
        float peak=sin(freq-curl)+.58*cos(2.*freq+curl)+.13*sin(5.*freq-2.*curl);
        float broken=.92+.21*peak+.024*sin(phi*117.+curl);
        float broad=.51+.49*abs(sin(phi));
        float reach=(.69+.36*broken)*(3.2+energy*4.24);
        float h=rise*(2.08-1.14*rise)*broad*(3.56+energy*4.83)*max(.12,broken)-.34;
        h*=mix(.7,.98,smoothstep(8.,30.,length(eye-pole)));
        h*=(1.+.52*nearFoot)*mix(.30,1.,lockJet);
        reach*=mix(1.27,1.,lockJet);
        reach*=1.-.55*nearFoot;
        vertex=pole+jet*(.84+rise*reach)+axis*(cos(phi)*mix(3.3,.94,collar))+up*h*(1.-.62*collar);
        // A jet shears off the near face where the band enters the water.
        vertex+=nearFoot*axis*(1.92+2.9*rise);
        vertex+=rise*tangent*(drift*2.+sin(time+phi*3.)*.08);
        st=vec2(phi/TAU,rise);
        state=vec4(alpha,energy,heading,1.);
    }else{
        vec2 corners[6]=vec2[6](vec2(-1,-1),vec2(-1,1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(1,-1));
        st=corners[id%6];
        float phi=TAU*b;
        vec3 jet=axis*cos(phi)+tangent*sin(phi);
        float dt=lag/30.;
        float g=27.;
        float vy=(8.42+5.87*energy)*(.57+.88*c);
        vy*=mix(.54,1.,lockJet);
        vec3 speed=-tangent*(1.-lockJet)*3.2+jet*(4.+8.*e+energy*5.6)+tangent*(drift*old.y*.61);
        vec3 pos=pole+axis*(mix(2.7,.96,collar)*cos(phi))+jet*.79+speed*dt+up*(.27+dt*(vy-.5*g*dt));
        pos.y=mix(pos.y,seaLevel+(pos.y-seaLevel)*.57,collar);
        vec3 vel=speed+up*(vy-g*dt);
        vec3 view=normalize(eye-pos);
        vec3 x=normalize(cross(view,vel));
        vec3 y=cross(x,view);
        float size=(.006+.038*hash(seed+414.)*c)*(1.+energy*.16);
        alpha*=mix(.69,1.,nearFoot)*(1.+.84*collar);
        pos+=nearFoot*axis*(2.+1.3*dt);
        size*=1.+collar*.55;
        if(nearFoot>.01&&a<.55)pos=mix(pos,pole+axis*4.7+up*3.,.25);
        pos.y+=nearFoot*dt*e*4.9;
        if(droplets==2){
            // Small detached rolls of foam follow the same moving point of contact
            // and the same acceleration as the droplets, with greater air drag.
            pos=mix(pos,pole+jet*2.,.64*age);
            float radius=(.5+1.7*c)*(.63+age*1.44);
            vertex=pos+radius*(x*st.x+y*st.y*(1.42-.37*age));
            alpha*=sin(3.14159*age)*smoothstep(.16,1.19,pos.y-seaLevel);
            state=vec4(alpha,age,heading,c);
            state.x*=smoothstep(4.,11.,distance(eye,vertex))*(1.-smoothstep(711.,781.,frame)*(.73-.44*impact));
            gl_Position=vp*vec4(vertex,1.);
            return;
        }
        vertex=pos+size*x*st.x+y*st.y*(size+.0048*length(vel));
        alpha*=smoothstep(-.11,.34,pos.y-seaLevel)*(1.-smoothstep(.76,1.,age));
        state=vec4(alpha,energy,heading,c);
    }
    float dist=distance(eye,vertex);
    state.x*=droplets==0?smoothstep(4.,13.,dist):smoothstep(2.8,7.,dist);
    float tight=smoothstep(711.,781.,frame)*(1.-smoothstep(1017.,1030.,frame));
    state.x*=mix(1.,.44+.39*impact+.22*c,tight);
    gl_Position=vp*vec4(vertex,1.);
}
