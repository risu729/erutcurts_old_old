/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.nbt;

import static io.github.risu729.erutcurts.structure.nbt.Structure.Block;
import static io.github.risu729.erutcurts.structure.nbt.Structure.Coordinate;
import static io.github.risu729.erutcurts.structure.nbt.Structure.Layer;
import static io.github.risu729.erutcurts.structure.nbt.Structure.Size;

import com.github.steveice10.opennbt.NBTIO;
import com.github.steveice10.opennbt.conversion.ConverterRegistry;
import com.github.steveice10.opennbt.conversion.TagConverter;
import com.github.steveice10.opennbt.tag.builtin.Tag;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import com.google.common.primitives.Bytes;
import com.google.common.primitives.Ints;
import io.github.risu729.erutcurts.util.MultiTypeMap;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class Decoder {

  private static final Set<Class<?>> TAG_TYPES = getTagTypes();

  @SuppressWarnings("unchecked")
  private static Set<Class<?>> getTagTypes() {
    try {
      Field field = ConverterRegistry.class.getDeclaredField("typeToConverter");
      field.setAccessible(true);
      return ((Map<Class<?>, TagConverter<? extends Tag, ?>>) field.get(null)).keySet();
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  @SuppressWarnings("unchecked")
  public static Structure fromNBT(Path p) throws IOException {

    var root =
        (Map<String, Object>)
            ConverterRegistry.convertToValue(NBTIO.readFile(p.toFile(), false, true));

    final var formatVersion = (int) root.get("format_version");
    final var size = new Size((List<Integer>) root.get("size"));
    final var structureWorldOrigin =
        new Coordinate((List<Integer>) root.get("structure_world_origin"));

    var structure = (Map<String, Object>) root.get("structure");

    final List<MultiTypeMap<String>> entities =
        ((List<Map<String, Object>>) structure.get("entities"))
            .stream().map(m -> MultiTypeMap.fromMap(m, TAG_TYPES)).toList();

    var originalBlockIndices = (List<List<Integer>>) structure.get("block_indices");

    var defaultPalette =
        (Map<String, Object>) ((Map<String, Object>) structure.get("palette")).get("default");

    Map<Integer, int[]> memoizedVersion = new HashMap<>();

    List<Block> blockPalette =
        ((List<Map<String, Object>>) defaultPalette.get("block_palette"))
            .stream()
                .map(
                    m -> {
                      MultiTypeMap<String> states =
                          ((Map<String, Object>) m.get("states"))
                              .entrySet().stream()
                                  .collect(
                                      Collectors.toMap(
                                          Map.Entry::getKey,
                                          e ->
                                              (e.getValue() instanceof Byte b)
                                                  ? b != 0
                                                  : e.getValue(),
                                          (v1, v2) -> v1,
                                          () -> new MultiTypeMap<String>(Block.STATES_TYPES)));
                      int versionInt = (int) m.get("version");
                      int[] version;
                      if (memoizedVersion.containsKey(versionInt)) {
                        version = memoizedVersion.get(versionInt);
                      } else {
                        version =
                            Bytes.asList(Ints.toByteArray(versionInt)).stream()
                                .mapToInt(Byte::intValue)
                                .toArray();
                        memoizedVersion.put(versionInt, version);
                      }
                      return new Block(
                          (String) m.get("name"),
                          states,
                          Collections.<String, Object>emptyMap(),
                          null,
                          version);
                    })
                .toList();

    var blockPositionData =
        (Map<String, Map<String, Object>>) defaultPalette.get("block_position_data");

    final Map<Coordinate, Layer> blockIndices = new HashMap<>();
    List<Coordinate> coordinates = size.coordinates();

    // memoizes if both blocks don't have blockPositionData
    Table<Integer, Integer, Layer> memoizedLayer = HashBasedTable.create();

    for (int i = 0, volume = size.volume(); i < volume; i++) {
      List<Integer> basicBlockIndices = new ArrayList<>();
      List<Block> blocks = new ArrayList<>();

      for (int j = 0; j < 2; j++) {
        int blockPaletteIndex = originalBlockIndices.get(j).get(i);

        if (blockPaletteIndex == -1) {
          blocks.add(null);
          basicBlockIndices.add(blockPaletteIndex);

        } else {
          Block basicBlock = blockPalette.get(blockPaletteIndex);
          Optional<Map<String, Object>> complexBlock =
              Optional.ofNullable(
                  blockPositionData.get(String.valueOf(i + volume * j))); // using flattened index

          if (complexBlock.isEmpty()) {
            blocks.add(basicBlock);
            basicBlockIndices.add(blockPaletteIndex);

          } else {
            MultiTypeMap<String> blockEntityData =
                MultiTypeMap.fromMap(
                    complexBlock
                        .map(m -> (Map<String, Object>) m.get("block_entity_data")) // nullable
                        .orElse(basicBlock.blockEntityData()), // default value
                    TAG_TYPES);

            Integer tickDelay =
                complexBlock
                    .map(m -> (List<Map<String, Object>>) m.get("tick_queue_data")) // nullable
                    .map(l -> l.get(0))
                    .map(m -> (Integer) m.get("tick_delay"))
                    .orElse(basicBlock.tickDelay()); // default value

            blocks.add(
                new Block(
                    basicBlock.name(),
                    basicBlock.states(),
                    blockEntityData,
                    tickDelay,
                    basicBlock.version()));
          }
        }
      }
      Layer layer;
      if (basicBlockIndices.size() == 2) {
        if (memoizedLayer.contains(basicBlockIndices.get(0), basicBlockIndices.get(1))) {
          layer = memoizedLayer.get(basicBlockIndices.get(0), basicBlockIndices.get(1));
        } else {
          layer = new Layer(blocks);
          memoizedLayer.put(basicBlockIndices.get(0), basicBlockIndices.get(1), layer);
        }
      } else {
        layer = new Layer(blocks);
      }
      blockIndices.put(coordinates.get(i), layer);
    }

    return new Structure(
        formatVersion,
        size,
        Collections.unmodifiableMap(blockIndices),
        entities,
        structureWorldOrigin);
  }

  private Decoder() {
    throw new AssertionError();
  }
}
