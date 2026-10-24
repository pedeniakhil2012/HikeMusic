package javax.management;

public interface MBeanServer {
    boolean isRegistered(ObjectName name);
    ObjectInstance registerMBean(Object object, ObjectName name) throws Exception;
    void unregisterMBean(ObjectName name) throws Exception;
}
