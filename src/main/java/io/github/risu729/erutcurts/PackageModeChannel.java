/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkArgument;

import com.google.common.base.MoreObjects;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageChannel;

final class PackageModeChannel {

  public enum ScheduleType {
    LONG_STANDBY_ALERT,
    PACKAGE_MODE_TERMINATION;
  }

  private final JDA jda;
  private final long id;
  private Map<ScheduleType, ScheduledFuture<?>> schedules =
      Collections.synchronizedMap(new EnumMap<>(ScheduleType.class));

  public PackageModeChannel(MessageChannel channel) {
    this.jda = channel.getJDA();
    this.id = channel.getIdLong();
  }

  public long getChannelID() {
    return id;
  }

  public MessageChannel getChannel() {
    return jda.getChannelById(MessageChannel.class, id);
  }

  public void setSchedule(ScheduleType type, ScheduledFuture<?> schedule) {
    checkNotNull(type);
    checkNotNull(schedule);
    
    cancelSchedule(type);
    schedules.put(type, schedule);
  }

  public Optional<ScheduledFuture<?>> getSchedule(ScheduleType type) {
    checkNotNull(type);
    return Optional.ofNullable(schedules.get(type));
  }

  public boolean cancelSchedule(ScheduleType type) {
    checkNotNull(type);
    boolean result = getSchedule(type).map(s -> s.cancel(true)).orElse(false);
    schedules.remove(type);
    return result;
  }

  public boolean cancelAllSchedules() {
    return Arrays.stream(ScheduleType.values()).map(this::cancelSchedule).allMatch(b -> b);
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    return (obj instanceof PackageModeChannel other) && this.id == other.id;
  }

  @Override
  public int hashCode() {
    return Long.hashCode(id);
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("id", id)
        .add("channel", getChannel())
        .add("schedules", schedules)
        .toString();
  }
}
