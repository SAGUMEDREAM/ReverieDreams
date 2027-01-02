package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.util.DirectionUtils;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.item.behavior.ItemBehavior;
import net.momirealms.craftengine.core.item.behavior.ItemBehaviors;
import net.momirealms.craftengine.core.util.Key;
import net.momirealms.craftengine.core.world.context.InteractEntityContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.random.RandomGenerator;
import net.momirealms.craftengine.core.world.World;

/** Route CE use events only after checking breakage and a possible bound-danmaku override. */
public final class SpecialWeaponsModule implements Listener {
    public static final String PAPILIO = Ids.MOD_ID + ":papilio_pattern_fan";
    static final String TRUMPET = Ids.MOD_ID + ":trumpet_gun";
    private final Map<Player, Integer> lastCast = new WeakHashMap<>();
    private static SpecialWeaponsModule instance;
    private static boolean registered;
    private final JsonObject domain;
    private final MagazineService magazines=new MagazineService();
    private final WeaponMaintenance maintenance = new WeaponMaintenance();
    private final GuardWeapons guard = new GuardWeapons();
    private final MagicBrooms brooms = new MagicBrooms();
    private final BroomAttack broomAttack = new BroomAttack();
    private final BaguaFurnaces bagua = new BaguaFurnaces();
    private final Manpozuchi mallet = new Manpozuchi();
    private final CursedDecoys decoys = new CursedDecoys();
    private final ThrownWeapons thrown = new ThrownWeapons();
    private final WeaponRepairBridge repairs=new WeaponRepairBridge();
    private final GunsService guns;
    private final RelicWeapons relics;
    private SpecialWeaponsModule(JavaPlugin plugin){try(var reader=new InputStreamReader(Objects.requireNonNull(plugin.getResource("migration/specialweapons-domain.json")),StandardCharsets.UTF_8)){domain=JsonParser.parseReader(reader).getAsJsonObject();}catch(IOException failure){throw new IllegalStateException(failure);}guns=new GunsService(plugin,magazines,domain);relics=new RelicWeapons(plugin);}
    public static void registerTypes(){if(registered)return;ItemBehaviors.register(Key.of(Ids.MOD_ID + ":special_weapon"),(pack,path,id,section)->new Behavior());registered=true;}
    public static void enable(JavaPlugin plugin) {
        if (instance != null) return;
        instance = new SpecialWeaponsModule(plugin);
        var manager = Bukkit.getPluginManager();
        manager.registerEvents(instance, plugin);
        manager.registerEvents(instance.repairs, plugin);
        manager.registerEvents(instance.maintenance, plugin);
        manager.registerEvents(instance.guard, plugin);
        manager.registerEvents(instance.thrown, plugin);
        manager.registerEvents(instance.mallet, plugin);
        manager.registerEvents(instance.decoys, plugin);
        manager.registerEvents(instance.bagua, plugin);
        instance.thrown.restore();
        instance.bagua.restore();
        manager.registerEvents(instance.broomAttack, plugin);
        manager.registerEvents(instance.brooms, plugin);
        instance.brooms.restore();
        instance.guns.enable();
    }

    public static void disable() {
        if (instance == null) return;
        HandlerList.unregisterAll(instance);
        instance.relics.disable();
        HandlerList.unregisterAll(instance.guard);
        HandlerList.unregisterAll(instance.thrown);
        instance.thrown.disable();
        HandlerList.unregisterAll(instance.bagua);
        instance.bagua.disable();
        HandlerList.unregisterAll(instance.broomAttack);
        HandlerList.unregisterAll(instance.brooms);
        instance.brooms.disable();
        HandlerList.unregisterAll(instance.mallet);
        HandlerList.unregisterAll(instance.decoys);
        instance.decoys.disable();
        instance.guns.disable();
        HandlerList.unregisterAll(instance.repairs);
        HandlerList.unregisterAll(instance.maintenance);
        instance = null;
    }
    public static SpecialWeaponsModule service(){if(instance==null)throw new IllegalStateException("Special weapons not enabled");return instance;}
    public JsonObject domain(){return domain.deepCopy();}
    public MagazineService magazines(){return magazines;}
    public GunsService guns(){return guns;}
    /** Melee procs for scripted attacks that do not produce a native ENTITY_ATTACK event. */
    public void weaponStrike(LivingEntity attacker, LivingEntity target, RandomGenerator random) {
        thread();
        guard.strike(attacker, target, random);
    }
    public WeaponRepairBridge repairs(){return repairs;}
    public ItemStack create(String id) {
        thread();
        if (!id.contains(":")) id = Ids.MOD_ID + ":" + id;
        if (!PAPILIO.equals(id) && !RelicWeapons.handles(id) && !GuardWeapons.handles(id) && !ThrownWeapons.handles(id)
                && !MagicBrooms.handles(id)
                && !BaguaFurnaces.ID.equals(id) && !Manpozuchi.ID.equals(id) && !CursedDecoys.ID.equals(id) && !CursedDecoys.DISPLAY.equals(id)
                && !domain.getAsJsonObject("implemented").has(id)) return null;
        var definition = CraftEngineItems.byId(id);
        if (definition == null) return null;
        var item = definition.buildBukkitItem();
        if (LunarWeaponType.weapon(item) != null) item = guns.prepare(item);
        var magazine = LunarWeaponType.magazine(item);
        if (magazine != null) magazines.setRounds(item, magazine.capacity());
        magazines.refreshTooltip(item);
        return item;
    }
    /** Both weapons have a single Paper entry point, including the air packet after a block click. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void cast(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.getHand() == null || !event.hasItem()
                || event.useItemInHand() == Event.Result.DENY) return;
        String type = id(event.getItem());
        if (!PAPILIO.equals(type) && !TRUMPET.equals(type)) return;
        var player = event.getPlayer();
        var block = event.getClickedBlock();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()
                && event.useInteractedBlock() != Event.Result.DENY) return;
        event.setCancelled(true);
        int now = Bukkit.getCurrentTick();
        if (lastCast.getOrDefault(player, -1) == now || !event.getItem().equals(player.getInventory().getItem(event.getHand()))) return;
        var result = use(player, event.getHand());
        if (result.status() == GunsService.Status.CAST) lastCast.put(player, now);
    }

    private static GunsService.UseResult papilio(Player player, ItemStack item) {
        int fired = DanmakuModule.service().butterflies(player);
        if (fired == 0) return new GunsService.UseResult(GunsService.Status.REFUSED, 0, true);
        player.setCooldown(item, 60);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .8f, 1.35f);
        return new GunsService.UseResult(GunsService.Status.CAST, fired, false);
    }

    public GunsService.UseResult use(Player player,EquipmentSlot hand){return use(player,hand,null);}
    public GunsService.UseResult use(Player player,EquipmentSlot hand,LivingEntity target){thread();var item=player.getInventory().getItem(hand);String id=id(item);
        if (WeaponMaintenance.disabled(item)) return new GunsService.UseResult(GunsService.Status.REFUSED,0,true);
        boolean volley = PAPILIO.equals(id) || TRUMPET.equals(id);
        if (volley && (hand != EquipmentSlot.HAND && hand != EquipmentSlot.OFF_HAND
                || player.isDead() || !player.isOnline() || player.getGameMode() == GameMode.SPECTATOR
                || item.getAmount() != 1 || player.hasActiveItem()))
            return new GunsService.UseResult(GunsService.Status.REFUSED, 0, true);
        var forced = target == null ? BoundDanmaku.forcedCast(player, hand) : null;
        if (forced != null) {
            boolean fired = forced.status() == DanmakuService.FireStatus.FIRED;
            return new GunsService.UseResult(fired ? GunsService.Status.CAST : GunsService.Status.REFUSED,
                    forced.bullets().size(), !fired);
        }
        if (volley) {
            if (player.hasCooldown(item)) return new GunsService.UseResult(GunsService.Status.COOLDOWN, 0, true);
            return PAPILIO.equals(id) ? papilio(player, item) : guns.trumpet(player, hand);
        }
        if (BaguaFurnaces.ID.equals(id)) return bagua.use(player, hand);
        if (Manpozuchi.ID.equals(id)) return Manpozuchi.use(player, hand, target);
        if (ThrownWeapons.handles(id)) return thrown.begin(player, hand);
        if (RelicWeapons.handles(id)) return relics.use(player, hand, id);
        if (WindBlessing.CANE.equals(id)) return WindBlessing.begin(player, hand);
        if (GuardWeapons.PARASOL.equals(id)) return guard.open(player, hand);
        LunarWeaponType lunar=LunarWeaponType.weapon(item);
        if(lunar!=null)return guns.useLunar(player,hand,lunar,target!=null);
        if(!domain.getAsJsonObject("implemented").has(id)||LunarWeaponType.magazine(id)!=null)return new GunsService.UseResult(GunsService.Status.PASS,0,false);if(player.hasCooldown(item))return new GunsService.UseResult(GunsService.Status.COOLDOWN,0,true);
        if(id.endsWith(":sunflower")){long before=guns.launchedCount();guns.sunflower(player,target);player.setCooldown(item,50);WeaponMaintenance.hurt(player,hand,1);return new GunsService.UseResult(GunsService.Status.CAST,(int)(guns.launchedCount()-before),false);}
        return new GunsService.UseResult(GunsService.Status.PASS,0,false);
    }
    public static boolean hasNativeBlockUse(ItemStack item) {
        return MagicBrooms.ID.equals(id(item));
    }

    public static boolean hasNativeCast(ItemStack item) {
        String id = id(item);
        return BaguaFurnaces.ID.equals(id) || ThrownWeapons.handles(id) || RelicWeapons.handles(id) || WindBlessing.CANE.equals(id) || GuardWeapons.PARASOL.equals(id) || LunarWeaponType.weapon(item) != null ||
                id.equals(Ids.MOD_ID + ":sunflower") || TRUMPET.equals(id) || PAPILIO.equals(id);
    }
    public static String id(ItemStack item){if(item==null||item.isEmpty())return "minecraft:air";var custom=CraftEngineItems.getCustomItemId(item);return custom==null?item.getType().getKey().asString():custom.asString();}
    static void thread(){if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Weapons require the Paper main thread");}
    private static EquipmentSlot slot(InteractionHand hand){return hand==InteractionHand.MAIN_HAND?EquipmentSlot.HAND:EquipmentSlot.OFF_HAND;}
    private static InteractionResult adapt(GunsService.UseResult result){if(result.sourceReturnsFail())return InteractionResult.FAIL;return result.status()==GunsService.Status.PASS?InteractionResult.PASS:InteractionResult.SUCCESS_AND_CANCEL;}
    private static final class Behavior extends ItemBehavior{
        @Override public InteractionResult use(World world,net.momirealms.craftengine.core.entity.player.Player player,InteractionHand hand){return instance==null||player==null?InteractionResult.PASS:adapt(instance.use((Player)player.platformPlayer(),slot(hand)));}
        @Override public InteractionResult useOnBlock(UseOnContext context) {
            if (instance == null || context.getPlayer() == null) return InteractionResult.PASS;
            var player = (Player) context.getPlayer().platformPlayer();
            var hand = slot(context.getHand());
            var held = player.getInventory().getItem(hand);
            var type = id(held);
            if (CursedDecoys.ID.equals(type) || MagicBrooms.ID.equals(type)) {
                var pos = context.getClickedPos();
                var clicked = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z());
                if (MagicBrooms.ID.equals(type)) {
                    if (player.isSneaking() && BoundDanmaku.has(held)) return adapt(instance.use(player, hand));
                    return instance.brooms.place(player, hand, clicked, DirectionUtils.toBlockFace(context.getClickedFace()));
                }
                return instance.decoys.place(player, hand, clicked);
            }
            return adapt(instance.use(player, hand));
        }

        @Override public InteractionResult useOnEntity(InteractEntityContext context) {
            if (instance == null || context.getPlayer() == null || context.getTarget() == null
                    || !(context.getTarget().platformEntity() instanceof LivingEntity target)) return InteractionResult.PASS;
            var player = (Player) context.getPlayer().platformPlayer();
            var hand = slot(context.getHand());
            ItemStack held = player.getInventory().getItem(hand);
            String type = id(held);
            if (LunarWeaponType.weapon(held) == null && !type.equals(Ids.MOD_ID + ":sunflower")
                    && !Manpozuchi.ID.equals(type)) return InteractionResult.PASS;
            return adapt(instance.use(player, hand, target));
        }
    }
}
