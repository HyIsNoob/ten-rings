#version 150
uniform sampler2D fields;
uniform int kind;
uniform float frame,impact,strain;
in vec2 local;
in vec4 state;
in float distanceFade;
out vec4 color;
void main(){
    float life=state.x;
    float opacity=distanceFade*state.w;
    vec3 gold=vec3(1.,.21,.028);
    vec3 blue=vec3(.092,.39,1.);
    if(kind==7){
        if(opacity<.02)discard;
        vec3 stone=vec3(.008,.012,.027)*(.46+state.z)+vec3(.44,.29,.17)*state.x*state.x;
        stone+=vec3(.062,.23,.44)*state.y*state.y;
        color=vec4(stone,1.);return;
    }
    if(kind==6||kind==0||(kind==3||kind==4)){
        vec2 uv=local;
        float rot=state.y*6.28+life*(state.z-.5)*3.;
        uv=mat2(cos(rot),-sin(rot),sin(rot),cos(rot))*uv;
        vec2 q=state.yz+uv*(.089+.053*life);
        vec3 coarse=texture(fields,q+life*.067).rgb;
        vec3 fine=texture(fields,q*3.7+coarse.rg*.119).rgb;
        float density=(.6*coarse.x+.23*coarse.g+.17*fine.b);
        float boundary=1.-dot(local,local);
        float cloud=smoothstep(.2,.92,density+boundary*.54-.34);
        float rim=pow(max(0.,1.-abs(cloud-.43)*1.9),2.);
        float scattered=pow(fine.r*.51+coarse.g*.49,4.);
        vec3 light=mix(gold,blue,smoothstep(330.,621.,frame));
        if(kind==3)light=mix(light,vec3(.46,.5,.74),smoothstep(52.,71.,frame)*(1.-step(497.,frame)));
        if(kind==0)light=mix(blue,gold,.11+.63*smoothstep(.32,.86,state.z));
        vec3 dark=vec3(.008,.006,.018);
        vec3 soot=dark+light*(.042+scattered*1.3+rim*.33);
        float incandescence=pow(1.-life,3.);
        soot+=light*incandescence*(.6+impact*1.65)*(coarse.b+.31);
        if(kind==4)soot=vec3(.057,.085,.14)+mix(vec3(.23,.58,1.),vec3(1.,.51,.26),state.z)*(rim*.76+scattered+.2*incandescence);
        if(kind==6){
            float scatter=smoothstep(.27,.91,density+.15*rim);
            soot=mix(vec3(.009,.021,.046),vec3(.21,.45,.68),scatter);
            soot+=mix(vec3(.01,.23,.48),vec3(.94,.61,.32),state.y)*pow(fine.r,3.);
        }
        float a=opacity*cloud*smoothstep(.12,.83,boundary);
        color=vec4(soot,a*(kind==0?.48:kind==3&&frame<497.?.44:.58));
    }else{
        float shape=max(0.,1.-abs(local.x))*(1.-abs(local.y));
        vec3 hot=kind==1?mix(gold,blue,step(.69,state.y)):gold;
        if(kind==8||kind==9)hot=mix(vec3(.061,.54,1.),vec3(1.,.63,.19),state.y);
        if(kind==5)hot=mix(gold,blue,step(.54,state.z));
        color=vec4((hot+.14)*(1.7+state.z*5.2+impact*7.)*shape*shape*opacity,0.);
    }
}
