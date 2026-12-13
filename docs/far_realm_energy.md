# 远境能量机器与转化配方

远境能量与 RF/FE 相互独立。机器无需安装 CraftTweaker 即可放置、储能和传输；安装 CraftTweaker 1.12 后，可通过脚本配置转化配方。

## 机器

| 机器 ID | 名称 | 容量 | 使用方法 |
| --- | --- | ---: | --- |
| `gct_additions:far_realm_energy_extractor` | 远境能量提取器 | 100000 | 自动寻找 7 格内已激活且完全展开的第二阶段传送门，总计每 tick 提取 1 点能量，并向相邻的远境能量接收机器供能。 |
| `gct_additions:far_realm_converter` | 远境转化台 | 10000 | 右键放入一个物品；有配方和能量时，100 tick 后转化为配方输出。取出输出后才会开始下一次转化。 |
| `gct_additions:far_realm_portal_diffuser` | 远境传送门扩散器 | 10000 | 用灵渊法杖右键启动；储能必须大于 2000，4 格内须有已完全展开的第二阶段裂隙。脉冲抵达后尝试召唤一只疫变生物，成功消耗 2000 点。 |
| `gct_additions:far_realm_energy_transmitter` | 远境能量发射器 | — | 六面附着的小接口，从宿主抽取能量，以最多 100 点/tick 送往绑定接收器的宿主。 |
| `gct_additions:far_realm_energy_receiver` | 远境能量接收器 | — | 六面附着的小接口，一个接收器可供多个发射器绑定。 |
| `gct_additions:far_realm_relay` | 中继单元 | 500000 | 六面可输入/抽取，六个面各有一枚内置发射器槽位；活动线路均分 100 点/tick 的总输出。 |

使用灵渊法杖先右键发射器选择坐标，再右键接收器完成绑定。绑定只写入发射器 NBT，接收器不保存发射器列表；重新绑定只改变当前发射器。传输不限距离，但须位于同一维度且两端区块已加载。目标满、源为空、宿主不支持相应输入/抽取、接收器拆除或端点卸载时保留链接并暂停传输。只有实际转移了能量才播放与提取器完全相同的红色能量包，停止转移时停止脉冲。绑定操作可读取所选发射器的已有区块以保存坐标，日常传输不会自动加载区块。

中继可内置六枚独立发射器：持发射器右键某一面装入，再用灵渊法杖右键该面选择对应槽位，随后右键接收器绑定。空手潜行右键该面可取出，发射器物品自身保留绑定；拆除中继会掉出所装发射器。潜行持发射器右键可沿用外置接口安装方式，接收器仍可直接外置安装。内置发射器的各自绑定只存在于对应物品 NBT 中，接收器没有绑定列表。

同一中继的内置与外置发射器共同分享最多 100 点/tick 的输出预算，只对确实可传输的线路分配。两条畅通线路各 50 点/tick；三条则轮换获得 34、33、33 点。整数余数轮换，不会始终偏向第一个发射器。阻塞线路不占额度，目标容量较小时剩余额度分给其它线路，能量总量保持守恒。

扩散器接受相邻提取器输入的远境能量。生物直接从裂隙圆心出现，不依赖附近的自然刷新落点或地面。每次按总权重 34 抽取且只召唤一只生物，不含空结果；消耗 2000 点能量必定对应一只成功生成的生物。裂隙失效或生成被外部事件取消时不消耗能量。蓝焰眼魔、疫变掠夺者、诺斯克乖戾魔、诺斯克瘟疫凝视者、疫变魔口和疯狂魔口的相对权重依次为 **10、10、5、5、3、1**。召唤成功时裂隙短暂闪烁。扩散器可在 JEI 中查询使用说明。

两个魔口的战利品表额外包含 `gct_additions:maw_tooth`（巨口之牙）：普通疫变魔口基础掉落 2～4，疯狂魔口为 4～8，均受抢夺影响。疯狂魔口还固定掉落 2 个 `gct_additions:maw_horn`（巨口之角），不受抢夺影响。

提取器不因附近传送门数量增加而提高提取速度；未激活、启动或扩张中、坍缩中、已消失的裂隙均不提供能量。库存、能量和进度会存入 NBT。能量不足时转化暂停，补足后继续。转化台以渐进方式支付配方总能耗；中途取走物品会取消本次进度，已使用能量不退还。

默认提供 25 条疫变方块转化配方，每条消耗 1 个输入，输出 1 个对应物品，耗时 100 tick（5 秒），总共消耗 100 点远境能量：

- 7 条天然方块与植物转化：扭曲岩、沼壳、裂谷页岩、远境岩及三种当地植物，分别转化为既有疫变版本。
- 16 条建筑变种转化：扭曲石砖、裂谷页岩砖两套系列，各含普通、裂纹、苔化、錾制、柱、楼梯、半砖和墙。
- 1 条暗渊溶液方块物品转化为蓝焰熔岩方块物品。
- 1 条整桶暗渊溶液转化为整桶蓝焰熔岩；配方匹配桶中实际流体，不会匹配空桶、水桶或其他流体桶。

默认配方与疫变扩散共享同一份原方块替换映射。两种双层半砖没有独立物品，转化后的半砖可正常叠放；朝向等放置属性不生成重复物品配方。奥术灰烬、尖刺与碎石等额外景观没有既有的一对一替换来源，因此不添加臆造的转化关系。法痕水晶仍不设置获取方式。

默认配方在 CraftTweaker 脚本执行之前注册，可由脚本删除、覆盖或全部清空；不会在机器查询或载入世界时自动回填。本目录中的示例脚本仍不会自动启用。

方块配方 ID 为 `gct_additions:plague/<原方块注册名的路径>`，例如 `gct_additions:plague/warprack` 和 `gct_additions:plague/warped_stone_brick_slab`；桶配方 ID 为 `gct_additions:plague/abyss_liquid_bucket`。例如使用 `FarRealmConverter.removeRecipe("gct_additions:plague/warprack");` 可仅移除扭曲岩的默认转化。

执行有效转化配方时，转化台四角会升起白色荧光，并随实际加工进度向悬浮材料汇聚；产物出现时短暂闪光。能量不足会暂停加工与束流，补能后从原进度继续，中途取走材料或取消配方不会触发完成闪光。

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
