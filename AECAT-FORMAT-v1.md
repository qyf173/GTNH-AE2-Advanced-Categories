# AECAT Format v1

扩展名：`.aecat`  
编码：UTF-8 JSON 文本  
格式固定标识：`ae2-advanced-categories`  
格式版本：`1`

## 顶层字段

```json
{
  "format": "ae2-advanced-categories",
  "formatVersion": 1,
  "name": "GTNH 通用分类",
  "author": "",
  "description": "",
  "schemeVersion": "1.0",
  "createdWith": "1.0.0-rc.1",
  "targetModpack": "GTNH 2.9.x",
  "targetMinecraftVersion": "1.7.10",
  "domains": {
    "item": { "version": 2, "categories": [] },
    "fluid": { "categories": [] },
    "essentia": { "categories": [] }
  },
  "optionalMetadata": {}
}
```

## 分类结构

`domains.item.categories` / `domains.fluid.categories` / `domains.essentia.categories` 中的每一项包含：

- `id`：方案内分类标识；
- `name`：显示名称；
- `parentId`：父分类标识，可选；
- `order`：同级排序；
- `favorite` / `favoriteOrder`：收藏及收藏排序；
- `manual`：手动成员；
- `excluded`：排除成员；
- `rule`：物品分类规则，可选；
- `icon`：分类图标，可选。

方案中不保存：

- 终端坐标或物理终端绑定；
- 无线终端最后空间；
- 存档名或本机绝对路径；
- 当前库存、搜索、滚动位置、选择和撤销历史。

## 图标

`icon` 对象：

```json
{
  "registry": "minecraft:iron_ingot",
  "metadata": 0,
  "nbt": "<optional Base64 compressed NBT>"
}
```

- `registry` 保留原始注册名大小写；
- `metadata` 为物品元数据；
- `nbt` 为可选显示 NBT，经过键名清理和大小限制；
- 缺失/未知注册名在导入时保留数据，渲染时安全降级。

## 规则

物品规则沿用现有规则引擎 JSON：

- `and` / `or` / `not` / `leaf`；
- leaf 类型：registry、display、mod ID、metadata、OreDictionary、NBT；
- 不可识别或缺失规则保留为不可用数据，不会被解释为匹配全部。

## 导入规则

- 仅创建新的分类空间；
- 不覆盖已有空间；
- 同一个方案重复导入得到两个独立空间；
- 文件最大 4 MiB；
- 分类节点上限 5000；
- 字符串上限 4096 字符；
- 格式/版本不匹配时拒绝导入。

## 兼容性

旧版分类图标中保存的低大小写 registry 名称可被当前读取器大小写兼容解析。新导出文件优先写原始注册名。
