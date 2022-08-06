/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import com.github.steveice10.opennbt.NBTIO;
import com.github.steveice10.opennbt.tag.builtin.CompoundTag;
import com.github.steveice10.opennbt.tag.builtin.IntTag;
import com.github.steveice10.opennbt.tag.builtin.ListTag;
import com.github.steveice10.opennbt.tag.builtin.StringTag;
import io.github.risu729.erutcurts.command.*;
import io.github.risu729.erutcurts.util.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.entities.Message;

final class NBTTest {

  public static void replyNBT(Message message, Path nbt) {
    Path cacheDir = FileUtil.createTempDir();
    try {
      // Path file = cacheDir.resolve(Path.of("NBT.txt"));
      CompoundTag structure =
          NBTIO.readFile(nbt.toFile(), false, true).<CompoundTag>get("structure");
      List<String> blockName =
          structure
              .<CompoundTag>get("palette")
              .<CompoundTag>get("default")
              .<ListTag>get("block_palette")
              .getValue()
              .stream()
              .map(t -> (CompoundTag) t)
              .map(t -> t.<StringTag>get("name"))
              .map(StringTag::getValue)
              .toList();
      Map<String, Long> blockCount =
          structure.<ListTag>get("block_indices").<ListTag>get(0).getValue().stream()
              .map(t -> (IntTag) t)
              .map(IntTag::getValue)
              .filter(i -> i != 0)
              .collect(Collectors.groupingBy(blockName::get, Collectors.counting()));
      UtilCommands.replyDebugLog(message, blockCount);
      // SNBTIO.writeFile(, file.toFile(), true);
      // AttachmentUtil.replySingleFile(message, file,
      // ActionRow.of(CustomizedButton.DELETE.toButton()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    FileUtil.delete(cacheDir);
  }
}
