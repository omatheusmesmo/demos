package dev.omatheusmesmo.demo.profiling.events;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/**
 * A custom JFR event that records how long a contended monitor was held.
 */
@Name("profiling.toolbox.LockContention")
@Label("Lock contention")
@Description("Time spent waiting for and holding the inventory ledger lock")
@Category("Profiling Toolbox")
@StackTrace(true)
public class LockContentionEvent extends Event {

    @Label("Wait nanos")
    public long waitNanos;

    @Label("Hold nanos")
    public long holdNanos;
}
