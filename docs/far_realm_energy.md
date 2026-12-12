# 远境能量机器与转化配方

远境能量与 RF/FE 相互独立。机器无需安装 CraftTweaker 即可放置、储能和传输；安装 CraftTweaker 1.12 后，可通过脚本配置转化配方。

## 机器

| 机器 ID | 名称 | 容量 | 使用方法 |
| --- | --- | ---: | --- |
| `gct_additions:far_realm_energy_extractor` | 远境能量提取器 | 100000 | 自动寻找 7 格内已激活且完全展开的第二阶段传送门，总计每 tick 提取 1 点能量，并向相邻的远境能量接收机器供能。 |
| `gct_additions:far_realm_converter` | 远境转化台 | 10000 | 右键放入一个物品；有配方和能量时，100 tick 后转化为配方输出。取出输出后才会开始下一次转化。 |

提取器不因附近传送门数量增加而提高提取速度；未激活、启动或扩张中、坍缩中、已消失的裂隙均不提供能量。库存、能量和进度会存入 NBT。能量不足时转化暂停，补足后继续。转化台以渐进方式支付配方总能耗；中途取走物品会取消本次进度，已使用能量不退还。

没有预置物品转化配方，也没有自动启用本目录中的示例脚本。

安装 JEI 后，可在“远境转化”分类查看已配置的输入、输出、5 秒耗时和远境能耗。矿辞输入会轮流展示匹配物品，NBT 输入保留脚本中的标签；脚本增删配方后 JEI 会同步更新。没有配方时可对转化台查询 JEI 说明页，查看放入物品和供能方式。

JEI 的“生物疫变转化”分类展示流浪残存者到疫变掠夺者、眼魔到蓝焰眼魔的两条转化，以及连续蓝焰效果 5 秒或接触扭曲遗址爆弹扩散光环的条件。可通过相关刷怪蛋查询，或查看奥术爆弹的用途。JEI 为可选依赖，不影响未安装 JEI 的客户端和服务器。

## CraftTweaker 1.12

将 `.zs` 文件放入整合包的 `scripts/` 目录，重启游戏后生效。完整示例见 [examples/far_realm_converter.zs](examples/far_realm_converter.zs)。

```zenscript
import mods.gct_additions.FarRealmConverter;

FarRealmConverter.addRecipe("my_pearl", <minecraft:ender_pearl>, <gct_additions:plagueflame_pearl>, 100);
FarRealmConverter.addRecipe("my_ore_recipe", <ore:ingotIron>, <minecraft:gold_ingot>, 1000);

// 省略能耗参数时，总能耗为 100 点。
FarRealmConverter.addRecipe("my_default_cost", <minecraft:quartz>, <minecraft:ender_pearl>);

FarRealmConverter.removeRecipe("my_default_cost");
// FarRealmConverter.removeAll();
```

`addRecipe(id, input, output, energyCost)` 的输入为 `IIngredient`，支持矿物词典与 CraftTweaker 的 NBT 匹配条件。每次只消耗一个输入物品，因此不支持 `input * 2` 等多物品输入；输出可以是一个合法物品堆。配方总能耗允许 0～1000000；每次转化均需 100 tick，能量分摊到各 tick 支付，因此每 tick 的能耗不会超过转化台的 10000 点容量。高能耗配方需要提取器在转化期间持续供能。

同一 ID 用于识别配方；移除或修改配方后，进行中的旧配方会重新校验，避免使用旧进度获得新输出。输入的 transformer 函数不在转化台上执行，请直接写出完整输出。非法参数会写入 `crafttweaker.log`，不会加入损坏配方。

接口使用官方推荐的 `@ZenRegister`、`@ZenClass` 和 `IAction`，参照 [CraftTweaker 1.12 开发文档](https://docs.blamejared.com/1.12/en/Dev_Area/) 与 [ZenRegister 文档](https://docs.blamejared.com/1.12/en/Dev_Area/ZenAnnotations/Annotation_ZenRegister)。
