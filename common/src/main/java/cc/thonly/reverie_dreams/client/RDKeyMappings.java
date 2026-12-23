package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.Holder;

import java.util.function.Supplier;

@SuppressWarnings("ConstantValue")
public class RDKeyMappings {
    public static final Holder<KeyMapping> DANMAKU_BOMB = registerKey(() -> new KeyMapping(
            "reverie_dreams.key.danmaku_bomb", InputConstants.Type.KEYSYM, InputConstants.KEY_B, KeyMapping.Category.GAMEPLAY));
    public static final Holder<KeyMapping> DANMAKU_DASH = registerKey(() -> new KeyMapping(
            "reverie_dreams.key.danmaku_dash", InputConstants.Type.KEYSYM, InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY));

    public static final Holder<KeyMapping> STG_CAMERA = registerKey(() -> new KeyMapping(
            "reverie_dreams.key.stg_camera", InputConstants.Type.KEYSYM, InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY));

    public static void initialize() {
        ClientTickEvent.CLIENT_POST.register(mc -> {
            DanmakuCombatClient.tick(mc);
            var camera = STGCameraController.Instance.get();
            if (DanmakuKeys.CAMERA.poll(mc) && DanmakuCombatClient.active() && DanmakuCombatClient.canControl(mc)) {
                camera.toggle(mc);
            }
            camera.check(mc);
        });
    }

    public static Holder<KeyMapping> registerKey(Supplier<KeyMapping> factory) {
        KeyMapping keyMapping = factory.get();
        KeyMappingRegistry.register(keyMapping);
        return Holder.direct(keyMapping);
    }
}
