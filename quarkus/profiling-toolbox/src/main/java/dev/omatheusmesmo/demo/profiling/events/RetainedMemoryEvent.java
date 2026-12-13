package dev.omatheusmesmo.demo.profiling.events;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/**
 * A custom JFR event that records the size of the retained set after a leak step.
 */
@Name("profiling.toolbox.RetainedMemory")
@Label("Retained memory")
@Description("Bytes retained by the in-memory audit snapshot cache")
@Category("Profiling Toolbox")
@StackTrace(true)
public class RetainedMemoryEvent extends Event {

    @Label("Retained bytes")
    public long retainedBytes;
}
