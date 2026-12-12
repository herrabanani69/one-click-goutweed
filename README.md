# One Click Goutweed

Counts down to when one click on the goutweed crate in the Troll Stronghold storeroom gets you past the guards.

- Stand on the marked tile just inside the storeroom door, and click the goutweed crate when the timer says 0.
- The countdown starts while you walk back in after being thrown out, and only tells you to click once you are on the tile.
- Left-clicking the open storeroom door walks you there instead of closing the door (can be turned off).
- Optional: show each guard's next few steps.

## How it works

The walking guards follow fixed loops, and one click on the crate from the marked tile always takes the same path. The plugin learns where each guard is in its loop and counts down to the next tick when the whole run, including searching the crate, stays out of sight. A guard catches you if you end a tick on its tile or swap tiles with it, or if you are one or two tiles straight ahead of it while it walks in a straight line.

Goutweed is needed for Eadgar's Ruse, Dream Mentor and Dragon Slayer II, and after Eadgar's Ruse Sanfew in Taverley trades each one for a random herb.
