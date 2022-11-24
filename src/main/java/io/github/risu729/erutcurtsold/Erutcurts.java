/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurtsold;

import io.github.risu729.erutcurtsold.util.QuietFileUtil;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Properties;

import static com.google.common.base.Preconditions.checkNotNull;

public final class Erutcurts {

  public static final String SERVICE_NAME = "Erutcurts";
  public static final String VERSION = "0.11.3";
  public static final String JAVA_VERSION;
  public static final String JAVA_VENDOR;
  public static final String OS_NAME;
  public static final OffsetDateTime LAST_RESTART;

  public static final Path TEMP_DIR;
  public static final long ADMIN_USER_ID;
  private static final String BOT_TOKEN;

  static {
    Properties system = System.getProperties();

    JAVA_VERSION = system.getProperty("java.version");
    JAVA_VENDOR = system.getProperty("java.vendor");
    OS_NAME = system.getProperty("os.name");

    LAST_RESTART = OffsetDateTime.now(ZoneOffset.UTC);

    TEMP_DIR = Path.of(system.getProperty("java.io.tmpdir")).resolve(SERVICE_NAME);

    Map<String, String> env = System.getenv();

    BOT_TOKEN = checkNotNull(env.get("DISCORD_TOKEN"));
    ADMIN_USER_ID = Long.parseLong(checkNotNull(env.get("ADMIN_USER_ID")));
  }

  private Erutcurts() {
    throw new AssertionError();
  }

  public static void main(String[] args) {

    // start bot
    JDA jda;
    var interactionListener = new InteractionListener();
    var botEventListener = new BotEventListener();
    try {
      jda =
          JDABuilder.createDefault(BOT_TOKEN)
              .enableIntents(GatewayIntent.MESSAGE_CONTENT)
              .setActivity(Activity.playing(Command.HELP.getFullFormCommand().orElseThrow()))
              .addEventListeners(interactionListener, botEventListener)
              .setEnableShutdownHook(
                  false) // disable shutdown hook of jda to define the order of hooks
              .build()
              .awaitReady();
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }

    // add shutdown hook
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(
                () -> {
                  interactionListener.shutdown();
                  jda.shutdown();
                  QuietFileUtil.delete(TEMP_DIR);
                },
                "Shutdown Hook"));

    // create tempDir
    try {
      Files.createDirectories(TEMP_DIR);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
