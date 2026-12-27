package dev.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelPart;
import dev.tenrings.mixin.EquipmentMixin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Render the real PlayerRenderer parts without writing to the shared player model. */
final class PlayerCast implements VertexConsumer {
    private float[] data;
    private int tint=-1;
    private int vertices;
    private PoseStack stack;
    private VertexConsumer consumer;
    private int light;

    private void limb(ModelPart part,Matrix4f joint){
        stack.pushPose();
        Matrix4f transform=new Matrix4f(joint).scale(-1,-1,1);
        stack.last().pose().mul(transform);
        stack.last().normal().mul(new Matrix3f(transform));
        // Cube vertices are relative to the pivot. Ignore the renderer's previous pose.
        part.visit(new PoseStack(),(pose,path,index,cube)->{
            if(path.isEmpty())cube.compile(stack.last(),consumer,light,OverlayTexture.NO_OVERLAY,tint);
        });
        stack.popPose();
    }
    // Split side faces at the joint in bind space. Both halves share the same
    // seam and skin coordinates, including the second layer of a slim skin.
    private final float[][] face=new float[4][8];
    private final org.joml.Vector3f point=new org.joml.Vector3f(),norm=new org.joml.Vector3f();
    private Matrix4f top,bottom;
    private Matrix3f topN,bottomN;
    private int index;
    private float pivot;
    private boolean capture;
    private void bend(ModelPart part,Matrix4f upper,Matrix4f lower,float y){
        top=new Matrix4f(stack.last().pose()).mul(upper).scale(-1,-1,1);
        bottom=new Matrix4f(stack.last().pose()).mul(lower).scale(-1,-1,1);
        topN=new Matrix3f(stack.last().normal()).mul(new Matrix3f(upper)).scale(-1,-1,1);
        bottomN=new Matrix3f(stack.last().normal()).mul(new Matrix3f(lower)).scale(-1,-1,1);
        pivot=y;index=0;capture=true;
        PoseStack neutral=new PoseStack();
        part.visit(new PoseStack(),(pose,path,i,cube)->{
            if(path.isEmpty())cube.compile(neutral.last(),this,light,OverlayTexture.NO_OVERLAY,-1);
        });
        capture=false;
    }
    private void splitFace(){
        capture=false;
        boolean hi=false,lo=false;
        for(float[] a:face){hi|=a[1]<pivot;lo|=a[1]>pivot;}
        for(int half=0;half<2;half++){
            boolean upper=half==0;
            if(upper?!hi:!lo)continue;
            for(int i=0;i<4;i++){
                float[] a=face[i],b=face[(i+1)%4];
                if(b[1]==a[1])b=face[(i+3)%4];
                boolean cut=(a[1]<pivot)!=upper;
                float t=cut?(pivot-a[1])/(b[1]-a[1]):0;
                // Bury the upper edge of each thigh inside the turning waist.
                float y=cut?pivot:a[1];
                if(pivot>.36f&&y<.001f)y-=.133f;
                point.set(a[0],y,a[2]);
                (upper||cut?top:bottom).transformPosition(point);
                if(cut){
                    bottom.transformPosition(norm.set(a[0],pivot,a[2]));
                    point.lerp(norm,.5f);
                }
                (upper?topN:bottomN).transform(norm.set(a[3],a[4],a[5])).normalize();
                consumer.addVertex(point.x,point.y,point.z,tint,Orbit.mix(a[6],b[6],t),Orbit.mix(a[7],b[7],t),
                        OverlayTexture.NO_OVERLAY,light,norm.x,norm.y,norm.z);
            }
        }
        capture=true;
    }
    private void pose(AbstractClientPlayer player,PlayerModel m,Form form){
        limb(m.body,form.torso);limb(m.head,form.head);
        bend(m.rightArm,form.leftArm,form.foreL,.26f);bend(m.leftArm,form.rightArm,form.foreR,.26f);
        if(player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE))bend(m.rightSleeve,form.leftArm,form.foreL,.26f);
        if(player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE))bend(m.leftSleeve,form.rightArm,form.foreR,.26f);
        bend(m.rightLeg,form.leftLeg,form.shinL,.375f);bend(m.leftLeg,form.rightLeg,form.shinR,.375f);
        if(player.isModelPartShown(PlayerModelPart.HAT))limb(m.hat,form.head);
        if(player.isModelPartShown(PlayerModelPart.JACKET))limb(m.jacket,form.torso);
        if(player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG))bend(m.rightPants,form.leftLeg,form.shinL,.375f);
        if(player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG))bend(m.leftPants,form.rightLeg,form.shinR,.375f);
    }
    private PlayerModel normalModel,slimModel;
    private PlayerModel model(AbstractClientPlayer player){
        var models=Minecraft.getInstance().getEntityModels();
        if(player.getSkin().model()==PlayerModelType.SLIM){
            if(slimModel==null)slimModel=new PlayerModel(models.bakeLayer(ModelLayers.PLAYER_SLIM),true);
            return slimModel;
        }
        if(normalModel==null)normalModel=new PlayerModel(models.bakeLayer(ModelLayers.PLAYER),false);
        return normalModel;
    }
    private static final EquipmentSlot[] SLOTS={EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.CHEST,EquipmentSlot.HEAD};
    private HumanoidModel<?>[] suits;
    /** The same form, performed in the level for everyone watching. Returns false to keep the vanilla pose. */
    boolean world(AbstractClientPlayer player,AvatarRenderState state,TenRings.Cast cast,float f,PoseStack pose,SubmitNodeCollector nodes){
        if(player.isSpectator()||player.isPassenger()||player.isInvisible()||player.isSleeping()||player.isFallFlying()||player.isVisuallySwimming()||player.isDeadOrDying())return false;
        float walk=Orbit.s(.12f,.55f,state.walkAnimationSpeed);
        float yaw=cast.yaw()+walk*Mth.wrapDegrees(state.bodyRot-cast.yaw());
        Form form=new Form(f,state.walkAnimationPos*.6662f,walk);
        int packed=state.lightCoords;
        pose.pushPose();
        pose.rotateDegrees(com.mojang.math.Axis.YP,180-yaw);
        pose.scale(.9375f,.9375f,.9375f);
        PlayerModel body=model(player);
        nodes.submitCustomGeometry(pose,RenderTypes.entityTranslucent(state.skin.body().texturePath()),(last,buffer)->{
            begin(last,buffer,packed,-1);
            pose(player,body,form);
            light=0;
        });
        if(suits==null){
            var models=Minecraft.getInstance().getEntityModels();
            var set=ModelLayers.PLAYER_ARMOR;
            suits=new HumanoidModel<?>[]{new HumanoidModel<AvatarRenderState>(models.bakeLayer(set.legs())),new HumanoidModel<AvatarRenderState>(models.bakeLayer(set.feet())),
                    new HumanoidModel<AvatarRenderState>(models.bakeLayer(set.chest())),new HumanoidModel<AvatarRenderState>(models.bakeLayer(set.head()))};
        }
        for(int i=0;i<4;i++)armor(player.getItemBySlot(SLOTS[i]),SLOTS[i],suits[i],form,pose,nodes,packed);
        pose.popPose();
        return true;
    }
    // Geometry is written later in the frame, so every batch sets its own state.
    private void begin(PoseStack.Pose last,VertexConsumer buffer,int packed,int color){
        stack=new PoseStack();stack.last().set(last);
        consumer=buffer;light=packed;tint=color;
    }
    private void armor(ItemStack item,EquipmentSlot slot,HumanoidModel<?> m,Form form,PoseStack pose,SubmitNodeCollector nodes,int packed){
        var worn=item.get(DataComponents.EQUIPPABLE);
        if(worn==null||worn.slot()!=slot||worn.assetId().isEmpty())return;
        var kind=slot==EquipmentSlot.LEGS?LayerType.HUMANOID_LEGGINGS:LayerType.HUMANOID;
        int dye=DyedItemColor.getOrDefault(item,0),order=1;
        boolean foil=item.hasFoil();
        for(var layer:((EquipmentMixin)Minecraft.getInstance().getEntityRenderDispatcher()).tenrings$equipment().get(worn.assetId().get()).getLayers(kind)){
            int color=layer.dyeable().isEmpty()?-1:dye!=0?dye:layer.dyeable().get().colorWhenUndyed().map(c->c|0xff000000).orElse(0);
            if(color==0)continue;
            var texture=layer.getTextureLocation(kind);
            nodes.order(order++).submitCustomGeometry(pose,foil?RenderTypes.armorCutoutNoCullGlint(texture):RenderTypes.armorCutoutNoCull(texture),(last,buffer)->{
                begin(last,buffer,packed,color);
                // Each set piece only carries the cubes of its own slot.
                limb(m.head,form.head);limb(m.hat,form.head);limb(m.body,form.torso);
                bend(m.rightArm,form.leftArm,form.foreL,.26f);bend(m.leftArm,form.rightArm,form.foreR,.26f);
                bend(m.rightLeg,form.leftLeg,form.shinL,.375f);bend(m.leftLeg,form.rightLeg,form.shinR,.375f);
                light=0;tint=-1;
            });
            foil=false;
        }
    }
    void cinema(Stage stage,float f){
        Minecraft mc=Minecraft.getInstance();
        AbstractClientPlayer player=mc.player;
        if(player==null||!Orbit.actorShot(f))return;
        if(data==null)data=new float[8*6*128];
        vertices=corner=0;stack=new PoseStack();consumer=this;
        pose(player,model(player),new Form(f));
        stage.actor(Surface.texture(mc.getTextureManager().getTexture(player.getSkin().body().texturePath()).getTexture()),data,vertices);
    }
    // ModelPart.Cube emits four vertices per face. Expand the two triangles into the HDR mesh.
    private int corner;
    @Override public VertexConsumer addVertex(float x,float y,float z){
        if(capture){float[] a=face[index];a[0]=(float)x;a[1]=(float)y;a[2]=(float)z;return this;}
        int i=vertices*8;
        data[i]=(float)x;data[i+1]=(float)y;data[i+2]=(float)z;return this;
    }
    @Override public VertexConsumer setNormal(float x,float y,float z){
        if(capture){float[] a=face[index];a[3]=x;a[4]=y;a[5]=z;endVertex();return this;}
        int i=vertices*8+3;
        data[i]=x;data[i+1]=y;data[i+2]=z;endVertex();return this;
    }
    @Override public VertexConsumer setUv(float x,float y){if(capture){face[index][6]=x;face[index][7]=y;return this;}data[vertices*8+6]=x;data[vertices*8+7]=y;return this;}
    private void endVertex(){
        if(capture){if(++index==4){index=0;splitFace();}return;}
        vertices++;
        if(++corner==4){
            int base=(vertices-4)*8;
            System.arraycopy(data,base+24,data,base+40,8);
            System.arraycopy(data,base,data,base+24,8);
            System.arraycopy(data,base+16,data,base+32,8);
            vertices+=2;corner=0;
        }
    }
    @Override public VertexConsumer setColor(int r,int g,int b,int a){return this;}
    @Override public VertexConsumer setColor(int c){return this;}
    @Override public VertexConsumer setUv1(int u,int v){return this;}
    @Override public VertexConsumer setUv2(int u,int v){return this;}
    @Override public VertexConsumer setUv3(float u,float v){return this;}
    @Override public VertexConsumer setLineWidth(float width){return this;}
}
