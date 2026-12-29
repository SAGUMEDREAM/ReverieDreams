# 原生 Dialog 画布

`DialogCanvas` 把一个固定大小的区域编排成一条原生 `PlainMessage`。客户端按普通文本渲染。背景、按钮和位移字形来自指定的资源包字体。页面仍由服务器生成，点击使用 `ClickEvent`，指针停留时由客户端显示 `HoverEvent.ShowText`。

## 接入

Guidebook 的示例在 `server/page/GuidebookCanvas.java`。调用者创建自己的画布，在已有 `DialogBuilder.common` 回调里传入 `CommonDialogDataBuilder`。下面的代码放置一行可点击的居中标题。

```java
Component caption = Component.translatable("guidebook.reverie_dreams.contents");
ClickEvent jump = GuidebookCanvas.gotoPage(ReverieDreams.id("root/reverie_dreams"));
new DialogCanvas(GuidebookCanvas.FONT, 192, 27)
        .link(96, 9, caption, 0xFFF9E8, jump, caption)
        .appendTo(common);
```

使用 `buildTextOnlyOrThrow()` 可以只显示正文。保留原生操作按钮时使用 `buildOrThrow()`。手册沿用原生的暂停和点击关闭行为，翻页由既有的 `page/goto` 处理。需要保持界面打开时，应同时设置 `setPause(false)` 和 `setAfterAction(DialogAction.NONE)`，并为玩家保留退出路径。

## 坐标与交互

- 原点为正文内画布左上角，单位为 GUI 像素。偶数宽度可保持整像素对齐。框架已计入 26.1.2 的原生文字边距。画布高度向上取整到 9 像素行，容纳不下时沿用原生 Dialog 的滚动。
- `image`、`button` 可逐像素定位。按照所在的文本行从上到下绘制，同行按添加顺序绘制。将背景放在首行。原版位图的点击区包括透明边缘和右侧 1 像素的字距。紧邻的书签使用 `image` 搭配 `hotspot` 来精确限定可点宽度。
- `hotspot` 的顶部和高度以 9 像素为单位。26.1.2 不会为纯空格行建立鼠标检测范围，框架在每行首尾放置全透明的 1×9 位图（U+E01F），中间用正向位移补齐。避免和其他动作重叠。
- `label` 和 `link` 使用水平中心和行顶定位，各自独占一行。原版逐行居中，首尾留白之差控制文字中心，服务器无需猜测客户端字宽。在同一行添加任意其他元素会导致定位随译文宽度漂移，因此画布会拒绝这种布局。可从上一行绘制跨行的背景图和按钮。请确保各语言都能在中心点两侧留出的空间中单行放下。长文另用普通可换行正文。
- `text` 可以在同一行放多个已知宽度的文本段。传入准确的总推进宽度，包括字距。自定义字体或语言会改变字宽时优先用 `label`。
- 悬停提示在本地显示。服务器只接收点击动作，不能用它跟踪鼠标移入移出。涉及玩家状态的行为仍需在服务端校验。

## 增加位图

1. 准备原尺寸 PNG，宽 1～256，高 7～256，最右一列至少有一个非透明像素。超宽背景可以拆成两块并排。原版按最右有色列计算字形推进量。
2. 用 `CanvasSprite` 声明纹理 ID（带 `.png`）、宽高和起始字符。默认构造器支持任意像素位置，需要 9 个连续私用字符。静态布局可指定额外参数 `offset, variants`，只注册实际使用的垂直偏移。例如在 y=158 绘制末行按钮，指定 `23, 1` 可以从 y=135 那行绘制，留出 y=153 的文字行。字符范围 U+E020 至 U+F8FF，各图互不重叠。U+E000 到 U+E01E 为位移保留，U+E01F 用于透明热区。
3. 当前内置字体由 `GuidebookCanvas.SPRITES` 和 Fabric 的 `DialogFontProvider` 生成。该 Provider 使用原版字形 Codec，校验图像尺寸、推进量和重复字符。另一种独立字体需要自己的字体 ID、输出归属和 Provider 注册，复用 `DialogCanvas.advances()` 及透明的 `DialogCanvas.HIT_PIXEL` 字形。资源需要随客户端模组或资源包加载。
4. 变更字形声明时按仓库规范备份并运行根任务 `./gradlew datagen`，不要手改生成的字体文件。仅改页面坐标无需重生字体。

## 手册的章节书签

`GuidebookCanvas.BOOKMARKS` 将九个章节 ID 依次关联到 `textures/gui/guidebook/bookmark_*.png`。每枚布签用一张 25×27 的图，原位与下移 5 像素各占一个字形。目录不选中任何书签。内页传入所属章节的 ID，在选中布签下方绘制可点击的金边。点击书签始终打开该章首页，包括从专题返回所属章节。

书签顺序需和 `DefaultBookPages.CHAPTERS` 一致。扩展包改变目录条目时，目录回退到原生列表，避免漏掉新条目。

## 手册内页

内页和目录都用 296×180 的画布。顶部四行留给书签，中间十二行排正文，最后四行给翻页键和目录。翻页时重新绘制同一位置的书签。点击事件沿用 `page/goto`，`id` 指文章，省略 `sheet` 时从首页开始，`-1` 表示上一文章的末页。扩展页可通过 `BookPageBuilder.sheets` 选择这种按玩家语言渲染的方式。

装有本模组的客户端通过 `NoDialogWarningMixin` 隐藏手册的标题栏和警告按钮，并在窗口缩放时居中书页。`GuidebookCanvas.isGuidebook` 核对对话框结构、内置标题键和首个背景字形。普通对话框保留原版页眉。服务端仍发送完整标题，未加载该 Mixin 的客户端可照常阅读和翻页，顶部显示原版页眉。

`GuidebookLayout` 从模组随附的语言资源读取内置正文。支持简中、繁中、日文和英文，其他语言回退英文。双换行分节，单换行分段，`§6…§r` 独占一行表示小标题。服务器按原版字宽断行，客户端通过手册专用字体中的原版字体引用绘字。只在客户端替换译文不会改变服务端分页。改字库或增加语言时，要用实机字体复查行宽、行数及最小界面下的滚动范围。
