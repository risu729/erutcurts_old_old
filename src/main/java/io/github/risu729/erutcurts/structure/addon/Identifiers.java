/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.structure.addon;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkElementIndex;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.base.CharMatcher;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableList;
import com.google.common.io.MoreFiles;
import com.google.common.primitives.Chars;
import io.github.risu729.erutcurts.structure.MCExtension;
import io.github.risu729.erutcurts.structure.addon.DirectoryConfig.Behavior;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class Identifiers {

  public static final String DEFAULT_NAMESPACE = "mystructure";
  public static final char[] DELIMITERS = {':', '/'};

  public static final Comparator<String> COMPARATOR =
      Comparator.comparing(Identifiers::isDefaultNamespace, Comparator.reverseOrder())
          .thenComparing(String.CASE_INSENSITIVE_ORDER);

  private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[^:/]+:([^:/]+/)*[^:/]+");
  private static final Joiner IDENTIFIER_PATH_JOINER = Joiner.on(DELIMITERS[1]);
  private static final Splitter IDENTIFIER_SPLITTER =
      Splitter.on(CharMatcher.anyOf(String.copyValueOf(DELIMITERS)));

  public static String getIdentifierFromPath(Path path) {
    checkNotNull(path);
    path = path.normalize();
    checkArgument(Files.isRegularFile(path) && MCExtension.MCSTRUCTURE.extensionEquals(path));

    List<Path> elements = ImmutableList.copyOf(path.iterator());
    int structuresDirIndex = elements.indexOf(Behavior.STRUCTURES_DIR);
    checkArgument(
        structuresDirIndex != -1,
        "structure file must be in %s directory: %s",
        Behavior.STRUCTURES_DIR,
        path);
    checkElementIndex(structuresDirIndex + 1, elements.size());
    return elements.subList(structuresDirIndex + 1, elements.size() - 1).stream()
        .map(MoreFiles::getNameWithoutExtension)
        .collect(Collectors.collectingAndThen(Collectors.toList(), Identifiers::toIdentifier));
  }

  public static String toIdentifier(Path structure) {
    return toIdentifier(Collections.emptyList(), structure);
  }

  public static String toIdentifier(String namespace, Path structure) {
    checkNotNull(namespace);
    return toIdentifier(List.of(namespace), structure);
  }

  public static String toIdentifier(List<String> namespaceAndPath, Path structure) {
    checkNotNull(structure);
    checkArgument(
        Files.isRegularFile(structure) && MCExtension.MCSTRUCTURE.extensionEquals(structure));
    List<String> elements = new ArrayList<>(namespaceAndPath);
    elements.add(MoreFiles.getNameWithoutExtension(structure));
    return toIdentifier(elements);
  }

  public static String toIdentifier(String... elements) {
    checkNotNull(elements);
    return toIdentifier(List.of(elements));
  }

  public static String toIdentifier(List<String> elements) {
    checkArgument(elements.size() > 0);
    checkArgument(
        elements.stream()
            .noneMatch(
                ((Predicate<String>) Objects::isNull)
                    .or(String::isEmpty)
                    .or(
                        s ->
                            Chars.asList(DELIMITERS).stream()
                                .map(String::valueOf)
                                .anyMatch(s::contains))));

    elements = new ArrayList<>(elements);
    String namespace = elements.size() == 1 ? DEFAULT_NAMESPACE : elements.remove(0);
    var result = new StringBuilder(namespace);
    result.append(DELIMITERS[0]);
    return IDENTIFIER_PATH_JOINER.appendTo(result, elements).toString();
  }

  public static Path toPath(String identifier) {
    return toPath(identifier, false);
  }

  public static Path toPath(String identifier, boolean isDefaultNamespaceExplicit) {
    checkNotNull(identifier);
    checkArgument(IDENTIFIER_PATTERN.matcher(identifier).matches());
    List<String> elements = new ArrayList<>(IDENTIFIER_SPLITTER.splitToList(identifier));
    if (!isDefaultNamespaceExplicit && elements.get(0).equals(DEFAULT_NAMESPACE)) {
      elements.remove(0);
    }
    int size = elements.size();
    elements.set(
        size - 1,
        elements.get(size - 1)
            + MCExtension.MCSTRUCTURE.toStringWithPeriod()); // add extension to last
    return size == 1
        ? Path.of(elements.get(0))
        : Path.of(elements.get(0), elements.subList(1, size).toArray(String[]::new));
  }

  public static boolean isDefaultNamespace(String identifier) {
    checkArgument(isIdentifier(identifier));
    return identifier.startsWith(DEFAULT_NAMESPACE + DELIMITERS[0]);
  }

  public static String omitDefaultNamespace(String identifier) {
    checkNotNull(identifier);
    checkArgument(IDENTIFIER_PATTERN.matcher(identifier).matches());
    return identifier.replace(DEFAULT_NAMESPACE + DELIMITERS[0], "");
  }

  public static boolean isIdentifier(String identifier) {
    return identifier == null ? false : IDENTIFIER_PATTERN.matcher(identifier).matches();
  }

  private Identifiers() {
    throw new AssertionError();
  }
}
