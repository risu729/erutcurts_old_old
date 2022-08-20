/*
 * Copyright (c) 2022 Risu
 *
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 */

package io.github.risu729.erutcurts;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.collect.MoreCollectors;
import com.google.common.io.MoreFiles;
import io.github.risu729.erutcurts.util.QuietFileUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.security.auth.login.LoginException;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.lingala.zip4j.ZipFile;
import java.util.Properties;

public final class Erutcurts {

  public static final String SERVICE_NAME = "Erutcurts";
  public static final String VERSION = "0.11.0";
  public static final String JAVA_VERSION;
  public static final String JAVA_VENDOR;
  public static final String OS_NAME;
  public static final OffsetDateTime LAST_RESTART;

  public static final Path TEMP_DIR;
  public static final Path VANILLA_PACKS_DIR;

  private static final String BOT_TOKEN;
  public static final long ADMIN_USER_ID;

  private static final Path ZIP_VANILLA_PACKS_DIR =
      Path.of("src", "main", "resources", "vanilla_packs");
  private static final String[] PACK_TYPES = {"behavior", "resource"};

  static {
    Properties system = System.getProperties();

    JAVA_VERSION = system.getProperty("java.version");
    JAVA_VENDOR = system.getProperty("java.vendor");
    OS_NAME = system.getProperty("os.name");

    LAST_RESTART = OffsetDateTime.now(ZoneOffset.UTC);

    TEMP_DIR = Path.of(system.getProperty("java.io.tmpdir")).resolve(SERVICE_NAME);
    VANILLA_PACKS_DIR = TEMP_DIR.resolve("vanilla_packs");

    Map<String, String> env = System.getenv();
    
    BOT_TOKEN = checkNotNull(env.get("DISCORD_TOKEN"));
    ADMIN_USER_ID = Long.parseLong(checkNotNull(env.get("ADMIN_USER_ID")));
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
    } catch (LoginException | InterruptedException e) {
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

    // unzip vanilla packs to tempDir
    try (Stream<Path> stream = Files.list(ZIP_VANILLA_PACKS_DIR)) {
      List<Path> packs =
          stream
              .filter(Files::isRegularFile)
              .filter(p -> MoreFiles.getFileExtension(p).equals("zip"))
              .toList();
      for (String type : PACK_TYPES) {
        Predicate<Path> packTypeFilter =
            p ->
                Pattern.compile(type, Pattern.CASE_INSENSITIVE)
                    .matcher(MoreFiles.getNameWithoutExtension(p))
                    .find();
        Path packPath = packs.stream().filter(packTypeFilter).collect(MoreCollectors.onlyElement());
        try (var pack = new ZipFile(packPath.toString())) {
          pack.extractAll(VANILLA_PACKS_DIR.resolve(type).toString());
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private Erutcurts() {
    throw new AssertionError();
  }
}
