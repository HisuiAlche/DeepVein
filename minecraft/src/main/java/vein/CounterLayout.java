package vein;

/** Front view, in font units. The north-facing model reverses X.
 * LCD edges are at +/-56.4 and the divider is at -3.25.
 * Keep a gutter on both sides even for a full-width count. */
final class CounterLayout {
    static final int LEFT=-31, RIGHT=26;
    static final int STATS_WIDTH=44, SPINS_WIDTH=49;
    private CounterLayout(){}
}
