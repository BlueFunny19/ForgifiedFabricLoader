/*
 * Copyright 2016 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.fabricmc.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import net.fabricmc.loader.impl.discovery.FMLMetadataWrapper;
import net.fabricmc.loader.impl.metadata.DependencyOverrides;
import net.fabricmc.loader.impl.metadata.ModMetadataParser;
import net.fabricmc.loader.impl.metadata.ParseMetadataException;
import net.fabricmc.loader.impl.metadata.VersionOverrides;
import org.junit.jupiter.api.Test;

class FMLMetadataWrapperTest {
    @Test
    void preservesEntrypointOrderAndLanguageAdapters() throws ParseMetadataException {
        var metadata = wrap("""
                {"main": ["example.First", {"adapter": "custom", "value": "example.Second::init"}]}
                """);
        var entries = metadata.getEntrypoints("main");

        assertEquals(Set.of("main"), metadata.getEntrypointKeys());
        assertEquals(2, entries.size());
        assertEquals("default", entries.getFirst().getAdapter());
        assertEquals("example.First", entries.getFirst().getValue());
        assertEquals("custom", entries.getLast().getAdapter());
        assertEquals("example.Second::init", entries.getLast().getValue());
        assertTrue(metadata.getEntrypoints("server").isEmpty());
        assertThrows(UnsupportedOperationException.class, entries::clear);
    }

    @Test
    void reportsTheModAndEntrypointForAMissingTarget() {
        var exception = assertThrows(IllegalArgumentException.class, () -> wrap("""
                {"client": [{"adapter": "custom"}]}
                """));

        assertTrue(exception.getMessage().contains("native_example"));
        assertTrue(exception.getMessage().contains("client"));
    }

    private static FMLMetadataWrapper wrap(String entrypoints) throws ParseMetadataException {
        String json = """
                {
                  "schemaVersion": 1,
                  "id": "native_example",
                  "version": "1.0.0",
                  "custom": {"fabric:entrypoints": %s}
                }
                """.formatted(entrypoints);
        var input = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        var metadata = ModMetadataParser.parseMetadata(input, "test.jar", List.of(), new VersionOverrides(),
                new DependencyOverrides(Path.of("build/test-config")), false);
        return new FMLMetadataWrapper(metadata);
    }
}
