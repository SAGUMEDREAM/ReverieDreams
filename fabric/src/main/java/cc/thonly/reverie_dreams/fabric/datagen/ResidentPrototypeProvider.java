package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuPatterns;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.Dialogue;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.Progress;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.Trial;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.List;

public final class ResidentPrototypeProvider extends AbstractCodecProvider<ResidentDefinition> {
    public static final Identifier STORY_HOST = Identifier.parse("reverie_dreams:prototype_story_host");
    public static final Identifier GUIDE = Identifier.parse("reverie_dreams:prototype_guide");
    public static final Identifier RECORDER = Identifier.parse("reverie_dreams:prototype_recorder");
    public static final Identifier HANDOFF = Identifier.parse("reverie_dreams:prototype_handoff");
    private final Identifier role;
    public ResidentPrototypeProvider(FabricPackOutput output) {
        this(output, ResidentDefinition.PROTOTYPE);
    }
    public ResidentPrototypeProvider(FabricPackOutput output, Identifier role) {
        super(output, PackOutput.Target.DATA_PACK, ResidentDefinition.DIRECTORY,
                role, ResidentDefinition.CODEC);
        this.role = role;
    }

    @Override
    protected ResidentDefinition createData() {
        if (role.equals(STORY_HOST)) return ResidentStoryPrototype.create(createHandoffRole());
        if (!role.equals(ResidentDefinition.PROTOTYPE)) return createHandoffRole();
        var nodes = new EnumMap<Progress, Dialogue>(Progress.class);
        nodes.put(Progress.AVAILABLE, new Dialogue("你好。我在测试这里的访客登记。愿意帮我到观测点走一趟吗？", Optional.of("接取观测委托")));
        nodes.put(Progress.ACTIVE, new Dialogue("靠近观测点就能完成登记，然后回来找我。", Optional.empty()));
        nodes.put(Progress.READY, new Dialogue("观测完成了。登记以后，你就可以试试练习场。", Optional.of("交付委托")));
        nodes.put(Progress.REWARDED, new Dialogue("练习场会生成符卡弹幕。在场内坚持到计时结束即可。", Optional.of("确认进入练习场")));
        nodes.put(Progress.CLEARED, new Dialogue("你已经通过练习。场地仍可再次使用。", Optional.of("再练一次")));
        return new ResidentDefinition("原型接待员", 2, new BlockPos(5, 0, 0), "已获得练习场通行资格。",
                nodes, Optional.of(new Trial(DanmakuPatterns.NPC_PROTOTYPE_PRACTICE, 120)));
    }

    private ResidentDefinition createHandoffRole() {
        boolean guide = role.equals(GUIDE);
        var nodes = new EnumMap<Progress, Dialogue>(Progress.class);
        for (var progress : Progress.values()) nodes.put(progress, new Dialogue(
                guide ? "这里可以领取跨角色登记测试。请把登记结果交给记录员。" : "我负责接收跨角色登记。",
                progress == Progress.AVAILABLE || progress == Progress.READY ? Optional.of("查看委托") : Optional.empty()));
        var handoff = new cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest("跨角色登记", false, Optional.empty(),
                new cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest.Count(Identifier.parse("reverie_dreams:meet_recorder"),
                        cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest.Event.INTERACT, RECORDER, false, 1),
                Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        return new ResidentDefinition(guide ? "原型引导员" : "原型记录员", 1, new BlockPos(4, 0, 0), "登记已完成。", nodes, Optional.empty(),
                guide ? Map.of(HANDOFF, handoff) : Map.of(), Optional.of(new ResidentDefinition.Access(
                guide ? Set.of(HANDOFF) : Set.of(), guide ? Set.of() : Set.of(HANDOFF))));
    }

    @Override
    public String getName() {
        return "Gensokyo Resident " + role;
    }
}
