#version 150
uniform sampler2D fields;
uniform int droplets;
uniform float frame;
in vec2 st;
in vec4 state;
out vec4 color;
void main(){
    if(state.x<.004)discard;
    vec3 cold=vec3(.26,.68,1.);
    vec3 sunset=vec3(1.,.49,.19);
    vec3 tint=mix(cold,sunset,.39+.35*sin(state.z));
    float jade=pow(.5+.5*sin(state.z*3.+frame*.074),3.);
    tint=mix(tint,vec3(.012,1.,.696),jade*.71);
    tint=mix(tint,vec3(.79,.9,1.),.54);
    float power=.39+.47*state.y;
    if(droplets==3){
        float life=state.y;
        vec2 q=st*.13+state.zw+vec2(.05,-.16)*life;
        vec3 tex=texture(fields,q).rgb;
        vec3 aerated=texture(fields,q*3.71+.11*tex.gb).rgb;
        float mask=.63*tex.g+.37*aerated.b;
        float foam=smoothstep(.26,.71,mask+.12-.29*dot(st,st));
        float edge=1.-smoothstep(.16,.96,length(st));
        vec3 dark=mix(vec3(.006,.037,.108),vec3(.046,.34,.54),life);
        vec3 white=mix(vec3(.23,.74,1.14),vec3(1.02,1.16,1.32),aerated.r);
        vec3 col=mix(dark,white,smoothstep(.42,.84,mask+.18*st.y+.21*life));
        col+=vec3(.55,.78,.86)*pow(aerated.r,4.)*2.1;
        color=vec4(col,edge*foam*state.x*.85);
    }else if(droplets==2){
        float edge=1.-dot(st,st);
        vec2 v=st*.098+vec2(state.w*4.,state.z*.088+state.y*.161);
        vec3 wind=texture(fields,v).rgb;
        vec3 grit=texture(fields,v*2.91+wind.gb*.24).rgb;
        float density=wind.r*.53+grit.b*.24+.23*wind.g;
        float alpha=smoothstep(.39,.85,density+.44*edge-.21)*smoothstep(0.,.68,edge);
        vec3 mist=mix(vec3(.024,.07,.168),tint+.23,smoothstep(.21,.73,density));
        color=vec4(mist,state.x*alpha*.286);
    }else if(droplets==0){
        float t=frame/30.;
        vec2 q=vec2(st.x*2.+state.z*.1+.026*sin(st.y*7.-t*3.+st.x*41.),st.y*.39-t*.23);
        vec4 a=texture(fields,q);
        vec4 b=texture(fields,q*3.+a.gb*.063);
        float noise=.61*a.b+.39*b.g;
        float foam=smoothstep(.28,.79,noise+.21*st.y);
        float breakUp=smoothstep(.0,.44,noise+.44-st.y);
        float fine=pow(max(b.r,0.),3.);
        vec3 water=mix(vec3(.009,.078,.18),cold,.18+fine);
        vec3 white=mix(tint,vec3(.78,.92,1.),.49);
        vec3 c=mix(water,white*(.08+power*.83),foam*foam)+cold*(.37+state.y)*fine;
        float alpha=breakUp*(1.-smoothstep(.62,1.,st.y))*(.049+.58*foam)*smoothstep(.3,.84,noise+.15*st.y);
        float jet=(1.-smoothstep(.1,.25,abs(state.z+.31416)))*(1.-smoothstep(688.,727.,frame));
        c=mix(c,c*vec3(.74,.87,1.13)+white*(.13+fine*.87),jet);
        float froth=texture(fields,vec2(st.x*37.+state.z,st.y*1.4-t*.79)+b.gr*.146).r;
        c+=vec3(.9,.98,1.)*jet*pow(froth,3.);
        alpha*=mix(1.,smoothstep(.18,.68,froth)*1.3,jet);
        alpha*=1.-.44*smoothstep(.36,.93,st.y);
        color=vec4(c,min(.79,alpha*state.x*(1.+jet*1.47))*smoothstep(.0,.14,st.y));
    }else{
        float d=dot(st,st);
        float core=pow(max(0.,1.-d),3.);
        float rim=pow(max(0.,1.-abs(d-.45)*2.),3.);
        vec3 spec=tint*(.34+power)+vec3(.47,.67,.85)*(rim+core*2.6);
        color=vec4(spec,state.x*(1.-smoothstep(.14,1.,d))*(.28+.53*state.w));
    }
}
