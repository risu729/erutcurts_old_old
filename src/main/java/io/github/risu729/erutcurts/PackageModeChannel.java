/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import java.util.Objects;
import java.util.concurrent.ScheduledFuture;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageChannel;
import java.util.Optional;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Arrays;
import java.util.function.Function;

final class PackageModeChannel {

  public static enum ScheduleType {
    LONG_STANDBY_ALERT,
    PACKAGE_MODE_TERMINATION;
  }

  private final JDA jda;
  private final long id;
  private Map<ScheduleType, ScheduledFuture<?>> schedules = new ConcurrentHashMap<>();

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
    cancelSchedule(type);
    schedules.put(type, schedule);
  }

  public Optional<ScheduledFuture<?>> getSchedule(ScheduleType type) {
    return Optional.ofNullable(schedules.get(type));
  }

  public boolean cancelSchedule(ScheduleType type) {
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
    return (obj instanceof PackageModeChannel other)
        && this.id == other.id;
  }

  @Override
  public int hashCode() {
    return Long.hashCode(id);
  }

  @Override
  public String toString() {
    var str = new StringBuilder();
    str.append("id: ");
    str.append(id);
    str.append("\nchannel: ");
    str.append(getChannel());
    str.append("\nschedules: ");
    str.append(schedules);
    return str.toString();
  }
}
