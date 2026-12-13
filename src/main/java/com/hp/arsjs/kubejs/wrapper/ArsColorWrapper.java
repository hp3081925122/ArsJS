package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.util.HideFromJS;

import java.util.List;
import java.util.Map;

/**
 * 粒子颜色工具绑定（ArsColor，1.20.1 Forge）：支持十六进制字符串、整型 RGB、数组与对象等多种写法。
 */
public final class ArsColorWrapper {
    private ArsColorWrapper() {
    }

    public static ParticleColor rgb(int r, int g, int b) {
        return new ParticleColor(clamp(r), clamp(g), clamp(b));
    }

    public static ParticleColor fromHex(String hex) {
        if (hex == null || hex.isBlank()) {
            return ParticleColor.defaultParticleColor();
        }
        String normalized = hex.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        } else if (normalized.startsWith("0x") || normalized.startsWith("0X")) {
            normalized = normalized.substring(2);
        }
        try {
            return ParticleColor.fromInt(Integer.parseInt(normalized, 16));
        } catch (NumberFormatException ex) {
            return ParticleColor.defaultParticleColor();
        }
    }

    public static ParticleColor fromInt(int rgb) {
        return ParticleColor.fromInt(rgb);
    }

    public static ParticleColor defaultColor() {
        return ParticleColor.defaultParticleColor();
    }

    @HideFromJS
    public static ParticleColor wrap(Context cx, Object from) {
        return wrapRaw(from);
    }

    @HideFromJS
    public static ParticleColor wrapRaw(Object from) {
        if (from == null) {
            return ParticleColor.defaultParticleColor();
        }
        if (from instanceof ParticleColor pc) {
            return pc;
        }
        if (from instanceof Number num) {
            return ParticleColor.fromInt(num.intValue());
        }
        if (from instanceof CharSequence seq) {
            String s = seq.toString().trim();
            if (s.isEmpty()) {
                return ParticleColor.defaultParticleColor();
            }
            if (s.contains(",")) {
                String[] parts = s.split(",");
                if (parts.length >= 3) {
                    try {
                        return rgb(
                                Integer.parseInt(parts[0].trim()),
                                Integer.parseInt(parts[1].trim()),
                                Integer.parseInt(parts[2].trim())
                        );
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return fromHex(s);
        }
        if (from instanceof List<?> list && list.size() >= 3) {
            int r = toInt(list.get(0), 255);
            int g = toInt(list.get(1), 25);
            int b = toInt(list.get(2), 180);
            return rgb(r, g, b);
        }
        if (from instanceof Map<?, ?> map) {
            Object rObj = map.containsKey("r") ? map.get("r") : map.get("red");
            Object gObj = map.containsKey("g") ? map.get("g") : map.get("green");
            Object bObj = map.containsKey("b") ? map.get("b") : map.get("blue");
            return rgb(toInt(rObj, 255), toInt(gObj, 25), toInt(bObj, 180));
        }
        return ParticleColor.defaultParticleColor();
    }

    private static int toInt(Object obj, int fallback) {
        if (obj instanceof Number num) {
            return num.intValue();
        }
        if (obj instanceof CharSequence seq) {
            try {
                return Integer.parseInt(seq.toString().trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
