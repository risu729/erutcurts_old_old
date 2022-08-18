/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.addon;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static io.github.risu729.erutcurts.structure.addon.DirectoryConfig.Behavior;
import static io.github.risu729.erutcurts.structure.addon.DirectoryConfig.Pack;

import io.github.risu729.erutcurts.structure.MCExtension;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.common.collect.MoreCollectors;

import net.lingala.zip4j.ZipFile;

final class Extractor {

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
            tempDir, Integer.MAX_VALUE, (p, attr) -> !p.equals(tempDir) && Files.isDirectory(p))) {
      packDir = stream.collect(MoreCollectors.onlyElement());
    }

    var builder = new StructureAddon.Builder();
    builder.packName(packDir.getFileName().toString());
    builder.manifest(packDir.resolve(Pack.MANIFEST_FILE));
    builder.packIcon(packDir.resolve(Pack.PACK_ICON_FILE));
    try (Stream<Path> structures = Files.walk(packDir.resolve(Behavior.STRUCTURES_DIR))) {
      structures
          .filter(p -> MCExtension.MCSTRUCTURE.extensionEquals(p))
          .collect(
              Collectors.collectingAndThen(
                  Collectors.toMap(Identifiers::getIdentifierFromPath, UnaryOperator.identity()),
                  builder::structures));
    }
    StructureAddon result = builder.build();
    QuietFileUtil.delete(tempDir);
    return result;
  }

  private Extractor() {
    throw new AssertionError();
  }
}
