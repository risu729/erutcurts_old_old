/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import static com.google.common.base.Preconditions.checkArgument;

import io.github.risu729.erutcurts.util.MultiTypeMap;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Structure(
    int formatVersion,
    Size size,
    Map<Coordinate, Layer> blockIndices,
    List<MultiTypeMap<String>> entities,
    Coordinate structureWorldOrigin) {

  public record Size(int x, int y, int z) implements Comparable<Size> {
    private static final Comparator<Size> COMPARATOR = Comparator.comparingInt(Size::volume);

    public Size {
      checkArgument(x >= 0);
      checkArgument(y >= 0);
      checkArgument(z >= 0);
    }

    public Size(List<Integer> list) {
      this(list.get(0), list.get(1), list.get(2));
    }

    public int volume() {
      return x * y * z;
    }

    public List<Coordinate> coordinates() {
      List<Coordinate> coordinates = new LinkedList<>();
      for (int x2 = 0; x2 < x; x2++) {
        for (int y2 = 0; y2 < y; y2++) {
          for (int z2 = 0; z2 < z; z2++) {
            coordinates.add(new Coordinate(x2, y2, z2));
          }
        }
      }
      return Collections.unmodifiableList(coordinates);
    }

    @Override
    public int compareTo(Size other) {
      return COMPARATOR.compare(this, other);
    }
  }

  public record Coordinate(int x, int y, int z) implements Comparable<Coordinate> {
    private static final Comparator<Coordinate> COMPARATOR =
        Comparator.comparingInt(Coordinate::x)
            .thenComparingInt(Coordinate::y)
            .thenComparingInt(Coordinate::z);

    public Coordinate(List<Integer> list) {
      this(list.get(0), list.get(1), list.get(2));
    }

    @Override
    public int compareTo(Coordinate other) {
      return COMPARATOR.compare(this, other);
    }
  }

  public record Layer(Block primary, Block secondary) {
    public Layer(List<Block> list) {
      this(list.get(0), list.get(1));
    }

    public boolean isVoid() {
      return primary == null && secondary == null;
    }
  }

  public record Block(
      String name,
      MultiTypeMap<String> states,
      MultiTypeMap<String> blockEntityData,
      Integer tickDelay,
      int[] version) {
    static final Set<Class<?>> STATES_TYPES = Set.of(String.class, Integer.class, Boolean.class);
  }

  public static Structure fromNBT(Path path) throws IOException {
    return Decoder.fromNBT(path);
  }
}
