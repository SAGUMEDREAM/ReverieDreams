package cc.thonly.reverie_dreams.util;

import java.util.Locale;

/** Language files shipped by the mod, shared by datagen and server-side readers. */
public enum BundledLanguage {
    ZH_CN, EN_US, ZH_TW, JA_JP, ZH_HK;

    private final String code = name().toLowerCase(Locale.ROOT);

    public String code() {
        return code;
    }

    public static BundledLanguage forCode(String code) {
        for (var language : values()) {
            if (language.code.equalsIgnoreCase(code)) {
                return language;
            }
        }
        return EN_US;
    }
}
