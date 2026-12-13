# ArsJS

Full-featured KubeJS addon for **Ars Nouveau** — covering all 18 recipe schemas, 20 runtime events, Mana/Source/Spell/Registry runtime APIs, custom glyphs/rituals/perks, custom spell books & caster items, and perk slots on any armor.

## Documentation

- **English Wiki**: https://github.com/hp3081925122/ArsJS/wiki
- **中文文档（GitHub Wiki）**: https://github.com/hp3081925122/ArsJS/wiki/Home-zh

## Highlights

- **All 18 Ars Nouveau Recipe Schemas**: `enchanting_apparatus`, `enchantment`, `imbuement`, `crush` (with `'2x minecraft:gravel @ 50%'` shorthand & `replaceOutput`), `glyph`, `caster_tome`, `armor_upgrade`, `reactive_enchantment`, `spell_write`, `prestidigitation`, `budding_conversion`, `alakarkinos_conversion`, `scry_ritual`, `dispel_entity`, `summon_ritual`, `book_upgrade`, `potion_flask`, `dye`.
- **Smart Coexistence**: `config/arsjs-common.toml` (`recipeSchemaMode = AUTO`) automatically avoids overlapping schemas when `kubejsarsnouveau` is installed, or registers all 18 schemas standalone.
- **20 Runtime Events (`ArsEvents`)**: Full spell lifecycle (`spellCast`, `spellCostCalc`, `spellModifier`, `spellResolvePre/Post`, `effectResolvePre/Post`, `spellDamagePre/Post`, `spellProjectileHit`, `dispelPre/Post`), mana & summons (`maxManaCalc`, `manaRegenCalc`, `summon`, `summonDeath`, `familiarSummon`), and ritual/source hooks (`ritualStart`, `ritualComplete`, `sourceChange`).
- **6 Runtime Tool Bindings**: `ArsMana`, `ArsSource`, `ArsSpell`, `ArsRegistry`, `ArsColor`, `ArsCrushOutput`.
- **Startup Custom Content (`ArsStartupEvents`)**: Custom Effects & Augments (`glyph`), custom Rituals (`ritual`), custom Armor Threads (`perk`), and adding perk slots to **any** vanilla/modded/KubeJS armor (`perkSlots`).
- **Custom Spell Books, Caster Items & Magic Armor Builders**: `ars_nouveau:spell_book` (custom tiers > 3, custom slots, mana bonuses, 3D texture/model), `ars_nouveau:caster_item`, and `ars_nouveau:helmet` / `chestplate` / `leggings` / `boots` (vanilla armor model, built-in 3D `light`/`medium`/`heavy` robe presets, or custom GeckoLib `.geo.json`).

## License

MIT License — see [LICENSE](LICENSE).

---

# ArsJS（新生魔艺全功能 KubeJS 附属）

面向 **新生魔艺（Ars Nouveau）** 的全功能 KubeJS 附属模组，一站式打通全量 18 种配方、20 组事件钩子、魔力/源质/法术/注册表运行时 API、自定义魔符/仪式/护甲线、自定义高阶法术书与通用施法器，以及任意护甲挂载天赋槽。

## 文档入口

- **中文 Wiki**：https://github.com/hp3081925122/ArsJS/wiki/Home-zh
- **English Wiki**：https://github.com/hp3081925122/ArsJS/wiki

## 核心特性

- **18 种新生魔艺全量配方 Schema**：覆盖附魔装置、附魔书、灌注室、粉碎魔符（支持 `'2x minecraft:gravel @ 50%'` 概率简写与 `replaceOutput`）、抄写台魔符、法术典籍、护甲升阶、反应附魔、法术铭刻、戏法铭刻、母岩转化、阿拉卡基诺斯考古转化、占卜仪式、驱散实体、召唤仪式、法术书升级、药水瓶灌装与染色。
- **旧附属智能共存**：`config/arsjs-common.toml` 默认 `recipeSchemaMode = AUTO`，单装本模组时注册全部 18 种配方，检测到 `kubejsarsnouveau` 时自动避让重叠的 6 种配方，避免冲突。
- **20 组事件钩子（`ArsEvents`）**：覆盖施法前/魔力消耗/属性修正/整段与单魔符结算/法术伤害/弹射物命中/驱散/最大魔力与回复计算/召唤与魔宠/仪式启动与完成/源质抽取修改与取消，零监听零额外开销。
- **6 个运行时工具绑定**：`ArsMana`、`ArsSource`、`ArsSpell`、`ArsRegistry`、`ArsColor`、`ArsCrushOutput`。
- **启动期自定义内容（`ArsStartupEvents`）**：自定义效果/增强魔符（`glyph`）、自定义仪式（`ritual`）、自定义护甲线（`perk`），以及为任意原版/模组/KubeJS 护甲挂载 1~3 阶天赋槽（`perkSlots`）。
- **自定义法术书、通用施法器与魔艺护甲 Builder**：支持 `ars_nouveau:spell_book`（自定义高阶 `tier`、槽位数、属性加成与 3D 换皮）、`ars_nouveau:caster_item`，以及 `ars_nouveau:helmet` / `chestplate` / `leggings` / `boots`（默认原版护甲模型、内置 3 套新生魔艺 3D 法袍预设或自定义 GeckoLib 3D 模型）。

## 开源协议

MIT License — 详见 [LICENSE](LICENSE)。
