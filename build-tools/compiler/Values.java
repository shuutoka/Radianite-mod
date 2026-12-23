import com.google.gson.*;
import java.math.BigDecimal;

/** Recursive type rules shared by profile validation and future structured settings. */
final class Values {
    static void validate(String key, JsonObject spec, JsonElement value) {
        String type=spec.get("type").getAsString();
        var p=value!=null && value.isJsonPrimitive()?value.getAsJsonPrimitive():null;
        switch(type){
            case "boolean" -> {if(p==null || !p.isBoolean())Prepare.fail(key,"expected boolean");}
            case "enum" -> {
                if(!spec.getAsJsonArray("options").contains(value))Prepare.fail(key,"choose "+spec.get("options"));
            }
            case "integer","decimal" -> {
                if(p==null || !p.isNumber())Prepare.fail(key,"expected "+type);
                var n=p.getAsBigDecimal();
                if(type.equals("integer") && n.stripTrailingZeros().scale()>0)Prepare.fail(key,"expected integer");
                var min=spec.get("min").getAsBigDecimal();
                var max=spec.get("max").getAsBigDecimal();
                if(n.compareTo(min)<0||n.compareTo(max)>0)Prepare.fail(key,"expected "+min+".."+max);
                if(spec.has("step") && n.subtract(min).remainder(spec.get("step").getAsBigDecimal()).signum()!=0)
                    Prepare.fail(key,"expected increments of "+spec.get("step")+" from "+min);
            }
            case "range","list" -> {
                if(value==null || !value.isJsonArray())Prepare.fail(key,"expected array");
                var list=value.getAsJsonArray();
                for(int i=0;i<list.size();i++)validate(key+"["+i+"]",spec.getAsJsonObject("items"),list.get(i));
                if(type.equals("range") && (list.size()!=2 || list.get(0).getAsBigDecimal().compareTo(list.get(1).getAsBigDecimal())>0))
                    Prepare.fail(key,"expected [minimum, maximum]");
            }
            case "object" -> {
                var fields=spec.getAsJsonObject("fields");
                if(value==null || !value.isJsonObject() || !fields.keySet().equals(value.getAsJsonObject().keySet()))
                    Prepare.fail(key,"expected fields: "+fields.keySet());
                for(String f:fields.keySet())validate(key+"."+f,fields.getAsJsonObject(f),value.getAsJsonObject().get(f));
            }
            default -> Prepare.fail(key,"unsupported schema type "+type);
        }
    }
}
