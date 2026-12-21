package fr.lotaku.radiantisles;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/** Shared enhanced-edition content. Fuel providers are resolved by the vanilla appliances. */
public final class ChocolateContent {
    private ChocolateContent(){}
    private static Identifier id(String path){
        return Identifier.fromNamespaceAndPath(RadiantIslesMod.MOD_ID,path);
    }
    static void initialize(){
        var key=ResourceKey.create(Registries.ITEM,id("ember"));
        var item=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties()
            .setId(key).stacksTo(64)
            .cookingFuel(ResourceKey.create(Registries.CONTEXT_INT_PROVIDER,id("ember_cooking")))
            .brewingFuel(ResourceKey.create(Registries.CONTEXT_INT_PROVIDER,id("ember_brewing")))));
        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.withDefaultNamespace("ingredients"))).register(output->output.accept(item));
    }
}
