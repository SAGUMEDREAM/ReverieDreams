package cc.thonly.reverie_dreams.client.compat.sparklemodern;

import cc.thonly.reverie_dreams.client.compat.sparklemodern.predicate.NPCMovementAnimationPredicate;
import cc.thonly.reverie_dreams.client.compat.sparklemodern.predicate.NPCRouletteAnimationPredicate;

import com.micaftic.morpher.client.animation.IAnimationPredicate;
import com.micaftic.morpher.client.animation.condition.ConditionArmor;
import com.micaftic.morpher.client.animation.predicate.ArmorPredicate;
import com.micaftic.morpher.client.animation.predicate.InteractionHandAnimationPredicate;
import com.micaftic.morpher.client.animation.predicate.ItemHoldAnimationPredicate;
import com.micaftic.morpher.client.animation.predicate.LivingMovementAnimationPredicate;
import com.micaftic.morpher.client.animation.predicate.MainHandHoldPredicate;
import com.micaftic.morpher.client.animation.predicate.NamedAnimationPredicate;
import com.micaftic.morpher.client.animation.predicate.OffHandHoldPredicate;
import com.micaftic.morpher.client.animation.predicate.OffhandAttackAnimationPredicate;
import com.micaftic.morpher.client.model.AnimationDataProvider;
import com.micaftic.morpher.client.model.ModelResourceBundle;
import com.micaftic.morpher.client.model.PlayerModelBundle;
import com.micaftic.morpher.client.model.processor.ArmorSlotProcessor;
import com.micaftic.morpher.client.model.processor.ControllerSlotBinder;
import com.micaftic.morpher.client.model.processor.ModelProcessor;
import com.micaftic.morpher.client.model.processor.NamedModelProcessor;
import com.micaftic.morpher.client.model.processor.ParallelProcessor;
import com.micaftic.morpher.client.model.processor.ProcessorPipeline;

import com.micaftic.morpher.client.core.HostAnimationAssets.ClipSpec;
import com.micaftic.morpher.client.core.HostAnimationAssets.ControllerSpec;
import com.micaftic.morpher.client.core.HostControllerSlot;


import com.micaftic.morpher.client.core.HostPlayState.Decision;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap;
import net.minecraft.world.entity.EquipmentSlot;
import org.apache.commons.lang3.function.TriFunction;

import java.util.function.BiFunction;
import java.util.function.Consumer;

public class NPCPlayerAnimationControllers {
    private static final String PLAYER_PREFIX = "player";
    private static final String MAID_PREFIX = "maid";
    private static final ProcessorPipeline<NPCCapability, PlayerModelBundle> REGISTRY = new ProcessorPipeline<>();


    @SuppressWarnings({"deprecation", "rawtypes", "unchecked"})
    private static void registerControllers() {
        IAnimationPredicate<NPCCapability> stop = event -> Decision.STOP;
        registerParallelController("pre_parallel", (name, cap, animation) -> new HostControllerSlot<>(cap, name, 0.0F, (animation == null ? stop : new NamedAnimationPredicate<>(animation))));
        registerController("vehicle", (name, cap) -> new HostControllerSlot(cap, name, 2.0F, new LivingMovementAnimationPredicate()));
        registerSlotController("pre_main", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerController("main", (name, cap) -> new HostControllerSlot<>(cap, name, 2.0F, new NPCMovementAnimationPredicate()));
        registerSlotController("post_main", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerSlotController("pre_hold", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerController("hold_offhand", (name, cap) -> new HostControllerSlot(cap, name, 2.0F, new OffHandHoldPredicate()));
        registerController("hold_mainhand", (name, cap) -> new HostControllerSlot(cap, name, 2.0F, new MainHandHoldPredicate()));
        registerSlotController("post_hold", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));

        registerSlotController("pre_swing", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerController("swing", (name, cap) -> new HostControllerSlot(cap, name, 0.0F, new ItemHoldAnimationPredicate()));
        registerSlotController("post_swing", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerSlotController("pre_use", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerController("use", (name, cap) -> new HostControllerSlot(cap, name, 2.0F, new InteractionHandAnimationPredicate()));
        registerSlotController("post_use", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, stop));
        registerController("passenger", (name, cap) -> new HostControllerSlot(cap, name, 2.0F, new OffhandAttackAnimationPredicate()));
        registerController("cap", (name, cap) -> new HostControllerSlot<>(cap, name, 0.0F, new NPCRouletteAnimationPredicate()));
        registerParallelController("parallel", (name, cap, animation) -> new HostControllerSlot<>(cap, name, 0.0F, (animation == null ? stop : new NamedAnimationPredicate<>(animation)), true));
        registerArmorController("armor", (name, cap, slot) -> new HostControllerSlot(cap, name, 0.0F, new ArmorPredicate(slot)));
    }

    public static synchronized Consumer<NPCCapability> buildControllers(PlayerModelBundle model, ModelResourceBundle resources) {
        REGISTRY.initializeOnce(NPCPlayerAnimationControllers::registerControllers);
        return REGISTRY.buildAll(model, resources);
    }

    private static ModelProcessor<NPCCapability, PlayerModelBundle> registerController(String name, BiFunction<String, NPCCapability, HostControllerSlot<NPCCapability>> factory) {
        return REGISTRY.register((model, resources) -> (capability, consumer) -> {
            consumer.accept(factory.apply("player." + name, capability));
        });
    }

    private static ModelProcessor<NPCCapability, PlayerModelBundle> registerSlotController(String name, BiFunction<String, NPCCapability, HostControllerSlot<NPCCapability>> factory) {
        return REGISTRY.register(new ControllerSlotBinder<>(PLAYER_PREFIX, name, DataProvider.INSTANCE, factory));
    }

    private static ModelProcessor<NPCCapability, PlayerModelBundle> registerNamedController(String name, String[] animations, boolean checkEntries, BiFunction<String, NPCCapability, HostControllerSlot<NPCCapability>> factory) {
        return REGISTRY.register(new NamedModelProcessor<>(MAID_PREFIX, name, animations, checkEntries, DataProvider.INSTANCE, factory));
    }

    private static ModelProcessor<NPCCapability, PlayerModelBundle> registerParallelController(String name, TriFunction<String, NPCCapability, String, HostControllerSlot<NPCCapability>> factory) {
        return REGISTRY.register(new ParallelProcessor<>(PLAYER_PREFIX, name, true, DataProvider.INSTANCE, factory));
    }

    private static ModelProcessor<NPCCapability, PlayerModelBundle> registerArmorController(String name, TriFunction<String, NPCCapability, EquipmentSlot, HostControllerSlot<NPCCapability>> factory) {
        return REGISTRY.register(new ArmorSlotProcessor<>(PLAYER_PREFIX, name, DataProvider.INSTANCE, factory));
    }

    public enum DataProvider implements AnimationDataProvider<PlayerModelBundle> {
        INSTANCE;

        public Object2ReferenceMap<String, ControllerSpec> getAnimationEntries(PlayerModelBundle model, ModelResourceBundle resources) {
            return model.getAnimationEntries();
        }

        public Object2ReferenceMap<String, ClipSpec> getAnimations(PlayerModelBundle model, ModelResourceBundle resources) {
            return model.getMainAnimations();
        }

        public ConditionArmor getConditionArmor(PlayerModelBundle model, ModelResourceBundle resources) {
            return model.getConditionManager().getArmor();
        }
    }

}
