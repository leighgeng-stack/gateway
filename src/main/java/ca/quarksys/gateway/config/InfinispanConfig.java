package ca.quarksys.gateway.config;

import org.infinispan.client.hotrod.RemoteCache;
import org.infinispan.client.hotrod.RemoteCacheManager;
import org.infinispan.client.hotrod.configuration.ConfigurationBuilder;
import org.infinispan.commons.marshall.UTF8StringMarshaller;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
@EnableConfigurationProperties(InfinispanProperties.class)
public class InfinispanConfig {

    @Bean(destroyMethod = "stop")
    public RemoteCacheManager remoteCacheManager(InfinispanProperties properties) {
        ConfigurationBuilder builder = new ConfigurationBuilder()
                .addServer()
                .host(properties.getHost())
                .port(properties.getPort())
                .socketTimeout(safeTimeout(properties.getSocketTimeoutMillis()))
                .connectionTimeout(safeTimeout(properties.getConnectionTimeoutMillis()))
                .marshaller(new UTF8StringMarshaller());

        if (StringUtils.hasText(properties.getUsername()) && StringUtils.hasText(properties.getPassword())) {
            builder.security().authentication()
                    .username(properties.getUsername())
                    .password(properties.getPassword())
                    .serverName(properties.getServerName())
                    .saslMechanism(properties.getSaslMechanism());
        }

        return new RemoteCacheManager(builder.build(), true);
    }

    private int safeTimeout(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, value));
    }

    @Bean
    public RemoteCache<String, String> rateLimitCache(RemoteCacheManager remoteCacheManager,
                                                      InfinispanProperties properties) {
        String cacheName = properties.getCacheName();
        String cacheTemplate = properties.getCacheTemplate();
        return remoteCacheManager.administration()
                .getOrCreateCache(cacheName, cacheTemplate);
    }
}

