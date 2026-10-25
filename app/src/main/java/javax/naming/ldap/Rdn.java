package javax.naming.ldap;

import java.io.Serializable;

public class Rdn implements Serializable {
    private final String type;
    private final Object value;

    public Rdn(String type, Object value) {
        this.type = type;
        this.value = value;
    }

    public String getType() {
        return type;
    }

    public Object getValue() {
        return value;
    }
}
