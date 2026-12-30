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

package net.fabricmc.loader.impl.util;

// Modified for the NeoForge 26.3 backport of Fabric Loader 0.20.1.

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipError;

public final class FileSystemUtil {
    public static class FileSystemDelegate implements AutoCloseable {
        private final FileSystem fileSystem;
        private final boolean owner;

        public FileSystemDelegate(FileSystem fileSystem, boolean owner) {
            this.fileSystem = fileSystem;
            this.owner = owner;
        }

        public FileSystem get() {
            return fileSystem;
        }

        @Override
        public void close() throws IOException {
            if (owner) {
                fileSystem.close();
            }
        }
    }

    private FileSystemUtil() {
    }

    public enum AccessMode {
        READ_ONLY(Map.of("accessMode", "readOnly")), // Supported by ZipFileSystem on Java 25 and later.
        READ_WRITE(Map.of()), READ_WRITE_CREATE(Map.of("create", "true"));

        private final Map<String, String> fsArgs;

        AccessMode(Map<String, String> fsArgs) {
            this.fsArgs = fsArgs;
        }
    }

    public static FileSystem newReadOnlyJarFileSystem(Path path) throws IOException {
        // FML content roots can be paths from non-default providers that ZipFS cannot reopen by URI.
        return FileSystems.newFileSystem(path, AccessMode.READ_ONLY.fsArgs);
    }

    public static FileSystemDelegate getJarFileSystem(Path path, boolean create) throws IOException {
        return getJarFileSystem(path.toUri(), create);
    }

    public static FileSystemDelegate getJarFileSystem(URI uri, boolean create) throws IOException {
        return getJarFileSystem(uri, create ? AccessMode.READ_WRITE_CREATE : AccessMode.READ_WRITE);
    }

    public static FileSystemDelegate getJarFileSystem(Path path, AccessMode accessMode) throws IOException {
        return getJarFileSystem(path.toUri(), accessMode);
    }

    public static FileSystemDelegate getJarFileSystem(URI uri, AccessMode accessMode) throws IOException {
        URI jarUri;

        try {
            jarUri = new URI("jar:" + uri.getScheme(), uri.getHost(), uri.getPath(), uri.getFragment());
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }

        boolean opened = false;
        FileSystem ret;

        try {
            ret = FileSystems.getFileSystem(jarUri);
        } catch (FileSystemNotFoundException ignore) {
            try {
                ret = FileSystems.newFileSystem(jarUri, accessMode.fsArgs);
                opened = true;
            } catch (FileSystemAlreadyExistsException ignore2) {
                ret = FileSystems.getFileSystem(jarUri);
            } catch (IOException | ZipError e) {
                throw new IOException("Error accessing " + uri + ": " + e, e);
            }
        }

        if (!opened && accessMode != AccessMode.READ_ONLY && ret.isReadOnly()) {
            throw new IllegalStateException(
                    String.format("file %s is already open read-only and can't be reopened for writing", uri));
        }

        return new FileSystemDelegate(ret, opened);
    }
}
