package com.hikemusic.app.data.tidb;

import org.mariadb.jdbc.tls.TlsSocketPlugin;
import org.mariadb.jdbc.util.Options;
import java.io.IOException;
import java.net.Socket;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.sql.SQLException;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class AndroidTlsSocketPlugin implements TlsSocketPlugin {

    private static final TrustManager[] TRUST_ALL_CERTS = new TrustManager[]{
        new X509TrustManager() {
            @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {}
            @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {}
            @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        }
    };

    @Override
    public String name() {
        return "Android Native TLS Socket Plugin";
    }

    @Override
    public String type() {
        return "ANDROID";
    }

    @Override
    public SSLSocketFactory getSocketFactory(Options options) throws SQLException {
        try {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            if (options.trustServerCertificate) {
                sslContext.init(null, TRUST_ALL_CERTS, new SecureRandom());
            } else {
                sslContext.init(null, null, new SecureRandom());
            }
            return sslContext.getSocketFactory();
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            throw new SQLException("Failed to initialize Android SSLContext: " + e.getMessage(), "08000", e);
        }
    }

    @Override
    public SSLSocket createSocket(Socket socket, SSLSocketFactory socketFactory) throws IOException {
        String host = socket.getInetAddress() != null ? socket.getInetAddress().getHostAddress() : "localhost";
        int port = socket.getPort();
        return (SSLSocket) socketFactory.createSocket(socket, host, port, true);
    }

    @Override
    public void verify(String host, SSLSession session, Options options, long threadId) throws SSLException {
        if (options.disableSslHostnameVerification || options.trustServerCertificate) {
            return;
        }
        // Standard Android hostname verification without javax.naming
        if (!javax.net.ssl.HttpsURLConnection.getDefaultHostnameVerifier().verify(host, session)) {
            throw new SSLException("Hostname verification failed for: " + host);
        }
    }
}
