package cc.thonly.reverie_dreams.fabric.gametest.mixin;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeRecoveryGameTest;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.nio.file.Path;

/** Fail exactly the requested atomic replacement, after the temporary file has been written. */
@Mixin(targets = "cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentFiles", remap = false)
abstract class ChallengeWriteTestMixin {
    @Inject(method = "write(Ljava/nio/file/Path;Lcom/mojang/serialization/Codec;Ljava/lang/Object;Lcom/mojang/serialization/DynamicOps;)V",
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;"))
    private static void failChallengeWrite(Path path, Codec<?> codec, Object value, DynamicOps<?> ops,
                                           CallbackInfo callback) throws IOException {
        if (ChallengeRecoveryGameTest.FAIL_ONCE.remove(path)) throw new IOException("Injected challenge journal write failure");
    }
}
