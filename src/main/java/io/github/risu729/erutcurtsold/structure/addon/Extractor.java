/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold.structure.addon;

import io.github.risu729.erutcurtsold.structure.MCExtension;
import io.github.risu729.erutcurtsold.util.QuietFileUtil;
import net.lingala.zip4j.ZipFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

final class Extractor {

  private Extractor() {
    throw new AssertionError();
  }

  public static StructureAddon extractBehavior(Path pack) throws IOException {
    checkNotNull(pack);
    checkArgument(Files.isRegularFile(pack));

    Path tempDir = QuietFileUtil.createTempDir();
    try (var zipFile = new ZipFile(pack.toFile())) {
      zipFile.extractAll(tempDir.toString());
    }
    Path packDir;
    try (Stream<Path> stream =
             Files.find(
                 tempDir, Integer.MAX_VALUE,
                 (p, attr) -> !p.equals(tempDir) && Files.isDirectory(p))) {
      packDir = stream.findFirst().orElseThrow();
    }

    var builder = new StructureAddon.Builder();
    builder.packName(packDir.getFileName().toString());
    builder.manifest(packDir.resolve(DirectoryConfig.Pack.MANIFEST_FILE));
    builder.packIcon(packDir.resolve(DirectoryConfig.Pack.PACK_ICON_FILE));
    try (Stream<Path> structures = Files.walk(packDir.resolve(DirectoryConfig.Behavior.STRUCTURES_DIR))) {
      structures
          .filter(MCExtension.MCSTRUCTURE::extensionEquals)
          .collect(
              Collectors.collectingAndThen(
                  Collectors.toMap(Identifiers::getIdentifierFromPath, UnaryOperator.identity()),
                  builder::structures));
    }
    StructureAddon result = builder.build();
    QuietFileUtil.delete(tempDir);
    return result;
  }
}
