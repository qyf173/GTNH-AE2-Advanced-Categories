# GTNH AE2 Advanced Categories 1.1.3 发布审计

审计日期：2026-12-31  
基线：1.0.1（源码与 JAR 已备份到 `backups/pre-audit-1.0.1/`）  
目标版本：1.1.3

本轮只处理发布稳定性和发布资料，不新增终端、分类或控制方块功能；已稳定的
AE2/NEI 终端接入方案未重写。

## 0.3 1.1.3 物品终端域切换同步

- 物品终端展开时增加物品/流体/源质页签；
- 物品终端收起时增加域轮换按钮；
- 切换域时调用 AE2 原生类型过滤接口并通知服务端，使资源列表与分类树一致；
- 切换域退出添加/NEI/图标模式，避免跨域使用旧添加目标；
- 修正 @Mod 显示名与版本号，避免游戏模组列表和方案 createdWith 仍显示旧名称/旧版本；
- 新增 ModMetadataSmokeTest，校验 @Mod、VERSION 与 mcmod.info 一致；
- 需要实机确认三域切换、原生类型过滤按钮状态和服务端起物品列表同步。

## 0.2 1.1.2 作者个人预设

- 内置作者个人预设「GTNH · 电压优先 12 精简版」，文件名为 `gtnh-voltage-12.aecat`；
- 预设计数：190 个物品分类、56 个流体分类、0 个源质分类、2 条物品规则；
- 新增 `presetTest`，通过真实的内置资源加载路径解析并校验数量；
- 内置文件保留作者原始内容，`author` 字段仍为空。

## 0.1 1.1.1 物品终端同步修复

- 修复物品终端进入“终端添加”或“NEI 模式”后左侧分类栏只剩底板、内容空白的问题；
- 修复从分类管理器进入“终端添加”后，管理面板没有关闭、父物品终端继续继承管理器域的问题；
- 物品终端现在在添加/NEI 模式下保留分类栏，并允许分类栏点击交互；
- 当原生 ItemRepo 过滤器不可用时，仍把分类树同步到终端当前域，避免物品分类中显示流体/源质分类；
- 移除物品终端旧的添加提示覆盖层，改用分类栏标题行提示，与合成/样板终端一致；
- 本次仅修改物品终端接入路径，不重写 AE2 原始终端、容器或样板逻辑。

## 0. 1.1.0 英文界面补充

- 英文界面已接入，中文界面继续保留；
- 所有界面标签、状态提示、错误提示和默认空间显示通过 `core/text/Text.java` 查语言表；
- `en_US.lang` 与 `zh_CN.lang` 各有 483 个键，包含原文注释；
- `gt-recipe-names.json` 未翻译，动态属性仍使用已审核的中文配方短名；
- 系统分类运行时显示名和默认空间显示名按语言取值，存档中的稳定名称不变；
- README 已加入作者碎碎念与致谢；英文 README 仍未制作。

自动测试新增 `LocalizationSmokeTest`，实际结果：`LocalizationSmokeTest OK: 483 keys per language`。
静态检查确认 656 处 `Text.tr` 调用都有对应语言键。

## 1. 已修复问题

### P0：分类存档内部结构损坏被静默覆盖

**原因**

`SaveDocument.load()` 原先只比较顶层 group 数量、默认组、物理终端映射和无线记忆；
`CategoryGroupPersistence.fromJson()` 对缺失的 item/fluid/essentia 字段、缺失的
`categories` 数组、无效分类/成员节点会走宽松修复或跳过路径。损坏文件仍能通过顶层
检查，随后保存时被写成空域。

**修复**

- 在 `CategoryGroupPersistence` 增加严格 v4 文档校验；
- 每个 group 必须具有 `item`、`fluid`、`essentia` 三个域对象；
- 每个域对象必须具有 `categories` 数组；合法空数组允许通过，缺失数组拒绝；
- 每个分类必须具有字符串 id/name；同域重复 ID 拒绝；
- `parentId` 必须指向同域分类；循环父子关系拒绝；嵌套深度上限 512；
- `manual`/`excluded` 如果存在必须是对象数组，并按域检查成员身份字段；
- `SaveDocument.load()` 在任何宽松解析前执行上述校验；
- 校验失败时 `CategoryStorageSession` 进入错误状态、禁止写入，不覆盖原文件；
- 错误提示使用中文前缀：
  `分类存档读取失败，已禁止写入: 分类存档内部结构损坏: ...`。

原有安全机制保持不变：存档路径规范化、符号链接检查、基线外部变更检查、
临时文件原子替换、单文件 `.bak` 备份和保存失败内存回滚；没有增加批量备份。

**自动测试证据**

`storageTest` 中新增并实际执行：

- item / fluid / essentia 三个域分别删除 `categories` 后均拒绝；
- 拒绝后 `save()` 和分类操作都不能写入；
- 退出会话后文件字节保持不变；
- 注入非法 fluid 成员后拒绝，原文件保持不变；
- 合法空分类域可以正常读取；
- 缺少可选 `manual`/`excluded` 字段的旧结构仍能读取。

### P1：方案大小限制不对称

- `CategoryScheme.MAX_BYTES` 由 4 MiB 调整为 **16 MiB**；
- `CategoryScheme.toJson()` 在导出后检查最终 UTF-8 字节数，超限抛出包含实际大小和上限的中文提示；
- `CategoryScheme.fromJson()` 检查空文件和 UTF-8 超限；
- `SchemeFiles.readFile()` 的读取上限同步为 16 MiB；
- 导出界面显示实际失败原因；导入界面同样显示具体原因；
- 不静默截断分类规则、物品、流体或源质成员。

**自动测试证据**

`cat07SchemeTest` 新增并实际通过：

- 75000 个物品成员的方案生成；
- 生成结果超过 4 MiB 后能够在 16 MiB 限制下重新导入；
- 导入后成员数量保持 75000，未被截断。

### P1：三个分类域数量限制不一致

- 分类数量限制明确为 **每个域独立 5000 个**；
- item、fluid、essentia 在导入和导出路径都使用同一限制；
- `CategoryScheme.createGroup()` 也会重新检查限制；
- 方案结构校验拒绝重复分类 ID、缺失父节点、循环父子关系；
- 同时设置 512 层嵌套上限。

**自动测试证据**

`cat07SchemeTest` 新增并实际通过：

- item、fluid、essentia 三个域分别测试 4999 / 5000 / 5001；
- 5000 及以下接受，5001 拒绝；
- 超过 5000 个 item 分类的导出被拒绝；
- 重复 ID、循环父子关系被拒绝。

## 2. 本轮补充审计结果

- **存档隔离**：路径校验、单存档目录、基线检查和现有 `storageTest` 测试通过；未修改终端接入。
- **保存失败**：只读/外部修改/写失败回滚已有实现，本轮回归通过；失败后禁止自动写入已覆盖。
- **方案导入失败**：导入继续使用独立 group 身份与唯一名称；导入前先经过严格结构校验；失败不改变现有分类。
- **未知资源**：缺失物品、缺失 Mod、未知流体和未知源质仍以稳定的原始键保留，不删除分类结构，也不会崩溃。
- **分类引擎**：手动、排除、规则、父子分类、多选和跨域行为由既有测试覆盖并通过；本轮未改变这些算法。
- **终端兼容**：本轮没有改终端接入代码；现有图标、配方属性、管理界面和终端布局测试全部通过。
- **性能**：运行已有 `cat05PerformanceTest`：
  - 60000 candidates，500 categories，100000 relations；
  - filter 150 ms，batch 12 ms，total 203 ms；
  - 本机测试 heap delta 约 52 MB。
  本轮没有发现需要为本审计新增的每帧全量扫描；未改变现有缓存生命周期。

## 3. 自动测试记录

实际执行命令：

```text
gradle build --offline --no-daemon
gradle cat05PerformanceTest --offline --no-daemon
```

结果：

- `gradle build`：BUILD SUCCESSFUL；
- `CategoryStorageSmokeTest`：OK（含本轮损坏存档检查）；
- `Cat07SchemeTest`：9 checks PASS；
- `Cat06IconTest`：13 checks PASS；
- `LocalizationSmokeTest`：483 keys per language PASS；
- `Cat05CoreTest`、`Cat05PerformanceTest`、分类引擎与终端布局等既有测试全部通过；
- `cat05PerformanceTest`：通过。

## 4. 静态检查记录

- 1.1.3 JAR 内已确认包含内置十二版 `.aecat` 预设文件；
- JAR 内包含 `LICENSE`、`COPYING`、`COPYING.LESSER`、`THIRD-PARTY-NOTICES.md`；
- GitHub 干净源码目录除标准 Gradle Wrapper JAR 外不包含第三方开发 JAR，也不包含 `build/`、测试截图、日志、存档或内部交接文档；
- Git 跟踪文件中的旧内部交接文档已移除；
- 分类数量、方案大小、存档内部结构均有对应代码和测试；
- 版本号在 `build.gradle`、`mcmod.info` 和发布文档中统一为 `1.1.3`；
- Gradle Wrapper 已生成并纳入干净源码目录。

## 5. 许可证审计

项目许可证：**LGPL-3.0-only**。已添加官方 LGPL-3.0、GPL-3.0 文本以及第三方声明。

检查结果：

- 本项目 `src/` 未发现复制进来的第三方代码文件、版权文件头或第三方贴图；
- 资源目录只有文本、语言、配方短名 JSON 和项目代码生成内容，没有复制的第三方模型/贴图；
- AE2 GTNH Unofficial、NotEnoughItems GTNH、GTNH Lib 的上游许可证为 LGPL-3.0；
- fastutil 与 Gson 使用 Apache-2.0；
- Thaumcraft 仅作为可选运行时目标，通过反射访问，不复制其源码或资源；
- 当前 GitHub 源码和 mod JAR 不重新分发上述开发依赖 JAR；clean source 中仅保留 Gradle 自身的 Wrapper JAR（Apache-2.0，构建工具必需），因此未发现许可证冲突。

第三方依赖版本、来源与许可证见 `THIRD-PARTY-NOTICES.md`。如果未来要直接分发
第三方 JAR，仍需按其上游许可证保留声明和许可证文本；本轮不这样做。

## 6. 未完成或仍需确认

1. **本轮没有重新启动游戏做实机回归**。自动测试和静态检查通过不等于所有 GUI 场景已手动验证。
2. 仍需作者手动验证：
   - 正常存档加载、损坏存档中文提示、损坏后继续操作和退出不覆盖；
   - 75000 成员方案的真实导出/导入 UI 及大小提示；
   - 3 个域的分类限制在游戏内 UI 中的错误提示；
   - 已适配终端的普通操作回归（不改变原接入方案）；
   - 中英文界面切换、英文错误提示和默认空间显示；
   - 物品终端从成员页进入“终端添加”后左侧分类栏仍可见，物品域不显示流体/源质分类。
3. 多人服务器、所有可选模组组合、未安装 Thaumcraft 的可选环境未完整覆盖。
4. GitHub 源码需要本地准备 `libs/` 中的第三方 JAR 才能构建；依赖获取说明已写入 `BUILD.md`。
5. 当前版本内置作者个人预设「GTNH · 电压优先 12 精简版」；该预设已通过内置加载测试，仍需实机确认导入后的界面和分类显示。

## 7. 发布产物

- 版本：`1.1.3`
- JAR：`GTNH-AE2-Advanced-Categories-1.1.3.jar`
- JAR 大小：648074 bytes
- SHA-256：`F52EEC6E734EAA5463014271E995D619FFA06B72FE960C2FE8FCBA396F181866`
- GitHub 干净源码目录：`github-source/`
- 完整源码压缩包：见 `release/` 下对应源码包
