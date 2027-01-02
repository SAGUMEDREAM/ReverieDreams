package cc.thonly.reverie_dreams;

import cc.thonly.reverie_dreams.advancement.JourneyTravel;
import cc.thonly.reverie_dreams.api.item.callback.ItemEvent;
import cc.thonly.reverie_dreams.api.player.PlayerComponentManagerAccess;
import cc.thonly.reverie_dreams.api.player.Spirit;
import cc.thonly.reverie_dreams.api.registry.BookPageManager;
import cc.thonly.reverie_dreams.api.registry.RegistryProviderContext;
import cc.thonly.reverie_dreams.api.registry.entity.EntityDataSerializerProviders;
import cc.thonly.reverie_dreams.api.server.ServerEvents;
import cc.thonly.reverie_dreams.board.BoardGames;
import cc.thonly.reverie_dreams.client.renderer.RopewayLines;
import cc.thonly.reverie_dreams.client.CombatEffects;
import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import cc.thonly.reverie_dreams.client.SpellcardOverlay;
import cc.thonly.reverie_dreams.client.camera.ReporterCapture;
import cc.thonly.reverie_dreams.client.networking.ClientNetworkingHandlers;
import cc.thonly.reverie_dreams.command.CommandRegistry;
import cc.thonly.reverie_dreams.command.service.GensokyoPregenerateCommandService;
import cc.thonly.reverie_dreams.command.service.TeleportLandmarkCommandService;
import cc.thonly.reverie_dreams.compat.ysm.NPCModelSelection;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.component.tooltip.InitTooltips;
import cc.thonly.reverie_dreams.config.ConfigFiles;
import cc.thonly.reverie_dreams.creative_tab.RDCreativeTabs;
import cc.thonly.reverie_dreams.data.accessory.AccessoryCombat;
import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeTravel;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.script.DanmakuScriptManager;
import cc.thonly.reverie_dreams.data.danmaku.spellcard.KeyframeFunctions;
import cc.thonly.reverie_dreams.data.danmaku.spellcard.LegacySpellcardRuntime;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuDirector;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.data.npc.RoleType;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.event.CommonEventHandlers;
import cc.thonly.reverie_dreams.event.block.FumoBlockEventHandlers;
import cc.thonly.reverie_dreams.event.block.PlateBlockEventHandlers;
import cc.thonly.reverie_dreams.event.block.RakedGravelEventHandlers;
import cc.thonly.reverie_dreams.event.block.RecordPlayerEventHandlers;
import cc.thonly.reverie_dreams.event.block.WorkshopRackEventHandlers;
import cc.thonly.reverie_dreams.gui.RecipeTypeCategoryManager;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.debug.BattleStickItem;
import cc.thonly.reverie_dreams.item.weapon.Gungnir;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import cc.thonly.reverie_dreams.item.weapon.YoumuSwordCombat;
import cc.thonly.reverie_dreams.loot.RDLootModifies;
import cc.thonly.reverie_dreams.networking.ServerNetworkingHandlers;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing;
import cc.thonly.reverie_dreams.networking.payload.CustomRegistrySyncPacket;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.GungnirThrowPacket;
import cc.thonly.reverie_dreams.networking.payload.HelloPacket;
import cc.thonly.reverie_dreams.networking.payload.LunarAimFirePacket;
import cc.thonly.reverie_dreams.networking.payload.LunarReloadPosePacket;
import cc.thonly.reverie_dreams.networking.payload.LunarShotPosePacket;
import cc.thonly.reverie_dreams.networking.payload.PlayerComponentUpdatePacket;
import cc.thonly.reverie_dreams.networking.payload.PlayerJoinVersionPacket;
import cc.thonly.reverie_dreams.networking.payload.PlayerMidiNotePacket;
import cc.thonly.reverie_dreams.networking.payload.RecipeManagerSyncPacket;
import cc.thonly.reverie_dreams.networking.payload.ReporterPhotoPacket;
import cc.thonly.reverie_dreams.networking.payload.ScreenshotMapPacket;
import cc.thonly.reverie_dreams.networking.payload.SpellcardCuePacket;
import cc.thonly.reverie_dreams.networking.payload.SpiritSnapshot;
import cc.thonly.reverie_dreams.networking.payload.StartScreenshotPacket;
import cc.thonly.reverie_dreams.networking.payload.SyncEntityPacket;
import cc.thonly.reverie_dreams.networking.payload.TimeFieldPacket;
import cc.thonly.reverie_dreams.proxy.PlatformProxies;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.RecipeWorkbenchRegistry;
import cc.thonly.reverie_dreams.registry.BuiltInBiRegistryProviders;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.registry.ResourceReloadManager;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.DefaultBookPages;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.PlayerComponentRegistry;
import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import cc.thonly.reverie_dreams.registry.content.advancement.RDCriteriaTriggers;
import cc.thonly.reverie_dreams.registry.content.armor.RDArmorMaterials;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDCuisineBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDPlantBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoolBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlockStateTemplates;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.effect.RDPotions;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDAquaticItems;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDEntityHolderItems;
import cc.thonly.reverie_dreams.registry.content.item.RDGuiPlaceholderItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.sound.RDJukeboxSongs;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.registry.content.villager.RDPointOfInterestTypes;
import cc.thonly.reverie_dreams.registry.content.villager.RDVillagerProfessions;
import cc.thonly.reverie_dreams.registry.impl.RegistryProviderContextImpl;
import cc.thonly.reverie_dreams.server.BookPageManagerImpl;
import cc.thonly.reverie_dreams.server.CustomClickActionRegistry;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.server.GensokyoCompassNavigation;
import cc.thonly.reverie_dreams.server.ParticleTickerManager;
import cc.thonly.reverie_dreams.server.ServerEventHandlers;
import cc.thonly.reverie_dreams.server.component.ServerPlayerComponentManager;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.server.dialog.video.DialogFiles;
import cc.thonly.reverie_dreams.server.dialog.video.DialogPlayerManager;
import cc.thonly.reverie_dreams.server.input.ServerPlayerInputManagerAccess;
import cc.thonly.reverie_dreams.server.nota.Nota;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import cc.thonly.reverie_dreams.util.CardboardWarning;
import cc.thonly.reverie_dreams.util.PlatformContext;
import cc.thonly.reverie_dreams.util.item.ItemTagMigration;
import cc.thonly.reverie_dreams.util.network.ModrinthAPI;
import cc.thonly.reverie_dreams.world.BiomeModificationInit;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.RDBuiltinWorldGenerations;
import cc.thonly.reverie_dreams.world.dream.DreamMemories;
import cc.thonly.reverie_dreams.world.dream.DreamPhenomena;
import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import cc.thonly.reverie_dreams.world.gensokyo.CastleStorm;
import cc.thonly.reverie_dreams.world.gensokyo.AsanagiPassage;
import cc.thonly.reverie_dreams.world.gensokyo.TanukiFeast;
import cc.thonly.reverie_dreams.world.gensokyo.gate.BoundaryGates;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkLoads;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MineSurvey;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaCombatRules;
import cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuStation;
import cc.thonly.reverie_dreams.world.gensokyo.npc.KappaSettlement;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayMap;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStep;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoDice;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoEvening;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateService;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateTickets;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller;
import cc.thonly.reverie_dreams.world.heaven.HeavenTravel;
import cc.thonly.reverie_dreams.world.moon.field.LunarSurvey;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarPopulation;
import cc.thonly.reverie_dreams.world.moon.signal.MoonSignalTowers;
import cc.thonly.reverie_dreams.world.moon.travel.LunarRoutes;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldGate;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldVisit;
import cc.thonly.reverie_dreams.world.settlement.HumanStreetArrivals;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import cc.thonly.reverie_dreams.world.time.TimeFields;
import dev.architectury.event.events.common.ChunkEvent;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import lombok.Getter;
import lombok.Setter;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@Setter
@Getter
public class ReverieDreams {
    public static final String MOD_NAME = "Gensokyo: Reverie of Lost Dreams";
    public static final String MOD_ID = "reverie_dreams";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Random RD = ThreadLocalRandom.current();
    public static final List<Runnable> COMMON_LATE_INIT = new ArrayList<>();
    public static final List<Runnable> BUS_LATE_INIT = new ArrayList<>();
    public static final List<Runnable> LATE_INIT_CLIENT = new ArrayList<>();
    public static final List<Block> SERVER_SIDE_BLOCKS = List.of(Blocks.NOTE_BLOCK, Blocks.TRIPWIRE);
    private static MinecraftServer server;

    private static ConfigFiles configFiles;

    public static ConfigFiles configFiles() {
        return configFiles;
    }

    public static ReverieDreamsConfiguration config() {
        return AutoConfig.getConfigHolder(ReverieDreamsConfiguration.class)
                .getConfig();
    }

    public static void initialize(Runnable platformInitAct) {
        configFiles = new ConfigFiles(Platform.getConfigFolder());
        AutoConfig.register(ReverieDreamsConfiguration.class, (definition, type) -> configFiles);
        StructureUpdateTickets.initialize();
        CardboardWarning.checkAndAnnounce();
        if (PlatformContext.isDevMode()) {
            LOGGER.warn("=====================================================");
            LOGGER.warn("You are using development version of Gensokyo: Reverie of Lost Dreams!");
            LOGGER.warn("Support is limited, as features might be unfinished!");
            LOGGER.warn("You are on your own!");
            LOGGER.warn("=====================================================");
        }
        if (PlatformContext.hasOptifine()) {
            LOGGER.warn("You installed Optifine?!");
        }
        LOGGER.info("Loaded " + MOD_NAME);
        PlatformContext.FABRIC_POLYFACTORY_HAND_CRANK = Blocks.AIR;
        PlatformContext.FABRIC_CREATE_FLY_HAND_CRANK = Blocks.AIR;

        // 初始化静态注册表
        Nota.initialize();
        RDJukeboxSongs.initialize();
        RDArmorMaterials.initialize();
        RDBlockStateTemplates.initialize();
        RDEnchantments.registerEnchantments();
        RDSoundEvents.initialize();
        RDDataComponentTypes.initialize();
        RDGuiPlaceholderItems.initialize();
        RDItems.initialize();
        RDIngredientItems.initialize();
        RDCuisineItems.initialize();
        RDBeverageItems.initialize();
        RDEntityHolderItems.initialize();
        RDBlocks.initialize();
        RDCuisineBlocks.initialize();
        RDWoodBlocks.initialize();
        RDWoolBlocks.initialize();
        RDCropBlocks.initialize();
        RDPlantBlocks.initialize();
        RDKitchenBlocks.initialize();
        RDBlockEntityTypes.initialize();
        RDEntityTypes.initialize();
        RDAquaticItems.initialize();
        RDStatusEffects.initialize();
        RDPotions.initialize();
        RDPointOfInterestTypes.initialize();
        RDVillagerProfessions.initialize();
        RDCriteriaTriggers.initialize();
        RDBuiltInGameRules.initialize();
        RDCreativeTabs.initialize();
        RDBuiltinWorldGenerations.registerWorldGeneration();
        BiomeModificationInit.initialize();
        MCBuiltInRegistries.register();

        // 初始化其他注册内容
        PlatformProxies.initialize();
        RegistryProviderContext.setContext(new RegistryProviderContextImpl());
        RecipeManager.bootstrap();
        RecipeWorkbenchRegistry.bootstrap();
        ResourceReloadManager.initialize();
        BuiltInRegistryProviders.bootstrap();
        FoodProperties.registerDefaultItemUsingProperty();
        BeverageProperties.registerDefaultItemUsingProperty();
        BuiltInBiRegistryProviders.bootstrap();
        RDLootModifies.register();
        RecipeTypeCategoryManager.registerCategories();
        DanmakuTemplates.initialize();
        CustomClickActionRegistry.initialize();
        BookPageManager.setInstance(BookPageManagerImpl.getInstance());
        DefaultBookPages.initialize();
        KeyframeFunctions.bootstrap();
        InitTooltips.bootstrap();

        PlayerComponentManagerAccess.registerServer(ServerPlayerComponentManager::serverAccess);
        PlayerComponentRegistry.registerDefaultComponents();
        var nineTails = new Spirit.Bonus(10, 10);
        Spirit.register(Adornment.NINE.item.getId(), player ->
                AccessoryEffects.wearing(player, Adornment.NINE) ? nineTails : Spirit.Bonus.NONE);

        // 注册内容全部就绪后，才允许在 ItemStack 反序列化时清理旧版本标签
        COMMON_LATE_INIT.add(ItemTagMigration::setReady);

        if (config().checkUpdate && !PlatformContext.IS_DATAGEN_MODE) {
            checkForUpdates();
        }
        registerNetworkingEvent();
        registerServerEvents();
        registerGameplayEvents();
        registerEntityDataSerializers();

        platformInitAct.run();
    }

    private static void registerEntityDataSerializers() {
        EntityDataSerializerProviders providers = EntityDataSerializerProviders.get();
        providers.add(id("danmaku_properties"), DanmakuProperties.SERIALIZER);
        providers.add(id("skin_type"), SkinType.SERIALIZER);
        providers.add(id("npc_role_type"), NPCRoleType.SERIALIZER);
        providers.add(id("role_type"), RoleType.SERIALIZER);
        providers.add(id("ingredient_stack"), IngredientStack.SERIALIZER);
        providers.add(id("ingredient_stacks"), IngredientStack.LIST_SERIALIZER);
        providers.add(id("danmaku_motion"), DanmakuMotion.SERIALIZER);
    }

    private static void registerGameplayEvents() {
        LunarRoutes.initialize();
        RopewayStations.initialize();
        TickEvent.SERVER_POST.register(server -> server.getPlayerList().getPlayers()
                .forEach(HeavenTravel::tick));
        DreamMemories.initialize();
        DreamRewards.initialize();
        DreamPhenomena.initialize();
        NetherworldGate.initialize();
        NetherworldVisit.initialize();
        MoonSignalTowers.initialize();
        LunarSurvey.initialize();
        BoundaryGates.initialize();
        TickEvent.SERVER_POST.register(HeavenDweller::populate);
        TickEvent.SERVER_POST.register(LunarPopulation::tick);
        TickEvent.SERVER_POST.register(KappaSettlement::tick);
        GenbuStation.initialize();
        EntityEvent.LIVING_DEATH.register(CommonEventHandlers::onLivingEntityDeathByDanmaku);
        EntityEvent.LIVING_DEATH.register(TenguSecurity::killed);
        DanmakuCombat.registerRules(ArenaCombatRules.INSTANCE);
        EntityEvent.LIVING_HURT.register(ResidentPrototype::hurt);
        EntityEvent.LIVING_HURT.register(JourneyTravel::hurt);
        EntityEvent.LIVING_DEATH.register(JourneyTravel::death);
        PlayerEvent.PLAYER_JOIN.register(JourneyTravel::arrive);
        PlayerEvent.CHANGE_DIMENSION.register(JourneyTravel::change);
        TickEvent.SERVER_POST.register(JourneyTravel::tick);
        ItemEvent.ITEM_ATTACK_HIT.register(CommonEventHandlers::onPostByFrozenEnchantment);
        ItemEvent.ITEM_ATTACK_HIT.register(CommonEventHandlers::onPostByChargeEnchantment);
        ItemEvent.ITEM_HIT_BLOCK.register(CommonEventHandlers::onAttackingBlockChangeCameraFov);
        ItemEvent.ITEM_HIT_BLOCK.register(CommonEventHandlers::onChangingMusicalInstrumentMusic);
        PlayerEvent.ATTACK_ENTITY.register(CommonEventHandlers::onChangingMusicalInstrumentMusic);
        PlayerEvent.ATTACK_ENTITY.register(YoumuSwordCombat::captureAttack);
        TickEvent.PLAYER_POST.register(YoumuSwordCombat::tick);
        TickEvent.PLAYER_POST.register(CommonEventHandlers::onUseYukaFlowerUmbrella);
        TickEvent.PLAYER_POST.register(MountainWind::tick);
        TickEvent.PLAYER_POST.register(CastleStorm::tick);
        AsanagiPassage.initialize();
        TickEvent.SERVER_POST.register(TanukiFeast::tick);
        TickEvent.SERVER_POST.register(TenjoEvening::tick);
        PlayerEvent.PLAYER_QUIT.register(CastleStorm::disconnect);
        TickEvent.PLAYER_POST.register(GensokyoCompassNavigation::tick);

        InteractionEvent.RIGHT_CLICK_BLOCK.register(KeepsakeTravel::use);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(RakedGravelEventHandlers::onRightClickBlock);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(TanukiFeast::strike);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(MineSurvey::use);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(TenjoDice::interact);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(FumoBlockEventHandlers::onRightClickBlock);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(PlateBlockEventHandlers::onRightClickBlock);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(WorkshopRackEventHandlers::onRightClickBlock);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(RecordPlayerEventHandlers::onRightClickBlock);
        InteractionEvent.INTERACT_ENTITY.register(BattleStickItem::onInteractEntity);
        ChunkEvent.LOAD.register(FumoBlockEventHandlers::onChunkLoad);
    }

    private static void registerNetworkingEvent() {
        registerClientboundPackets();
        registerServerboundPackets();
        NPCModelSelection.registerPackets();
    }

    public static void registerClientboundPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, RopewayMap.TYPE, RopewayMap.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(() -> RopewayLines.receive(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, DuelDrawing.TYPE, DuelDrawing.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> CombatEffects.drawing(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, CombatVisuals.Mobility.TYPE, CombatVisuals.Mobility.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> DanmakuCombatClient.receive(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, CombatVisuals.Impact.TYPE, CombatVisuals.Impact.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> CombatEffects.impact(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, CombatVisuals.Wave.TYPE, CombatVisuals.Wave.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> CombatEffects.wave(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, CombatVisuals.Result.TYPE, CombatVisuals.Result.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> CombatEffects.result(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SpellcardCuePacket.TYPE, SpellcardCuePacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> SpellcardOverlay.show(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, DanmakuCombatPacket.Cue.TYPE, DanmakuCombatPacket.Cue.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> DanmakuCombatClient.receive(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SpiritSnapshot.TYPE, SpiritSnapshot.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> DanmakuCombatClient.receive(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, DanmakuCombatPacket.SYNC, DanmakuCombatPacket.Status.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> DanmakuCombatClient.receive(packet)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, TimeFieldPacket.TYPE, TimeFieldPacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(() -> ClientNetworkingHandlers.onTimeField(packet)));
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                LunarReloadPosePacket.PACKET_ID,
                LunarReloadPosePacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> ClientNetworkingHandlers.onReceiveLunarReloadPose(packet))
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                LunarShotPosePacket.PACKET_ID,
                LunarShotPosePacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> ClientNetworkingHandlers.onReceiveLunarShotPose(packet))
        );
        for (var type : List.of(RecipeManagerSyncPacket.PACKET_ID, RecipeManagerSyncPacket.BATCH_PACKET_ID)) {
            NetworkManager.registerReceiver(
                    NetworkManager.Side.S2C,
                    type,
                    RecipeManagerSyncPacket.CODEC,
                    (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                            () -> ClientNetworkingHandlers.onReceiveRecipeManagerSyncPacket(context.getPlayer(), packet))
            );
        }
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                CustomRegistrySyncPacket.PACKET_ID,
                CustomRegistrySyncPacket.CODEC,
                (packet, context) ->
                        ClientNetworkingHandlers.safeHandleClient(
                                () -> ClientNetworkingHandlers.onReceiveCustomRegistrySyncPacket(
                                        context.getPlayer(),
                                        packet
                                )
                        )
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                SyncEntityPacket.PACKET_ID,
                SyncEntityPacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.onReceiveSyncEntityPacket(context.getPlayer(), packet)
        );
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ReporterPhotoPacket.TYPE, ReporterPhotoPacket.CODEC,
                (packet, context) -> ClientNetworkingHandlers.safeHandleClient(
                        () -> ReporterCapture.request(packet)));
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                StartScreenshotPacket.PACKET_ID,
                StartScreenshotPacket.CODEC,
                (packet, context) ->
                        ClientNetworkingHandlers.safeHandleClient(
                                () -> ClientNetworkingHandlers.onReceiveStartScreenshotPacket(
                                        context.getPlayer(),
                                        packet
                                )
                        )
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                PlayerComponentUpdatePacket.PACKET_ID,
                PlayerComponentUpdatePacket.CODEC,
                (packet, context) ->
                        ClientNetworkingHandlers.safeHandleClient(
                                () -> ClientNetworkingHandlers.onReceivePlayerComponentUpdatePacket(packet)
                        )
        );
    }

    public static void registerServerboundPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, RopewayStep.TYPE, RopewayStep.CODEC,
                (packet, context) -> context.queue(() -> packet.handle((ServerPlayer) context.getPlayer())));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, DanmakuCombatPacket.INPUT, DanmakuCombatPacket.CODEC,
                (packet, context) -> context.queue(() -> DanmakuCombat.handle((ServerPlayer) context.getPlayer(), packet)));
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                GungnirThrowPacket.PACKET_ID,
                GungnirThrowPacket.CODEC,
                (packet, context) -> context.queue(() -> Gungnir.handleChargeThrow((ServerPlayer) context.getPlayer()))
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                LunarAimFirePacket.PACKET_ID,
                LunarAimFirePacket.CODEC,
                (packet, context) -> context.queue(() -> WeaponOfTheMoon.handleAimInput((ServerPlayer) context.getPlayer(), packet.fire()))
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                HelloPacket.PACKET_ID,
                HelloPacket.CODEC,
                (packet, context) -> ServerNetworkingHandlers.onReceiveHelloPacket((ServerPlayer) context.getPlayer(), packet)
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                PlayerMidiNotePacket.PACKET_ID,
                PlayerMidiNotePacket.CODEC,
                (packet, context) -> ServerNetworkingHandlers.onReceivePlayerMidiNotePacket((ServerPlayer) context.getPlayer(), packet)
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                PlayerJoinVersionPacket.PACKET_ID,
                PlayerJoinVersionPacket.CODEC,
                (packet, context) -> ServerNetworkingHandlers.onReceiveHelloPacket((ServerPlayer) context.getPlayer(), packet)
        );
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                ScreenshotMapPacket.PACKET_ID,
                ScreenshotMapPacket.CODEC,
                (packet, context) -> context.queue(() ->
                        ServerNetworkingHandlers.onReceiveScreenshotMapPacket((ServerPlayer) context.getPlayer(), packet))
        );
    }

    private static void registerServerEvents() {
        CommandRegistrationEvent.EVENT.register(CommandRegistry::registerCommand);
        PlayerEvent.PLAYER_JOIN.register(ServerEventHandlers::onPlayerJoinByModUpdateCheck);
        PlayerEvent.PLAYER_JOIN.register(ServerEventHandlers::onPlayerJoinByCreateComponent);
        PlayerEvent.PLAYER_JOIN.register(ServerEventHandlers::onPlayerJoinBySync);
        PlayerEvent.PLAYER_JOIN.register(ServerEventHandlers::onPlayerJoinByInstallGensokyo);
        PlayerEvent.PLAYER_JOIN.register(ResidentPrototype::join);
        PlayerEvent.CHANGE_DIMENSION.register(ServerEventHandlers::onPlayerChangeDimension);
        PlayerEvent.PLAYER_QUIT.register(ServerEventHandlers::onPlayerDisconnectionBySavingComponent);
        PlayerEvent.PLAYER_QUIT.register(ResidentPrototype::disconnect);
        PlayerEvent.PLAYER_QUIT.register(ServerEventHandlers::onPlayerDisconnectionByRemoveModClient);
        LifecycleEvent.SERVER_STARTED.register(ServerEventHandlers::onServerStarted);
        LifecycleEvent.SERVER_STARTED.register(server -> DialogFiles.preloadBadApple());
        LifecycleEvent.SERVER_STOPPING.register(ServerEventHandlers::onServerStopping);
        LifecycleEvent.SERVER_STOPPING.register(YoumuSwordCombat::clear);
        LifecycleEvent.SERVER_STOPPING.register(BoardGames::clear);
        LifecycleEvent.SERVER_STOPPING.register(NPCSpeech::clear);
        LifecycleEvent.SERVER_STOPPING.register(ResidentPrototype::stop);
        LifecycleEvent.SERVER_STOPPING.register(GensokyoCompassNavigation::clear);
        LifecycleEvent.SERVER_STOPPED.register(StructureUpdateService::stopped);
        LifecycleEvent.SERVER_STOPPED.register(TeleportLandmarkCommandService::stopped);
        LifecycleEvent.SERVER_STOPPED.register(GensokyoPregenerateCommandService::stopped);
        LifecycleEvent.SERVER_STOPPED.register(GensokyoChunkLoads::stopped);
        PlayerEvent.PLAYER_QUIT.register(GensokyoCompassNavigation::remove);
        ServerEvents.SAVING_AFTER.register(ServerEventHandlers::onServerSavingAfter);
        ServerEvents.RELOADED.register(ServerEventHandlers::onServerReloaded);

        TickEvent.SERVER_POST.register(ServerEventHandlers::onServerTickInstallGensokyo);
        TickEvent.SERVER_POST.register(DelayedTask::tick);
        TickEvent.SERVER_POST.register(TimeFields::tick);
        TickEvent.SERVER_POST.register(ServerPlayerComponentManager::tickByServer);
        TickEvent.SERVER_POST.register(ParticleTickerManager::tick);
        TickEvent.SERVER_POST.register(ServerPlayerInputManagerAccess::tick);
        TickEvent.SERVER_POST.register(DanmakuScriptManager::onTick);
        TickEvent.SERVER_POST.register(DialogPlayerManager::tick);
        TickEvent.SERVER_POST.register(NPCSpeech::tick);
        TickEvent.SERVER_POST.register(ResidentPrototype::tick);
        TickEvent.SERVER_POST.register(HumanStreetArrivals::tick);
        TickEvent.SERVER_POST.register(LegacySpellcardRuntime::tick);
        TickEvent.SERVER_POST.register(DanmakuCombat::tick);
        TickEvent.SERVER_POST.register(SpiritComponent::tickPlayers);
        TickEvent.SERVER_POST.register(AccessoryEffects::tick);
        EntityEvent.LIVING_DEATH.register(AccessoryCombat::death);
        TickEvent.SERVER_POST.register(DanmakuDirector::tick);
    }

    private static void checkForUpdates() {
        String localVersion = PlatformContext.VERSION.get();
        if ("unknown".equals(localVersion)) {
            LOGGER.warn("Skipping update check because the local mod version is unknown");
            return;
        }
        CompletableFuture.supplyAsync(ModrinthAPI::get).thenAccept(latest -> {
            if (latest == null) {
                return;
            }
            String version = latest.getVersion_number();
            if (ModrinthAPI.compareVersion(version, localVersion) > 0) {
                PlatformContext.LATEST_VERSION = version;
                LOGGER.info("A newer version is available: {}", version);
            }
        }).exceptionally(failure -> {
            LOGGER.warn("Failed to check for updates", failure);
            return null;
        });
    }

    public static Logger logger() {
        return LOGGER;
    }

    public static Identifier id(String id) {
        return Identifier.fromNamespaceAndPath(MOD_ID, id);
    }

    public static void setServer(MinecraftServer server) {
        ReverieDreams.server = server;
    }

    @Nullable
    public static MinecraftServer getServer() {
        return server;
    }


}
