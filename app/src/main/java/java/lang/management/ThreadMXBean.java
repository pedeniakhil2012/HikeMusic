package java.lang.management;

public interface ThreadMXBean {
    long[] getAllThreadIds();
    int getThreadCount();
}
