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

package net.fabricmc.loader.impl.launch;

import java.util.List;

import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.VersionParsingException;
import org.spongepowered.asm.mixin.FabricUtil;

public final class FabricMixinVersions {
    // Sorted by the minimum compatible Fabric Loader version, newest first.
    private static final List<LoaderMixinVersionEntry> VERSIONS = List.of(
            version("0.19.4", FabricUtil.COMPATIBILITY_0_17_4),
            version("0.19.0", FabricUtil.COMPATIBILITY_0_17_1),
            version("0.18.4", FabricUtil.COMPATIBILITY_0_17_0),
            version("0.17.3", FabricUtil.COMPATIBILITY_0_16_5),
            version("0.16.0", FabricUtil.COMPATIBILITY_0_14_0),
            version("0.12.0-", FabricUtil.COMPATIBILITY_0_10_0));

    private FabricMixinVersions() {
    }

    static List<LoaderMixinVersionEntry> getVersions() {
        return VERSIONS;
    }

    public static String getMinLoaderVersion(int mixinCompat) {
        for (var entry : VERSIONS) {
            if (entry.mixinVersion() == mixinCompat) {
                return entry.loaderVersion().getFriendlyString();
            }
        }

        return null;
    }

    private static LoaderMixinVersionEntry version(String loaderVersion, int mixinVersion) {
        try {
            return new LoaderMixinVersionEntry(SemanticVersion.parse(loaderVersion), mixinVersion);
        } catch (VersionParsingException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    record LoaderMixinVersionEntry(SemanticVersion loaderVersion, int mixinVersion) {
    }
}
