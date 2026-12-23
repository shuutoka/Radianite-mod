package fr.lotaku.radiantisles.world;

import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import static fr.lotaku.radiantisles.world.BuildTuning.*;

/** Dimension-local settings. The optional 0.5.8 fields retain their serialized names. */
public final class MobSettings extends SavedData {
    enum Key {
        chunk(MOBS_CHUNKENABLED), chunklimit(MOBS_CHUNKLIMIT,1,128),
        verticalradius(MOBS_VERTICALRADIUS,0,128),
        proximity(MOBS_PROXIMITYENABLED), proximitylimit(MOBS_PROXIMITYLIMIT,1,128),
        radius(MOBS_PROXIMITYRADIUS,1,64), altitude(MOBS_ALTITUDEENABLED),
        miny(MOBS_MINY,WORLD_MINY,WORLD_TOPEXCLUSIVE-1), maxy(MOBS_MAXY,WORLD_MINY,WORLD_TOPEXCLUSIVE-1),
        regulatebelow(MOBS_REGULATEBELOW), regulatecentral(MOBS_REGULATECENTRAL), regulateabove(MOBS_REGULATEABOVE),
        replenishment(MOBS_REPLENISHMENT), budget(MOBS_BUDGET,1,128),
        budgetradius(MOBS_BUDGETRADIUS,1,64), windowticks(MOBS_WINDOWTICKS,20,12000);
        final int initial,min,max;
        Key(boolean b){this(b?1:0,0,1);}
        Key(int v,int lo,int hi){initial=v;min=lo;max=hi;}
        boolean flag(){return max==1;}
    }
    private static final List<String> MODES=List.of("vanilla","adaptive","local_cap");
    private Optional<Boolean> active=Optional.empty();
    private Optional<Integer> percent=Optional.empty();
    private String selected=MOBS_MODE.equals("adaptive")?"adaptive":"local_cap";
    private final Map<String,Integer> overrides=new HashMap<>();
    private final int[] values=new int[Key.values().length];
    final LocalPopulation local=new LocalPopulation();
    private MobSettings(){for(var k:Key.values())values[k.ordinal()]=k.initial;}
    private MobSettings(Optional<Boolean> active,Optional<Integer> percent,Optional<String> mode,Map<String,Integer> overrides){
        this();
        this.active=active;
        this.percent=percent;
        // An explicitly saved legacy choice regulated by density, never by the new cap.
        if(mode.isPresent())selected=mode.get();
        else if(active.isPresent()||percent.isPresent())selected="adaptive";
        for(var k:Key.values())if(overrides.containsKey(k.name()))set(k,overrides.get(k.name()));
        if(value(Key.miny)>value(Key.maxy))throw new IllegalArgumentException("Invalid saved altitude interval");
    }
    private void set(Key k,int n){
        if(n<k.min||n>k.max)throw new IllegalArgumentException("Invalid saved "+k);
        values[k.ordinal()]=n;
        if(n==k.initial)overrides.remove(k.name());else overrides.put(k.name(),n);
    }
    int value(Key k){return values[k.ordinal()];}
    boolean on(Key k){return value(k)!=0;}
    private static final SavedDataType<MobSettings> TYPE=new SavedDataType<>(
        Identifier.fromNamespaceAndPath("radiant_isles","mob_regulation"),MobSettings::new,
        RecordCodecBuilder.create(i->i.group(
            Codec.BOOL.optionalFieldOf("enabled").forGetter(s->s.active),
            Codec.intRange(10,400).optionalFieldOf("density_percent").forGetter(s->s.percent),
            Codec.STRING.optionalFieldOf("selected_mode").forGetter(s->Optional.of(s.selected)),
            Codec.unboundedMap(Codec.STRING,Codec.INT).optionalFieldOf("limits",Map.of()).forGetter(s->Map.copyOf(s.overrides))
        ).apply(i,MobSettings::new)),null);

    public static MobSettings get(ServerLevel level){return level.getDataStorage().computeIfAbsent(TYPE);}
    public boolean enabled(){return active.orElse(HostileBalance.ENABLED&&!MOBS_MODE.equals("vanilla"));}
    public boolean adaptive(){return selected.equals("adaptive");}
    public int density(){return percent.orElse(HostileBalance.DENSITY);}
    public static void register(){
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->{
            dispatcher.register(Commands.literal("radianite").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(branch("mobspawning")));
            dispatcher.register(branch("rd-mobspawning").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)));
        });
    }
    private static LiteralArgumentBuilder<CommandSourceStack> branch(String name){
        var b=Commands.literal(name);
        for(String action:new String[]{"true","false","status","reset"})
            b.then(Commands.literal(action).executes(c->run(c.getSource(),action,0)));
        var mode=Commands.literal("mode");
        for(String m:MODES)mode.then(Commands.literal(m).executes(c->run(c.getSource(),m,0)));
        b.then(mode);
        for(Key k:Key.values()){
            var arg=Commands.literal(k.name());
            if(k.flag())arg.then(Commands.argument("value",BoolArgumentType.bool()).executes(c->
                run(c.getSource(),k.name(),BoolArgumentType.getBool(c,"value")?1:0)));
            else arg.then(Commands.argument("value",IntegerArgumentType.integer(k.min,k.max)).executes(c->
                run(c.getSource(),k.name(),IntegerArgumentType.getInteger(c,"value"))));
            b.then(arg);
        }
        return b.then(Commands.literal("density").then(Commands.argument("value",DoubleArgumentType.doubleArg(.1,4))
                .executes(c->run(c.getSource(),"density",(int)Math.round(100*DoubleArgumentType.getDouble(c,"value"))))));
    }
    private static int run(CommandSourceStack src,String action,int value){
        var level=src.getLevel();
        if(!(level.getChunkSource().getGenerator() instanceof IslandChunkGenerator)){
            src.sendFailure(Component.literal("Mob regulation applies only in a Radianite dimension."));return 0;
        }
        var s=get(level);
        switch(action){
            case "status" -> {}
            case "true" -> s.active=Optional.of(true);
            case "false","vanilla" -> s.active=Optional.of(false);
            case "adaptive","local_cap" -> {s.selected=action;s.active=Optional.of(true);}
            case "density" -> s.percent=Optional.of(value);
            case "reset" -> {
                s.selected=MOBS_MODE.equals("adaptive")?"adaptive":"local_cap";
                s.active=Optional.of(MOBS_ENABLED&&!MOBS_MODE.equals("vanilla"));
                s.percent=Optional.of(MOBS_DENSITYPERCENT);
                for(var k:Key.values())s.set(k,k.initial);
            }
            default -> {
                var k=Key.valueOf(action);
                if(k==Key.miny && value>s.value(Key.maxy) || k==Key.maxy && value<s.value(Key.miny)){
                    src.sendFailure(Component.literal("miny must not exceed maxy."));return 0;
                }
                s.set(k,value);
            }
        }
        if(!action.equals("status")){
            if(!action.equals("density"))s.local.clear();
            s.setDirty();
        }
        src.sendSuccess(()->Component.literal(s.status()),false);return 1;
    }
    String status(){
        StringBuilder text=new StringBuilder("Radianite regulation="+enabled()+" mode="+(enabled()?selected:"vanilla")
            +" selected="+selected+" adaptive density="+density()/100.0+" (default="+MOBS_DENSITYPERCENT/100.0+")"
            +" adaptive radius="+HostileBalance.RADIUS+" adaptive cap="+HostileBalance.MAX
            +" custom="+(!overrides.isEmpty()||density()!=MOBS_DENSITYPERCENT||enabled()!=(MOBS_ENABLED&&!MOBS_MODE.equals("vanilla"))
            || !selected.equals(MOBS_MODE.equals("adaptive")?"adaptive":"local_cap")));
        for(var k:Key.values())text.append(" ").append(k.name()).append("=").append(k.flag()?Boolean.toString(on(k)):Integer.toString(value(k)));
        return text.toString();
    }
}
