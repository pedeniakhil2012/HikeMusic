package java.lang.management;

import java.util.List;

public interface RuntimeMXBean {
    String getName();
    String getVmName();
    String getVmVendor();
    String getVmVersion();
    long getUptime();
    List<String> getInputArguments();
}
