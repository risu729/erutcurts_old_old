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

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.Comparator;
import java.nio.file.Path;
import com.google.common.collect.Table;
import com.github.steveice10.opennbt.tag.builtin.CompoundTag;
import io.github.risu729.erutcurts.util.MultiTypeMap;
import java.io.IOException;

public record Structure(int formatVersion, Coordinate size, Map<Coordinate, Layer> blockIndices, List<CompoundTag> entities, Set<Block> palette, Map<Coordinate, CompoundTag> blockPositionData, Coordinate structureWorldOrigin) {
  
  public static record Coordinate(int x, int y, int z) implements Comparable<Coordinate> {
    private static final Comparator<Coordinate> COMPARATOR = Comparator.comparingInt(Coordinate::x).thenComparingInt(Coordinate::y).thenComparingInt(Coordinate::z);

    public Coordinate(int[] list) {
      this(list[0], list[1], list[2]);
    }

    public Coordinate(List<Integer> list) {
      this(list.get(0), list.get(1), list.get(2));
    }
    
    @Override
    public int compareTo(Coordinate other) {
      return COMPARATOR.compare(this, other);
    }
  }

  public static record Layer(Block primary, Block secondary) {}

  public static record Block(String name, MultiTypeMap<String> states, int[] version) {}

  public static Structure fromNBT(Path path) throws IOException {
    return Decoder.fromNBT(path);
  }
}