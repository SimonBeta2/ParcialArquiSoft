package com.udea.clima.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import java.time.Duration;

/**
 * Cache local con Redis.
 * - clima-ciudad: consultas paginadas por país+ciudad (TTL 5 min, se invalida con cada POST)
 * - clima-id: registros individuales (TTL 30 min, son inmutables)
 * Si Redis se cae, el API sigue funcionando contra PostgreSQL (CacheErrorHandler tolerante).
 */
@Configuration
public class CacheConfig implements CachingConfigurer {

    public static final String CLIMA_CIUDAD = "clima-ciudad";
    public static final String CLIMA_ID = "clima-id";

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheCustomizer() {
        return builder -> builder
                .withCacheConfiguration(CLIMA_CIUDAD, base().entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(CLIMA_ID, base().entryTtl(Duration.ofMinutes(30)));
    }

    private static RedisCacheConfiguration base() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("clima-api::")
                .disableCachingNullValues();
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Redis no disponible (get {}::{}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Redis no disponible (put {}::{}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("Redis no disponible (evict {}::{}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("Redis no disponible (clear {}): {}", cache.getName(), e.getMessage());
            }
        };
    }
}
