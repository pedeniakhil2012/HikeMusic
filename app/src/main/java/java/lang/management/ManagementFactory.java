package java.lang.management;

import java.util.Collections;
import java.util.List;
import javax.management.MBeanServer;
import javax.management.ObjectInstance;
import javax.management.ObjectName;

public class ManagementFactory {
    private static final RuntimeMXBean runtimeMXBean = new DummyRuntimeMXBean();
    private static final ThreadMXBean threadMXBean = new DummyThreadMXBean();
    private static final MBeanServer platformMBeanServer = new DummyMBeanServer();

    public static RuntimeMXBean getRuntimeMXBean() {
        return runtimeMXBean;
    }

    public static ThreadMXBean getThreadMXBean() {
        return threadMXBean;
    }

    public static MBeanServer getPlatformMBeanServer() {
        return platformMBeanServer;
    }
}

interface PlatformManagedObject {}

interface MXBean {}

class DummyRuntimeMXBean implements RuntimeMXBean {
    @Override public String getName() { return "1234@localhost"; }
    @Override public String getVmName() { return "Dalvik / Art"; }
    @Override public String getVmVendor() { return "The Android Project"; }
    @Override public String getVmVersion() { return "2.1"; }
    @Override public long getUptime() { return System.currentTimeMillis(); }
    @Override public List<String> getInputArguments() { return Collections.emptyList(); }
}

class DummyThreadMXBean implements ThreadMXBean {
    @Override public long[] getAllThreadIds() { return new long[]{Thread.currentThread().getId()}; }
    @Override public int getThreadCount() { return 1; }
}

class DummyMBeanServer implements MBeanServer {
    @Override public boolean isRegistered(ObjectName name) { return false; }
    @Override public ObjectInstance registerMBean(Object object, ObjectName name) { return new ObjectInstance(name, object != null ? object.getClass().getName() : ""); }
    @Override public void unregisterMBean(ObjectName name) {}
}
