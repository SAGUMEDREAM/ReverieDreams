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

final class RainbowBrains {
    private RainbowBrains() {}

    static final class Seiran extends BossBrain {
        private boolean prepared;

        @Override String hint() { return "狙击后转移阵地，换线时留意下一发"; }

        @Override Move decide() {
            if (prepared) { prepared = false; return reversed ? GATE : LEAD_SHOT; }
            if (near && last != SWAP) return SWAP;
            prepared = moving || firing;
            return edge ? CORNER : last == AIM ? FADE : AIM;
        }
    }

    static final class Ringo extends BossBrain {
        private int reserve;

        @Override String hint() { return "连续防守会积蓄能量，蓄满后转为连射"; }

        @Override Move decide() {
            if (reserve >= 3) { reserve = 0; return near ? BURST : TRIPLE; }
            if (hit) return FLOWER;
            reserve += hurt ? 2 : 1;
            return firing ? REFLECT : last == GUARD ? AIM : GUARD;
        }
    }

    static final class DoremySweet extends BossBrain {
        private Move dream = CURTAIN;

        @Override String hint() { return "梦境重演之前的路线，擦弹后会叠加残影"; }

        @Override Move decide() {
            if (last == DOUBLE) return dream;
            if (round % 3 == 2 || grazed) { dream = before == null || before == DOUBLE ? FLOWER : before; return DOUBLE; }
            if (near) return FADE;
            return moving ? CIRCLE : focus ? TRAP : SCATTER;
        }
    }

    static final class KisinSagume extends BossBrain {
        private boolean inverted;

        @Override String hint() { return "命中与被击会翻转攻守，观察上一次结果"; }

        @Override Move decide() {
            if (hit != hurt) inverted = !inverted;
            if (last == BAIT || last == POUNCE) return inverted ? CROSS_FIRE : REFLECT;
            if (near) return inverted ? POUNCE : BAIT;
            if (round % 2 == 0) return inverted ? RANGE : LEAD_SHOT;
            return inverted ? SPIRAL : GATE;
        }
    }

    static final class Clownpiece extends BossBrain {
        private int torch;

        @Override String hint() { return "火炬随擦弹升温，闪避会引出急速绕行"; }

        @Override Move decide() {
            if (bomb) { torch = 0; return SPIN; }
            torch += grazed ? 3 : 1;
            if (torch >= 5) { torch = 0; return near ? BURST : VORTEX; }
            if (dash || changedLane) return BLINK;
            return torch % 2 == 0 ? CIRCLE : low ? TRIPLE : SCATTER;
        }
    }

    static final class Junko extends BossBrain {
        private int rings;

        @Override String hint() { return "弹环逐层收紧，找准空隙后小幅移动"; }

        @Override Move decide() {
            if (first) rings = 0;
            if (rushing && last != GATE) return GATE;
            if (++rings >= (grazed ? 2 : 4)) { rings = 0; return focus ? AIM : VORTEX; }
            return rings == 1 ? FLOWER : rings == 2 ? SPIN : CURTAIN;
        }
    }

    static final class HecatiaLapislazuli extends BossBrain {
        private int realm;

        @Override String hint() { return "三界轮转，每一界都有独立的追击和收招"; }

        @Override Move decide() {
            if (first || round % 2 == 0 || bomb) realm = (realm + 1) % 3;
            return switch (realm) {
                case 0 -> near ? BURST : last == VORTEX ? RANGE : VORTEX;
                case 1 -> changedLane ? ECHO_SHOT : last == FADE ? DOUBLE : FADE;
                default -> edge ? CORNER : firing ? PARRY : INTERCEPT;
            };
        }
    }

    static final class EternityLarva extends BossBrain {
        private int scales;

        @Override String hint() { return "鳞粉沿移动方向散开，聚集后会突然靠近"; }

        @Override Move decide() {
            if (last == POUNCE) return SCATTER;
            if (grazed || moving || near) scales++;
            if (scales >= 3) { scales = 0; return POUNCE; }
            return near ? CIRCLE : round % 2 == 0 ? FLOWER : CHORD;
        }
    }

    static final class SakataNemuno extends BossBrain {
        private boolean warned;

        @Override String hint() { return "守在自己的半场，越界会触发反击"; }

        @Override Move decide() {
            if (!near && !rushing) warned = false;
            if (warned) return last == CHARGE ? BURST : CHARGE;
            if (rushing || near) { warned = true; return GUARD; }
            return firing && last != PARRY ? PARRY : far && last != VOLLEY ? VOLLEY : last == AIM ? CURTAIN : AIM;
        }
    }

    static final class KomanoAunn extends BossBrain {
        private boolean guardian;

        @Override String hint() { return "守门时左右呼应，冲过中线会被拦截"; }

        @Override Move decide() {
            if (first || changedLane || last == REFLECT) guardian = !guardian;
            if (rushing || near) return last == PARRY ? RETURN : PARRY;
            if (last == GATE) return guardian ? CHORD : CROSS_FIRE;
            return left == guardian || focus ? GATE : REFLECT;
        }
    }

    static final class YataderaNarumi extends BossBrain {
        private int seals;

        @Override String hint() { return "静止时结印，受击后改变落点"; }

        @Override Move decide() {
            if (hurt) { seals = 0; return last == REFLECT ? SWAP : REFLECT; }
            if (++seals == 3) { seals = 0; return focus ? TRAP : VOLLEY; }
            if (near) return RANGE;
            return seals == 1 ? GUARD : AIM;
        }
    }

    static final class NishidaSatono extends BossBrain {
        private int steps;

        @Override String hint() { return "舞步跟随横移，偶数拍会从旧位置回击"; }

        @Override Move decide() {
            if (moving || last == CHORD || last == SPIRAL) steps++;
            if (changedLane && last != PULSE) return PULSE;
            if (steps % 2 == 0 && last != ECHO_SHOT) return ECHO_SHOT;
            return near ? FADE : steps % 3 == 1 ? SPIRAL : CHORD;
        }
    }

    static final class TeireidaMai extends BossBrain {
        private int turns;

        @Override String hint() { return "舞步与玩家反向，三拍后突然切入"; }

        @Override Move decide() {
            if (dash || ++turns % 3 == 0) return edge ? CORNER : CHARGE;
            if (last == CHARGE) return BURST;
            return left ? SWAP : moving ? PULSE : TRIPLE;
        }
    }

    static final class MataraOkina extends BossBrain {
        private boolean door;

        @Override String hint() { return "后门记住上次离开的方位，展开后防备折返"; }

        @Override Move decide() {
            if (door) { door = false; return changedLane ? DOUBLE : RETURN; }
            if (first || firing || round % 3 == 2) { door = true; return near ? FADE : SWAP; }
            if (enhanced && grazed) return VORTEX;
            return moving ? TRAP : FLOWER;
        }
    }

    static final class EbisuEika extends BossBrain {
        private int stones;

        @Override String hint() { return "石塔层层累积，受击会使碎石提前散开"; }

        @Override Move decide() {
            if (hurt && stones > 0) { stones = 0; return SCATTER; }
            if (++stones >= 4) { stones = 0; return edge ? CORNER : VOLLEY; }
            return stones == 2 ? GUARD : near ? RANGE : FLOWER;
        }
    }

    static final class UshizakiUrumi extends BossBrain {
        private int weight;

        @Override String hint() { return "水流将退路夹住，靠近后提防反扑"; }

        @Override Move decide() {
            weight = fleeing || edge ? weight + 2 : weight + 1;
            if (weight >= 5) { weight = 0; return POUNCE; }
            if (last == POUNCE) return hit ? FADE : BURST;
            return near ? PARRY : moving ? GATE : VORTEX;
        }
    }

    static final class NiwatariKutaka extends BossBrain {
        private boolean open;

        @Override String hint() { return "守住通道后轮流试探两侧，冲刺会被追击"; }

        @Override Move decide() {
            if (dash) { open = false; return INTERCEPT; }
            if (last == GATE) { open = true; return left ? SPIRAL : CIRCLE; }
            if (near || firing) return GATE;
            if (open) { open = false; return CHORD; }
            return round % 2 == 0 ? GUARD : SPIN;
        }
    }

    static final class KitchoYachie extends BossBrain {
        private int debt;

        @Override String hint() { return "反击根据压制程度变化，佯退后不要急追"; }

        @Override Move decide() {
            debt = hit ? 0 : debt + (hurt ? 2 : 1);
            if (debt >= 4) { debt = 0; return moving ? CORNER : GATE; }
            if (last == BAIT) return rushing ? RETURN : REFLECT;
            return firing || near ? BAIT : AIM;
        }
    }

    static final class JoutouguMayumi extends BossBrain {
        private int rank;

        @Override String hint() { return "先列阵再齐射，蓄势时侧移避开射线"; }

        @Override Move decide() {
            if (near && last != PARRY) return PARRY;
            if (last == PARRY) return CHARGE;
            if (++rank % 3 == 0) return focus ? TRIPLE : VOLLEY;
            return rank % 3 == 1 ? GATE : moving ? LEAD_SHOT : AIM;
        }
    }

    static final class HaniyasushinKeiki extends BossBrain {
        private int statues;

        @Override String hint() { return "雕像从两翼逐步完成，集中火力能改变阵型"; }

        @Override Move decide() {
            if (pressure > 1 && last != REFLECT) { statues = 0; return REFLECT; }
            if (++statues >= 4) { statues = 0; return CROSS_FIRE; }
            if (near) return FADE;
            return statues == 2 ? TRAP : moving ? CORNER : FLOWER;
        }
    }

    static final class KurokomaSaki extends BossBrain {
        private int momentum;

        @Override String hint() { return "直线冲锋会积累速度，转向后留心回马枪"; }

        @Override Move decide() {
            if ((reversed || hit) && last != RETURN) { momentum = 0; return RETURN; }
            if (++momentum >= 3) { momentum = 0; return near ? BURST : POUNCE; }
            if (edge) return BLINK;
            return momentum == 1 ? CHARGE : INTERCEPT;
        }
    }

    static final class GoutokuziMike extends BossBrain {
        private boolean invite;

        @Override String hint() { return "在招手与驱赶间切换，保持适中距离"; }

        @Override Move decide() {
            if (first || hit || changedLane || last == DOUBLE) invite = !invite;
            if (near) { invite = false; return last == RANGE ? PULSE : RANGE; }
            if (far) { invite = true; return last == BAIT ? INTERCEPT : BAIT; }
            return invite ? DOUBLE : round % 2 == 0 ? FADE : FLOWER;
        }
    }

    static final class YamashiroTakane extends BossBrain {
        private int ambush;

        @Override String hint() { return "山道伏击会根据你的撤退路线移位"; }

        @Override Move decide() {
            if (fleeing || edge || last == DOUBLE) ambush++;
            if (ambush >= 2) { ambush = 0; return BLINK; }
            if (last == BLINK) return moving ? LEAD_SHOT : TRAP;
            if (rushing) return DOUBLE;
            return round % 2 == 1 ? GATE : CORNER;
        }
    }

    static final class KomakusaSannyo extends BossBrain {
        private int haze;

        @Override String hint() { return "烟幕累积后从侧翼射击，注意视野边缘"; }

        @Override Move decide() {
            if (dash) haze = 0;
            if (++haze % 4 == 0) return near ? SWAP : CORNER;
            if (last == CORNER) return ECHO_SHOT;
            return focus ? VORTEX : haze % 2 == 1 ? CURTAIN : CIRCLE;
        }
    }

    static final class TamatsukuriMisumaru extends BossBrain {
        private boolean inner;

        @Override String hint() { return "勾玉沿镜像轨道排列，换边会交换内外圈"; }

        @Override Move decide() {
            if (changedLane || grazed || first) inner = !inner;
            if (round % 3 == 2) return inner ? GATE : CROSS_FIRE;
            if (near) return inner ? PARRY : RANGE;
            return inner ? SPIN : firing ? REFLECT : FLOWER;
        }
    }

    static final class KudamakiTsukasa extends BossBrain {
        private int tricks;

        @Override String hint() { return "佯退引诱追击，连续追击会触发残影夹攻"; }

        @Override Move decide() {
            if (last == BAIT && (near || rushing)) { tricks++; return DOUBLE; }
            if (tricks >= 2 || pressure >= 2) { tricks = 0; return last == CROSS_FIRE ? FADE : CROSS_FIRE; }
            if (last == DOUBLE) return ECHO_SHOT;
            return last == BAIT ? BLINK : firing || round % 2 == 0 ? BAIT : FADE;
        }
    }

    static final class IizunamaruMegumu extends BossBrain {
        private int sights;

        @Override String hint() { return "高空锁点后俯冲，连续开火会招来绕侧"; }

        @Override Move decide() {
            if (last == POUNCE) return SWAP;
            if (pressure > 1 && last != BLINK) return BLINK;
            if (++sights % 3 == 0 || far) return POUNCE;
            return sights % 2 == 1 ? AIM : reversed ? GATE : LEAD_SHOT;
        }
    }

    static final class TenkyuChimata extends BossBrain {
        private int trades;

        @Override String hint() { return "虹色弹幕会跟随攻防交换改变节奏"; }

        @Override Move decide() {
            if (firing || grazed) trades++;
            if (trades >= 4 || bomb) { trades = 0; return edge ? CROSS_FIRE : SCATTER; }
            if (hit && last != GUARD) return GUARD;
            if (last == FLOWER) return hurt ? REFLECT : SPIRAL;
            return trades % 2 == 0 ? FLOWER : CHORD;
        }
    }

    static final class HimemushiMomoyo extends BossBrain {
        private int tunnels;

        @Override String hint() { return "矿脉沿旧站位破裂，连续停步后会遭到猛扑"; }

        @Override Move decide() {
            if (still >= 2 && last != POUNCE) return POUNCE;
            if (last == POUNCE) return hit ? BURST : RETURN;
            if (moving || hurt) tunnels++;
            if (tunnels >= 3) { tunnels = 0; return INTERCEPT; }
            return edge ? TRAP : near ? CHARGE : VOLLEY;
        }
    }
}
