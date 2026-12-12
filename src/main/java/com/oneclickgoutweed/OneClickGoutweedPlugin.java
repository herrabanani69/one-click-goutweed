package com.oneclickgoutweed;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.infobox.InfoBox;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.util.Text;

/**
 * Goutweed storeroom (Troll Stronghold) timing. The eight walking guards follow fixed loops, and one click on
 * the goutweed crate from the tile inside the door always runs the same 11-tick path. From the logs, a guard
 * catches you when you end a tick on its tile, swap tiles with it, or stand 1-2 tiles straight ahead of it
 * while it is walking straight (a guard turning a corner sees nothing). This counts down to the next tick
 * on which the whole run, plus the moment you search the crate, stays clear of every guard.
 */
@PluginDescriptor(
    name = "One Click Goutweed",
    description = "Counts down to when one click on the goutweed crate gets you past the Troll Stronghold storeroom guards.",
    tags = {"goutweed", "troll", "stronghold", "storeroom", "eadgar", "dream mentor"})
public class OneClickGoutweedPlugin extends Plugin {
  @Inject private Client client;
  @Inject private OneClickGoutweedConfig config;
  @Inject private OverlayManager overlayManager;
  @Inject private InfoBoxManager infoBoxManager;
  @Inject private ItemManager itemManager;

  /** The tile just inside the storeroom door, where no guard can see you. */
  static final WorldPoint START = new WorldPoint(2861, 10092, 0);
  private static final int FIRST_ID = 4148;
  private static final int GUARDS = 8;
  private static final int GOUTWEED = 3261;
  /** The storeroom door when it is open (its only option is Close). */
  private static final int OPEN_DOOR = 3777;
  private static final int SOUND_LOW = 3817;
  private static final int SOUND_HIGH = 3818;
  /** Ticks you stay at the crate after arriving (searching it). */
  private static final int STAND_TICKS = 4;

  /** Each guard's patrol, one tile per tick (guards 4148 to 4155). */
  static final int[][][] LOOPS = {
    {{2854, 10089}, {2853, 10089}, {2852, 10089}, {2851, 10089}, {2850, 10089}, {2850, 10090}, {2850, 10091}, {2850, 10092}, {2851, 10092}, {2852, 10092}, {2853, 10092}, {2854, 10092}, {2855, 10092}, {2856, 10092}, {2857, 10092}, {2858, 10092}, {2859, 10092}, {2859, 10091}, {2859, 10090}, {2859, 10089}, {2858, 10089}, {2857, 10089}, {2856, 10089}, {2855, 10089}},
    {{2855, 10089}, {2854, 10089}, {2853, 10089}, {2852, 10089}, {2851, 10089}, {2850, 10089}, {2850, 10088}, {2850, 10087}, {2850, 10086}, {2851, 10086}, {2852, 10086}, {2853, 10086}, {2854, 10086}, {2855, 10086}, {2855, 10087}, {2855, 10088}},
    {{2856, 10089}, {2855, 10089}, {2855, 10088}, {2855, 10087}, {2855, 10086}, {2856, 10086}, {2857, 10086}, {2858, 10086}, {2859, 10086}, {2859, 10087}, {2859, 10088}, {2859, 10089}, {2858, 10089}, {2857, 10089}},
    {{2852, 10079}, {2852, 10078}, {2851, 10078}, {2850, 10078}, {2850, 10079}, {2850, 10080}, {2850, 10081}, {2850, 10082}, {2850, 10083}, {2850, 10084}, {2850, 10085}, {2850, 10086}, {2851, 10086}, {2852, 10086}, {2853, 10086}, {2854, 10086}, {2854, 10085}, {2854, 10084}, {2854, 10083}, {2854, 10082}, {2853, 10082}, {2852, 10082}, {2852, 10081}, {2852, 10080}},
    {{2862, 10080}, {2863, 10080}, {2862, 10079}, {2861, 10078}, {2860, 10077}, {2861, 10077}, {2862, 10078}, {2863, 10079}, {2864, 10080}, {2864, 10081}, {2864, 10082}, {2864, 10083}, {2864, 10084}, {2864, 10085}, {2863, 10085}, {2862, 10085}, {2861, 10085}, {2861, 10084}, {2861, 10083}, {2861, 10082}, {2861, 10081}, {2861, 10080}},
    {{2850, 10075}, {2851, 10075}, {2852, 10075}, {2853, 10075}, {2853, 10076}, {2853, 10077}, {2854, 10077}, {2855, 10077}, {2855, 10078}, {2855, 10079}, {2855, 10080}, {2855, 10081}, {2855, 10082}, {2854, 10082}, {2853, 10082}, {2852, 10082}, {2852, 10081}, {2852, 10080}, {2852, 10079}, {2852, 10078}, {2851, 10078}, {2850, 10078}, {2850, 10077}, {2850, 10076}},
    {{2855, 10077}, {2855, 10076}, {2856, 10076}, {2857, 10076}, {2858, 10076}, {2858, 10077}, {2858, 10078}, {2858, 10079}, {2858, 10080}, {2858, 10081}, {2858, 10082}, {2857, 10082}, {2856, 10082}, {2855, 10082}, {2855, 10081}, {2855, 10080}, {2855, 10079}, {2855, 10078}},
    {{2863, 10079}, {2862, 10078}, {2861, 10077}, {2860, 10077}, {2861, 10078}, {2862, 10079}, {2863, 10080}, {2862, 10080}, {2861, 10080}, {2861, 10081}, {2861, 10082}, {2861, 10083}, {2861, 10084}, {2861, 10085}, {2862, 10085}, {2863, 10085}, {2864, 10085}, {2864, 10084}, {2864, 10083}, {2864, 10082}, {2864, 10081}, {2864, 10080}}
  };

  /** Where you are at the end of each tick after one click on the crate from START (running). */
  static final int[][] PATH = {{2859, 10092}, {2859, 10090}, {2859, 10088}, {2859, 10086}, {2861, 10086}, {2861, 10084}, {2861, 10082}, {2861, 10080}, {2861, 10078}, {2860, 10076}, {2858, 10074}};

  private final int[] offset = new int[GUARDS];
  private final boolean[] known = new boolean[GUARDS];
  private final WorldPoint[] prev = new WorldPoint[GUARDS];
  private int ticksUntilGo = -1;
  /** Ticks until you reach START (0 when on it), or -1 when too far away to count down. */
  private int ticksToStart = -1;
  private int lastTick;
  private boolean near;
  private InfoBox infoBox;
  private final Overlay overlay = new OneClickGoutweedOverlay();

  @Provides
  OneClickGoutweedConfig provideConfig(ConfigManager configManager) {
    return configManager.getConfig(OneClickGoutweedConfig.class);
  }

  @Override
  protected void startUp() {
    overlayManager.add(overlay);
  }

  @Override
  protected void shutDown() {
    overlayManager.remove(overlay);
    removeInfoBox();
    for (int i = 0; i < GUARDS; i++) {
      known[i] = false;
      prev[i] = null;
    }
    near = false;
    ticksUntilGo = -1;
  }

  /** The storeroom, under Burntmeat's kitchen. */
  private static boolean inStoreroom(WorldPoint p) {
    return p.getPlane() == 0 && p.getX() >= 2848 && p.getX() <= 2867 && p.getY() >= 10072 && p.getY() <= 10094;
  }

  @Subscribe
  public void onGameTick(GameTick event) {
    Player me = client.getLocalPlayer();
    if (me == null) {
      return;
    }
    WorldPoint here = me.getWorldLocation();
    near = inStoreroom(here);
    if (!near) {
      removeInfoBox();
      return;
    }
    int tick = client.getTickCount();
    lastTick = tick;
    for (NPC npc : client.getTopLevelWorldView().npcs()) {
      if (npc == null) {
        continue;
      }
      int e = npc.getId() - FIRST_ID;
      if (e >= 0 && e < GUARDS) {
        sync(e, npc.getWorldLocation(), tick);
      }
    }
    ticksToStart = ticksToReachStart(here);
    ticksUntilGo = ticksToStart < 0 ? -1 : findGo(tick, ticksToStart);
    if (infoBox == null) {
      infoBox = new InfoBox(itemManager.getImage(GOUTWEED), this) {
        @Override
        public String getText() {
          return ticksUntilGo < 0 ? "?" : String.valueOf(ticksUntilGo);
        }

        @Override
        public Color getTextColor() {
          return ticksUntilGo == 0 ? Color.GREEN : Color.WHITE;
        }

        @Override
        public String getTooltip() {
          return knownCount() < GUARDS ? "Goutweed: still learning " + (GUARDS - knownCount()) + " guard(s)"
              : "Goutweed: ticks until you click the crate";
        }
      };
      infoBoxManager.addInfoBox(infoBox);
    }
    if (config.sounds() && ticksToStart >= 0 && ticksUntilGo >= 0 && ticksUntilGo <= 3) {
      client.playSoundEffect(ticksUntilGo == 0 ? SOUND_HIGH : SOUND_LOW);
    }
  }

  /** Left-clicking the open door walks there instead of closing it, so heading for the marked tile can't shut it. */
  @Subscribe
  public void onMenuEntryAdded(MenuEntryAdded event) {
    if (!near || !config.walkOverClose()) {
      return;
    }
    MenuEntry entry = event.getMenuEntry();
    if (entry.getIdentifier() == OPEN_DOOR && "Close".equalsIgnoreCase(Text.removeTags(entry.getOption()))) {
      entry.setDeprioritized(true);
    }
  }

  private void removeInfoBox() {
    if (infoBox != null) {
      infoBoxManager.removeInfoBox(infoBox);
      infoBox = null;
    }
  }

  int knownCount() {
    int n = 0;
    for (boolean k : known) {
      if (k) {
        n++;
      }
    }
    return n;
  }

  /** Keeps track of where each guard is in its loop; a guard that stops for a tick just shifts its loop by one. */
  private void sync(int e, WorldPoint now, int tick) {
    int[][] loop = LOOPS[e];
    int p = loop.length;
    if (known[e]) {
      if (same(loop[mod(tick - offset[e], p)], now)) {
        prev[e] = now;
        return;
      }
      if (now.equals(prev[e]) && same(loop[mod(tick - 1 - offset[e], p)], now)) {
        offset[e]++;
        prev[e] = now;
        return;
      }
    }
    int found = -1;
    int count = 0;
    for (int i = 0; i < p; i++) {
      if (same(loop[i], now) && (prev[e] == null || same(loop[mod(i - 1, p)], prev[e]))) {
        found = i;
        count++;
      }
    }
    if (count != 1) {
      found = -1;
      count = 0;
      for (int i = 0; i < p; i++) {
        if (same(loop[i], now)) {
          found = i;
          count++;
        }
      }
    }
    if (count == 1) {
      offset[e] = tick - found;
      known[e] = true;
    } else if (count == 0) {
      known[e] = false;
    }
    prev[e] = now;
  }

  /** Ticks to wait before clicking the crate, or -1 if a guard isn't known yet or nothing is safe soon. */
  /** Ticks from now until you reach START when heading to it (measured on the walk back in after being thrown out). */
  private static int ticksToReachStart(WorldPoint here) {
    if (here.getPlane() != 0 || here.distanceTo2D(START) > 6) {
      return -1;
    }
    if (here.equals(START)) {
      return 0;
    }
    int x = here.getX();
    int y = here.getY();
    if (x == 2865 && (y == 10088 || y == 10089)) {
      return 3;
    }
    if (x == 2864 && (y == 10090 || y == 10091)) {
      return 2;
    }
    if (y == 10092 && (x == 2862 || x == 2863)) {
      return 1;
    }
    return (here.distanceTo2D(START) + 1) / 2;
  }

  /** Ticks from now until you should click the crate, never before you are on START. */
  private int findGo(int tick, int arrive) {
    if (knownCount() < GUARDS) {
      return -1;
    }
    for (int k = arrive; k <= arrive + 400; k++) {
      if (conflict(tick + 1 + k) < 0) {
        return k;
      }
    }
    return -1;
  }

  /** The guard that would catch a run whose first step is on tick c, or -1 if the run is clear. */
  private int conflict(int c) {
    int[] before = {START.getX(), START.getY()};
    for (int i = 0; i < PATH.length + STAND_TICKS; i++) {
      int t = c + i;
      int[] at = PATH[Math.min(i, PATH.length - 1)];
      for (int e = 0; e < GUARDS; e++) {
        if (catches(e, t, at, before)) {
          return e;
        }
      }
      before = at;
    }
    return -1;
  }

  /** Whether guard e catches you on tick t, when you end the tick on me having started it on meBefore. */
  private boolean catches(int e, int t, int[] me, int[] meBefore) {
    int[][] loop = LOOPS[e];
    int p = loop.length;
    int[] now = loop[mod(t - offset[e], p)];
    int[] was = loop[mod(t - 1 - offset[e], p)];
    int[] next = loop[mod(t + 1 - offset[e], p)];
    if (eq(me, now) || (eq(me, was) && eq(meBefore, now))) {
      return true;
    }
    int dx = now[0] - was[0];
    int dy = now[1] - was[1];
    if ((dx == 0 && dy == 0) || next[0] - now[0] != dx || next[1] - now[1] != dy) {
      return false; // standing or turning a corner: it doesn't look ahead
    }
    for (int s = 1; s <= 2; s++) {
      if (me[0] == now[0] + dx * s && me[1] == now[1] + dy * s) {
        return true;
      }
    }
    return false;
  }

  private static boolean eq(int[] a, int[] b) {
    return a[0] == b[0] && a[1] == b[1];
  }

  private static boolean same(int[] a, WorldPoint b) {
    return a[0] == b.getX() && a[1] == b.getY();
  }

  private static int mod(int a, int m) {
    return ((a % m) + m) % m;
  }

  private void tile(Graphics2D g, int x, int y, Color c) {
    LocalPoint lp = LocalPoint.fromWorld(client, new WorldPoint(x, y, 0));
    if (lp == null) {
      return;
    }
    var poly = Perspective.getCanvasTilePoly(client, lp);
    if (poly != null) {
      OverlayUtil.renderPolygon(g, poly, c);
    }
  }

  private class OneClickGoutweedOverlay extends Overlay {
    OneClickGoutweedOverlay() {
      setPosition(OverlayPosition.DYNAMIC);
      setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D g) {
      if (!near) {
        return null;
      }
      Player me = client.getLocalPlayer();
      if (me == null) {
        return null;
      }
      boolean onStart = me.getWorldLocation().equals(START);
      tile(g, START.getX(), START.getY(), !onStart ? Color.YELLOW : ticksUntilGo == 0 ? Color.GREEN : Color.ORANGE);
      int steps = config.trailLength();
      if (steps > 0) {
        for (int e = 0; e < GUARDS; e++) {
          if (!known[e]) {
            continue;
          }
          for (int s = 1; s <= steps; s++) {
            int[] p = LOOPS[e][mod(lastTick + s - offset[e], LOOPS[e].length)];
            int alpha = Math.max(40, 200 - s * (160 / Math.max(1, steps)));
            tile(g, p[0], p[1], new Color(255, 80, 80, alpha));
          }
        }
      }
      String text;
      if (knownCount() < GUARDS) {
        text = "Learning guards " + knownCount() + "/" + GUARDS;
      } else if (ticksToStart < 0) {
        return null;
      } else if (ticksUntilGo < 0) {
        text = "No safe run soon";
      } else if (ticksUntilGo == 0 && onStart) {
        text = "CLICK THE CRATE";
      } else {
        text = String.valueOf(ticksUntilGo);
      }
      Point at = me.getCanvasTextLocation(g, text, 220);
      if (at != null) {
        OverlayUtil.renderTextLocation(g, at, text, ticksUntilGo == 0 && onStart ? Color.GREEN : Color.WHITE);
      }
      return null;
    }
  }
}

