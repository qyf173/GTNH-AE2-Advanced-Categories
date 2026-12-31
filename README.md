# GTNH AE2 Advanced Categories

适用于 GTNH 2.9.x / Minecraft 1.7.10 的纯客户端 AE2 附属模组。它为 AE2 ME 终端增加可编辑分类树、规则过滤、分类图标、独立分类空间和可传播的分类方案。

## 适用环境

- Minecraft 1.7.10
- GTNH 2.9.x（主要验证环境：GTNH 2.9.1）
- AE2 rv3-beta-1104-GTNH
- NEI 2.8.175-GTNH
- 模组编译目标：Java 8（class version 52）
- 游戏运行环境：由 GTNH 启动器决定；Java 8 字节码可在 Java 17 等高版本 JVM 上运行

## 核心功能

- 物品、流体、源质三套独立分类树；
- 动态规则过滤、手动成员和排除成员；
- 分类新增、改名、移动、删除、排序、收藏；
- 成员搜索、批量添加、移动、移除、从所有普通分类移除；
- 撤销和重做界面按钮；
- 资源归属反查与批量修改；
- 分类自定义图标，支持物品、流体、源质三种图标混用；
- 物品与流体动态 GT 本体配方输入/输出属性；
- 管理界面分类名称搜索；
- 普通物品终端支持物品/流体/源质页签和收起态域轮换，切换时同步 AE2 原生类型过滤；
- 独立分类空间与终端记忆；
- `.aecat` 分类方案导入/导出；

## 安装

1. 将 `GTNH-AE2-Advanced-Categories-1.1.3.jar` 放入 GTNH 实例的 `mods` 目录。
2. 启动游戏。
3. 打开 AE2 ME 终端，左侧会出现分类栏。

本模组是纯客户端模组；不要安装服务端模块。多人服务器上的行为未经测试。

## 分类快速上手

1. 在终端分类栏点击“管理”，或选中分类后点击“管理分类”。
2. 点击“新建”创建顶层分类，点击“子类”创建子分类。
3. 点击“成员”进入成员页：
   - 搜索成员；
   - 勾选单行；
   - 批量操作 → 添加/移动/移除；
   - 归属反查。
4. 点击底部“撤销/重做”按钮回退操作。

## 图标使用

- 终端底部“设置图标”：点击当前域的原生物品、流体或源质图标；
- 管理页图标槽：空手左键打开三标签图标选择器，可按物品/流体/源质搜索并混用；
- 鼠标携带物品、流体容器或源质容器时，左键图标槽可直接设置；
- 空手右键图标槽清除图标；ESC 取消。

分类图标不绑定分类域：物品分类可以使用流体或源质图标，反过来也可以。

图标只复制外观信息，不消耗物品、不移动库存、不向 AE2 发送提取请求。

## 分类空间

在分类空间界面可以：

- 切换或新建分类空间；
- 修改空间名称；
- 删除非默认空间；
- 导出当前空间为 `.aecat`；
- 导入外部 `.aecat` 方案为新的独立空间。

每个分类空间包含独立的 Item、Fluid、Essentia 数据。导入不会覆盖已有空间。

## 分类方案

导出的方案文件位于：

```text
config/aecategories/schemes/
```

将其他玩家的 `.aecat` 文件放入该目录，在“导入方案”页面点击“刷新”即可看到。格式说明见 `AECAT-FORMAT-v1.md`。

## 内置预设

当前版本内置作者个人预设「GTNH · 电压优先 12 精简版」。

在“导入方案”页面可以直接选择该内置预设，也可以继续刷新 `config/aecategories/schemes/` 中的外部方案。

## 数据保存位置

单存档：

```text
saves/<存档名>/data/aecategories/category-groups.json
```

方案目录：

```text
config/aecategories/schemes/
```

请先备份存档和 `config/aecategories` 后再进行大规模编辑或导入。

## 已知限制

详见 `KNOWN-ISSUES.md`。

## 文档

- `CHANGELOG.md`
- `KNOWN-ISSUES.md`
- `BUILD.md`
- `AECAT-FORMAT-v1.md`
- `LICENSE` / `COPYING` / `COPYING.LESSER`
- `THIRD-PARTY-NOTICES.md`
- `RELEASE-AUDIT.md`

## 作者碎碎念

作者并没有深入接触过 AE2，之前玩的时候大多是把 AE2 当作一个大箱子来用。物品一多，就常常只能在搜索栏里找来找去，挺麻烦的。

在这里借着 GPT 和 DeepSeek 的帮助，做了这个分类功能，希望能帮到有同样烦恼的玩家。

祝各位员工筑门顺利 :)

## 致谢

- Zakull
- DeepSeek
- GPT

## 许可证

本项目采用 **GNU Lesser General Public License v3.0 only（LGPL-3.0-only）**。

- `LICENSE`、`COPYING.LESSER`：LGPL-3.0 许可证文本；
- `COPYING`：GPL-3.0 许可证文本；
- 第三方依赖及其许可证见 `THIRD-PARTY-NOTICES.md`。

分发本模组的修改版本时，请同时提供对应源码，并保留许可证及第三方声明。
