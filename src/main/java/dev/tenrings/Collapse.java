package dev.tenrings;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-owned cast. A packet can acknowledge a frame but cannot select the target or power. */
@Mod.EventBusSubscriber(modid=TenRings.ID)
public final class Collapse {
    private static final Map<UUID,Collapse> active=new LinkedHashMap<>();
    private static final ArrayDeque<Collapse> jobs=new ArrayDeque<>();
    private static final int RADIUS=90, RANGE=Footprint.REACH;
    private static float mine;
    private static final int BATCH=8, MAX_CHECKS=7200, MAX_CHUNKS=220;
    private static final boolean PROFILE=Boolean.getBoolean("tenrings.profile");
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    // Schedule 6x6 patches, so a tick dirties only a few neighbouring
    // sections. Footprint and permission checks still run for every column.
    private static final List<BlockPos> PATCHES=buildOrder();
    private static List<BlockPos> buildOrder(){
        List<BlockPos> patches=new ArrayList<>();
        for(int x=-Footprint.RADIUS;x<=Footprint.RADIUS;x+=6)
            for(int z=-Footprint.RADIUS;z<=Footprint.RADIUS;z+=6)
                patches.add(new BlockPos(x,0,z));
        patches.sort(Comparator.comparingDouble(p->Math.hypot(p.getX()+2.5,p.getZ()+2.5)));
        return List.copyOf(patches);
    }
    private final ServerLevel level;
    private final ServerPlayer caster;
    private final BlockPos target;
    private static long serial;
    private final long id=++serial;
    private final Vec3 source;
    private final float yaw;
    private final Set<UUID> viewers=new HashSet<>();
    private final Footprint fracture;
    private final boolean preview;
    private int age,head,column;
    private BlockPos ground;
    private int y,floor,top,lift,flung,changed;
    // Blocks of the current column in (hushAbove, hushTo] are walled in by columns dug in this pass.
    private int hushAbove,hushTo;
    // What each column does in this pass, read before anything digs it. Cleared between passes.
    private final Map<Long,Column> plans=new HashMap<>();
    private record Column(int start,int floor,int cap){}
    // Ground that stays: nothing beside it may be removed quietly.
    private static final Column KEPT=new Column(0,Integer.MAX_VALUE,Integer.MIN_VALUE);
    // First acknowledgement: the hoops are locked and start to press. Second: they burst.
    private int acks,pass;
    private boolean pressed,spent,leaving;

    private Collapse(ServerPlayer player){
        caster=player;
        level=player.serverLevel();
        preview=player.isShiftKeyDown()||!player.getAbilities().mayBuild;
        source=player.position();yaw=player.getYRot();
        double angle=Math.toRadians(yaw);
        fracture=new Footprint(angle,Footprint.seed(id));
        BlockPos aim=BlockPos.containing(player.getX()-RANGE*Math.sin(angle),player.getY(),player.getZ()+RANGE*Math.cos(angle));
        int surface=aim.getY()-1;
        if(level.hasChunkAt(aim)&&!level.dimensionType().hasCeiling())
            surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,aim.getX(),aim.getZ())-1;
        target=new BlockPos(aim.getX(),surface,aim.getZ());
    }
    private TenRings.Cast packet(int ticks){
        return new TenRings.Cast(id,caster.getUUID(),ticks,preview,spent,yaw,source,
                Vec3.atBottomCenterOf(target.above()));
    }
    private void track(boolean sync){
        if(preview)return;
        Set<UUID> nearby=new HashSet<>();
        for(ServerPlayer p:level.players()){
            if(p==caster||p.distanceToSqr(Vec3.atCenterOf(target))>320*320)continue;
            nearby.add(p.getUUID());
            if(sync||!viewers.contains(p.getUUID()))TenRings.send(p,packet(age));
        }
        for(UUID key:viewers)if(!nearby.contains(key)){
            var p=level.getServer().getPlayerList().getPlayer(key);
            if(p!=null)TenRings.send(p,packet(-1));
        }
        viewers.clear();viewers.addAll(nearby);
    }
    private void end(){
        active.remove(caster.getUUID(),this);
        // Let go before the burst, and the ground stops where it is.
        if(!spent)jobs.remove(this);
        var stop=packet(-1);
        if(!caster.isRemoved())TenRings.send(caster,stop);
        for(UUID key:viewers){
            var p=level.getServer().getPlayerList().getPlayer(key);
            if(p!=null)TenRings.send(p,stop);
        }
        viewers.clear();
    }
    static void toggle(ServerPlayer player){
        var old=active.get(player.getUUID());
        if(old!=null){if(!old.leaving)old.end();return;}
        var c=new Collapse(player);
        active.put(player.getUUID(),c);
        TenRings.send(player,c.packet(0));
        c.track(false);
    }
    static void cancel(ServerPlayer p,long id){
        var c=active.get(p.getUUID());
        if(c==null||c.id!=id)return;
        // The film can finish before a slow server reaches the strike tick.
        if(c.acks>1&&!c.spent&&!c.preview)c.leaving=true;
        else c.end();
    }
    static void impact(ServerPlayer p,long id){
        Collapse c=active.get(p.getUUID());
        if(c!=null&&c.id==id)c.acks++;
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        var key=e.getEntity().getUUID();
        var c=active.get(key);
        if(c!=null)c.end();
        for(var other:active.values())other.viewers.remove(key);
    }
    @SubscribeEvent public static void shutdown(ServerStoppedEvent e){active.clear();jobs.clear();}
    /** The game rule is read live, so switching it off also stops a dig under way. */
    private boolean digs(){return level.getGameRules().getBoolean(TenRings.breakBlocks);}
    private boolean valid(){
        return caster.isAlive()&&!caster.isRemoved()&&caster.level()==level;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        for(var c:List.copyOf(active.values())){
            if(!c.valid()||++c.age>1800){c.end();continue;}
            if(c.age%20==0)c.track(false);
            boolean able=!c.preview&&c.caster.getAbilities().mayBuild;
            if(able&&c.digs()&&!c.pressed&&c.acks>0&&c.age>=Footprint.TICKS[0]){c.pressed=true;jobs.add(c);}
            if(able&&!c.spent&&c.acks>1&&c.age>=512){
                c.spent=true;
                c.track(true);
                c.strike();
                if(c.digs()&&!c.pressed){c.pressed=true;jobs.add(c);}
            }
            if(c.leaving&&c.age>=512)c.end();
        }
        if(jobs.isEmpty()){mine=0;return;}
        // Share both limits across every caster. Recheck the time between
        // short batches, even if the current column is only partly dug.
        long start=System.nanoTime();
        float ms=e.getServer().getAverageTickTime();
        int checks=0,changed=0,idle=0;
        // The load has to finish its share before the burst, or the ground breaks late.
        boolean tear=false,free=false;
        for(var c:jobs){tear|=c.spent&&c.pass<Footprint.FULL;free|=c.spent;}
        // Fill the tick up to 35 ms. The average already holds our own digging, so take that out.
        float room=Math.max(.75f,Math.min(tear?20:free?11:16,35-(ms-mine)));
        long budget=(long)(room*1_000_000);
        int most=room<=4?1280:tear?3*MAX_CHECKS:MAX_CHECKS;
        do{
            Collapse c=jobs.removeFirst();
            if(!c.spent&&(c.pass>=Footprint.BURST||c.age<Footprint.TICKS[c.pass])){
                jobs.addLast(c);
                if(++idle>=jobs.size())break;
                continue;
            }
            idle=0;checks+=BATCH;
            if(!c.valid()||!c.digs()||!c.caster.getAbilities().mayBuild)continue;
            int before=c.changed;
            c.advance();
            changed+=c.changed-before;
            if(c.pass<=Footprint.FULL)jobs.addLast(c);
        }while(!jobs.isEmpty()&&checks<most&&System.nanoTime()-start<budget);
        // Same smoothing as the game's own average.
        mine=mine*.8f+(System.nanoTime()-start)/1_000_000f*.2f;
        if(PROFILE&&checks>0)LOG.info("TR_DIG {} {} {} {} {}",e.getServer().getTickCount(),
                checks,changed,(System.nanoTime()-start)/1000,ms);
    }
    private void strike(){
        Vec3 origin=Vec3.atCenterOf(target);
        for(LivingEntity victim:level.getEntitiesOfClass(LivingEntity.class,new AABB(target).inflate(RADIUS,80,RADIUS))){
            if(victim==caster||victim.isSpectator()||victim.isAlliedTo(caster))continue;
            if(victim instanceof ServerPlayer p&&!caster.canHarmPlayer(p))continue;
            Vec3 d=victim.position().subtract(origin);
            double range=Math.sqrt(d.horizontalDistanceSqr()+d.y*d.y*1.3)/RADIUS;
            if(range>=1)continue;
            if(victim.hurt(level.damageSources().playerAttack(caster),(float)(240*(1-range*range)))){
                Vec3 force=new Vec3(d.x,3,d.z).normalize().scale(1.9*(1-range));
                victim.push(force.x,.56+force.y,force.z);
                victim.hurtMarked=true;
            }
        }
        level.sendParticles(ParticleTypes.FLASH,origin.x,origin.y+2,origin.z,1,0,0,0,0);
    }
    private boolean accessible(BlockPos pos){
        return level.hasChunkAt(pos)&&level.getWorldBorder().isWithinBounds(pos);
    }
    /** The crust height of a column, following the land it had before this spell touched it. */
    private int crust(BlockPos p,int x,int z,int gone){
        int crust=p.getY();
        // Follow hills and valleys along the rifts. The crater itself is one level bowl.
        if(!level.dimensionType().hasCeiling()){
            int local=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ())-1+gone;
            crust+=Math.round(Orbit.s(22,60,(float)Math.hypot(x,z))*Math.max(-40,Math.min(40,local-crust)));
        }
        return crust;
    }
    private Column plan(int x,int z){
        long key=BlockPos.asLong(x,0,z);
        Column column=plans.get(key);
        // KEPT is asked again: its chunk may have loaded since.
        if(column==null||column==KEPT)plans.put(key,column=survey(x,z));
        return column;
    }
    private Column survey(int x,int z){
        int shape=fracture.shape(x,z);
        BlockPos p=target.offset(x,0,z);
        if(shape<=0||!accessible(p))return KEPT;
        double r=Math.hypot(x,z);
        int gone=Footprint.sunk(shape,r,pass-1),goal=Footprint.sunk(shape,r,pass);
        int crust=crust(p,x,z,gone);
        int start=Math.min(crust+24,level.getMaxBuildHeight()-1),cap=start;
        if(!level.dimensionType().hasCeiling()){
            int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ())-1;
            // All air above the surface, so this column is no wall at any height up there.
            if(surface<=start){start=surface;cap=Integer.MAX_VALUE;}
        }
        return new Column(start,Math.max(level.getMinBuildHeight()+1,crust-goal),cap);
    }
    private void begin(BlockPos delta){
        int x=delta.getX(),z=delta.getZ(),shape=fracture.shape(x,z);
        double r=Math.hypot(x,z);
        if(shape==0||shape>0&&Footprint.sunk(shape,r,pass)<=Footprint.sunk(shape,r,pass-1)
                ||shape<0&&Footprint.raised(-shape,r)!=pass)return;
        BlockPos p=target.offset(delta);
        if(!accessible(p))return;
        if(shape<0){
            int crust=level.dimensionType().hasCeiling()?p.getY()
                    :level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ())-1;
            top=crust;lift=-shape;
            y=crust+1;floor=Math.min(crust+lift,level.getMaxBuildHeight()-1);
            if(y<=floor)ground=p;
            return;
        }
        Column own=plan(x,z);
        if(own==KEPT)return;
        lift=0;top=Integer.MIN_VALUE;
        y=own.start;floor=own.floor;
        if(y<=floor)return;
        ground=p;
        // The two lowest blocks always speak up: they border the ground left below.
        hushAbove=floor+2;hushTo=Integer.MAX_VALUE;
        for(Direction side:Direction.Plane.HORIZONTAL){
            Column next=plan(x+side.getStepX(),z+side.getStepZ());
            hushAbove=Math.max(hushAbove,next.floor);
            hushTo=Math.min(hushTo,next.cap);
        }
    }
    /** A full block with only air above and air or plain full blocks beside it, all of them
     * going in this pass, has nobody to tell. */
    private boolean quiet(BlockPos p,BlockState old){
        if(p.getY()<=hushAbove||p.getY()>hushTo||!old.getFluidState().isEmpty()
                ||!old.isCollisionShapeFullBlock(level,p)||!level.getBlockState(p.above()).isAir())return false;
        // The plan cannot foresee a neighbour that stops at a protected block, so look as well.
        for(Direction side:Direction.Plane.HORIZONTAL){
            BlockPos q=p.relative(side);
            if(!level.hasChunkAt(q))return false;
            BlockState next=level.getBlockState(q);
            if(!next.isAir()&&(!next.getFluidState().isEmpty()||!next.isCollisionShapeFullBlock(level,q)))return false;
        }
        return true;
    }
    /** Shift the column upwards, so a levered slab keeps its own grass, soil and stone. */
    private boolean raise(BlockPos p){
        BlockState crust=level.getBlockState(p.below(lift)),old=level.getBlockState(p);
        if(y==top+1&&!level.getBlockState(p.below()).isCollisionShapeFullBlock(level,p.below()))return false;
        // Never copy ore, logs or containers.
        if(!crust.is(BlockTags.DIRT)&&!crust.is(BlockTags.SAND)&&!crust.is(BlockTags.TERRACOTTA)&&!crust.is(BlockTags.BASE_STONE_OVERWORLD)
                &&!crust.is(BlockTags.BASE_STONE_NETHER)&&!crust.is(Blocks.END_STONE)&&!crust.is(Blocks.SANDSTONE))
            crust=(level.dimensionType().ultraWarm()?Blocks.NETHERRACK:Blocks.STONE).defaultBlockState();
        if(!old.isAir()&&(!old.canBeReplaced()||old.hasBlockEntity())||!old.getFluidState().isEmpty()||!level.mayInteract(caster,p)
                ||!level.isUnobstructed(crust,p,CollisionContext.empty())
                ||MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(),level,p),level.getBlockState(p.below()),caster))
                ||!level.setBlock(p,crust,3|32))return false;
        changed++;
        return true;
    }
    /** Launch whole clods: every column of a 2 x 2 cell leaves with the same velocity. */
    private boolean fling(BlockPos p,BlockState state){
        if(top==Integer.MIN_VALUE)top=y;
        int x=p.getX()-target.getX(),z=p.getZ()-target.getZ();
        double pick=fracture.hash(x>>1,z>>1);
        if(pick>.021||top-y>1+pick*140||flung>=(spent?MAX_CHUNKS:15*(pass+1))||!state.isCollisionShapeFullBlock(level,p))return false;
        double r=Math.max(1,Math.hypot(x,z)),force=.25+.95*fracture.hash(z>>1,x>>1),turn=fracture.hash(x>>1,-(z>>1))-.5;
        var clod=FallingBlockEntity.fall(level,p,state);
        clod.disableDrop();
        double lift=1.15+1.5*fracture.hash((x>>1)+91,z>>1)*(1.25-r/Footprint.RADIUS);
        // Under the load clods are squeezed out, not thrown.
        if(!spent){lift*=.42+.04*pass;force*=.6;}
        clod.setDeltaMovement((x/r+turn*z/r)*force,lift,(z/r-turn*x/r)*force);
        flung++;
        return true;
    }
    private void advance(){
        if(ground!=null&&!accessible(ground))ground=null;
        for(int n=0;n<BATCH;n++){
            if(ground==null){
                if(head>=PATCHES.size()){pass++;head=0;plans.clear();return;}
                BlockPos patch=PATCHES.get(head);
                if(column==0&&!fracture.nearPatch(patch.getX()+2.5,patch.getZ()+2.5)){
                    head++;
                    continue;
                }
                begin(patch.offset(column/6,0,column%6));
                if(++column==36){column=0;head++;}
                continue;
            }
            BlockPos p=new BlockPos(ground.getX(),y,ground.getZ());
            if(lift>0){
                if(!raise(p)||++y>floor)ground=null;
                continue;
            }
            BlockState old=level.getBlockState(p);
            if(!old.isAir()){
                if(old.hasBlockEntity()||old.getDestroySpeed(level,p)<0||!level.mayInteract(caster,p)
                        ||MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,p,old,caster))
                        ||level.getBlockState(p)!=old||!fling(p,old)&&!level.setBlock(p,Blocks.AIR.defaultBlockState(),
                                // Quiet: tell the clients, skip neighbour and shape updates, drop nothing.
                                quiet(p,old)?2|16|32:3|32)){
                    ground=null;
                    continue;
                }
                changed++;
            }
            if(--y<=floor)ground=null;
        }
    }
}
