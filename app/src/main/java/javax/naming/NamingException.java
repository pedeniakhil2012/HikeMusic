package javax.naming;

public class NamingException extends Exception {
    public NamingException() { super(); }
    public NamingException(String message) { super(message); }
    public NamingException(String message, Throwable cause) { super(message, cause); }
}
