package cc.thonly.reverie_dreams.world.gensokyo.npc;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.AIM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.BAIT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.BLINK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.BURST;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CHARGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CHORD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CIRCLE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CORNER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CROSS_FIRE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.CURTAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.DOUBLE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.ECHO_SHOT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.FADE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.FLOWER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.GATE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.GUARD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.INTERCEPT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.LEAD_SHOT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.PARRY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.POUNCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.PULSE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.RANGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.REFLECT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.RETURN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.SCATTER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.SPIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.SPIRAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.SWAP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.TRAP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.TRIPLE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.VOLLEY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Move.VORTEX;

final class MountainBrains {
    private MountainBrains() {}

    static final class WriggleNightbug extends BossBrain {
        private int swarm;

        @Override String hint() { return "萤火追着轨迹聚集，追到边缘后散开"; }

        @Override Move decide() {
            if (moving && last != SCATTER) swarm++;
            if (swarm >= 2 || edge && !hit) { swarm = 0; return last == SCATTER ? FADE : SCATTER; }
            if (near && last == CIRCLE) return BURST;
            return round % 3 == 1 ? TRIPLE : focus ? FLOWER : CIRCLE;
        }
    }

    static final class MystiaLorelei extends BossBrain {
        private int song;

        @Override String hint() { return "歌声三拍一停，停顿时记下最后的位置"; }

        @Override Move decide() {
            if (bomb || near && hit) { song = 0; return FADE; }
            if (++song == 4) { song = 0; return moving ? TRAP : GUARD; }
            if (song == 1) return edge ? GATE : CHORD;
            return song == 2 ? ECHO_SHOT : low ? CROSS_FIRE : PULSE;
        }
    }

    static final class KamishirasawaKeine extends BossBrain {
        private Move history = GUARD;

        @Override String hint() { return "记住之前的攻势，连击会迫使她回溯"; }

        @Override Move decide() {
            if (last == REFLECT) return history;
            if (hurt && !first) { history = before == null || before == REFLECT ? TRIPLE : before; return REFLECT; }
            if (low && last != CHARGE) return CHARGE;
            return round % 2 == 1 ? CURTAIN : moving ? LEAD_SHOT : AIM;
        }
    }

    static final class Reimu extends BossBrain {
        private int seals;

        @Override String hint() { return "阴阳玉封线，强行近身会被结界推回"; }

        @Override Move decide() {
            if (first || bomb) { seals = 0; return GATE; }
            if (near && last != PARRY) return PARRY;
            if (last == PARRY) return FADE;
            if (grazed || edge || last == SPIRAL) seals++;
            if (seals >= 2 || low && last == SPIRAL) { seals = 0; return CROSS_FIRE; }
            return last == TRAP || moving ? SPIRAL : round % 3 == 1 ? VOLLEY : TRAP;
        }
    }

    static final class Marisa extends BossBrain {
        private int charge;

        @Override String hint() { return "高速掠过后定点瞄准，看到预警再变向"; }

        @Override Move decide() {
            if (last == AIM) return near ? BURST : SWAP;
            if (charge >= 2) { charge = 0; return AIM; }
            if (hurt || firing || far || last == LEAD_SHOT || last == VOLLEY) charge++;
            if (low && last != INTERCEPT) return INTERCEPT;
            return moving ? (reversed ? VOLLEY : LEAD_SHOT) : round % 2 == 0 ? CHARGE : CHORD;
        }
    }

    static final class InabaTewi extends BossBrain {
        private int snares;

        @Override String hint() { return "退让是诱饵，追击前先看旧位置"; }

        @Override Move decide() {
            if (last == BAIT || last == FADE) { snares++; return rushing || near ? TRAP : DOUBLE; }
            if (snares >= 2) { snares = 0; return edge ? CORNER : BURST; }
            if (fleeing && last != INTERCEPT) return INTERCEPT;
            return hurt || focus ? FADE : BAIT;
        }
    }

    static final class Reisen extends BossBrain {
        private boolean falseImage;

        @Override String hint() { return "错位弹会在真假方位之间轮换"; }

        @Override Move decide() {
            if (first || changedLane || grazed) falseImage = !falseImage;
            if (dash) return ECHO_SHOT;
            if (near) return last == SWAP ? PULSE : SWAP;
            if (round % 3 == 2) return falseImage ? CROSS_FIRE : AIM;
            return falseImage ? DOUBLE : moving ? SPIRAL : VOLLEY;
        }
    }

    static final class Erin extends BossBrain {
        private int corrections;

        @Override String hint() { return "连续瞄准会修正提前量，别匀速直行"; }

        @Override Move decide() {
            if (hit || dash) corrections = 0;
            if (near && last != RANGE) return RANGE;
            if (reversed && last != GATE) return GATE;
            if (moving && ++corrections % 3 == 0) return CORNER;
            if (focus || !moving) return last == AIM ? TRIPLE : AIM;
            return corrections % 2 == 1 ? LEAD_SHOT : VOLLEY;
        }
    }

    static final class HouraisanKaguya extends BossBrain {
        private int trial;

        @Override String hint() { return "五道难题依次变化，贴身会插入护卫"; }

        @Override Move decide() {
            if (near && last != GUARD && last != GATE) return GUARD;
            if (last == GUARD && hurt) return GATE;
            return switch (trial++ % 5) {
                case 0 -> moving ? SPIRAL : SPIN;
                case 1 -> edge ? CROSS_FIRE : TRAP;
                case 2 -> focus ? VOLLEY : LEAD_SHOT;
                case 3 -> dash ? RETURN : SWAP;
                default -> low ? BURST : FLOWER;
            };
        }
    }

    static final class HuziwaraNoMokou extends BossBrain {
        private int embers;

        @Override String hint() { return "受压积蓄火势，再生后转入近身连击"; }

        @Override Move decide() {
            if (enhanced && first) { embers = 3; return POUNCE; }
            if (hurt || grazed || last == SPIN || last == INTERCEPT || last == BAIT) embers++;
            if (embers >= 3) { embers = 0; return BURST; }
            if (last == BURST) return RETURN;
            if (near) return last == PARRY ? CHARGE : PARRY;
            return low || enhanced ? INTERCEPT : firing ? BAIT : SPIN;
        }
    }

    static final class Lunar extends BossBrain {
        private boolean silent;

        @Override String hint() { return "静默一拍后从旧方位回击"; }

        @Override Move decide() {
            if (silent) { silent = false; return near ? DOUBLE : ECHO_SHOT; }
            if (firing || changedLane) { silent = true; return FADE; }
            if (last == CURTAIN) return focus ? GATE : SPIRAL;
            return hurt ? BAIT : CURTAIN;
        }
    }

    static final class MedicineMelancholy extends BossBrain {
        private int exposure;

        @Override String hint() { return "久留同一区域会触发毒雾合围"; }

        @Override Move decide() {
            exposure = dash || changedLane ? 0 : exposure + (focus ? 2 : 1);
            if (exposure >= 4) { exposure = 0; return VORTEX; }
            if (near) return last == RANGE ? FLOWER : RANGE;
            return last == SCATTER ? TRAP : low ? CORNER : SCATTER;
        }
    }

    static final class Aya extends BossBrain {
        private int pursuit;

        @Override String hint() { return "跟拍横移，追上后会拉开再俯冲"; }

        @Override Move decide() {
            if ((dash || fleeing) && pursuit < 2) pursuit = 2;
            if (last == POUNCE) return RANGE;
            if (near || pursuit >= 3) { pursuit = 0; return POUNCE; }
            pursuit++;
            return speed > .12 ? INTERCEPT : reversed ? BLINK : pursuit == 2 ? VOLLEY : CHARGE;
        }
    }

    static final class KazamiYuka extends BossBrain {
        private int bloom;

        @Override String hint() { return "花阵逐层绽放，贸然近身会招来反击"; }

        @Override Move decide() {
            if (near && last != PARRY) return PARRY;
            if (last == PARRY) return hurt ? BURST : GUARD;
            if (++bloom % 4 == 0) return firing ? AIM : CURTAIN;
            if (grazed) return SPIN;
            return bloom % 2 == 0 ? SCATTER : FLOWER;
        }
    }

    static final class OnozukaKomachi extends BossBrain {
        private boolean crossing;

        @Override String hint() { return "通过远近切换改变渡河弹的封锁方向"; }

        @Override Move decide() {
            if (near || far) crossing = !crossing;
            if (last == CROSS_FIRE) return crossing ? BAIT : RETURN;
            if (changedLane || round % 3 == 2) return CROSS_FIRE;
            if (fleeing) return CHARGE;
            return crossing ? CIRCLE : PULSE;
        }
    }

    static final class ShikieikiYamaxanadu extends BossBrain {
        private int verdict;

        @Override String hint() { return "受击与擦弹改变裁决，注意蓄势后的追击"; }

        @Override Move decide() {
            if (hit) verdict--;
            if (grazed || hurt) verdict++;
            if (Math.abs(verdict) >= 2) {
                Move ruling = verdict > 0 ? CORNER : AIM;
                verdict = 0;
                return ruling;
            }
            if (last == GUARD) return moving ? VOLLEY : GATE;
            return firing || near ? GUARD : round % 2 == 0 ? PULSE : REFLECT;
        }
    }

    static final class AkiShizuha extends BossBrain {
        private boolean autumn;

        @Override String hint() { return "落叶会顺着上一次侧移方向回旋"; }

        @Override Move decide() {
            if (repeats >= 2) return FLOWER;
            if (first || reversed) autumn = !autumn;
            if (still >= 2 && last != TRAP) return TRAP;
            if (last == TRAP) return FLOWER;
            return left == autumn ? CIRCLE : edge ? BAIT : SPIRAL;
        }
    }

    static final class AkiMinoriko extends BossBrain {
        private int harvest;

        @Override String hint() { return "收集擦弹后集中倾泻，注意丰收前的停顿"; }

        @Override Move decide() {
            harvest += grazed ? 2 : 1;
            if (harvest >= 5) { harvest = 0; return low ? BURST : TRIPLE; }
            if (last == TRIPLE || hit) return GUARD;
            return rushing ? GATE : harvest % 2 == 0 ? CURTAIN : FLOWER;
        }
    }

    static final class KagiyamaHina extends BossBrain {
        private int rotations;

        @Override String hint() { return "转向会累积厄运，回旋后出现反向夹击"; }

        @Override Move decide() {
            if (reversed || moving) rotations++;
            if (rotations >= 3 || bomb) { rotations = 0; return CROSS_FIRE; }
            if (last == CROSS_FIRE) return DOUBLE;
            if (edge && last != BAIT) return BAIT;
            return round % 2 == 0 ? VORTEX : SPIN;
        }
    }

    static final class KawasiroNitori extends BossBrain {
        private boolean deployed;

        @Override String hint() { return "炮台先锁住一翼，再从另一侧补射"; }

        @Override Move decide() {
            if (bomb) deployed = false;
            if (deployed) { deployed = false; return moving ? LEAD_SHOT : CROSS_FIRE; }
            if (near && last != RANGE) return RANGE;
            deployed = true;
            return hurt ? TRAP : edge ? CORNER : GATE;
        }
    }

    static final class KochiuyaSanae extends BossBrain {
        private int wind;

        @Override String hint() { return "风势随擦弹增强，旋风结束后小心点射"; }

        @Override Move decide() {
            if (grazed) wind += 2;
            if (++wind >= 5) { wind = 0; return reversed ? CROSS_FIRE : LEAD_SHOT; }
            if (last == LEAD_SHOT && near) return SWAP;
            return low ? VORTEX : moving ? CHORD : wind % 2 == 0 ? SPIRAL : SCATTER;
        }
    }

    static final class YasakaKanako extends BossBrain {
        private int pillars;

        @Override String hint() { return "御柱按左右落下，逼近时会封住正面"; }

        @Override Move decide() {
            if (first) { pillars = 0; return AIM; }
            if (near && last != GUARD) return GUARD;
            if (++pillars == 4) { pillars = 0; return edge ? CORNER : CROSS_FIRE; }
            if (last == GUARD) return CHARGE;
            return (pillars % 2 == 0) == left ? VOLLEY : GATE;
        }
    }

    static final class MoriyaSuwako extends BossBrain {
        private int hops;

        @Override String hint() { return "跳跃会追踪上次落点，着地后才会转向"; }

        @Override Move decide() {
            if (rushing && last != FADE) return FADE;
            if (last == FADE) return POUNCE;
            if (++hops % 3 == 0) return near ? BURST : VORTEX;
            return reversed || hops % 2 == 0 ? RETURN : POUNCE;
        }
    }
}
