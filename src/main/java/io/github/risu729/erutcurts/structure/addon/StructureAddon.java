/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.addon;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import com.google.common.base.MoreObjects;
import com.google.common.collect.ImmutableSet;
import com.google.common.io.MoreFiles;
import io.github.risu729.erutcurts.Erutcurts;
import io.github.risu729.erutcurts.structure.MCExtension;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import io.github.risu729.erutcurts.util.RandomID;
import io.github.risu729.mcbe.manifest4j.Header;
import io.github.risu729.mcbe.manifest4j.Manifest;
import io.github.risu729.mcbe.manifest4j.Metadata;
import io.github.risu729.mcbe.manifest4j.Module_;
import io.github.risu729.mcbe.manifest4j.SemVer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class StructureAddon implements AutoCloseable {

  private static final Metadata.GeneratedWith ERUTCURTS_GENERATED_WITH =
      new Metadata.GeneratedWith.Builder()
          .name(Erutcurts.SERVICE_NAME)
          .versions(SemVer.fromString(Erutcurts.VERSION))
          .build();

  private static final Path DEFAULT_PACK_ICON =
      Path.of("src", "main", "resources", "default_pack_icon.png");

  private static final Pattern DIRECTORY_NAME_REGEX =
      Pattern.compile(
          "^(?!^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])$)([^\\.<>:\"/\\\\\\|\\?\\*\\x00-\\x20\\x7f][^\\.<>:\"/\\\\\\|\\?\\*\\x00-\\x1f\\x7f]{0,253}[^\\.<>:\"/\\\\\\|\\?\\*\\x00-\\x20\\x7f]|[^\\.<>:\"/\\\\\\|\\?\\*\\x00-\\x20\\x7f])$",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  private final String packName;
  private final Manifest manifest;
  private final Path packIcon;
  // key: identifier, value: structure file copied in tempDir
  private final SortedMap<String, Path> structures; // necessarry at least 1
  private final Path tempDir;

  public static StructureAddon of(Path... structures) {
    return new Builder().structures(structures).build();
  }

  public static StructureAddon of(Collection<Path> structures) {
    return new Builder().structures(structures).build();
  }

  public static StructureAddon fromBehavior(Path pack) throws IOException {
    return Extractor.extractBehavior(pack);
  }

  public Path generateBehavior(Path target) throws IOException {
    return Generator.generateBehavior(this, target);
  }

  public Path generateBehavior(Path target, boolean isDefaultNamespaceExplicit) throws IOException {
    return Generator.generateBehavior(this, target, isDefaultNamespaceExplicit);
  }

  public Path generateWorld(Path target) {
    throw new UnsupportedOperationException(); // TODO: support world generation
  }

  public String getPackName() {
    return packName;
  }

  public Manifest getManifest() {
    return manifest;
  }

  public Path getPackIcon() {
    return packIcon;
  }

  public SortedMap<String, Path> getStructures() {
    return structures;
  }

  public Set<Path> getStructurePaths() {
    return ImmutableSet.copyOf(structures.values());
  }

  public Set<String> getStructureIdentifiers() {
    return getStructureIdentifiers(true);
  }

  public Set<String> getStructureIdentifiers(boolean omitsDefaultNamespace) {
    return omitsDefaultNamespace
        ? structures.keySet().stream()
            .map(Identifiers::omitDefaultNamespace)
            .collect(Collectors.toUnmodifiableSet())
        : structures.keySet();
  }

  public Path getTempDir() {
    return tempDir;
  }

  public static final class Builder {

    private static final Set<String> PACK_ICON_EXTENSIONS = Set.of("png");

    private String packName;
    private Manifest manifest;
    private Path packIcon;
    // key: identifier, value: fileDestination (doesn't copy to tempDir until build)
    private Map<String, Path> structures = new HashMap<>(); // necessarry at least 1

    public Builder() {}

    public Builder(StructureAddon other) {
      packName(other.packName);
      manifest(other.manifest);
      packIcon(other.packIcon);
      structures(other.structures);
    }

    public Builder packName(String packName) {
      checkNotNull(packName);
      checkArgument(
          DIRECTORY_NAME_REGEX.matcher(packName).matches(), "invalid directory name: %s", packName);
      this.packName = packName;
      return this;
    }

    public Builder manifest(Manifest manifest) {
      checkArgument(
          manifest.getModules().stream()
              .map(Module_::getType)
              .allMatch(t -> t == Module_.Type.DATA),
          "types of modules in manifest must contain data: %s",
          manifest);
      this.manifest = manifest;
      return this;
    }

    public Builder manifest(String manifest) {
      checkNotNull(manifest);
      return manifest(Manifest.fromJson(manifest));
    }

    public Builder manifest(Path manifest) {
      checkNotNull(manifest);
      checkArgument(Files.isRegularFile(manifest));
      try {
        return manifest(Files.readString(manifest));
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    public Builder packIcon(Path packIcon) {
      if (packIcon == null) {
        this.packIcon = null;
        return this;
      }
      checkArgument(Files.isRegularFile(packIcon));
      checkArgument(
          PACK_ICON_EXTENSIONS.contains(MoreFiles.getFileExtension(packIcon)),
          "extension of pack_icon must be one of %s: %s",
          PACK_ICON_EXTENSIONS,
          packIcon);
      this.packIcon = packIcon;
      return this;
    }

    public Builder structures(Path... structures) {
      checkNotNull(structures);
      return structures(List.of(structures));
    }

    public Builder structures(String identifierNamespace, Path... structures) {
      checkNotNull(structures);
      return structures(identifierNamespace, List.of(structures));
    }

    public Builder structures(List<String> identifierNamespaceAndPath, Path... structures) {
      checkNotNull(structures);
      return structures(identifierNamespaceAndPath, List.of(structures));
    }

    public Builder structures(Collection<Path> structures) {
      this.structures.clear();
      return addStructures(structures);
    }

    public Builder structures(String identifierNamespace, Collection<Path> structures) {
      this.structures.clear();
      return addStructures(identifierNamespace, structures);
    }

    public Builder structures(
        List<String> identifierNamespaceAndPath, Collection<Path> structures) {
      this.structures.clear();
      return addStructures(identifierNamespaceAndPath, structures);
    }

    public Builder structures(Map<String, Path> structures) {
      this.structures.clear();
      return addStructures(structures);
    }

    public Builder structures(String identifier, Path structure) {
      this.structures.clear();
      return addStructures(identifier, structure);
    }

    public Builder addStructures(Path... structures) {
      checkNotNull(structures);
      return addStructures(List.of(structures));
    }

    public Builder addStructures(String identifierNamespace, Path... structures) {
      checkNotNull(structures);
      return addStructures(identifierNamespace, List.of(structures));
    }

    public Builder addStructures(List<String> identifierNamespaceAndPath, Path... structures) {
      checkNotNull(structures);
      return addStructures(identifierNamespaceAndPath, List.of(structures));
    }

    public Builder addStructures(Collection<Path> structures) {
      return addStructures(structures, Identifiers::toIdentifier);
    }

    public Builder addStructures(String identifierNamespace, Collection<Path> structures) {
      return addStructures(structures, p -> Identifiers.toIdentifier(identifierNamespace, p));
    }

    public Builder addStructures(
        List<String> identifierNamespaceAndPath, Collection<Path> structures) {
      return addStructures(
          structures, p -> Identifiers.toIdentifier(identifierNamespaceAndPath, p));
    }

    private Builder addStructures(
        Collection<Path> structures, Function<Path, String> toIdentifierFunction) {
      checkNotNull(structures);
      structures.stream()
          .collect(
              Collectors.collectingAndThen(
                  Collectors.toMap(toIdentifierFunction, UnaryOperator.identity()),
                  this::addStructures));
      return this;
    }

    public Builder addStructures(Map<String, Path> structures) {
      checkNotNull(structures);
      structures.entrySet().forEach(e -> this.addStructures(e.getKey(), e.getValue()));
      return this;
    }

    public Builder addStructures(String identifier, Path structure) {
      checkArgument(Identifiers.isIdentifier(identifier));
      checkNotNull(structure);
      checkArgument(
          Files.isRegularFile(structure) && MCExtension.MCSTRUCTURE.extensionEquals(structure));

      checkState(
          !this.structures.containsKey(identifier),
          "duplicated identifier of structure: %s",
          identifier);
      this.structures.put(identifier, structure);
      return this;
    }

    public StructureAddon build() {
      return new StructureAddon(this);
    }
  }

  private StructureAddon(Builder builder) {
    this.tempDir = QuietFileUtil.createTempDir();

    checkState(!builder.structures.isEmpty());
    this.structures =
        builder.structures.entrySet().stream()
            .collect(
                Collectors.collectingAndThen(
                    Collectors.toMap(
                        Map.Entry::getKey,
                        e -> QuietFileUtil.copyToDir(e.getValue(), tempDir, true),
                        (v1, v2) -> v1,
                        () -> new TreeMap<>(Identifiers.COMPARATOR)),
                    Collections::unmodifiableSortedMap));

    String packNameTemp =
        builder.packName != null
            ? builder.packName
            : builder.manifest != null
                ? builder.manifest.getHeader().getName()
                : Identifiers.omitDefaultNamespace(this.structures.firstKey());
    // if packNameTemp is invalid for directory name, use randomly generated one
    if (DIRECTORY_NAME_REGEX.matcher(packNameTemp).matches()) {
      this.packName = packNameTemp;
    } else {
      this.packName = "Erutcurts" + RandomID.NUM.get();
    }

    if (builder.manifest != null) {
      this.manifest =
          new Manifest.Builder(builder.manifest)
              .metadata(
                  new Metadata.Builder(builder.manifest.getMetadata())
                      .addGeneratedWith(ERUTCURTS_GENERATED_WITH)
                      .build())
              .build();
    } else {
      String name =
          switch (this.structures.size()) {
            case 0 -> throw new AssertionError();
            case 1 -> "Structure: " + this.structures.firstKey();
            case 2 -> String.format(
                "Structures: %s and %s", this.structures.firstKey(), this.structures.lastKey());
            default -> String.format(
                "Structures %s and %d others",
                this.structures.firstKey(), this.structures.size() - 1);
          };
      this.manifest =
          new Manifest.Builder()
              .header(
                  new Header.Builder()
                      .name(name)
                      .description(
                          String.format(
                              "§lIncluded Structures§r\n"
                                  + "%s\n"
                                  + "§o*Default namespace, %s, is ommited.§r\n\n"
                                  + "by Erutcurts",
                              String.join(", ", this.structures.keySet()),
                              Identifiers.DEFAULT_NAMESPACE + Identifiers.DELIMITERS[0]))
                      .build())
              .modules(Module_.of(Module_.Type.DATA))
              .metadata(new Metadata.Builder().generatedWith(ERUTCURTS_GENERATED_WITH).build())
              .build();
    }

    if (builder.packIcon == null) {
      this.packIcon = DEFAULT_PACK_ICON;
    } else {
      this.packIcon = QuietFileUtil.copyToDir(builder.packIcon, tempDir);
    }
  }

  @Override
  public void close() {
    QuietFileUtil.delete(tempDir);
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    return (obj instanceof StructureAddon other)
        && Objects.equals(packName, other.packName)
        && Objects.equals(manifest, other.manifest)
        && Objects.equals(packIcon, other.packIcon)
        && Objects.equals(structures, other.structures);
  }

  @Override
  public int hashCode() {
    return Objects.hash(packName, manifest, packIcon, structures);
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("packName", packName)
        .add("packIcon", packIcon)
        .add("structures", structures)
        .add("manifest", manifest)
        .toString();
  }
}
