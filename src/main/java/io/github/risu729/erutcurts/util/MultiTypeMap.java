/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts.util;

import com.google.common.base.MoreObjects;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import com.google.common.reflect.TypeToken;

// cannot modify through keySet, values, and entrySet
public final class MultiTypeMap<K> implements Map<K, Object> {

  private final Set<Class<?>> types;
  private final Map<K, TypedValue> innerMap = new HashMap<>(); // used for keySet, values, entrySet

  private record TypedValue(Class<?> type, Object value) {
    public static Class<?> type(TypedValue typedValue) {
      return typedValue == null ? null : typedValue.type();
    }

    public static Object value(TypedValue typedValue) {
      return typedValue == null ? null : typedValue.value();
    }
  }

  public static <K> MultiTypeMap<K> fromMap(Map<K, ?> map, Class<?>... types) {
    MultiTypeMap<K> multiTypeMap = new MultiTypeMap<K>(types);
    multiTypeMap.putAll(map);
    return multiTypeMap;
  }

  public static <K> MultiTypeMap<K> fromMap(Map<K, ?> map, Collection<Class<?>> types) {
    MultiTypeMap<K> multiTypeMap = new MultiTypeMap<K>(types);
    multiTypeMap.putAll(map);
    return multiTypeMap;
  }

  public MultiTypeMap(Class<?>... types) {
    this.types = Set.of(types);
  }

  public MultiTypeMap(Collection<Class<?>> types) {
    this.types = Set.copyOf(types);
  }

  @Override
  public Object get(Object key) {
    return TypedValue.value(innerMap.get(key));
  }

  public <T> T get(Object key, Class<T> type) {
    return type.cast(get(key));
  }

  public Class<?> getType(Object key) {
    return TypedValue.type(innerMap.get(key));
  }

  @Override
  public Object put(K key, Object value) {
    List<Class<?>> typeList = types.stream().filter(c -> c.isInstance(value)).toList();
    Class<?> type =
        switch (typeList.size()) {
          case 0 -> throw new IllegalArgumentException(
              "inappropriate type of value: " + value.getClass());
          case 1 -> typeList.get(0);
          default -> throw new IllegalArgumentException(
              "type of value matches several types" + typeList + ": " + value.getClass());
        };
    return TypedValue.value(innerMap.put(key, new TypedValue(type, value)));
  }

  @Override
  public Object remove(Object key) {
    return TypedValue.value(innerMap.remove(key));
  }

  @Override
  public void putAll(Map<? extends K, ?> map) {
    map.entrySet().forEach(e -> put(e.getKey(), e.getValue()));
  }

  @Override
  public void clear() {
    innerMap.clear();
  }

  public Set<Class<?>> getTypes() {
    return types;
  }

  @Override
  public int size() {
    return innerMap.size();
  }

  @Override
  public boolean isEmpty() {
    return innerMap.isEmpty();
  }

  @Override
  public boolean containsKey(Object key) {
    return innerMap.containsKey(key);
  }

  @Override
  public boolean containsValue(Object value) {
    return innerMap.values().stream()
        .map(v -> v.value()) // cannot use method reference because it will be ambiguous
        .anyMatch(v -> Objects.equals(v, value));
  }

  @Override
  public Set<K> keySet() {
    return innerMap.keySet().stream().collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public Collection<Object> values() {
    return innerMap.values().stream()
        .map(v -> v.value()) // cannot use method reference because it will be ambiguous
        .collect(Collectors.toUnmodifiableList());
  }

  @Override
  public Set<Map.Entry<K, Object>> entrySet() {
    return Collections.unmodifiableSet(toObjectValueMap().entrySet());
  }

  private Map<K, Object> toObjectValueMap() {
    return innerMap.entrySet().stream()
        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().value()));
  }

  @Override
  public boolean equals(Object o) {
    return toObjectValueMap().equals(o);
  }

  @Override
  public int hashCode() {
    return innerMap.hashCode();
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("types", types)
        .add("innerMap", innerMap)
        .toString();
  }
}
