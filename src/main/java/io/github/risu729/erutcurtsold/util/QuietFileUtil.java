/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.util;

import com.google.common.io.MoreFiles;
import com.google.common.io.RecursiveDeleteOption;
import io.github.risu729.erutcurtsold.Erutcurts;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

public final class QuietFileUtil { // might be deleted

  private QuietFileUtil() {
    throw new AssertionError();
  }

  public static Path createTempDir() {
    try {
      return Files.createTempDirectory(Erutcurts.TEMP_DIR, null);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static Path copyToDir(Path source, Path targetDir, CopyOption... options) {
    return copyToDir(source, targetDir, false, options);
  }

  public static Path copyToDir(
      Path source, Path targetDir, boolean usesUniqueName, CopyOption... options) {
    checkNotNull(targetDir);
    checkArgument(Files.exists(targetDir) && Files.isDirectory(targetDir));

    return copy(source, targetDir.resolve(source.getFileName()), usesUniqueName, options);
  }

  public static Path copy(Path source, Path target, CopyOption... options) {
    return copy(source, target, false, options);
  }

  public static Path copy(Path source, Path target, boolean usesUniqueName, CopyOption... options) {
    checkNotNull(source);
    checkNotNull(target);
    checkNotNull(options);
    checkArgument(
        !usesUniqueName
            || Arrays.stream(options).noneMatch(o -> o == StandardCopyOption.REPLACE_EXISTING));

    try {
      Files.createDirectories(target.getParent());
      return Files.copy(source, usesUniqueName ? getUniqueFilename(target) : target, options);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static Path getUniqueFilename(Path path) {
    for (int i = 2; Files.exists(path); i++) {
      path =
          path.getParent()
              .resolve(
                  MoreFiles.getNameWithoutExtension(path)
                      + '_'
                      + i
                      + MoreFiles.getFileExtension(path));
    }
    return path;
  }

  public static void delete(Path path) {
    checkNotNull(path);
    try {
      MoreFiles.deleteRecursively(path, RecursiveDeleteOption.ALLOW_INSECURE);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
