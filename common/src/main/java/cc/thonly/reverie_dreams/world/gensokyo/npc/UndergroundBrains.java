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

final class UndergroundBrains {
    private UndergroundBrains() {}

    static final class Kisume extends BossBrain {
        private boolean raised;

        @Override String hint() { return "悬停后向上一次站位坠落"; }

        @Override Move decide() {
            if (raised) { raised = false; return moving ? INTERCEPT : POUNCE; }
            if (near && last == POUNCE) return BURST;
            raised = true;
            return hurt || edge ? FADE : AIM;
        }
    }

    static final class KurodaniYamame extends BossBrain {
        private int web;

        @Override String hint() { return "蛛网会记录变向，连续折返时易被封路"; }

        @Override Move decide() {
            if (changedLane || reversed) web += 2;
            if (++web >= 5) { web = 0; return moving ? CORNER : VORTEX; }
            if (near) return last == DOUBLE ? RANGE : DOUBLE;
            return web % 2 == 0 ? TRAP : GATE;
        }
    }

    static final class MizuhashiParsee extends BossBrain {
        private boolean envy;

        @Override String hint() { return "模仿上次侧移，连击后留下反向残影"; }

        @Override Move decide() {
            if (last == DOUBLE) return left ? ECHO_SHOT : SWAP;
            if (hurt && !hit) envy = true;
            if (envy && (grazed || pressure > 1)) { envy = false; return DOUBLE; }
            if (repeats >= 2) return envy ? DOUBLE : PULSE;
            return envy ? REFLECT : focus ? AIM : last == BAIT ? PULSE : BAIT;
        }
    }

    static final class HoshigumaYugi extends BossBrain {
        private int steps;

        @Override String hint() { return "三步压近，第三步会封住闪避方向"; }

        @Override Move decide() {
            if (bomb || last == BURST) { steps = 0; return GUARD; }
            if (++steps % 3 == 0) return near ? BURST : POUNCE;
            if (rushing) return PARRY;
            if (moving && steps % 3 == 2) return INTERCEPT;
            return far ? CHARGE : VORTEX;
        }
    }

    static final class KomeijiSatori extends BossBrain {
        private int reading;

        @Override String hint() { return "观察你的连射与低速习惯，换打法能打乱预判"; }

        @Override Move decide() {
            if (firing) reading |= 1;
            if (focus) reading |= 2;
            if (changedLane || dash) reading |= 4;
            if (reading == 7) { reading = 0; return GATE; }
            if (repeats >= 2) { reading = 0; return moving ? CORNER : REFLECT; }
            if (last == REFLECT) return moving ? LEAD_SHOT : AIM;
            if (pressure > 0) return REFLECT;
            return reading >= 4 ? TRAP : reading >= 2 ? VOLLEY : BAIT;
        }
    }

    static final class KaenbyouRin extends BossBrain {
        private int fires;

        @Override String hint() { return "尸火先沿旧路追击，紧接着本体绕后"; }

        @Override Move decide() {
            if (hit) fires = 0;
            if (last == BLINK) return moving ? RETURN : POUNCE;
            if (++fires >= 3 || near) { fires = 0; return BLINK; }
            return edge ? GATE : fires == 1 ? ECHO_SHOT : CIRCLE;
        }
    }

    static final class ReiujiUtsuh extends BossBrain {
        private int heat;

        @Override String hint() { return "蓄热后定点爆发，降温期间会拉开距离"; }

        @Override Move decide() {
            if (heat >= 5) { heat = -1; return BURST; }
            if (heat < 0) { heat = 0; return RANGE; }
            heat += hurt || firing ? 2 : 1;
            if (far && heat < 4) return LEAD_SHOT;
            return heat < 3 ? CURTAIN : moving ? VOLLEY : AIM;
        }
    }

    static final class KomeijiKoishi extends BossBrain {
        private boolean hidden;

        @Override String hint() { return "被追击时从视线边缘折返，别追着残影跑"; }

        @Override Move decide() {
            if (hidden) { hidden = false; return changedLane || near ? RETURN : BLINK; }
            if (firing || grazed || round % 3 == 1) { hidden = true; return FADE; }
            if (last == RETURN) return BURST;
            return moving ? DOUBLE : CIRCLE;
        }
    }

    static final class Nazrin extends BossBrain {
        private int found;

        @Override String hint() { return "搜寻玩家曾停留的区域，发现后追射"; }

        @Override Move decide() {
            found = dash ? 0 : found + (moving ? 1 : 2);
            if (found >= 4) { found = 0; return near ? PARRY : LEAD_SHOT; }
            if (last == LEAD_SHOT) return VOLLEY;
            return left ? TRAP : moving ? PULSE : AIM;
        }
    }

    static final class TataraKogasa extends BossBrain {
        private int surprises;

        @Override String hint() { return "伞影消失后从反方向突袭，命中后撤离"; }

        @Override Move decide() {
            if (hit) return FADE;
            if (last == FADE || last == DOUBLE) { surprises++; return moving ? BLINK : POUNCE; }
            if (surprises % 2 == 1 && last == POUNCE) return BURST;
            return rushing || edge ? DOUBLE : FADE;
        }
    }

    static final class IchirinUnzan extends BossBrain {
        private boolean fist;

        @Override String hint() { return "拳风先封侧翼，再向中央合拢"; }

        @Override Move decide() {
            if (first) fist = true;
            if (last == GATE || last == CORNER) return fist ? CHARGE : INTERCEPT;
            if (last == CHARGE || last == INTERCEPT) { fist = !fist; return near ? BURST : TRIPLE; }
            return moving == fist ? CORNER : GATE;
        }
    }

    static final class MizuhashiMurasa extends BossBrain {
        private int tide;

        @Override String hint() { return "锚落点锁定后再横移，退得太远会被追击"; }

        @Override Move decide() {
            if (dash || fleeing) return last == INTERCEPT ? GATE : INTERCEPT;
            if (++tide % 4 == 0) return low ? VORTEX : POUNCE;
            if (last == TRAP) return moving ? VOLLEY : BURST;
            return near ? BAIT : TRAP;
        }
    }

    static final class ToramaruShou extends BossBrain {
        private int light;

        @Override String hint() { return "宝塔按直线蓄光，连续擦弹会分散光束"; }

        @Override Move decide() {
            if (grazed || hurt || last == CROSS_FIRE || last == REFLECT) light++;
            if (light >= 2) { light = 0; return SCATTER; }
            if (last == AIM) return moving ? LEAD_SHOT : PULSE;
            if (firing && near) return REFLECT;
            return edge ? CROSS_FIRE : AIM;
        }
    }

    static final class HijiriByakuren extends BossBrain {
        private int boost;

        @Override String hint() { return "蓄势后连续突进，越接近击破越难拉开"; }

        @Override Move decide() {
            if (boost > 0) { boost--; return reversed || near ? RETURN : INTERCEPT; }
            if (last == GUARD || low && firing) { boost = low ? 2 : 1; return CHARGE; }
            if (grazed && last != PARRY) return PARRY;
            return far && last != BLINK ? BLINK : GUARD;
        }
    }

    static final class HoujuuNue extends BossBrain {
        private int form;

        @Override String hint() { return "攻击会根据上一次命中改变形态"; }

        @Override Move decide() {
            if (hit || reversed || first) form = (form + 1) % 3;
            if (bomb) return DOUBLE;
            if (round % 3 == 2) return near ? SWAP : TRAP;
            return switch (form) {
                case 0 -> focus ? AIM : SPIN;
                case 1 -> moving ? CORNER : SCATTER;
                default -> hurt ? RETURN : PULSE;
            };
        }
    }

    static final class MiyakoYoshika extends BossBrain {
        private int hunger;

        @Override String hint() { return "尸气积蓄时保持距离，再生后会持续追击"; }

        @Override Move decide() {
            if (hit) { hunger = 0; return GUARD; }
            if (enhanced && first) return BURST;
            if (++hunger % 3 == 0) return near ? POUNCE : INTERCEPT;
            if (pressure > 1) return PARRY;
            return enhanced || fleeing ? CHARGE : TRIPLE;
        }
    }

    static final class KakuSeiga extends BossBrain {
        private boolean passage;

        @Override String hint() { return "穿墙残影与本体交替出手，注意上一处方位"; }

        @Override Move decide() {
            if (last == SWAP || last == BLINK) return edge ? ECHO_SHOT : TRAP;
            if (last == TRAP) return hurt ? REFLECT : DOUBLE;
            if (moving || bomb) passage = !passage;
            return passage ? SWAP : BLINK;
        }
    }

    static final class SogaNoToziko extends BossBrain {
        private int thunder;

        @Override String hint() { return "雷击会沿同一侧逐步逼近，换边能重置追踪"; }

        @Override Move decide() {
            if (changedLane && last != CROSS_FIRE) { thunder = 0; return CROSS_FIRE; }
            if (thunder++ >= 2) { thunder = 0; return moving ? LEAD_SHOT : TRIPLE; }
            return near ? SWAP : thunder == 1 ? SPIRAL : VOLLEY;
        }
    }

    static final class MononobeNoFuto extends BossBrain {
        private int wheels;

        @Override String hint() { return "火轮交替顺逆回转，靠边后会封住退路"; }

        @Override Move decide() {
            if (last == VORTEX) return fleeing ? INTERCEPT : FLOWER;
            if (edge && last != TRAP) return TRAP;
            if (++wheels % 3 == 0) return VORTEX;
            return left != (wheels % 2 == 0) ? SPIN : CIRCLE;
        }
    }

    static final class ToyosatomimiNoMiko extends BossBrain {
        private int voices;

        @Override String hint() { return "聆听连射与冲刺，积累三次后集中回应"; }

        @Override Move decide() {
            voices += (firing ? 1 : 0) + (dash ? 2 : 0);
            if (voices >= 3) { voices = 0; return near ? PARRY : CROSS_FIRE; }
            if (last == CHORD) return low ? TRIPLE : AIM;
            return grazed ? REFLECT : CHORD;
        }
    }

    static final class HutatsuiwaMamizou extends BossBrain {
        private Move disguise = SPIN;

        @Override String hint() { return "幻化会复现上一轮攻势，识破后本体换边"; }

        @Override Move decide() {
            if (last == DOUBLE) return disguise;
            if (reversed || hurt) { disguise = near ? BURST : firing ? VOLLEY : CIRCLE; return DOUBLE; }
            if (edge) return FADE;
            return round % 2 == 0 ? SWAP : GATE;
        }
    }

    static final class Wakasagihime extends BossBrain {
        private boolean rising;

        @Override String hint() { return "水波涨落时改变射击角度，近身会激起涟漪"; }

        @Override Move decide() {
            if (first || changedLane || round % 3 == 2) rising = !rising;
            if (near) return last == BURST ? RANGE : BURST;
            if (grazed) return VORTEX;
            return rising ? moving ? CHORD : SPIRAL : left ? CURTAIN : CIRCLE;
        }
    }

    static final class Sekibanki extends BossBrain {
        private int heads;

        @Override String hint() { return "分离的头部保留旧瞄准点，本体在另一侧补射"; }

        @Override Move decide() {
            if (heads >= 3 || bomb) { heads = 0; return ECHO_SHOT; }
            if (last == ECHO_SHOT) return rushing ? BAIT : SWAP;
            heads++;
            return moving ? CORNER : heads == 2 ? DOUBLE : CROSS_FIRE;
        }
    }

    static final class ImaizumiKagerou extends BossBrain {
        private boolean second;

        @Override String hint() { return "蓄力扑向侧移落点，受伤后会二次扑击"; }

        @Override Move decide() {
            if (second) { second = false; return hit ? FADE : RETURN; }
            if (last == BAIT || (fleeing || far) && last != POUNCE) { second = hurt || low; return POUNCE; }
            if (rushing && last != PARRY) return PARRY;
            return last == POUNCE ? CIRCLE : BAIT;
        }
    }

    static final class TsukumoBenben extends BossBrain {
        private int strings;

        @Override String hint() { return "长音先铺开，短音会沿旧位置回响"; }

        @Override Move decide() {
            if (reversed && last != ECHO_SHOT || last == CHORD) return ECHO_SHOT;
            if (++strings % 3 == 0) return focus ? GATE : PULSE;
            return moving ? CHORD : low ? SCATTER : CURTAIN;
        }
    }

    static final class TsukumoYatsuhashi extends BossBrain {
        private int notes;

        @Override String hint() { return "短音逐拍追射，变向会切换到交叉拨弦"; }

        @Override Move decide() {
            if ((changedLane || dash) && last != CROSS_FIRE) { notes = 0; return CROSS_FIRE; }
            if (++notes % 4 == 0) return hit ? FLOWER : CHORD;
            return notes % 2 == 0 ? PULSE : edge ? LEAD_SHOT : TRIPLE;
        }
    }

    static final class KijinSeijia extends BossBrain {
        private boolean flipped;

        @Override String hint() { return "反向移动会互换追击与后退，避免反复横跳"; }

        @Override Move decide() {
            if (reversed || bomb || first) flipped = !flipped;
            if (last == REFLECT) return flipped ? RETURN : DOUBLE;
            if (hurt || round % 3 == 2) return REFLECT;
            return near == flipped ? INTERCEPT : moving ? BAIT : SWAP;
        }
    }

    static final class HorikawaRaiko extends BossBrain {
        private int beat;

        @Override String hint() { return "四拍鼓点在末拍爆发，擦弹后会切入切分音"; }

        @Override Move decide() {
            if (grazed && last != PULSE) return PULSE;
            return switch (beat++ % 4) {
                case 0 -> TRIPLE;
                case 1 -> near ? PARRY : CHORD;
                case 2 -> dash ? ECHO_SHOT : SWAP;
                default -> edge ? CROSS_FIRE : BURST;
            };
        }
    }
}
