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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.ReadOnlyFileSystemException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import net.fabricmc.loader.impl.util.FileSystemUtil;
import net.fabricmc.loader.impl.util.FileSystemUtil.AccessMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class FileSystemUtilTests {
    @Test
    void refusesWritesWhileAnArchiveIsMountedReadOnly(@TempDir Path tempDir) throws IOException {
        Path archive = tempDir.resolve("archive with spaces.jar");
        try (var writer = FileSystemUtil.getJarFileSystem(archive, true)) {
            Files.writeString(writer.get().getPath("/data.txt"), "original");
        }

        try (var reader = FileSystemUtil.getJarFileSystem(archive, AccessMode.READ_ONLY)) {
            Path data = reader.get().getPath("/data.txt");
            assertThrows(ReadOnlyFileSystemException.class, () -> Files.writeString(data, "changed"));
            assertThrows(IllegalStateException.class,
                    () -> FileSystemUtil.getJarFileSystem(archive, AccessMode.READ_WRITE));
            assertThrows(IllegalStateException.class, () -> FileSystemUtil.getJarFileSystem(archive.toUri(), true));

            try (var borrower = FileSystemUtil.getJarFileSystem(archive.toUri(), AccessMode.READ_ONLY)) {
                assertEquals("original", Files.readString(borrower.get().getPath("/data.txt")));
            }
            assertEquals("original", Files.readString(data));
        }

        try (var writer = FileSystemUtil.getJarFileSystem(archive.toUri(), false)) {
            Files.writeString(writer.get().getPath("/data.txt"), "updated");
        }
        try (var reader = FileSystemUtil.getJarFileSystem(archive, AccessMode.READ_ONLY)) {
            assertEquals("updated", Files.readString(reader.get().getPath("/data.txt")));
        }
    }

    @Test
    void opensArchiveFromAnotherFileSystemReadOnly(@TempDir Path tempDir) throws IOException {
        Path archive = tempDir.resolve("outer.jar");
        try (var outer = FileSystemUtil.getJarFileSystem(archive, true)) {
            Path nested = outer.get().getPath("/nested.jar");
            try (var zip = new ZipOutputStream(Files.newOutputStream(nested))) {
                zip.putNextEntry(new ZipEntry("data.txt"));
                zip.write("nested data".getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }

            try (var inner = FileSystemUtil.newReadOnlyJarFileSystem(nested)) {
                Path data = inner.getPath("/data.txt");
                assertEquals("nested data", Files.readString(data));
                assertThrows(ReadOnlyFileSystemException.class, () -> Files.delete(data));
            }
        }
    }
}
