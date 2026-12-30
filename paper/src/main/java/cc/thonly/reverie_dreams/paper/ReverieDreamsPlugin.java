package cc.thonly.reverie_dreams.paper;

import cc.thonly.reverie_dreams.paper.registry.InitHolder;
import cc.thonly.reverie_dreams.paper.production.ProductionModule;
import cc.thonly.reverie_dreams.paper.workshop.WorkshopModule;
import cc.thonly.reverie_dreams.paper.food.FoodConsumptionModule;
import cc.thonly.reverie_dreams.paper.item.prop.BadAppleItemBehaviour;
import cc.thonly.reverie_dreams.paper.npc.NPCModule;
import cc.thonly.reverie_dreams.paper.command.TouhouCommands;
import cc.thonly.reverie_dreams.paper.kitchen.KitchenModule;
import cc.thonly.reverie_dreams.paper.plate.PlateModule;
import cc.thonly.reverie_dreams.paper.altar.AltarModule;
import cc.thonly.reverie_dreams.paper.equipment.EquipmentModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.paper.tools.ToolsModule;
import cc.thonly.reverie_dreams.paper.farming.FarmingModule;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingModule;
import cc.thonly.reverie_dreams.paper.specialitems.SpecialItemsModule;
import cc.thonly.reverie_dreams.paper.storage.StorageSpecialModule;
import cc.thonly.reverie_dreams.paper.specialitems2.SpecialItemsExpansion;
import cc.thonly.reverie_dreams.paper.plants.PlantsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import org.bukkit.plugin.java.JavaPlugin;
import cc.thonly.reverie_dreams.paper.worldbridge.CraftEngineWorldBridge;
import cc.thonly.reverie_dreams.paper.wardrobe.WardrobeModule;
import cc.thonly.reverie_dreams.paper.ofuda.OfudaModule;
import cc.thonly.reverie_dreams.paper.photography.PhotographyModule;
import org.bukkit.scheduler.BukkitTask;

@SuppressWarnings("LombokGetterMayBeUsed")
public final class ReverieDreamsPlugin extends JavaPlugin {
    private static ReverieDreamsPlugin INSTANCE;
    private DefaultEventBusImpl bus;
    private FoodConsumptionModule food;
    private final BadAppleItemBehaviour badApple = new BadAppleItemBehaviour();
    private final NPCModule npc = new NPCModule();
    private final TouhouCommands commands = new TouhouCommands();
    private final EquipmentModule equipment = new EquipmentModule();
    private final ToolsModule tools = new ToolsModule();
    private final WardrobeModule wardrobe = new WardrobeModule();
    private BukkitTask worldBindings;

    public ReverieDreamsPlugin() {
        INSTANCE = this;
    }

    @Override
    public void onLoad() {
        // Paper loads plugins before enabling them. Register factories before
        // CraftEngine 26.8.2 parses resource configurations during enable.
        InitHolder.initialize();
        ProductionModule.registerTypes();
        WorkshopModule.registerTypes();
        KitchenModule.registerTypes();
        PlateModule.registerTypes();
        AltarModule.registerTypes();
        OfudaModule.registerTypes();
        DanmakuModule.registerTypes();
        DanmakuCraftingModule.registerTypes();
        FarmingModule.registerTypes();
        SpecialItemsModule.registerTypes();
        StorageSpecialModule.registerTypes();
        SpecialItemsExpansion.registerTypes();
        PlantsModule.registerTypes();
        SpecialWeaponsModule.registerTypes();
        if (getServer().getPluginManager().getPlugin("ReverieDreamsWorld") != null) {
            CraftEngineWorldBridge.registerResolver();
        }
    }

    @Override
    public void onEnable() {
        this.bus = new DefaultEventBusImpl(this);
        this.bus.start();
        ProductionModule.enable(this);
        WorkshopModule.enable(this);
        KitchenModule.enable(this);
        PlateModule.enable(this);
        food = new FoodConsumptionModule(this);
        food.enable();
        badApple.enable(this);
        npc.enable(this);
        OfudaModule.enable(this);
        SpecialItemsModule.enable(this);
        StorageSpecialModule.enable(this);
        getSLF4JLogger().info("Loaded {} STG patterns, including {} collectible Touhou cards",
                PatternLibrary.builtins().size(), PatternLibrary.cards().size());
        DanmakuModule.enable(this);
        PhotographyModule.enable(this);
        DanmakuCraftingModule.enable(this);
        SpecialItemsExpansion.enable(this);
        SpecialWeaponsModule.enable(this);
        FarmingModule.enable(this);
        PlantsModule.enable(this);
        equipment.enable(this);
        wardrobe.enable(this);
        tools.enable(this);
        AltarModule.enable(this, npc.interaction()::createRoleCard);
        commands.enable(this);
        if (getServer().getPluginManager().isPluginEnabled("ReverieDreamsWorld")) {
            worldBindings = CraftEngineWorldBridge.connect(this);
        }
    }

    @Override
    public void onDisable() {
        if (worldBindings != null) { worldBindings.cancel(); worldBindings = null; }
        commands.disable();
        badApple.disable();
        AltarModule.disable();
        OfudaModule.disable();
        wardrobe.disable();
        SpecialItemsExpansion.disable();
        SpecialWeaponsModule.disable();
        PlantsModule.disable();
        FarmingModule.disable();
        DanmakuCraftingModule.disable();
        PhotographyModule.disable();
        DanmakuModule.disable();
        equipment.disable();
        tools.disable();
        SpecialItemsModule.disable();
        StorageSpecialModule.disable();
        PlateModule.disable();
        KitchenModule.disable();
        npc.disable();
        if (food != null) {
            food.disable();
            food = null;
        }
        WorkshopModule.disable();
        ProductionModule.disable();
        if (this.bus != null) {
            this.bus.stop();
            this.bus = null;
        }
        INSTANCE = null;
    }

    public DefaultEventBusImpl getBus() {
        return this.bus;
    }

    public BadAppleItemBehaviour getBadApple() { return badApple; }
    public FoodConsumptionModule getFood() { return food; }
    public NPCModule getNPC() { return npc; }
    public EquipmentModule getEquipment() { return equipment; }
    public WardrobeModule getWardrobe() { return wardrobe; }
    public ToolsModule getTools() { return tools; }

    public static ReverieDreamsPlugin getMod() {
        return INSTANCE;
    }

}
