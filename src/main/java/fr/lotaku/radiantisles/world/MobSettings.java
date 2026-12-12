package fr.lotaku.radiantisles.world;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Server-thread state owned by the active dimension's save. No terrain setting is mutable. */
public final class MobSettings extends SavedData {
    private Optional<Boolean> active;
    private Optional<Integer> percent;
    private MobSettings(Optional<Boolean> active,Optional<Integer> percent){this.active=active;this.percent=percent;}
    private static final SavedDataType<MobSettings> TYPE=new SavedDataType<>(
        Identifier.fromNamespaceAndPath("radiant_isles","mob_regulation"),
        ()->new MobSettings(Optional.empty(),Optional.empty()),RecordCodecBuilder.create(i->i.group(
        Codec.BOOL.optionalFieldOf("enabled").forGetter(s->s.active),
        Codec.intRange(10,400).optionalFieldOf("density_percent").forGetter(s->s.percent)
        ).apply(i,MobSettings::new)),null);

    public static MobSettings get(ServerLevel level){return level.getDataStorage().computeIfAbsent(TYPE);}
    public boolean enabled(){return active.orElse(HostileBalance.ENABLED);}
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
            case "true","false" -> s.active=Optional.of(Boolean.valueOf(action));
            case "density" -> s.percent=Optional.of(value);
            case "reset" -> {
                s.active=HostileBalance.ENABLED==BuildTuning.MOBS_ENABLED?Optional.empty():Optional.of(BuildTuning.MOBS_ENABLED);
                s.percent=HostileBalance.DENSITY==BuildTuning.MOBS_DENSITYPERCENT?Optional.empty():Optional.of(BuildTuning.MOBS_DENSITYPERCENT);
            }
        }
        if(!action.equals("status"))s.setDirty();
        String message="Radianite regulation="+s.enabled()+" (build default="+BuildTuning.MOBS_ENABLED+"), density="+s.density()/100.0+
                " (build default="+BuildTuning.MOBS_DENSITYPERCENT/100.0+"), custom="+
                (s.enabled()!=BuildTuning.MOBS_ENABLED||s.density()!=BuildTuning.MOBS_DENSITYPERCENT)+", radius="+HostileBalance.RADIUS+", local cap="+HostileBalance.MAX;
        src.sendSuccess(()->Component.literal(message),false);return 1;
    }
}
