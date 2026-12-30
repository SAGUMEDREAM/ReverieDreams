"""Project the original altar weapons and their in-flight models into the Paper pack."""
import argparse
from copy import deepcopy
from dataclasses import dataclass
from pathlib import Path

from content_sources import CONFIGURATION, MOD, ROOT, definitions, read_json, resources
from pack_fragments import sync_fragments

LOCALES = ("zh_cn", "en_us", "ja_jp", "zh_tw")


@dataclass(frozen=True)
class Sword:
    path: str
    factory: str
    durability: int
    enchantability: int
    attack: float
    speed: float
    cooldown: int
    repair: str
    parent: str = "handheld"


SWORDS = (
    Sword("magic_broom", "MagicBroom(1f, -2.4f, props)", 600, 10, 3.0, -2.4000000953674316, 0,
          "power_block", "custom"),
    Sword("hakurei_cane", "HakureiCane(1f, -2.4f, props)", 250, 5, 4.5, -2.4000000953674316, 5,
          "minecraft:iron_ingot"),
    Sword("horai-dama_no_eda", "HoraiDamaNoEdaItem(0, 0, props)", 300, 5, 4.5, -2.4000000953674316, 100,
          "orb", "generated"),
    Sword("knife", "Knife(0.5f, 0.4f, props.stacksTo(1)", 240, 18, 5.0, -1.600000023841858, 40,
          "silver_tool_materials"),
    Sword("yuka_flower_umbrella", "YukaFlowerUmbrella(1f, -2.4f, props)", 800, 10, 6.5, -2.4000000953674316, 100,
          "silver_tool_materials", "custom"),
    Sword("ibukiho", "Ibukiho(1f, -2.4f, props.useCooldown(130f)", 1561, 10, 6.5, -2.4000000953674316, 2600,
          "#minecraft:wart_blocks"),
    Sword("wind_blessing_cane", "WindBlessingCane(1f, -2.4f, props)", 250, 5, 4.5, -2.4000000953674316, 7200,
          "#minecraft:iron_tool_materials"),
    Sword("sword_of_hisou", "SwordOfHisou(2.5f, -2.4f, props)", 1200, 12, 6.5, -2.4000000953674316, 0, "peach"),
)
# The upstream gohei lore still reverses the crouch check in HakureiCane.use.
GOHEI = ("右键发射中路御札。潜行时最多三路，对首领增伤 15%。每路消耗 1 Power，连发三波。",
         "Fire three waves down the middle. Sneak for up to three lanes and 15% more damage to bosses. Each lane costs 1 Power.",
         "中央に御札を3回放つ。スニーク中は最大3列、ボスへのダメージが15%増える。1列につき1 Powerを消費。",
         "右鍵發射中路御札。潛行時最多三路，對首領增傷 15%。每路消耗 1 Power，連發三波。")
# The current English, Japanese and Traditional Chinese strings understate both amplifiers.
PARASOL = ("按住右键撑伞，获得速度 III 与抗性 II，持续 2 秒。",
           "Hold use for Speed III and Resistance II for up to 2 seconds.",
           "右クリック長押しで最大2秒間、移動速度上昇 III と耐性 II を得る。",
           "按住右鍵撐傘，獲得速度 III 與抗性 II，持續 2 秒。")
GUNGNIR = ("按住右键架枪进入冲锋后，保持右键并按换手键投掷。",
           "Hold use to charge, then press swap hands while charging to throw.",
           "使用を長押しして突進を始め、押したまま持ち替えキーで投げる。",
           "按住右鍵架槍進入衝鋒後，保持右鍵並按換手鍵投擲。")
LORE = {
    "magic_broom": (
        (None, "Use on a block to place the broom, then ride it to fly.", "ブロックに使用してほうきを置き、乗って飛行する。", "右鍵方塊放出掃帚，可騎乘飛行。"),
        (None, "Deals bonus damage when attacking while falling.", "落下中に攻撃すると追加ダメージを与える。", "下落時攻擊可造成額外傷害。"),
    ),
    "bagua_furnace": (
        (None, "Use to launch a magic fireball.", "使用すると魔法の火球を放つ。", "右鍵發射魔法火球。"),
        (None, "Sneak and hold use to deploy the furnace.", "スニークしながら長押しすると八卦炉を設置する。", "潛行按住右鍵，蓄力放出八卦爐。"),
    ),
    "manpozuchi": (
        (None, "Sneak and use to shrink yourself or a creature.", "スニークしながら使うと自分や生物を小さくする。",
         "潛行使用可縮小自己或目標生物。"),
        (None, "Keep using it to return to normal size.", "繰り返すと元の大きさに戻る。", "反覆使用可以恢復原本大小。"),
        (None, "Smash from above to knock others back. Damage caps at 12 blocks of fall.",
         "落下攻撃で周囲を吹き飛ばす。ダメージは落下距離12ブロックが上限。", "下落重擊震退周圍生物，傷害最多按 12 格落差計算。"),
    ),
    "cursed_decoy_doll": (
        (None, "Use on a block to place a decoy.", "ブロックに使うと囮を置く。", "對方塊使用以放出替身。"),
        (None, "Gain Invisibility and Speed to escape.", "一時的に透明化と移動速度上昇を得る。", "短暫隱身並加速，便於脫身。"),
    ),
    "gungnir": (GUNGNIR,),
    "nue_trident": ((None, "Mine with it or hold use to throw.",
                     "採掘に使えるほか、使用を長押しして投げられる。", "可當工具挖掘，也可蓄力投擲。"),),
    "wind_blessing_cane": (
        (None, "Hits may launch a wind charge.", "命中時に確率で風弾を放つ。", "攻擊有機率喚出風彈。"),
        (None, "In rain, sneak and hold use for 5 seconds to pray.",
         "雨天時、スニークしながら5秒間使用すると祈願する。", "雨天潛行按住右鍵 5 秒祈福。"),
        (None, "Spend 5 hunger to give allies Luck II and 60s of Regeneration I.",
         "満腹度を5消費し、味方に幸運 II と60秒間の再生能力 I を付与する。", "消耗飽食度，為友方提供幸運 II 和 60 秒再生 I。"),
    ),
    "vaisravanas_pagoda": (
        ("右键发射扇形激光。", "Use to fire a fan of golden lasers.", "使用すると扇状に金色のレーザーを放つ。", "右鍵發射扇形雷射。"),
        (None, None, None, None),
        (None, None, None, None),
    ),
    "yuka_flower_umbrella": (
        PARASOL,
        (None, "Erases frontal danmaku and reflects incoming projectiles. 5s cooldown.",
         "正面の弾幕を消し、通常の飛び道具を反射する。クールダウン5秒。", "消除正面彈幕並反彈普通投射物。冷卻 5 秒。"),
    ),
    "tengu_shield": ((None, "Hold use to block frontal attacks after 0.35 seconds.",
                      "右クリック長押しで0.35秒後に正面からの攻撃を防ぐ。", "按住右鍵舉盾，0.35 秒後可格擋正面攻擊。"),),
    "ibukiho": (
        (None, "Drink for Strength, Speed and Jump Boost.", "飲むと攻撃力上昇、移動速度上昇、跳躍力上昇を得る。", "按住右鍵飲酒，獲得力量、速度與跳躍。"),
        (None, "Also causes Nausea.", "同時に吐き気を催す。", "醉酒也會帶來反胃。"),
    ),
    "sword_of_hisou": (
        (None, "Hits may call down lightning.", "命中時に確率で雷を落とす。", "命中時有機率引來雷擊。"),
        (None, "In rain, hits may also fire a wind charge once per second.",
         "雨天時はさらに確率で風弾を放つ。発動間隔は最低1秒。", "雨天攻擊還可能喚出風彈，觸發間隔至少 1 秒。"),
    ),
    "hakurei_cane": (GOHEI,),
    "horai-dama_no_eda": (
        (None, "Use to fire three waves of fireballs in three directions.", "使用すると3方向に火弾を3回放つ。", "右鍵連續發射三路火彈。"),
        (None, "Hits set the target on fire.", "命中した相手を炎上させる。", "命中後點燃目標。"),
    ),
    "knife": ((None, "Use to throw a fan of knives.", "使用すると扇状にナイフを投げる。", "右鍵投出一排飛刀。"),),
}


def sword(weapon, base, model, name, lines):
    # Share the standard sword's native tool rules, attributes, attack wear and CE mining settings.
    item = deepcopy(base)
    item["model"] = model
    item["behavior"] = {"type": f"{MOD}:special_weapon"}
    data = item["data"]
    data["item_name"] = f"<!i><lang:{name}>"
    data["lore"] = [f"<!i><gray><lang:{line}>" for line in lines]
    components = data["components"]
    components["minecraft:max_damage"] = weapon.durability
    components["minecraft:enchantable"]["value"] = weapon.enchantability
    if weapon.cooldown:
        components["minecraft:use_cooldown"] = {"seconds": weapon.cooldown / 20,
                                                 "cooldown_group": f"{MOD}:{weapon.path}"}
    for attr in components["minecraft:attribute_modifiers"]:
        attr["amount"] = {"minecraft:attack_damage": weapon.attack, "minecraft:attack_speed": weapon.speed}[attr["type"]]
    if weapon.repair.startswith("#minecraft:"):
        components["minecraft:repairable"]["items"] = weapon.repair
        item["settings"].pop("respect_repairable_component", None)
    elif weapon.repair.startswith("minecraft:"):
        components["minecraft:repairable"]["items"] = [weapon.repair]
        item["settings"].pop("respect_repairable_component", None)
    if weapon.path != "knife":
        item["settings"]["tags"].remove(f"{MOD}:silver_item")
    if weapon.path in ("sword_of_hisou", "ibukiho"):
        del item["behavior"]
    if weapon.path in ("yuka_flower_umbrella", "ibukiho"):
        components["minecraft:damage_resistant"] = {"types": "#minecraft:is_fire"}
    if weapon.path == "wind_blessing_cane":
        components["minecraft:consumable"] = {
            "consume_seconds": 5.0, "animation": "bow", "sound": "minecraft:intentionally_empty",
            "has_consume_particles": False,
        }
    if weapon.path == "ibukiho":
        # Upstream Consumable.builder defaults to EAT and appends a drink sound on completion.
        data["food"] = {"nutrition": 0, "saturation": 0.0, "can_always_eat": True}
        components["minecraft:consumable"] = {
            "consume_seconds": 3.0, "animation": "eat", "sound": "minecraft:entity.generic.eat",
            "has_consume_particles": True,
            "on_consume_effects": [
                {"type": "minecraft:play_sound", "sound": "minecraft:entity.generic.drink"},
                {"type": "minecraft:apply_effects", "effects": [
                    {"id": f"minecraft:{kind}", "duration": 1200}
                    for kind in ("strength", "speed", "jump_boost", "nausea")]},
            ],
        }
    return item


def parasol(item, spear):
    # Item.Properties.spear(...) followed by sword(...). Preserve jab, reach, charge and thrust,
    # while keeping the sword's tool rules, attack modifiers and mining wear.
    item["material"] = spear["material"]
    tags = item["settings"]["tags"]
    tags.extend(tag for tag in spear["settings"]["tags"] if tag.startswith("minecraft:") and tag not in tags)
    components = item["data"]["components"]
    kinetic = deepcopy(spear["data"]["components"]["minecraft:kinetic_weapon"])
    kinetic.update(delay_ticks=8, damage_multiplier=1.2)
    kinetic["dismount_conditions"].update(max_duration_ticks=50, min_speed=7.0)
    kinetic["knockback_conditions"].update(max_duration_ticks=110, min_speed=5.1)
    kinetic["damage_conditions"].update(max_duration_ticks=175, min_relative_speed=4.6)
    components["minecraft:kinetic_weapon"] = kinetic
    components["minecraft:swing_animation"] = {"type": "stab", "duration": 23}
    return item


def shield(model, name, lines):
    return {
        "material": "shield",
        "data": {
            "item_name": f"<!i><lang:{name}>",
            "lore": [f"<!i><gray><lang:{line}>" for line in lines],
            "components": {
                "minecraft:max_stack_size": 1, "minecraft:max_damage": 600, "minecraft:damage": 0,
                "minecraft:repairable": {"items": "#minecraft:iron_tool_materials"},
                "minecraft:equippable": {"slot": "offhand", "swappable": False},
                "minecraft:blocks_attacks": {
                    "block_delay_seconds": 0.35, "disable_cooldown_scale": 1.0,
                    "damage_reductions": [{"horizontal_blocking_angle": 90.0, "base": 0.0, "factor": 1.0}],
                    "item_damage": {"threshold": 3.0, "base": 1.0, "factor": 1.0},
                    "bypassed_by": "#minecraft:bypasses_shield",
                    "block_sound": "minecraft:item.shield.block", "disabled_sound": "minecraft:item.shield.break",
                },
                "minecraft:break_sound": "minecraft:item.shield.break",
            },
        },
        "model": model,
        "settings": {"enchantable": True, "tags": ["minecraft:enchantable/durability", "minecraft:enchantable/vanishing"]},
    }


def thrown_weapon(path, base, dispatch, name, lines, min_tool):
    item = deepcopy(base)
    item.update(dispatch)
    item["behavior"] = {"type": f"{MOD}:special_weapon"}
    data = item["data"]
    data["item_name"] = f"<!i><lang:{name}>"
    data["lore"] = [f"<!i><gray><lang:{line}>" for line in lines]
    settings = item["settings"]
    settings.pop("respect_repairable_component", None)
    settings["tags"].remove(f"{MOD}:silver_item")
    components = data["components"]
    components["minecraft:repairable"] = {"items": "#minecraft:netherite_tool_materials"}
    if path == "gungnir":
        components["minecraft:max_damage"] = 1561
        components["minecraft:enchantable"]["value"] = 11
        components["minecraft:swing_animation"] = {"type": "stab", "duration": 19}
        kinetic = components["minecraft:kinetic_weapon"]
        kinetic.update(delay_ticks=10, damage_multiplier=1.3)
        kinetic["dismount_conditions"].update(max_duration_ticks=52, min_speed=8.0)
        kinetic["knockback_conditions"].update(max_duration_ticks=135, min_speed=5.1)
        kinetic["damage_conditions"].update(max_duration_ticks=325, min_relative_speed=4.8)
        damage, speed = 5.800000190734863, -2.9473683834075928
    else:
        # NueTrident passes its settings to MiningToolItem. Its final .tool(...) call
        # overwrites the earlier trident and sword attributes, mining rules and attack wear.
        item["material"] = "paper"
        settings["tags"] = ["minecraft:enchantable/durability", "minecraft:enchantable/trident",
                            "minecraft:enchantable/vanishing"]
        settings["break_power"] = 0
        components["minecraft:max_damage"] = 450
        components["minecraft:enchantable"]["value"] = 1
        components["minecraft:tool"]["rules"] = [
            {"blocks": min_tool, "correct_for_drops": False},
            {"blocks": list(min_tool), "speed": 4.5, "correct_for_drops": True},
        ]
        components["minecraft:tool"]["can_destroy_blocks_in_creative"] = False
        components["minecraft:consumable"] = {
            "consume_seconds": 3600.0, "animation": "spear", "sound": "minecraft:intentionally_empty",
            "has_consume_particles": False,
        }
        damage, speed = 9.0, -2.799999952316284
    for modifier in components["minecraft:attribute_modifiers"]:
        modifier["amount"] = {"minecraft:attack_damage": damage, "minecraft:attack_speed": speed}[modifier["type"]]
    return item


def mallet(pickaxe, model, name, lines):
    # Use MaceItem for the native smash and knockback. ManpozuchiItem's constructor
    # applies wooden pickaxe tool rules, not the unused constants at the top of its class.
    item = deepcopy(pickaxe)
    item.update(material="mace", model=model, behavior={"type": f"{MOD}:special_weapon"})
    settings = item["settings"]
    settings["tags"].remove(f"{MOD}:silver_item")
    settings.pop("respect_repairable_component", None)
    settings["break_power"] = 1
    data = item["data"]
    data["item_name"] = f"<!i><lang:{name}>"
    data["lore"] = [f"<!i><gray><lang:{line}>" for line in lines]
    components = data["components"]
    components["minecraft:max_damage"] = 59
    components["minecraft:enchantable"]["value"] = 15
    components["minecraft:repairable"] = {"items": "#minecraft:gold_tool_materials"}
    for attr in components["minecraft:attribute_modifiers"]:
        attr["amount"] = {"minecraft:attack_damage": 3.5, "minecraft:attack_speed": -2.5}[attr["type"]]
    tool = components["minecraft:tool"]
    tool["can_destroy_blocks_in_creative"] = False
    tool["rules"] = [
        {"blocks": "#minecraft:incorrect_for_wooden_tool", "correct_for_drops": False},
        {"blocks": "#minecraft:mineable/pickaxe", "speed": 2.0, "correct_for_drops": True},
    ]
    return item


def collect(root):
    java = root / "common/src/main/java/cc/thonly" / MOD
    registry = (java / "registry/content/item/RDItems.java").read_text("utf8")
    altar = resources(root, "data", "gensokyo_altar_recipe")
    items = resources(root, "assets", "items")
    models = resources(root, "assets", "models")
    tags = resources(root, "data", "tags")
    langs = resources(root, "assets", "lang")
    translations = {lang: read_json(langs[f"{MOD}:{lang}"]) for lang in LOCALES}
    labels = {lang: {} for lang in LOCALES}
    configured = definitions(root, exclude=root / CONFIGURATION / "relics.yml")["items"]
    results = {}
    assets = {"models": [], "source_models": [], "textures": []}

    def item_model(path, parent):
        key = f"{MOD}:{path}"
        model = f"{MOD}:item/{path}"
        if read_json(items[key]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Review item dispatch for {key}")
        entry = read_json(models[model])
        if parent == "custom":
            texture = {"magic_broom": "magic_broom_atlas", "bagua_furnace": "bagua_furnace_body"}.get(path, path)
            if not entry.get("elements") or set(entry["textures"].values()) != {f"{MOD}:item/{texture}"}:
                raise ValueError(f"Review source geometry for {model}")
            assets["source_models"].append(models[model].relative_to(root / "common/src/main/resources").as_posix())
            assets["textures"].append(f"assets/{MOD}/textures/item/{texture}.png")
        elif parent is None:
            owner = {"holder/knife_display": "knife", "holder/cursed_decoy_display": "cursed_decoy_doll"}[path]
            if not entry.get("elements") or set(entry["textures"].values()) != {f"{MOD}:item/{owner}"}:
                raise ValueError(f"Review {owner} geometry or textures in {model}")
            assets["source_models"].append(models[model].relative_to(root / "common/src/main/resources").as_posix())
        else:
            if entry != {"parent": f"minecraft:item/{parent}", "textures": {"layer0": model}}:
                raise ValueError(f"Review model for {key}")
            assets["models"].append(models[model].relative_to(root / "common/src/generated/resources").as_posix())
            texture = f"assets/{MOD}/textures/item/{path}.png"
            if not (root / "common/src/main/resources" / texture).is_file():
                raise FileNotFoundError(texture)
            assets["textures"].append(texture)
        return model

    def describe(path):
        name = f"item.{MOD}.{path}"
        lines = [f"{name}.description.{n}" for n in range(len(LORE[path]))]
        for index, lang in enumerate(LOCALES):
            labels[lang][name] = translations[lang][name]
            for line, fallback in zip(lines, LORE[path], strict=True):
                value = fallback[index] if fallback in (GOHEI, PARASOL, GUNGNIR) else translations[lang].get(line, fallback[index])
                if not value:
                    raise ValueError(f"Missing {lang} translation for {line}")
                labels[lang][line] = value
        return name, lines

    def verify(path, factory):
        key = f"{MOD}:{path}"
        if f'registerItem("{path}", props -> new {factory}' not in registry:
            raise ValueError(f"Review item factory for {key}")
        if read_json(altar[key])["output"] != {"count": 1, "id": key}:
            raise ValueError(f"Review altar output for {key}")
        return key

    path = "bagua_furnace"
    key = verify(path, "BaguaFurnace(props.stacksTo(1).durability(200)")
    targets = read_json(tags[f"{MOD}:item/power_block"])["values"]
    if targets != [f"{MOD}:power_block"] or not any(
            key in rule["target"] and rule["percent"] == .25
            for rule in configured[targets[0]]["settings"]["anvil_repair_item"]):
        raise ValueError(f"Review Power repair for {key}")
    model = item_model(path, "custom")
    name, lines = describe(path)
    # The item overrides both duration and animation of the Consumable registered in RDItems.
    results[key] = {
        "material": "paper",
        "data": {
            "item_name": f"<!i><lang:{name}>",
            "lore": [f"<!i><gray><lang:{line}>" for line in lines],
            "components": {
                "minecraft:max_stack_size": 1, "minecraft:max_damage": 200, "minecraft:damage": 0,
                "minecraft:repairable": {"items": []},
                "minecraft:use_cooldown": {"seconds": 1.0, "cooldown_group": key},
                "minecraft:consumable": {
                    "consume_seconds": 2.0, "animation": "bow", "sound": "minecraft:intentionally_empty",
                    "has_consume_particles": False,
                },
            },
        },
        "settings": {"respect_repairable_component": False},
        "behavior": {"type": f"{MOD}:special_weapon"},
        "model": model,
    }

    key = verify("manpozuchi", "ManpozuchiItem(3.5f, -2.5f, props)")
    results[key] = mallet(configured[f"{MOD}:silver_pickaxe"], item_model("manpozuchi", "custom"),
                          *describe("manpozuchi"))
    path = "cursed_decoy_doll"
    key = verify(path, "CursedDecoyDollItem(props)")
    name, lines = describe(path)
    results[key] = {
        "material": "paper",
        "data": {
            "item_name": f"<!i><lang:{name}>",
            "lore": [f"<!i><gray><lang:{line}>" for line in lines],
            "components": {"minecraft:use_cooldown": {"seconds": 20.0, "cooldown_group": key}},
        },
        "behavior": {"type": f"{MOD}:special_weapon"},
        "model": item_model(path, "custom"),
    }
    message = f"message.{MOD}.cursed_decoy.no_space"
    entity = f"entity.{MOD}.cursed_decoy"
    for lang, fallback in zip(LOCALES, (None, "There is not enough room for the decoy here.",
                                       "ここには囮を置くスペースがありません。", "這裡沒有足夠空間放置誘餌人偶。"), strict=True):
        labels[lang][message] = translations[lang].get(message, fallback)
        if not labels[lang][message]:
            raise ValueError(f"Missing {lang} decoy message")
        labels[lang][entity] = translations[lang][entity]
    display = "holder/cursed_decoy_display"
    if read_json(models[f"{MOD}:item/{display}"]) != read_json(models[f"{MOD}:item/{path}"]):
        raise ValueError("Review decoy display against the item used by CursedDecoyRenderer")
    results[f"{MOD}:{display}"] = {"material": "paper", "model": item_model(display, None)}

    display = "holder/magic_broom_display"
    model = f"{MOD}:item/{display}"
    if (read_json(items[f"{MOD}:{display}"]) != {"model": {"type": "minecraft:model", "model": model}} or
            read_json(models[model]).get("parent") != f"{MOD}:item/magic_broom"):
        raise ValueError("Review broom display and parent")
    assets["source_models"].append(models[model].relative_to(root / "common/src/main/resources").as_posix())
    results[f"{MOD}:{display}"] = {"material": "paper", "model": model}
    message = f"message.{MOD}.magic_broom.not_owner"
    for lang in LOCALES:
        labels[lang][message] = translations[lang][message]

    for weapon in SWORDS:
        key = verify(weapon.path, weapon.factory)
        if not weapon.repair.startswith(("minecraft:", "#minecraft:")):
            for ingredient in read_json(tags[f"{MOD}:item/{weapon.repair}"])["values"]:
                repairs = configured[ingredient]["settings"]["anvil_repair_item"]
                if not any(key in row["target"] and row.get("percent") == .25 for row in repairs):
                    raise ValueError(f"Missing anvil link {ingredient} -> {key}")
        item = sword(weapon, configured[f"{MOD}:silver_sword"], item_model(weapon.path, weapon.parent),
                     *describe(weapon.path))
        if weapon.path == "yuka_flower_umbrella":
            item = parasol(item, configured[f"{MOD}:silver_spear"])
        results[key] = item

    min_tool = read_json(tags[f"{MOD}:block/min_tool"])["values"]
    if min_tool != ["minecraft:bedrock", "minecraft:barrier"]:
        raise ValueError("Review NueTrident mining and drop rules")
    for path, factory, base in (("gungnir", "Gungnir(props)", "silver_spear"),
                                ("nue_trident", "NueTrident(3.5f, -2.8f, props)", "silver_pickaxe")):
        key = verify(path, factory)
        dispatch = read_json(items[key])
        model = dispatch["model"]
        if model.get("property") != "minecraft:display_context" or model.get("type") != "minecraft:select":
            raise ValueError(f"Review display selector for {key}")
        held = model["fallback"]
        if held.get("property") != "minecraft:using_item" or held.get("type") != "minecraft:condition":
            raise ValueError(f"Review use selector for {key}")
        used = {branch["model"]["model"] for branch in model["cases"]}
        used.update(held[branch]["model"] for branch in ("on_false", "on_true"))
        expected = {f"{MOD}:item/{path}", f"{MOD}:item/{path}_in_hand"}
        if path == "nue_trident":
            expected.add(f"{MOD}:item/{path}_throwing")
        if used != expected:
            raise ValueError(f"Review hand and projectile models for {key}")
        for target in sorted(used):
            asset = models[target]
            assets["source_models"].append(asset.relative_to(root / "common/src/main/resources").as_posix())
            for texture in sorted(set(read_json(asset)["textures"].values())):
                namespace, location = texture.split(":", 1)
                image = f"assets/{namespace}/textures/{location}.png"
                if not (root / "common/src/main/resources" / image).is_file():
                    raise FileNotFoundError(image)
                if image not in assets["textures"]:
                    assets["textures"].append(image)
        results[key] = thrown_weapon(path, configured[f"{MOD}:{base}"], dispatch, *describe(path), min_tool)
    # ThrownGungnirRenderer selects the in-hand model in every context, including NONE.
    flight = read_json(items[f"{MOD}:gungnir_throwing"])
    results[f"{MOD}:gungnir_throwing"] = {"material": "paper", **flight}

    key = verify("tengu_shield", "TenguShieldItem(props")
    model = read_json(items[key])["model"]
    if model.get("property") != "minecraft:using_item" or model.get("type") != "minecraft:condition":
        raise ValueError(f"Review shield dispatch for {key}")
    for branch, suffix in (("on_false", ""), ("on_true", "_blocking")):
        target = f"{MOD}:item/tengu_shield{suffix}"
        if model[branch] != {"type": "minecraft:model", "model": target}:
            raise ValueError(f"Review shield model for {branch}")
        assets["source_models"].append(models[target].relative_to(root / "common/src/main/resources").as_posix())
    assets["textures"].append(f"assets/{MOD}/textures/item/tengu_shield.png")
    results[key] = shield(model, *describe("tengu_shield"))
    path = "vaisravanas_pagoda"
    key = verify(path, "VaisravanasPagodaItem(props")
    materials = read_json(tags[f"{MOD}:item/vaisravanas_pagoda_materials"])["values"]
    if materials != ["minecraft:blaze_powder"]:
        raise ValueError("Review pagoda repair materials")
    name, lines = describe(path)
    results[key] = {
        "material": "paper",
        "data": {
            "item_name": f"<!i><lang:{name}>",
            "lore": [f"<!i><gray><lang:{line}>" for line in lines],
            "components": {
                "minecraft:max_stack_size": 1, "minecraft:max_damage": 250, "minecraft:damage": 0,
                "minecraft:repairable": {"items": materials},
                "minecraft:use_cooldown": {"seconds": 6.0, "cooldown_group": key},
            },
        },
        "behavior": {"type": f"{MOD}:special_weapon"},
        "model": item_model(path, "generated"),
    }
    # LASER is unlisted in DanmakuTypes. Only an in-flight visual, no ordinary crafting or dye behaviour.
    path = "danmaku/laser"
    results[f"{MOD}:{path}"] = {"material": "paper", "model": item_model(path, "custom")}
    path = "holder/knife_display"
    results[f"{MOD}:{path}"] = {"material": "paper", "model": item_model(path, None)}
    registered = read_json(root / f"common/src/generated/resources/assets/{MOD}/sounds.json")
    sounds = {}
    assets["sounds"] = []
    for sound in ("tick_wave", "bagua"):
        key = f"{MOD}:{sound}"
        subtitle = f"sound.{MOD}.{sound}"
        entry = registered[sound]
        source = f"assets/{MOD}/sounds/{sound}.ogg"
        if entry != {"sounds": [key], "subtitle": subtitle} or not (root / "common/src/main/resources" / source).is_file():
            raise ValueError(f"Review sound {key}")
        assets["sounds"].append(source)
        sounds[key] = entry
        for lang in LOCALES:
            labels[lang][subtitle] = translations[lang][subtitle]
    return {"items": results, "sounds": sounds}, assets, labels


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "relics", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
