package com.ultikits.plugins.sidebar.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Locale;
import java.util.regex.Pattern;

public final class LegacyConfigText {
    private static final Pattern UPPERCASE_CODE = Pattern.compile("&[A-FK-ORX]");
    private static final Pattern EXPANDED_CODE = Pattern.compile("(?i)" + LegacyComponentSerializer.SECTION_CHAR + "([0-9a-fk-orx])");
    private static final LegacyComponentSerializer SCORE_ENTRY = LegacyComponentSerializer.builder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private LegacyConfigText() {
    }

    public static Component text(String value) {
        String ampersands = EXPANDED_CODE.matcher(value).replaceAll("&$1");
        String normalized = UPPERCASE_CODE.matcher(ampersands).replaceAll(match -> match.group().toLowerCase(Locale.ROOT));
        return LegacyComponentSerializer.legacyAmpersand().deserialize(normalized);
    }

    public static String scoreEntry(String value) {
        return SCORE_ENTRY.serialize(text(value));
    }
}
