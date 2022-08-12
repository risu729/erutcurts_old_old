/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import static com.google.common.base.Preconditions.checkState;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkArgument;
import static io.github.risu729.erutcurts.structure.nbt.Structure.Coordinate;

import com.github.steveice10.opennbt.NBTIO;
import com.github.steveice10.opennbt.tag.builtin.CompoundTag;
import com.github.steveice10.opennbt.tag.builtin.IntTag;
import com.github.steveice10.opennbt.tag.builtin.Tag;
import com.github.steveice10.opennbt.tag.builtin.ListTag;
import java.nio.file.Path;
import java.io.IOException;

final class Decoder {
  
  public static Structure fromNBT(Path p) throws IOException {
    final CompoundTag root = NBTIO.readFile(p.toFile(), false, true);
    final int formatVersion = root.<IntTag>get("format_version").getValue();
    final Coordinate size = new Coordinate(root.<ListTag>get("size").getValue().stream().map(IntTag.class::cast).mapToInt(IntTag::getValue).toArray());
    // TODO: write the rest
    return null;
  }

  private Decoder() {
    throw new AssertionError();
  }
}