package com.oneclickgoutweed;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("oneClickGoutweed")
public interface OneClickGoutweedConfig extends Config {
  @ConfigItem(
      keyName = "guardTiles",
      name = "Guard path length",
      description = "How many of each guard's next steps to show (0 = off).",
      position = 1)
  default int trailLength() {
    return 0;
  }

  @ConfigItem(
      keyName = "walkOverClose",
      name = "Walk instead of closing the door",
      description = "Left-clicking the open storeroom door walks you there instead of closing it (Close stays in the right-click menu).",
      position = 3)
  default boolean walkOverClose() {
    return true;
  }

  @ConfigItem(
      keyName = "sounds",
      name = "Countdown sounds",
      description = "Beep at 3, 2, 1 and a higher beep when it is time to click the crate, while you stand on the marked tile.",
      position = 2)
  default boolean sounds() {
    return true;
  }
}
