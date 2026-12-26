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

import java.util.List;

import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.ModDependency.Kind;
import net.fabricmc.loader.impl.launch.FabricMixinBootstrap;
import net.fabricmc.loader.impl.launch.FabricMixinVersions;
import net.fabricmc.loader.impl.metadata.BuiltinModMetadata;
import net.fabricmc.loader.impl.metadata.ModDependencyImpl;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.FabricUtil;

class FabricMixinCompatibilityTest {
    @Test
    void usesOldestCompatibilityWhenTheLoaderIsUnconstrained() {
        var metadata = new BuiltinModMetadata.Builder("example", "1.0").build();

        assertEquals(FabricUtil.COMPATIBILITY_0_9_2, FabricMixinBootstrap.getMixinCompat(metadata));
    }

    @Test
    void selectsTheOldestAllowedLoaderAcrossRequirementsAndExclusions() throws VersionParsingException {
        var metadata = new BuiltinModMetadata.Builder("example", "1.0")
                .addDependency(new ModDependencyImpl(Kind.DEPENDS, "fabricloader", List.of(">=0.16.0")))
                .addDependency(new ModDependencyImpl(Kind.BREAKS, "fabric-loader", List.of("<0.19.0")))
                .build();

        int compatibility = FabricMixinBootstrap.getMixinCompat(metadata);
        assertEquals(FabricUtil.COMPATIBILITY_0_17_1, compatibility);
        assertEquals("0.19.0", FabricMixinVersions.getMinLoaderVersion(compatibility));
    }

    @Test
    void rejectsConflictingLoaderRequirements() throws VersionParsingException {
        var metadata = new BuiltinModMetadata.Builder("example", "1.0")
                .addDependency(new ModDependencyImpl(Kind.DEPENDS, "fabricloader", List.of(">=0.19.4")))
                .addDependency(new ModDependencyImpl(Kind.BREAKS, "fabricloader", List.of(">=0.19.3")))
                .build();

        assertThrows(IllegalStateException.class, () -> FabricMixinBootstrap.getMixinCompat(metadata));
    }
}
