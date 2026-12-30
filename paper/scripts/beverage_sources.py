"""Strict adapters for the Mod's built-in drink callbacks. Used by sync_foods.py."""
import re

from content_sources import MOD, read_json, resources


def package(root, loader):
    return root / loader / "src/main/java/cc/thonly" / MOD


def drink_handlers(root):
    """Map the existing NMS handlers to CE IDs and the three persistent Paper statuses."""
    src = package(root, "common")
    items = (src / "registry/content/item/RDBeverageItems.java").read_text("utf8")
    ids = dict(re.findall(r'ItemDelegate (\w+) = registerBeverageItem\("([a-z_]+)",', items))
    java = (src / "item/beverage/BeverageSpecialEffects.java").read_text("utf8")
    symbols = re.findall(r"register\(RDBeverageItems\.(\w+),", java)
    if len(ids) != len(symbols) or set(symbols) != ids.keys() or len(set(ids.values())) != len(ids):
        raise ValueError("Every Mod drink must have exactly one named handler")
    lists = java[java.index("    private static final List"):java.index("    private BeverageSpecialEffects()")]
    body = java[java.index("    private static void registerAll()"):]
    body = re.sub(r"register\(RDBeverageItems\.(\w+), \(world, user, stack, ctx\)",
                  lambda m: f'register("{ids[m[1]]}", (world, user, ctx)', body)
    lists = lists.replace(",\n            RDStatusEffects.MENTAL_DISORDER.builtInHolder()", "")
    body = body.replace("user.removeEffect(RDStatusEffects.MENTAL_DISORDER.builtInHolder())",
                        "ctx.clearDisorder(user)")
    body = re.sub(r"ctx.addPositive\(new MobEffectInstance\(RDStatusEffects.ANTI_ALCOHOL.builtInHolder\(\), "
                  r"(\d+) \* T, 0, false, true\)\);", r"ctx.protect(\1 * T);", body)
    body = body.replace("user.hasEffect(RDStatusEffects.ANTI_ALCOHOL.builtInHolder())\n"
                        "                    || user.hasEffect(RDStatusEffects.TIPSY.builtInHolder())",
                        "ctx.hadAlcoholStatus()")
    body = body.replace("int negativeCount = 0;", "int negativeCount = ctx.disordered(user) ? 1 : 0;")
    body = body.replace("ctx.addPostAction(() -> REVERSIBLE_NEGATIVES.forEach(user::removeEffect));",
                        "ctx.addPostAction(() -> {\n                REVERSIBLE_NEGATIVES.forEach(user::removeEffect);\n"
                        "                ctx.clearDisorder(user);\n            });")
    if "RDStatusEffects" in lists + body or "RDBeverageItems" in body or "stack." in body:
        raise ValueError("Unadapted Mod reference in beverage handlers")
    return lists, body, {MOD + ":beverage/" + path for path in ids.values()}


def check_handlers(root, beverages):
    lists, body, expected = drink_handlers(root)
    paper = (package(root, "paper") / "paper/food/BeverageSpecialEffects.java").read_text("utf8")
    if beverages != expected or lists not in paper or not paper.rstrip().endswith(body.rstrip()):
        raise ValueError("Review the Paper drink handlers against BeverageSpecialEffects and RDBeverageItems")


def property_effects(root, domain):
    java = (package(root, "common") / "registry/content/BeverageProperties.java").read_text("utf8")
    ids = {key: MOD + ":" + path for key, path in
           re.findall(r'public static final BeverageProperty (\w+) = registerForBuiltIn\("([\w-]+)"', java)}
    tables = domain["beverageProperties"]
    if set(ids.values()) != tables.keys() or len(ids) != len(tables):
        raise ValueError("Review builtin drink property registrations")
    for row in tables.values():
        row.update(effects=[], randomChoice=[], clearFire=False, fireTicks=0)
        row.pop("tipsy", None)
    levels = java.split("void collectTipsyFromProperty(", 1)[1].split("\n    }", 1)[0]
    alcohol = re.findall(r"property.is\(BeverageProperties\.(\w+)\)\) \{\s*ctx.addTipsy\((\d+), (\d+) \* 20\);", levels)
    if not alcohol or len(alcohol) != levels.count("property.is(") or len(alcohol) != levels.count("ctx.addTipsy("):
        raise ValueError("Review alcohol level calculation")
    for symbol, delta, seconds in alcohol:
        tables[ids[symbol]]["tipsy"] = {"levels": int(delta), "durationTicks": int(seconds) * 20}
    # Parse only the supported event grammar. New conditional or random branches must be reviewed.
    source = java.split("RandomSource random = user.getRandom();", 1)[1].split("\n        });", 1)[0].strip()
    branch = re.compile(r"if \(property\.is\(BeverageProperties\.(\w+)\)\) \{(.*?)\n            }", re.S)
    effect = re.compile(r"(effectInstances|negativeEffectInstances)\.add\(new MobEffectInstance\("
                        r"MobEffects\.(\w+), (\d+) \* 20, (\d+)\)\);")

    def parse(lines):
        result = []
        for line in lines.strip().splitlines():
            m = effect.fullmatch(line.strip())
            if not m:
                raise ValueError(f"Unsupported beverage effect: {line}")
            result.append({"id": "minecraft:" + m[2].lower(), "durationTicks": int(m[3]) * 20,
                           "amplifier": int(m[4]), "negative": m[1] == "negativeEffectInstances"})
        return result

    seen = set()
    for match in branch.finditer(source):
        symbol, code = match.groups()
        if symbol in seen:
            raise ValueError(f"Repeated drink branch {symbol}")
        seen.add(symbol)
        row = tables[ids[symbol]]
        if "user.clearFire();" in code:
            row["clearFire"] = True
            code = code.replace("user.clearFire();", "")
        random = re.fullmatch(r"if \(random\.nextFloat\(\) < 0\.(\d+)F\) \{(.*?)\} else \{(.*?)\}", code.strip(), re.S)
        if random:
            weight = int(random[1])
            row["randomChoice"] = [{"weight": weight, "effects": parse(random[2])},
                                   {"weight": 10 ** len(random[1]) - weight, "effects": parse(random[3])}]
        else:
            row["effects"] = parse(code)
    if not seen or branch.sub("", source).strip():
        raise ValueError("Unrecognised beverage property event")
    domain["beverageConsumption"]["effectMerge"] = "Per cup, then active buffs. Lower amplifiers contribute half duration, capped at 6000 ticks."
    statuses = domain["customEffects"]
    statuses[MOD + ":anti_alcohol"]["meaning"] = "Prevent new tipsy levels and alcohol nausea, weakness and blindness."
    statuses[MOD + ":tipsy"] = {"type": "custom_status", "runtimeRequired": True, "maxLevel": 4,
                               "meaning": "Remaining ticks and level I-IV, independent of anti-alcohol."}


def lore_keys(path, properties):
    level = next((s for s in ("high", "mid", "low") if MOD + ":" + s + "_alcohol" in properties), "free")
    result = []
    if properties:
        result.append(("", "item.tooltip.food_properties"))
        result.extend(("<aqua>+", "beverage_property." + key.replace(":", ".")) for key in properties)
    return result + [("", "item.tooltip.beverage.alcohol." + level),
                     ("", "item.tooltip.beverage.effect." + path.split("/", 1)[1]),
                     ("<gray>", "item.tooltip.beverage.stack_hint")]


def add_tooltips(root, domain, text):
    beverages = {key for key, row in domain["items"].items() if row["category"] == "beverage"}
    check_handlers(root, beverages)
    keys = {"effect.reverie_dreams.tipsy", "effect.reverie_dreams.anti_alcohol"}
    seen = set()

    def update(match):
        item = match[1]
        if item not in beverages or item in seen:
            raise ValueError(f"Unexpected beverage {item}")
        seen.add(item)
        lines = lore_keys(item, domain["items"][item]["beverageProperties"])
        keys.update(key for _, key in lines)
        original = match[3]
        if original and "item.tooltip.beverage.effect." not in original:
            raise ValueError(f"Review other lore on {item}")
        return match[2] + "      lore:\n" + "".join(f"        - <!i>{prefix}<lang:{key}>\n" for prefix, key in lines)

    text = re.sub(r"(?m)^  (" + MOD + r":beverage/[\w.-]+):\n(    material: [^\n]+\n    data:\n      item_name: [^\n]+\n)"
                  r"(      lore:\n(?:        - [^\n]+\n)+)?(?=      food:)", lambda m: "  " + m[1] + ":\n" + update(m), text)
    if seen != beverages:
        raise ValueError(f"Missing beverage tooltips {beverages - seen}")
    languages = resources(root, "assets", "lang")
    additions = {}
    for locale in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        source = read_json(languages[MOD + ":" + locale])
        file = root / "paper/src/main/craftengine/translations-food" / (locale + ".json")
        old = read_json(file)
        additions[file] = dict(sorted((old | {key: source[key] for key in keys}).items()))
    return text, additions
