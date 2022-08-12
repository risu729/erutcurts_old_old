/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import com.github.steveice10.opennbt.NBTIO;
import com.github.steveice10.opennbt.SNBTIO;
import io.github.risu729.erutcurts.Attachments;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import net.dv8tion.jda.api.entities.Message;

public final class NBTTest {

  public static void replySNBT(Message message, Path nbt) {
    try {
      var path = QuietFileUtil.createTempDir().resolve("NBT.txt");
      SNBTIO.writeFile(NBTIO.readFile(nbt.toFile(), false, true), path.toFile(), true);
      Attachments.replySingleFile(message, path);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private NBTTest() {
    throw new AssertionError();
  }
}
