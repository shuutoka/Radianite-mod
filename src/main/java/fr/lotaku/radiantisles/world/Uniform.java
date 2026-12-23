package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.BuildTuning.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.animal.golem.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.Identifier;
import fr.lotaku.radiantisles.mixin.MarkerAccess;
/** A transient display carries the visual; the villager receives the real item modifiers.
 * No generated armor is stored in a villager inventory or transferred on conversion. */
final class Uniform extends ArmorStand {
    private final Villager owner;
    private final Item plate;
    private static final Identifier ID=Identifier.fromNamespaceAndPath("radiant_isles","armorer");
    private Uniform(ServerLevel level,Villager v,Item type){
        super(level,v.getX(),v.getY(),v.getZ());
        owner=v;plate=type;
        setInvisible(true);setNoGravity(true);setPermanentlyInvulnerable(true);setSilent(true);
        ((MarkerAccess)(Object)this).radiant$marker(true);
        setItemSlot(EquipmentSlot.CHEST,new ItemStack(type));
    }
    private void modifiers(boolean equip){
        new ItemStack(plate).forEachModifier(EquipmentSlot.CHEST,(attr,mod)->{
            var value=owner.getAttribute(attr);
            if(value==null)return;
            if(equip)value.addOrUpdateTransientModifier(new AttributeModifier(ID,mod.amount(),mod.operation()));
            else value.removeModifier(ID);
        });
    }
    static Uniform update(ServerLevel l,Villager v,Uniform old,boolean active){
        Item type=active && v.getItemBySlot(EquipmentSlot.CHEST).isEmpty()?switch(v.getVillagerData().level()){
            case 1->Items.LEATHER_CHESTPLATE;
            case 2->Items.GOLDEN_CHESTPLATE;
            case 3->Items.IRON_CHESTPLATE;
            case 4->Items.DIAMOND_CHESTPLATE;
            default->Items.NETHERITE_CHESTPLATE;
        }:null;
        if(old!=null){
            if(old.plate==type && !old.isRemoved())return old;
            old.modifiers(false);old.discard();
        }
        if(type==null)return null;
        var view=new Uniform(l,v,type);
        if(!l.addFreshEntity(view))return null;
        view.modifiers(true);return view;
    }
    @Override public void tick(){
        if(!owner.isAlive() || owner.level()!=level() || !IslandChunkGenerator.active(level())){modifiers(false);discard();return;}
        if(owner.isSleeping()!=getItemBySlot(EquipmentSlot.CHEST).isEmpty())setItemSlot(EquipmentSlot.CHEST,owner.isSleeping()?ItemStack.EMPTY:new ItemStack(plate));
        setPos(owner.getX(),owner.getY()+.08,owner.getZ());
        setYRot(owner.yBodyRot);setYBodyRot(owner.yBodyRot);
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean hurtServer(ServerLevel l,DamageSource source,float amount){return false;}
    @Override public InteractionResult interact(Player p,InteractionHand hand,Vec3 at){return InteractionResult.FAIL;}
    @Override public void kill(ServerLevel l,Entity source){discard();}
}
