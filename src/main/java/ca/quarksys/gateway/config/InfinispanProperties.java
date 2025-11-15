package ca.quarksys.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "infinispan")
public class InfinispanProperties {

    /**
     * Hostname or IP of the Infinispan server.
     */
    private String host = "localhost";

    /**
     * Hot Rod server port.
     */
    private int port = 11222;

    /**
     * Optional username for authenticated clusters.
     */
    private String username;

    /**
     * Optional password for authenticated clusters.
     */
    private String password;

    /**
     * SASL mechanism used when authentication is enabled.
     */
    private String saslMechanism = "PLAIN";

    /**
     * Optional server name (Kerberos / SASL).
     */
    private String serverName = "infinispan";

    /**
     * Cache name used for storing rate limiting counters.
     */
    private String cacheName = "rate-limit";

    /**
     * Template used to auto-create the cache if missing.
     */
    private String cacheTemplate = "org.infinispan.DIST_SYNC";

    /**
     * Socket timeout in milliseconds.
     */
    private long socketTimeoutMillis = 3000;

    /**
     * Connection timeout in milliseconds.
     */
    private long connectionTimeoutMillis = 3000;

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getSaslMechanism() {
        return saslMechanism;
    }

    public void setSaslMechanism(String saslMechanism) {
        this.saslMechanism = saslMechanism;
    }

    public String getServerName() {
        return serverName;
    }

    public void setServerName(String serverName) {
        this.serverName = serverName;
    }

    public String getCacheName() {
        return cacheName;
    }

    public void setCacheName(String cacheName) {
        this.cacheName = cacheName;
    }

    public String getCacheTemplate() {
        return cacheTemplate;
    }

    public void setCacheTemplate(String cacheTemplate) {
        this.cacheTemplate = cacheTemplate;
    }

    public long getSocketTimeoutMillis() {
        return socketTimeoutMillis;
    }

    public void setSocketTimeoutMillis(long socketTimeoutMillis) {
        this.socketTimeoutMillis = socketTimeoutMillis;
    }

    public long getConnectionTimeoutMillis() {
        return connectionTimeoutMillis;
    }

    public void setConnectionTimeoutMillis(long connectionTimeoutMillis) {
        this.connectionTimeoutMillis = connectionTimeoutMillis;
    }
}

