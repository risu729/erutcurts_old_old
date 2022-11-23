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

import static com.google.common.base.Preconditions.checkNotNull;

final class Generator {

  private Generator() {
    throw new AssertionError();
  }

  public static Path generateBehavior(StructureAddon structureAddon, Path target)
      throws IOException {
    return generateBehavior(structureAddon, target, false);
  }

  public static Path generateBehavior(
      StructureAddon structureAddon, Path target, boolean isDefaultNamespaceExplicit)
      throws IOException {
    checkNotNull(structureAddon);
    checkNotNull(target);
    Path tempDir = QuietFileUtil.createTempDir();
    Path packDir = generateBehaviorDirectory(structureAddon, tempDir, isDefaultNamespaceExplicit);
    Path result = zip(packDir, target, MCExtension.MCPACK);
    QuietFileUtil.delete(tempDir);
    return result;
  }

  private static Path generateBehaviorDirectory(
      StructureAddon structureAddon, Path tempDir, boolean isDefaultNamespaceExplicit)
      throws IOException {
    Path behaviorDir = Files.createDirectory(tempDir.resolve(structureAddon.getPackName()));
    Path structuresDir = Files.createDirectory(behaviorDir.resolve(DirectoryConfig.Behavior.STRUCTURES_DIR));

    Files.writeString(
        behaviorDir.resolve(DirectoryConfig.Pack.MANIFEST_FILE), structureAddon.getManifest().toJson());
    Files.copy(structureAddon.getPackIcon(), behaviorDir.resolve(DirectoryConfig.Pack.PACK_ICON_FILE));
    structureAddon
        .getStructures()
        .forEach(
            (key, value) ->
                QuietFileUtil.copy(
                    value,
                    structuresDir.resolve(Identifiers.toPath(key, isDefaultNamespaceExplicit))));
    return behaviorDir;
  }

  public static Path generateWorld(StructureAddon structureAddon, Path target) throws IOException {
    throw new UnsupportedOperationException();
  }

  private static Path generateWorldDirectory(StructureAddon structureAddon, Path tempDir)
      throws IOException {
    // TODO: generate level.dat, world_icon, behavior, function
    throw new UnsupportedOperationException();
  }

  private static Path zip(Path dirToZip, Path target, MCExtension extension) throws IOException {
    Files.createDirectories(target);

    Path zipFilePath;
    for (int i = 0; ; i++) {
      zipFilePath =
          target.resolve(
              dirToZip.getFileName().toString()
                  + (i == 0 ? "" : "_" + i)
                  + extension.toStringWithPeriod());
      if (Files.notExists(zipFilePath)) {
        break;
      }
    }

    try (var zipFile = new ZipFile(zipFilePath.toFile())) {
      zipFile.addFolder(dirToZip.toFile());
    }

    return zipFilePath;
  }
}
