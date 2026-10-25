package javax.naming.ldap;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.naming.InvalidNameException;

public class LdapName implements Serializable {
    private final List<Rdn> rdns = new ArrayList<>();

    public LdapName(String name) throws InvalidNameException {
        if (name != null) {
            String[] parts = name.split(",");
            for (String part : parts) {
                int eq = part.indexOf('=');
                if (eq > 0) {
                    rdns.add(new Rdn(part.substring(0, eq).trim(), part.substring(eq + 1).trim()));
                }
            }
        }
    }

    public List<Rdn> getRdns() {
        return Collections.unmodifiableList(rdns);
    }
}
