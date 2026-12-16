package com.abrinsky.brineworks;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrineworksConfigTranslationTest {

    @Test
    void everyConfigSectionAndKeyHasEnglishTranslationInEnUsJson() throws IOException {
        Path langPath = Path.of("src/main/resources/assets/brineworks/lang/en_us.json");
        String jsonText = Files.readString(langPath, StandardCharsets.UTF_8);
        JsonObject lang = JsonParser.parseString(jsonText).getAsJsonObject();

        List<String> expectedKeys = new ArrayList<>();
        collectSpecKeys(BrineworksConfig.SERVER_SPEC.getSpec(), expectedKeys);

        assertTrue(expectedKeys.size() >= 12, "Expected server config sections and keys to be discovered");

        List<String> missing = new ArrayList<>();
        for (String name : expectedKeys) {
            String langKey = "brineworks.configuration." + name;
            JsonElement element = lang.get(langKey);
            if (element == null || element.getAsString().isBlank()) {
                missing.add(langKey);
            }
        }

        assertTrue(missing.isEmpty(), "Missing en_us.json translations for config keys: " + missing);
    }

    @Test
    void langAndReadmeContainNoEmOrEnDashes() throws IOException {
        for (Path path : List.of(
                Path.of("src/main/resources/assets/brineworks/lang/en_us.json"),
                Path.of("README.md")
        )) {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            assertFalse(text.contains("\u2014"), path + " must not contain em dashes");
            assertFalse(text.contains("\u2013"), path + " must not contain en dashes");
        }
    }

    private static void collectSpecKeys(UnmodifiableConfig config, List<String> out) {
        for (Map.Entry<String, Object> entry : config.valueMap().entrySet()) {
            out.add(entry.getKey());
            if (entry.getValue() instanceof UnmodifiableConfig subConfig) {
                collectSpecKeys(subConfig, out);
            }
        }
    }
}
