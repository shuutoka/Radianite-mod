package fr.lotaku.radiantisles.world;

import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

public final class Alchemy {
    private Alchemy(){}
    private static ResourceKey<Recipe<?>> key(String path){
        return ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("radiant_isles",path));
    }
    private static final java.util.List<ResourceKey<Recipe<?>>> EXTRA=java.util.List.of(key("magma_cream"),key("nether_wart"));

    public static boolean locked(Identifier id,Level world){
        if(!id.getNamespace().equals("radiant_isles"))return false;
        return switch(id.getPath()){
            case "ember","recipes/misc/ember" -> !IslandChunkGenerator.active(world);
            case "magma_cream","nether_wart","recipes/misc/magma_cream","recipes/misc/nether_wart" ->
                !BuildTuning.GAMEPLAY_ALCHEMYRECIPES || !IslandChunkGenerator.active(world);
            default -> false;
        };
    }

    public static void register(){
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player,oldLevel,newLevel)->refresh(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer,player,alive)->refresh(player));
    }

    // Only change the displays the player has earned. Never forget a learned recipe.
    public static void refresh(ServerPlayer player){
        var level=player.level();
        var remove=new java.util.ArrayList<RecipeDisplayId>();
        var add=new java.util.ArrayList<ClientboundRecipeBookAddPacket.Entry>();
        for(var id:java.util.List.of(key("ember"),EXTRA.getFirst(),EXTRA.getLast())){
            if(!player.getRecipeBook().contains(id))continue;
            level.recipeAccess().listDisplaysForRecipe(id,display->{
                if(locked(id.identifier(),level))remove.add(display.id());
                else add.add(new ClientboundRecipeBookAddPacket.Entry(display,false,false));
            });
        }
        if(!remove.isEmpty())player.connection.send(new ClientboundRecipeBookRemovePacket(remove));
        if(!add.isEmpty())player.connection.send(new ClientboundRecipeBookAddPacket(add,false));
    }

    // Compare the loaded recipe identity, never just the vanilla result item.
    public static boolean blocked(Object candidate,Level level){
        if(!(level instanceof ServerLevel world))return false;
        for(var id:EXTRA){
            var recipe=world.recipeAccess().byKey(id);
            if(recipe.isPresent() && recipe.get().value()==candidate)return locked(id.identifier(),level);
        }
        return false;
    }
}
