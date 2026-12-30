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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import net.fabricmc.loader.impl.launch.FabricMixinBootstrap;
import net.fabricmc.loader.impl.metadata.DependencyOverrides;
import net.fabricmc.loader.impl.metadata.ModMetadataParser;
import net.fabricmc.loader.impl.metadata.ParseMetadataException;
import net.fabricmc.loader.impl.metadata.VersionOverrides;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.asm.mixin.FabricUtil;

final class FabricMixinCompatibilityTests {
    @TempDir
    Path configDir;

    @Test
    void mixin0175StartsAtTheLoader020Release() throws ParseMetadataException {
        assertEquals(FabricUtil.COMPATIBILITY_0_17_5, compatibility("\"depends\": {\"fabricloader\": \">=0.20\"}"));
        assertEquals(FabricUtil.COMPATIBILITY_0_17_4, compatibility("\"depends\": {\"fabricloader\": \">=0.19.5\"}"));
        assertEquals(FabricUtil.COMPATIBILITY_0_17_4,
                compatibility("\"depends\": {\"fabricloader\": \">=0.20.0-rc.1\"}"));
    }

    @Test
    void usesOldestSupportedLoaderVersionAcrossAlternatives() throws ParseMetadataException {
        assertEquals(FabricUtil.COMPATIBILITY_0_16_5,
                compatibility("\"depends\": {\"fabricloader\": [\">=0.20\", \"~0.17.3\"]}"));
        assertEquals(FabricUtil.COMPATIBILITY_0_9_2, compatibility("\"depends\": {\"minecraft\": \">=26.3\"}"));
    }

    @Test
    void excludesBrokenLoaderVersionsAcrossBothAliases() throws ParseMetadataException {
        assertEquals(FabricUtil.COMPATIBILITY_0_17_5, compatibility("""
                "depends": {"fabric-loader": ">=0.19.5"},
                "breaks": {"fabricloader": "<0.20"}
                """));
    }

    private int compatibility(String dependencies) throws ParseMetadataException {
        String json = """
                {
                    "schemaVersion": 1,
                    "id": "compat_test",
                    "version": "1.0.0",
                    %s
                }
                """.formatted(dependencies);
        var metadata = ModMetadataParser.parseMetadata(
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)),
                "compat_test.jar", List.of(), new VersionOverrides(), new DependencyOverrides(configDir), false);
        return FabricMixinBootstrap.getMixinCompat(metadata);
    }
}
