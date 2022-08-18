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
import com.google.common.collect.Lists;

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
    final var size = new Size((List<Integer>) root.get("size")); // may cause exception
    final var structureWorldOrigin =
        new Coordinate((List<Integer>) root.get("structure_world_origin"));

    var structure = (Map<String, Object>) root.get("structure");

    final List<MultiTypeMap<String>> entities =
        ((List<Map<String, Object>>) structure.get("entities"))
            .stream().map(m -> MultiTypeMap.fromMap(m, TAG_TYPES)).toList();

    var originalBlockIndices = (List<List<Integer>>) structure.get("block_indices");

    var defaultPalette =
        (Map<String, Object>) ((Map<String, Object>) structure.get("palette")).get("default");

    List<BasicBlock> blockPalette =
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
                      int[] version =
                          Bytes.asList(Ints.toByteArray((int) m.get("version"))).stream()
                              .mapToInt(Byte::intValue)
                              .toArray();
                      return new BasicBlock((String) m.get("name"), states, version);
                    })
                .toList();

    var blockPositionData =
        (Map<String, Map<String, Object>>) defaultPalette.get("block_position_data");

    final Map<Coordinate, Layer> blockIndices = new HashMap<>();
    List<Coordinate> coordinates = size.coordinates();

    for (int i = 0, volume = size.volume(); i < volume; i++) {
      List<Block> blocks = Lists.newArrayList(null, null);
      for (int j = 0; j < 2; j++) {
        int blockPaletteIndex = originalBlockIndices.get(j).get(i);
        if (blockPaletteIndex != -1) {

            BasicBlock basicBlock = blockPalette.get(blockPaletteIndex);
            Map<String, Object> complexBlock =
                blockPositionData.get(String.valueOf(i + volume * j)); // using flattened index

            MultiTypeMap<String> blockEntityData =
                MultiTypeMap.fromMap(
                    Optional.ofNullable(complexBlock)
                        .map(m -> (Map<String, Object>) m.get("block_entity_data"))
                        .orElse(Collections.emptyMap()),
                    TAG_TYPES);

            Integer tickDelay =
                Optional.ofNullable(complexBlock)
                    .map(m -> (List<Map<String, Object>>) m.get("tick_queue_data"))
                    .map(l -> l.get(0))
                    .map(m -> (Integer) m.get("tick_delay"))
                    .orElse(null);

            blocks.set(j, new Block(
                    basicBlock.name(),
                    basicBlock.states(),
                    blockEntityData,
                    tickDelay,
                    basicBlock.version()));
        }
      }
      blockIndices.put(coordinates.get(i), new Layer(blocks));
    }

    return new Structure(
        formatVersion,
        size,
        Collections.unmodifiableMap(blockIndices),
        entities,
        structureWorldOrigin);
  }

  private record BasicBlock(String name, MultiTypeMap<String> states, int[] version) {}

  private Decoder() {
    throw new AssertionError();
  }
}
