package dev.omatheusmesmo.demo.profiling.events;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/**
 * A custom JFR event that marks one allocation burst with its size.
 */
@Name("profiling.toolbox.AllocationBurst")
@Label("Allocation burst")
@Description("Objects and bytes allocated by one statement export request")
@Category("Profiling Toolbox")
@StackTrace(true)
public class AllocationBurstEvent extends Event {

    @Label("Objects")
    public int objects;

    @Label("Bytes")
    public long bytes;
}
