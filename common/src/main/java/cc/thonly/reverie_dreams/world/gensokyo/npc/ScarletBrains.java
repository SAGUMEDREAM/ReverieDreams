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

final class ScarletBrains {
    private ScarletBrains() {}

    static final class Rumia extends BossBrain {
        private int shadows;

        @Override String hint() { return "暗处从上次位置折返，别原路后撤"; }

        @Override Move decide() {
            if (hit) shadows = 0;
            if (last == FADE) return shadows >= 2 ? RETURN : TRAP;
            if (grazed || changedLane || near) { shadows++; return FADE; }
            if (last == TRAP) return moving ? POUNCE : CIRCLE;
            return round % 3 == 1 ? FADE : low ? BURST : SPIRAL;
        }
    }

    static final class Cirno extends BossBrain {
        private int ice;

        @Override String hint() { return "碎冰停住时换线，冲进内圈会引出散花"; }

        @Override Move decide() {
            if (bomb) ice = 0;
            if (ice >= 2) { ice = 0; return moving ? GATE : BURST; }
            if (last == FLOWER || grazed) { ice++; return near ? RANGE : TRIPLE; }
            if (near || rushing) return last == RANGE ? SPIN : RANGE;
            if (low || still > 1) { ice++; return last == SPIRAL ? INTERCEPT : SPIRAL; }
            return FLOWER;
        }
    }

    static final class Meirin extends BossBrain {
        private int guard;

        @Override String hint() { return "贴近会被截击，架势收起后再进攻"; }

        @Override Move decide() {
            if (first) { guard = 0; return GUARD; }
            if (last == PARRY) return CHARGE;
            if (pressure >= 2 || rushing) { guard++; return guard % 2 == 1 ? PARRY : INTERCEPT; }
            if (near) return last == BURST ? GUARD : BURST;
            if (far && last != POUNCE) return POUNCE;
            return last == GUARD ? (firing ? REFLECT : CHORD) : GUARD;
        }
    }

    static final class Patchouli extends BossBrain {
        private int element;

        @Override String hint() { return "五曜按次序切换，擦弹会跳过下一曜"; }

        @Override Move decide() {
            if (bomb) element = 2;
            if (grazed) element++;
            if (near && last != RANGE) return RANGE;
            return switch (element++ % 5) {
                case 0 -> moving ? SPIRAL : FLOWER;
                case 1 -> focus ? GATE : VOLLEY;
                case 2 -> low ? SCATTER : GUARD;
                case 3 -> edge ? CROSS_FIRE : VORTEX;
                default -> hurt ? REFLECT : AIM;
            };
        }
    }

    static final class Sakuya extends BossBrain {
        private int knives;

        @Override String hint() { return "停刃后会回到残影处，留意第二次瞄准"; }

        @Override Move decide() {
            if (first) { knives = 0; return spell ? SWAP : AIM; }
            if (last == DOUBLE) return moving ? LEAD_SHOT : CROSS_FIRE;
            if (knives >= 2 || dash) { knives = 0; return DOUBLE; }
            if (near && last != BLINK) return BLINK;
            knives++;
            return reversed || changedLane ? TRAP : firing ? VOLLEY : low ? PULSE : AIM;
        }
    }

    static final class Remilia extends BossBrain {
        private boolean hunting;

        @Override String hint() { return "俯冲会接折返，连击命中后会退开"; }

        @Override Move decide() {
            if (last == POUNCE) { hunting = !hit; return hit ? FADE : RETURN; }
            if (last == RETURN) return low ? BURST : CIRCLE;
            if (hunting && near) { hunting = false; return PARRY; }
            if (hurt || far || round % 3 == 2) return POUNCE;
            return edge ? CORNER : last == GATE ? SWAP : GATE;
        }
    }

    static final class Flandre extends BossBrain {
        private int copies;

        @Override String hint() { return "分身逐个封锁，打断节奏会提前合围"; }

        @Override Move decide() {
            if (first) copies = 0;
            if (copies >= 3 || bomb) { copies = 0; return low ? BURST : CROSS_FIRE; }
            if (near && last != POUNCE) return POUNCE;
            copies++;
            if (copies == 1) return moving ? BLINK : SWAP;
            if (copies == 2) return changedLane ? GATE : DOUBLE;
            return firing ? REFLECT : TRAP;
        }
    }

    static final class LettyWhiterock extends BossBrain {
        private int cold;

        @Override String hint() { return "寒流随停留积累，连续移动能打散包围"; }

        @Override Move decide() {
            cold = Math.clamp(cold + (moving ? -1 : 1), 0, 3);
            if (cold >= 3) { cold = 0; return GATE; }
            if (last == GATE) return FLOWER;
            if (near && !focus) return last == BAIT ? TRIPLE : BAIT;
            return fleeing && last != LEAD_SHOT ? LEAD_SHOT : round % 2 == 0 ? CURTAIN : low ? SCATTER : SPIN;
        }
    }

    static final class Chen extends BossBrain {
        private int pounces;

        @Override String hint() { return "追身后从反方向扑回，变向可诱导落点"; }

        @Override Move decide() {
            if (pounces >= 2) { pounces = 0; return hit ? FADE : CIRCLE; }
            if (last == BLINK || last == RETURN || far) { pounces++; return reversed ? CHARGE : INTERCEPT; }
            if (near || rushing) return last == SWAP ? BURST : SWAP;
            return left == (round % 2 == 0) ? BLINK : RETURN;
        }
    }

    static final class Alice extends BossBrain {
        private int dolls;

        @Override String hint() { return "人偶先占侧翼再封路，直冲会遇到交叉线"; }

        @Override Move decide() {
            if (first || bomb) { dolls = 0; return TRAP; }
            if (dolls == 2) { dolls = 0; return changedLane ? PULSE : CROSS_FIRE; }
            if (rushing && last != FADE) return FADE;
            dolls++;
            return edge ? CORNER : hurt ? DOUBLE : dolls == 1 ? GATE : ECHO_SHOT;
        }
    }

    static final class Prismriver extends BossBrain {
        private int solo;

        @Override String hint() { return "三人轮奏，受到压制时提前合奏"; }

        @Override Move decide() {
            if (pressure >= 2 && last != CHORD) return CHORD;
            return switch (solo++ % 4) {
                case 0 -> focus ? AIM : ECHO_SHOT;
                case 1 -> near ? BURST : TRIPLE;
                case 2 -> moving ? PULSE : TRAP;
                default -> grazed ? CROSS_FIRE : CHORD;
            };
        }
    }

    static final class LunasaPrismriver extends BossBrain {
        private int sustain;

        @Override String hint() { return "低音会回响到上一拍的位置"; }

        @Override Move decide() {
            if (last == ECHO_SHOT && (hit || near)) return BAIT;
            if (sustain == 0 && (moving || grazed)) sustain = 2;
            if (sustain > 0) { sustain--; return sustain == 1 ? AIM : ECHO_SHOT; }
            return last == CURTAIN || last == TRAP ? GUARD : low ? TRAP : CURTAIN;
        }
    }

    static final class MerlinPrismriver extends BossBrain {
        private int crescendo;

        @Override String hint() { return "越接近越快，三连音后留有换位间隙"; }

        @Override Move decide() {
            if (hit || bomb) { crescendo = 0; return RANGE; }
            if (++crescendo == 4) { crescendo = 0; return near ? BURST : SCATTER; }
            if (rushing) return INTERCEPT;
            return crescendo == 1 ? VOLLEY : crescendo == 2 ? CHORD : TRIPLE;
        }
    }

    static final class LyricaPrismriver extends BossBrain {
        private boolean offbeat;

        @Override String hint() { return "切换左右声部，反向跑动会改变下一拍"; }

        @Override Move decide() {
            if (first || reversed || dash) offbeat = !offbeat;
            if (last == DOUBLE) return offbeat ? TRAP : PULSE;
            if (hurt || changedLane) return DOUBLE;
            if (round % 3 == 2) return offbeat ? CHORD : ECHO_SHOT;
            return left == offbeat ? SWAP : SPIRAL;
        }
    }

    static final class Youmu extends BossBrain {
        private boolean drawn;

        @Override String hint() { return "半灵先标记残影，二刀之间及时横移"; }

        @Override Move decide() {
            if (drawn) { drawn = false; return near || changedLane ? RETURN : INTERCEPT; }
            if (last == INTERCEPT || last == RETURN) return hit ? FADE : PARRY;
            if (first || far || firing) { drawn = true; return moving ? BLINK : CHARGE; }
            return last == GUARD ? POUNCE : GUARD;
        }
    }

    static final class Yuyuko extends BossBrain {
        private int petals;

        @Override String hint() { return "蝶群在外圈收拢，靠边时别停步"; }

        @Override Move decide() {
            if (bomb) petals = 0;
            if (++petals >= (low ? 3 : 5)) { petals = 0; return edge ? GATE : VORTEX; }
            if (near && last != FADE) return FADE;
            if (grazed) return ECHO_SHOT;
            return petals % 2 == 1 ? FLOWER : focus ? CURTAIN : SPIRAL;
        }
    }

    static final class Ran extends BossBrain {
        private int turns;

        @Override String hint() { return "式神跟随换线次数，连续横移会引出截击"; }

        @Override Move decide() {
            if (changedLane || reversed) turns++;
            if (turns >= 2) { turns = 0; return CORNER; }
            if (last == CORNER || near) return last == REFLECT ? CHARGE : REFLECT;
            if (still > 1) return last == VOLLEY ? GATE : VOLLEY;
            return round % 2 == 0 ? SPIN : PULSE;
        }
    }

    static final class YakumoYukai extends BossBrain {
        private boolean exit;

        @Override String hint() { return "隙间记住上一次站位，换边后留意背侧"; }

        @Override Move decide() {
            if (dash || changedLane || first) exit = !exit;
            if (last == TRAP) return exit ? RETURN : DOUBLE;
            if (before == TRAP) return low ? VORTEX : CROSS_FIRE;
            if (near || edge || firing) return TRAP;
            return round % 2 == 0 ? SWAP : exit ? GATE : FADE;
        }
    }
}
