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

package org.sinytra.loader;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.MappingWriter;
import net.fabricmc.mappingio.adapter.MappingDstNsReorder;
import net.fabricmc.mappingio.adapter.MappingNsCompleter;
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.mappingio.format.MappingFormat;
import net.fabricmc.mappingio.format.proguard.ProGuardFileReader;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import net.fabricmc.mappingio.tree.VisitOrder;

/** Builds the loader's two mapping resources from the same set of class and member names. */
public final class GenerateMappings {
    private static final String OFFICIAL = "official";
    private static final String INTERMEDIARY = "intermediary";
    private static final String MOJANG = "mojang";

    private GenerateMappings() {
    }

    public static void main(String[] args) throws IOException {
        var names = new MemoryMappingTree();
        readMojang(Path.of(args[0]), names);
        readMojang(Path.of(args[1]), names);
        try (var jar = FileSystems.newFileSystem(Path.of(args[2]))) {
            MappingReader.read(jar.getPath("/mappings/mappings.tiny"), new MappingDstNsReorder(names, INTERMEDIARY));
        }

        // Only names present at runtime have a Mojang target. A missing intermediary
        // name, on the other hand, means Fabric left the official name unchanged.
        var filtered = new MemoryMappingTree();
        var toOfficial = new MappingSourceNsSwitch(filtered, OFFICIAL);
        var toMojang = new MappingSourceNsSwitch(toOfficial, MOJANG, true);
        names.accept(new MappingSourceNsSwitch(toMojang, INTERMEDIARY, true));

        var merged = new MemoryMappingTree();
        var ordered = new MappingDstNsReorder(merged, INTERMEDIARY, MOJANG);
        filtered.accept(new MappingNsCompleter(ordered, Map.of(INTERMEDIARY, OFFICIAL)));

        Path output = Path.of(args[3]);
        Files.createDirectories(output.resolve("mappings"));
        write(merged, output.resolve("mappings.tsrg"), MappingFormat.TSRG_2_FILE);
        write(merged, output.resolve("mappings/mappings.tiny"), MappingFormat.TINY_FILE);
    }

    private static void readMojang(Path path, MemoryMappingTree names) throws IOException {
        // ProGuard maps readable names to obfuscated ones. Join both sides on the latter.
        try (var reader = Files.newBufferedReader(path)) {
            ProGuardFileReader.read(reader, MOJANG, OFFICIAL, new MappingSourceNsSwitch(names, OFFICIAL));
        }
    }

    private static void write(MemoryMappingTree names, Path path, MappingFormat format) throws IOException {
        try (var writer = MappingWriter.create(path, format)) {
            // Keep both archives byte-for-byte comparable with the original 1.21.1 loader.
            names.accept(writer, VisitOrder.createByInputOrder().methodsFirst(format == MappingFormat.TSRG_2_FILE));
        }
    }
}
