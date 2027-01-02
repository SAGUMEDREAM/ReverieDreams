# Datagen 开发边界

生成唯一入口是仓库根的 `.\gradlew.bat datagen`。最终输出为 `common/src/generated/resources`，不要直接修改该目录；并行开发时先隔离输出并比较本任务拥有的资源。

## 生命周期层

标准格式使用 Fabric/Minecraft 原生 Provider 和 Builder。自定义格式继承 `generator/Abstract*Provider`，通过 Common 中与运行时共用的 Codec 输出；路径来自当前传入的 `FabricPackOutput`。`DataProviderHelper` 负责 Codec 编码、注册表上下文、最终字节哈希和写入错误传播。业务贡献者不建立另一套 JSON 导出器。

`AbstractModelProvider` 将标准模型任务与独立物品定义的写入都纳入返回的 Future。`AbstractGensokyoLandmarkProvider` 和 `AbstractFarmlandProvider` 分别承担地标与 RDF2 农田文件的生命周期。农田共享输入格式与编译算法位于 Common 的 `world.gensokyo.data.FarmlandPlan` / `FarmlandCompiler`，供 datagen 和运行时按同一契约读取；不要在声明地标或选择农田源文件时复制这些实现。

## 业务层

入口只组合领域贡献者，并保留原有顺序。普通合成分到 `StarterRecipes`、`EquipmentRecipes`、日式装饰等贡献者；厨房加工按烹饪器具分组；稀客按来源分组；食物属性按声明种类分组。添加一个业务条目时修改对应领域，避免重新聚合成一份巨型文件。

注册键有实际所属类型时使用 `ResourceKey<T>`：

```java
factory.register(RDKitchenRecipeKeys.SEAFOOD_MISO_SOUP, recipe);
ResourceKey<KitchenRecipe> addonKey = RecipeManager.KITCHEN_TYPE.createKey(addonId);
factory.register(addonKey, recipe);
KitchenRecipe loaded = RecipeManager.KITCHEN_TYPE.getRecipeByKey(addonKey);
```

首行展示内置键的引用方式，仅在自己的 Provider 拥有该输出时使用；submod 新配方使用自己的命名空间和 `createKey`。`BaseRecipeType.registryKey()` 表达项目自定义配方域（例如 `kitchen_recipe`），不是原版 `Registries.RECIPE`。不同加工类型即使 Java 条目类型相同，也会检查具体配方域；不能把研磨配方键注册进干燥工厂。类型化入口保留命名空间和层级路径，因此 `addon:food/soup` 与 `addon:food-soup` 是不同资源。旧 Identifier/String 生成入口保留 `/` 转 `-` 的兼容行为；新代码优先使用类型化键。两种入口归一到同一个最终 ID 时仍会拒绝重复声明。

`GensokyoLandmarkKeys` 提供地标键。原版物品、方块、标签直接引用注册对象、原版 ResourceKey 或 TagKey。模型、音效文件等普通资源路径使用 `Identifier`，不要虚构不存在的注册表。submod 在自己的 Fabric datagen 入口登记 Provider/贡献者，输出到自己的命名空间；本项目不会自动发现任意类。

## 语言数据

在 `fabric/src/main/resources/reverie_dreams/datagen/lang/<语言代码>/` 维护译文。先选语言，再按功能找文件。每个文件是 UTF-8 字符串映射，保留格式占位符、空格和换行。以命令帮助为例，`zh_cn/commands.json` 的 `help.description.about` 由生成器加上 `command.touhou.`，最终键为 `command.touhou.help.description.about`。

| 输入 | 维护内容 |
|---|---|
| `commands.json`、`challenge.json` | 命令帮助、生成诊断和挑战 |
| `journey.json`、`world.json` | 进度标题和说明、世界规则、群系与维度 |
| `settlement.json`、`relationships.json` | 聚落、商店、角色关系和寄语 |
| `accessories.json`、`keepsakes.json`、`interface.json` | 翼饰和角尾、信物、月面勘察及其他界面文字 |
| `catalog.json` | 原有的独立译文，使用完整翻译键。简中既有注册对象和动态条目仍由 `SimplifiedChinese` 组合领域贡献者 |

`zh_cn`、`en_us`、`ja_jp`、`zh_tw` 各有一套基础词表。新增共享业务键时同步维护这四套的对应文件。涉及注册表时，在 `lang/` 下的领域类中用注册对象绑定，例如 `builder.add(WingAccessory.BLANK.asItem(), text.get("wing.blank"))`。仅需固定前缀的文案可直接沿用 `addGroup`。各语言原有的 `catalog.json` 覆盖范围不同，旧命令帮助和已由世界词表接管的键不再从这里读取。

`zh_hk` 复用完整的 `zh_tw` 生成流程，包括动态生成的进度和物品名。只在 `zh_hk/overrides.json` 中填写有地区差异的**最终翻译键**。例如 `reverie_dreams.radio.title` 可单独改为「網絡電台」。未知覆盖键会使生成失败。

`BundledLanguage` 是生成入口、服务端指南和 NPC 物品名共用的语言列表。每种语言由一个 `LocalizedLangProvider` 经 Fabric 的 `TranslationBuilder` 输出。新领域需要在该 Provider 中显式登记，新增文件不会被自动发现。`TranslationTableTest` 对照共享词表的键集，根 `datagen` 检查绑定和最终输出。生成结果位于 `common/src/generated/resources/assets/reverie_dreams/lang/`。

## 原稿与几何边界

现有日式家居/神社的原稿在 `tools/model-authoring`，其 README 说明原生 Blockbench 导出工作流。几何、逐面 UV 和物品展示姿态由原稿维护，`AuthoredModels` 只读取、校验、交给模型 Provider 输出。普通 datagen 不分配、重排图集。

标准方块状态和物品定义仍由原生模型生成器声明，不塞进原稿清单。确需与运行时形状同步的程序几何使用 `model/GeometryModel`；这是单独的版本格式边界，不是业务层拼 JsonObject 的入口。修改该边界后必须比较元素顺序、UV、旋转、剔除面及显示姿态。

## 标准资源与原稿归属

月面结构直接使用 `common/src/main/resources/data/reverie_dreams/structure/lunar_field/` 下的原版 NBT 模板。导出动态注册表时，`LunarTemplateValidator` 按 `LunarSite` 的资源 ID 检查模板。模板池和战利品表仍由 datagen 生成。

旧的日式清单和 `WorkshopResourceProvider` 已移除。`JapaneseLivingRecipes`、`WorkshopCraftingRecipes` 使用原生配方 Builder；`RecipeUnlocks` 保留已发布的解锁路径和条件名称，不承担 JSON 编码。`RDJapaneseRecipeKeys` 位于 Common，供运行时代码和扩展引用。

`JapaneseLivingModels`、`WorkshopBlockStates` 使用实际方块属性和原生分派器。连接家具复用运行时 `WorkshopConnections.localMask`；不要再维护一张按字符串拼出的状态表。装饰物品通过注册物品的原生模型输出写入，旧的 `json_items` 重复输出列表已删除。

硫磺立方体模型、状态和物品定义同样使用原生生成器。`SulfurDataProvider` 只导入有 Mojang 26.2 来源记录的固定尖刺几何和物品展示原稿，不接管标准资源。

战利品按补给、探索、月都聚落与研究所组织；祭坛按法器、武器、装备与角色卡组织；物品标签按内容类别组织。顾客定义按博丽、红魔馆、月都、八云等归属维护；`FamiliarCustomerDefinitions` 只保留原有登记顺序。旧都模板保留程序建造顺序，公共建筑、街屋和室内布置分开，`OldCapitalTemplates` 保存共享建造状态与 NBT 输出。

保留的程序几何有明确范围：榻榻米、矮桌和茶具派生连接状态及台面高度；枯山水复用 `RakedGravelGeometry`；梦境构件派生状态表面；红石机构执行离散几何的表面合并和坡轨派生。这些算法使用 `GeometryModel` 的类型化元素，不负责分配贴图图集或重排 UV。新增固定美术造型优先使用可编辑原稿，不继续扩充 Java 几何搭建器。

## 路径、错误与重复执行

入口为整个 Pack 建立一个 `ProviderOutputs`，再通过 `outputs.add(pack, Provider::new)` 登记各 Provider。它检查原生与自定义写入的最终路径；内容相同也不能重复输出，越出当前 PackOutput 根的路径同样失败。写盘异常会使返回的 Future 失败，不能仅打印日志后报成功。

一个已登记的 Provider 实例只运行一次；重新生成需要重新创建 Pack。不要复用带有旧注册副作用的实例，也不要清空运行时共享注册表来假装支持重复执行。根 `datagen` 任务还会拒绝生成资源与 Common/Fabric/NeoForge 手写资源树的同路径重叠。

自定义 JSON 在共享 I/O 边界使用 Minecraft 的稳定对象字段排序；数组顺序保持原样，缓存哈希来自最终字节。

## 自定义注册表标签

生成端和运行时共用 Common `RegistryTagSet.CODEC`，条目使用原生 `TagEntry.CODEC`。已有字符串和 `#tag` 引用继续有效；可选引用编码为原版 `id`/`required` 对象。保留 `replace` 和声明顺序，运行时复用原版依赖解析、去重与缺失引用处理。

`AbstractCustomRegistryTagProvider<T>` 只需要一个条目类型参数。Appender 接受 `ResourceKey<T>` 和 `TagKey<T>` 并检查注册域；`addOptional(ResourceKey<T>)` 能声明生成时未安装的扩展条目，`addOptionalTag(TagKey<T>)` 保留可选语义。不要用尚未注册的 Java 对象代替可选 Key。

## submod 示例

在扩展的 Common 模块声明自己的键，运行时也引用同一个常量：

```java
public static final ResourceKey<KitchenRecipe> MUSHROOM_SOUP =
        RecipeManager.KITCHEN_TYPE.createKey(Identifier.parse("example:food/mushroom_soup"));
```

Fabric 数据生成模块的 Provider 使用同一键：

```java
public final class AddonKitchenRecipes extends AbstractRecipeTypeProvider {
    public AddonKitchenRecipes(FabricPackOutput output,
                              CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override public void configured(HolderLookup.Provider lookup) {
        var factory = getOrCreateFactory(RecipeManager.KITCHEN_TYPE, KitchenRecipe.class);
        factory.register(AddonRecipeKeys.MUSHROOM_SOUP, new KitchenRecipe(
                KitchenRecipeType.TypeInstance.COOKING_POT.toId(),
                List.of(IngredientStack.of(Items.BROWN_MUSHROOM)),
                IngredientStack.of(Items.MUSHROOM_STEW), 6.0));
    }

    @Override public String getName() { return "Example kitchen recipes"; }
}
```

在扩展的 datagen 入口创建一个 `ProviderOutputs` 并登记该 Provider。扩展的根 `datagen` 任务绑定其 Fabric 生成任务，产物为 `data/example/kitchen_recipe/food/mushroom_soup.json`。本项目自身仍只使用仓库根 `.\gradlew.bat datagen`；运行时只依赖 Common 的格式和 Key，不加载 Fabric datagen 类。

跨模组可选标签也应先声明相同注册域的 Key，再传给 `addOptional` / `addOptionalTag`。把别的配方域的 Key 传给工厂、重复声明同一最终路径或写盘失败，都会让生成任务失败。
