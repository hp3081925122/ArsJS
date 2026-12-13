package com.hp.arsjs.kubejs;

import com.hp.arsjs.kubejs.custom.CustomGlyphEventJS;
import com.hp.arsjs.kubejs.custom.CustomPerkEventJS;
import com.hp.arsjs.kubejs.custom.CustomPerkSlotsEventJS;
import com.hp.arsjs.kubejs.custom.CustomRitualEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/**
 * ArsJS 启动期自定义内容注册事件组（ArsStartupEvents，1.20.1 Forge）。
 */
public interface ArsStartupEvents {
    EventGroup GROUP = EventGroup.of("ArsStartupEvents");

    EventHandler GLYPH = GROUP.startup("glyph", () -> CustomGlyphEventJS.class);
    EventHandler RITUAL = GROUP.startup("ritual", () -> CustomRitualEventJS.class);
    EventHandler PERK = GROUP.startup("perk", () -> CustomPerkEventJS.class);
    EventHandler PERK_SLOTS = GROUP.startup("perkSlots", () -> CustomPerkSlotsEventJS.class);
}
