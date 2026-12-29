package cc.thonly.reverie_dreams.paper.danmakucrafting;

import cc.thonly.reverie_dreams.paper.util.Ids;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.key.Key;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;

/** Raw source rows and source component adapters. All result building completes before any slot debit. */
@SuppressWarnings("UnstableApiUsage")
public final class DanmakuCraftingRules {
    public static final String BLUEPRINT = Ids.MOD_ID + ":danmaku_shape_blueprint";
    public static final String TRAJECTORY_TEMPLATE = Ids.MOD_ID + ":danmaku_trajectory_template";
    public static final NamespacedKey SHAPE=new NamespacedKey("reverie_dreams","shape");
    public record Plan(String recipeId, ItemStack output, int[] costs, int levels, ItemStack remainder) {
        public Plan(String recipeId, ItemStack output, int[] costs) { this(recipeId, output, costs, 0, null); }
        public boolean canAfford(int available, boolean creative) { return creative || available >= levels; }
    }
    private record TableKey(String shape, String dye) {}
    private final Map<TableKey, JsonObject> byShapeAndDye = new HashMap<>();
    public record RepairPreview(ItemStack result,int materialCount,int durabilityRestored) {}
    private final JsonObject domain;
    private final List<JsonObject> recipes, shapes;
    DanmakuCraftingRules() {
        try(var reader=new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/migration/danmakucrafting-domain.json")),StandardCharsets.UTF_8)) {
            domain=JsonParser.parseReader(reader).getAsJsonObject();
            if(domain.get("schemaVersion").getAsInt()!=2)throw new IllegalArgumentException("Unsupported danmaku crafting domain");
            recipes = sourceRows("danmaku_recipe", domain.getAsJsonArray("tableRecipeIds"));
            shapes = sourceRows("danmaku_shape_draw_recipe", domain.getAsJsonArray("shapeRecipeIds"));
            for (var recipe : recipes) {
                var shape = recipe.getAsJsonObject("material").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape");
                var key = new TableKey(shape.get("id").getAsString(), recipe.getAsJsonObject("dye").get("id").getAsString());
                if (byShapeAndDye.putIfAbsent(key, recipe) != null) throw new IllegalArgumentException("Ambiguous recipe " + key);
            }
        } catch(IOException failure) {throw new IllegalStateException("Cannot read danmaku crafting recipes",failure);}
    }
    private static List<JsonObject> sourceRows(String folder, JsonArray ids) throws IOException {
        var rows = new ArrayList<JsonObject>(ids.size());
        var seen = new HashSet<String>();
        for (var id : ids) {
            var key = NamespacedKey.fromString(id.getAsString());
            if (key == null || !Ids.MOD_ID.equals(key.getNamespace()) || key.getKey().contains("..") || !seen.add(key.asString())) {
                throw new IllegalArgumentException("Invalid or duplicate " + folder + " ID " + id);
            }
            String path = "/migration/data/" + key.getNamespace() + "/" + folder + "/" + key.getKey() + ".json";
            try (var reader = new InputStreamReader(Objects.requireNonNull(
                    DanmakuCraftingRules.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
                var row = JsonParser.parseReader(reader).getAsJsonObject();
                row.addProperty("id", key.asString());
                rows.add(row);
            }
        }
        return List.copyOf(rows);
    }
    public List<JsonObject> tableRecipes(){return recipes.stream().map(JsonObject::deepCopy).toList();}
    public List<JsonObject> shapeRecipes(){return shapes.stream().map(JsonObject::deepCopy).toList();}
    public List<String> templates(){return domain.getAsJsonObject("templateConfigs").keySet().stream().toList();}
    private static String storedId(ItemStack item) {
        if (empty(item)) return "minecraft:air";
        var id = CraftEngineItems.getCustomItemId(item);
        return id == null ? item.getType().getKey().asString() : id.asString();
    }
    public static String canonicalId(String id) {
        return switch (id) {
            case Ids.MOD_ID + ":danmaku_recipe_creator" -> BLUEPRINT;
            case Ids.MOD_ID + ":spell_card_template" -> TRAJECTORY_TEMPLATE;
            default -> id;
        };
    }
    public static String id(ItemStack item) { return canonicalId(storedId(item)); }
    public static ItemStack create(String id){var definition=CraftEngineItems.byId(id);return definition==null?null:definition.buildBukkitItem();}
    public ItemStack createCreator(String type){
        return createCreator(type, BLUEPRINT);
    }
    private ItemStack createCreator(String type, String itemId) {
        String outputId=type.contains(":")?type:Ids.MOD_ID + ":danmaku/"+type;
        JsonObject row=shapes.stream().filter(s->s.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape").get("id").getAsString().equals(outputId)).findFirst().orElse(null);
        if(row==null)return null;
        ItemStack result=create(itemId);if(result==null)return null;
        JsonObject component=row.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape");
        // Shape PDC is a string. Preserve the exact field order of pre-migration stacks for isSimilar.
        var stored = new JsonObject();
        stored.add("id", component.get("id"));
        stored.add("count", component.get("count"));
        result.editMeta(meta->meta.getPersistentDataContainer().set(SHAPE,PersistentDataType.STRING,stored.toString()));
        result.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE,true);return result;
    }
    public boolean[][] shapeFor(String type){
        String outputId=type.contains(":")?type:Ids.MOD_ID + ":danmaku/"+type;
        for(var row:shapes)if(row.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape").get("id").getAsString().equals(outputId))return matrix(row.getAsJsonArray("shape"));
        return null;
    }
    public boolean[][] shapeFor(ItemStack creator){
        try{String raw=creator.getPersistentDataContainer().get(SHAPE,PersistentDataType.STRING);return raw==null?null:shapeFor(JsonParser.parseString(raw).getAsJsonObject().get("id").getAsString());}
        catch(RuntimeException malformed){return null;}
    }
    public ItemStack draw(ItemStack creator,boolean[][] matrix){
        if(!id(creator).equals(BLUEPRINT)||matrix==null)return null;
        for(var row:shapes)if(Arrays.deepEquals(matrix,matrix(row.getAsJsonArray("shape")))){
            String type=row.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape").get("id").getAsString();
            ItemStack result=createCreator(type);if(result==null)return null;result.setAmount(creator.getAmount());return result;
        }
        return null;
    }
    private static boolean[][] matrix(JsonArray rows){boolean[][] result=new boolean[rows.size()][];for(int y=0;y<rows.size();y++){var row=rows.get(y).getAsJsonArray();result[y]=new boolean[row.size()];for(int x=0;x<row.size();x++)result[y][x]=row.get(x).getAsBoolean();}return result;}
    public ItemStack createTemplate(String name){
        String key=name.contains(":")?name:Ids.MOD_ID + ":"+name;
        JsonObject config=domain.getAsJsonObject("templateConfigs").getAsJsonObject(key);if(config==null)return null;
        ItemStack result=create(TRAJECTORY_TEMPLATE);if(result==null)return null;
        JsonObject properties=new JsonObject();properties.addProperty("templateId",key);properties.addProperty("count",1);properties.addProperty("damage",2);
        properties.addProperty("damage_type","reverie_dreams:danmaku_generic");properties.addProperty("scale",1);properties.addProperty("speed",.5);
        properties.addProperty("acceleration",0);properties.addProperty("tile",false);properties.addProperty("infinite",false);properties.addProperty("speed_version",1);properties.addProperty("hitbox_scale",-1);
        result.editMeta(meta->{meta.getPersistentDataContainer().set(DanmakuRules.PROPERTIES,PersistentDataType.STRING,properties.toString());meta.getPersistentDataContainer().set(DanmakuRules.TRAJECTORY,PersistentDataType.STRING,config.toString());});return result;
    }
    public Plan table(ItemStack[] input) {
        if (input.length != 5 || !id(input[4]).equals(BLUEPRINT)) return null;
        String encoded = input[4].getPersistentDataContainer().get(SHAPE, PersistentDataType.STRING);
        if (encoded == null) return null;
        String shape;
        try { shape = JsonParser.parseString(encoded).getAsJsonObject().get("id").getAsString(); }
        catch (RuntimeException invalidShape) { return null; }
        String dye = id(input[0]);
        var recipe = byShapeAndDye.get(new TableKey(shape, dye));
        if (recipe == null) return null;
        String[] keys = {"dye","core","power","point","material"};
        int[] costs = new int[5];
        for (int i = 0; i < keys.length; i++) {
            var required = recipe.getAsJsonObject(keys[i]);
            costs[i] = required.get("count").getAsInt();
            if (empty(input[i]) || !id(input[i]).equals(required.get("id").getAsString())
                    || input[i].getAmount() < costs[i]) return null;
        }
        // Indexing selects a candidate only. Saved blueprint metadata must still match in full.
        var expected = createCreator(shape, storedId(input[4]));
        if (expected == null || !input[4].isSimilar(expected)) return null;
        var out = recipe.getAsJsonObject("output");
        String sourceId = out.get("id").getAsString();
        String type = sourceId.substring(sourceId.lastIndexOf('/') + 1);
        String colour = dye.substring(dye.indexOf(':') + 1, dye.length() - "_dye".length());
        String recipeId = recipe.get("id").getAsString();
        ItemStack result;
        try { result = DanmakuModule.service().rules().create(type, colour); }
        catch (IllegalArgumentException | IllegalStateException missing) { return new Plan(recipeId, null, costs); }
        result.setAmount(out.get("count").getAsInt());
        float seconds = out.getAsJsonObject("components").getAsJsonObject("minecraft:use_cooldown").get("seconds").getAsFloat();
        result.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(seconds)
                .cooldownGroup(Key.key("minecraft", UUID.randomUUID().toString())).build());
        return new Plan(recipeId, result, costs);
    }
    public Plan strengthen(ItemStack[] input){
        if(input.length!=2||empty(input[0])||input[0].getAmount()!=1||empty(input[1]))return null;
        var rules=DanmakuModule.service().rules();if(rules.type(input[0])==null)return null;
        var original=rules.properties(input[0]);var properties=original;var config=rules.trajectory(input[0]);String off=id(input[1]),operation;
        boolean clearConfig = false;
        ItemStack remainder = null;
        if (off.equals(Ids.MOD_ID + ":power") || off.equals(Ids.MOD_ID + ":power_block")) {
            int max = input[0].getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
            int damage = input[0].getDataOrDefault(DataComponentTypes.DAMAGE, 0);
            if (original.infinite() || damage <= 0 || max <= 0) return null;
            boolean full = off.equals(Ids.MOD_ID + ":power_block");
            var result = input[0].clone();
            result.setData(DataComponentTypes.DAMAGE, full ? 0 : Math.max(0, damage - (int) Math.ceil(max * .15)));
            return new Plan(Ids.MOD_ID + ":strengthen/" + (full ? "refill_full" : "refill"),
                    result, new int[]{1,1}, full ? 2 : 1, null);
        } else if (off.equals(Ids.MOD_ID + ":danmaku_core")) {
            var base = rules.defaults(rules.type(input[0]));
            properties = original.withDamage(base.damage()).withCount(base.count()).withSpeed(base.speed(), base.speedVersion());
            if (properties.equals(original) && input[0].getDataOrDefault(DataComponentTypes.DAMAGE, 0) == 0) return null;
            operation = "reset";
        } else if (off.equals("minecraft:milk_bucket")) {
            String template = rules.defaults(rules.type(input[0])).templateId();
            if (input[1].getAmount() != 1 || original.templateId().equals(template)
                    && !input[0].getPersistentDataContainer().has(DanmakuRules.TRAJECTORY)) return null;
            properties = original.withTemplate(template);
            clearConfig = true;
            remainder = new ItemStack(Material.BUCKET);
            operation = "clear_template";
        } else if(off.equals(TRAJECTORY_TEMPLATE)){
            String encoded=input[1].getPersistentDataContainer().get(DanmakuRules.PROPERTIES,PersistentDataType.STRING);if(encoded==null)return null;
            JsonObject p=JsonParser.parseString(encoded).getAsJsonObject();String template=p.get("templateId").getAsString();
            if(!templates().contains(template))return new Plan("unsupported_template",null,new int[]{1,1});
            properties=original.withTemplate(template);String raw=input[1].getPersistentDataContainer().get(DanmakuRules.TRAJECTORY,PersistentDataType.STRING);
            config=raw==null?DanmakuMath.Config.EMPTY:rules.trajectory(input[1]);operation="template";
        }else if(off.equals(Ids.MOD_ID + ":speed_feather")){
            float speed=original.actualSpeed()+.25f;if(speed>2.5f)return null;properties=original.withSpeed(speed,1);operation="speed";
        }else if(off.equals("minecraft:slime_block")){
            int count=original.count()+1;if(count>=3)return null;properties=original.withCount(count);operation="count";
        }else if(off.equals("minecraft:iron_sword")){
            float damage=original.damage()+.25f;if(damage>=5.5f)return null;properties=original.withDamage(damage);operation="damage";
        }else return null;
        ItemStack result=rules.configure(input[0],properties,config);
        var configSource = off.equals(TRAJECTORY_TEMPLATE) ? input[1] : input[0];
        if (clearConfig || !configSource.getPersistentDataContainer().has(DanmakuRules.TRAJECTORY, PersistentDataType.STRING))
            result.editMeta(meta -> meta.getPersistentDataContainer().remove(DanmakuRules.TRAJECTORY));
        if (operation.equals("reset")) result.setData(DataComponentTypes.DAMAGE, 0);
        return new Plan(Ids.MOD_ID + ":strengthen/" + operation, result, new int[]{1,1}, operation.equals("count") ? 2 : 1, remainder);
    }
    public RepairPreview previewRepair(ItemStack item,ItemStack ingredient){
        if(empty(item)||empty(ingredient)||!id(ingredient).equals(Ids.MOD_ID + ":power")||DanmakuModule.service().rules().type(item)==null)return null;
        int max=item.getDataOrDefault(DataComponentTypes.MAX_DAMAGE,0),damage=item.getDataOrDefault(DataComponentTypes.DAMAGE,0),each=max/4;
        if(damage<=0||each<=0)return null;int used=Math.min(ingredient.getAmount(),(damage+each-1)/each),repaired=Math.min(damage,used*each);
        ItemStack result=item.clone();result.setData(DataComponentTypes.DAMAGE,damage-repaired);return new RepairPreview(result,used,repaired);
    }
    static boolean empty(ItemStack item){return item==null||item.isEmpty();}
}
