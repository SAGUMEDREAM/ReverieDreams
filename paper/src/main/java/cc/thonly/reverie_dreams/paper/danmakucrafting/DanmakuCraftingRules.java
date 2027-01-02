package cc.thonly.reverie_dreams.paper.danmakucrafting;

import cc.thonly.reverie_dreams.paper.util.Ids;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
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
import java.util.Locale;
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
    private static final NamespacedKey INSTALLED = DanmakuRules.INSTALLED;
    public record Plan(String recipeId, ItemStack output, int[] costs, int levels, List<ItemStack> returns) {
        public Plan(String recipeId, ItemStack output, int[] costs) { this(recipeId, output, costs, 0, List.of()); }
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
    public List<String> templates() { return PlayerTrajectoryType.IDS; }

    public static String id(ItemStack item) {
        if (empty(item)) return "minecraft:air";
        var id = CraftEngineItems.getCustomItemId(item);
        return id == null ? item.getType().getKey().asString() : id.asString();
    }
    public static ItemStack create(String id){var definition=CraftEngineItems.byId(id);return definition==null?null:definition.buildBukkitItem();}
    public ItemStack createCreator(String type){

        String outputId=type.contains(":")?type:Ids.MOD_ID + ":danmaku/"+type;
        JsonObject row=shapes.stream().filter(s->s.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape").get("id").getAsString().equals(outputId)).findFirst().orElse(null);
        if(row==null)return null;
        ItemStack result=create(BLUEPRINT);if(result==null)return null;
        JsonObject component=row.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("reverie_dreams:shape");
        // Use a consistent field order for ItemStack.isSimilar.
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
    public ItemStack createTemplate(String name) {
        var type = PlayerTrajectoryType.fromId(name.contains(":") ? name : Ids.MOD_ID + ":" + name);
        if (type == null) return null;
        var properties = new JsonObject();
        properties.addProperty("acceleration", 0f);
        properties.addProperty("count", 1);
        properties.addProperty("damage", 2f);
        properties.addProperty("infinite", false);
        properties.addProperty("scale", 1f);
        properties.addProperty("speed", .5f);
        properties.addProperty("speed_version", 1);
        properties.addProperty("templateId", type.id());
        properties.addProperty("tile", false);
        return template(properties, new JsonObject());
    }

    /** Apply both source components to a real CE stack, including the empty config marker. */
    public static ItemStack template(JsonObject properties, JsonObject config) {
        if (properties == null || config == null || !properties.has("templateId")) return null;
        var type = PlayerTrajectoryType.fromId(properties.get("templateId").getAsString());
        if (type == null) return null;
        ItemStack result = create(TRAJECTORY_TEMPLATE);
        if (result == null) return null;
        result.editPersistentDataContainer(data -> {
            data.set(DanmakuRules.PROPERTIES, PersistentDataType.STRING, properties.toString());
            data.set(DanmakuRules.TRAJECTORY, PersistentDataType.STRING, config.toString());
        });
        result.setData(DataComponentTypes.ITEM_NAME, Component.translatable(type.translationKey()).decoration(TextDecoration.ITALIC, false));
        return result;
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
        var expected = createCreator(shape);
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
    public Plan strengthen(ItemStack[] input) {
        if (input.length != 2 || empty(input[0]) || input[0].getAmount() != 1 || empty(input[1])) return null;
        ItemStack ammo = input[0], material = input[1];
        var rules = DanmakuModule.service().rules();
        var type = rules.type(ammo);
        if (type == null) return weapon(ammo, material, rules);
        if (BoundDanmaku.has(ammo)) return null;
        var base = rules.defaults(type);
        var current = rules.properties(ammo);
        var ranks = rules.upgrades(ammo);
        var config = rules.trajectory(ammo);
        String off = id(material);
        int damage = ammo.getDataOrDefault(DataComponentTypes.DAMAGE, 0);
        if (off.equals(Ids.MOD_ID + ":power") || off.equals(Ids.MOD_ID + ":power_block")) {
            int max = ammo.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
            if (current.infinite() || damage <= 0 || max <= 0) return null;
            boolean full = off.equals(Ids.MOD_ID + ":power_block");
            var result = ammo.clone();
            result.setData(DataComponentTypes.DAMAGE, full ? 0 : Math.max(0, damage - (int) Math.ceil(max * .15)));
            return maintenance(full ? "refill_full" : "refill", result, full ? 2 : 1, List.of());
        }
        if (off.equals(Ids.MOD_ID + ":danmaku_core")) {
            var reset = current.withDamage(base.damage()).withCount(base.count()).withSpeed(base.speed(), base.speedVersion());
            if (ranks.total() == 0 && reset.equals(current) && damage == 0) return null;
            var refunds = new ArrayList<ItemStack>();
            for (var cost : ranks.refunds()) {
                var refund = create(cost.id());
                if (refund == null) return null;
                refunds.add(refund.asQuantity(cost.amount()));
            }
            var result = reconfigure(ammo, reset, config);
            rules.setUpgrades(result, DanmakuUpgrades.NONE);
            result.setData(DataComponentTypes.DAMAGE, 0);
            return maintenance("reset", result, 1, List.copyOf(refunds));
        }
        if (off.equals("minecraft:milk_bucket") || off.equals(TRAJECTORY_TEMPLATE)) {
            var previous = installed(ammo, current, base);
            if (off.equals("minecraft:milk_bucket")) {
                if (previous == null) return null;
                var result = rules.configure(ammo, current.withTemplate(base.templateId()), DanmakuMath.Config.EMPTY);
                result.editPersistentDataContainer(data -> {
                    data.remove(DanmakuRules.TRAJECTORY);
                    data.remove(INSTALLED);
                });
                return maintenance("clear_template", result, 1, List.of(previous, new ItemStack(Material.BUCKET)));
            }
            String next = templateId(material);
            if (next == null) return null;
            var settings = rules.trajectory(material);
            boolean hasConfig = material.getPersistentDataContainer().has(DanmakuRules.TRAJECTORY, PersistentDataType.STRING);
            if (next.equals(current.templateId()) && config.equals(settings)
                    && hasConfig == ammo.getPersistentDataContainer().has(DanmakuRules.TRAJECTORY, PersistentDataType.STRING)) return null;
            var result = rules.configure(ammo, current.withTemplate(next), settings);
            byte[] encoded = material.asOne().serializeAsBytes();
            result.editPersistentDataContainer(data -> {
                if (!hasConfig) data.remove(DanmakuRules.TRAJECTORY);
                data.set(INSTALLED, PersistentDataType.BYTE_ARRAY, encoded);
            });
            return maintenance("template", result, 1, previous == null ? List.of() : List.of(previous));
        }
        // Do not convert hand-edited parameters into refundable ranks.
        if (ranks.total() == 0 && (current.damage() != base.damage() || current.count() != base.count()
                || current.actualSpeed() != base.actualSpeed())) return null;
        var upgrade = ranks.upgrade(off, material.getAmount());
        if (upgrade == null) return null;
        var next = upgrade.result();
        var properties = current.withDamage(next.damage(base.damage())).withCount(1 + next.split())
                .withSpeed(next.actualSpeed(base.actualSpeed()), 1);
        var result = reconfigure(ammo, properties, config);
        rules.setUpgrades(result, next);
        return new Plan(Ids.MOD_ID + ":strengthen/" + upgrade.stat().name().toLowerCase(Locale.ROOT),
                result, new int[]{1, upgrade.material().amount()}, upgrade.levels(), List.of());
    }

    private Plan weapon(ItemStack host, ItemStack material, DanmakuRules rules) {
        boolean hasBinding = BoundDanmaku.has(host);
        String other = id(material);
        if (hasBinding) {
            var ammo = BoundDanmaku.read(host, rules);
            if (ammo == null) return null;
            if (other.equals("minecraft:shears")) {
                int max = material.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
                if (max <= 0 || material.getDataOrDefault(DataComponentTypes.DAMAGE, 0) >= max) return null;
                return new Plan(Ids.MOD_ID + ":strengthen/unbind", BoundDanmaku.with(host, null, rules),
                        new int[]{1, 0}, 2, List.of(ammo));
            }
            // Even on a full magazine, Power must not fall through to repair a bound weapon.
            if (other.equals(Ids.MOD_ID + ":power") || other.equals(Ids.MOD_ID + ":power_block")) {
                var refill = strengthen(new ItemStack[]{ammo, material});
                if (refill == null) return null;
                return new Plan(refill.recipeId(), BoundDanmaku.with(host, refill.output(), rules),
                        refill.costs(), refill.levels(), List.of());
            }
        }
        if (WeaponMaintenance.materials(host, hasBinding).contains(other)) {
            int max = host.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
            int damage = host.getDataOrDefault(DataComponentTypes.DAMAGE, 0);
            if (max <= 0 || damage <= 0) return null;
            var repaired = host.clone();
            repaired.setData(DataComponentTypes.DAMAGE, Math.max(0, damage - (int) Math.ceil(max * .25)));
            return maintenance("repair", repaired, 1, List.of());
        }
        if (!BoundDanmaku.canBind(host, material, rules)) return null;
        return maintenance("bind", BoundDanmaku.with(host, material, rules), 2, List.of());
    }

    private static Plan maintenance(String operation, ItemStack result, int levels, List<ItemStack> returns) {
        return new Plan(Ids.MOD_ID + ":strengthen/" + operation, result, new int[]{1, 1}, levels, returns);
    }

    private static ItemStack reconfigure(ItemStack item, DanmakuRules.Properties properties, DanmakuMath.Config config) {
        var result = DanmakuModule.service().rules().configure(item, properties, config);
        if (!item.getPersistentDataContainer().has(DanmakuRules.TRAJECTORY))
            result.editPersistentDataContainer(data -> data.remove(DanmakuRules.TRAJECTORY));
        return result;
    }

    public static String templateId(ItemStack item) {
        if (!id(item).equals(TRAJECTORY_TEMPLATE)) return null;
        String raw = item.getPersistentDataContainer().get(DanmakuRules.PROPERTIES, PersistentDataType.STRING);
        if (raw == null) return null;
        var value = JsonParser.parseString(raw).getAsJsonObject();
        if (!value.has("templateId")) return null;
        String id = value.get("templateId").getAsString();
        return PlayerTrajectoryType.fromId(id) == null ? null : id;
    }

    private ItemStack installed(ItemStack ammo, DanmakuRules.Properties current, DanmakuRules.Properties base) {
        var data = ammo.getPersistentDataContainer();
        byte[] bytes = data.get(INSTALLED, PersistentDataType.BYTE_ARRAY);
        if (bytes != null) {
            var item = ItemStack.deserializeBytes(bytes);
            if (!current.templateId().equals(templateId(item))) throw new IllegalArgumentException("Mismatched installed template");
            return item.asOne();
        }
        if (current.templateId().equals(base.templateId()) && !data.has(DanmakuRules.TRAJECTORY)) return null;
        var item = createTemplate(current.templateId());
        if (item == null) return null;
        String config = data.get(DanmakuRules.TRAJECTORY, PersistentDataType.STRING);
        item.editPersistentDataContainer(pdc -> {
            if (config == null) pdc.remove(DanmakuRules.TRAJECTORY);
            else pdc.set(DanmakuRules.TRAJECTORY, PersistentDataType.STRING, config);
        });
        return item;
    }
    public RepairPreview previewRepair(ItemStack item,ItemStack ingredient){
        if(empty(item)||empty(ingredient)||!id(ingredient).equals(Ids.MOD_ID + ":power")||DanmakuModule.service().rules().type(item)==null)return null;
        int max=item.getDataOrDefault(DataComponentTypes.MAX_DAMAGE,0),damage=item.getDataOrDefault(DataComponentTypes.DAMAGE,0),each=max/4;
        if(damage<=0||each<=0)return null;int used=Math.min(ingredient.getAmount(),(damage+each-1)/each),repaired=Math.min(damage,used*each);
        ItemStack result=item.clone();result.setData(DataComponentTypes.DAMAGE,damage-repaired);return new RepairPreview(result,used,repaired);
    }
    static boolean empty(ItemStack item){return item==null||item.isEmpty();}
}
