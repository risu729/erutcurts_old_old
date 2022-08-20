/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import static com.google.common.base.Preconditions.checkNotNull;

import com.github.steveice10.opennbt.NBTIO;
import com.github.steveice10.opennbt.SNBTIO;
import io.github.risu729.erutcurts.Attachments;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.nio.file.Files;
import net.dv8tion.jda.api.entities.Message;
import com.google.common.io.MoreFiles;

public final class NBT {

  private static final Path TEMP_DIR = QuietFileUtil.createTempDir();
  private static final String SNBT_EXTENSION = "txt";

  public static Path convertToSNBTFile(Path nbt) throws IOException {
    checkNotNull(nbt);
    Path path = TEMP_DIR.resolve(MoreFiles.getNameWithoutExtension(nbt) + SNBT_EXTENSION);
    SNBTIO.writeFile(NBTIO.readFile(nbt.toFile(), false, true), path.toFile(), true);
    return path;
  }

  public static String convertToSNBT(Path nbt) throws IOException {
    String result = Files.readString(convertToSNBTFile(nbt));
    QuietFileUtil.delete(nbt);
    return result;
  }

  private NBT() {
    throw new AssertionError();
  }
}
