package gtnhqol.dashboard.server;

/** How long a dimension's last ticks took, in nanoseconds. Added to ServerLevel by ServerLevelMixin. */
public interface TickTimed {

    long[] dashboard$getTickTimes();
}
