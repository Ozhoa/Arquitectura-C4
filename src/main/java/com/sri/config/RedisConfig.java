package com.sri.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuración de Redis Cloud (Upstash / Redis Enterprise Cloud).
 *
 * Patrones implementados:
 * ─ Cache-Aside: el servicio consulta Redis antes de llamar a la API externa.
 * ─ TTL por cache: diferentes tiempos de expiración según la volatilidad del dato.
 * ─ Write-on-success: solo se cachea si la API externa respondió correctamente.
 */
@Configuration
@EnableCaching
public class RedisConfig {

    @Value("${cache.ttl.contribuyente:3600}")
    private long ttlContribuyente;

    @Value("${cache.ttl.vehiculo:86400}")
    private long ttlVehiculo;

    @Value("${cache.ttl.licencia-ant:3600}")
    private long ttlLicenciaAnt;

    @Value("${cache.ttl.ant-fallback:43200}")
    private long ttlAntFallback;

    /**
     * Serializer JSON para valores almacenados en Redis.
     * Incluye type info para deserialización correcta de subclases.
     */
    @Bean
    public GenericJackson2JsonRedisSerializer redisSerializer() {
        ObjectMapper om = new ObjectMapper();
        om.activateDefaultTyping(
            LaissezFaireSubTypeValidator.instance,
            ObjectMapper.DefaultTyping.NON_FINAL,
            JsonTypeInfo.As.PROPERTY
        );
        return new GenericJackson2JsonRedisSerializer(om);
    }

    /**
     * RedisTemplate para operaciones manuales en el cache
     * (usado en AntCacheService para cache-aside manual).
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> t = new RedisTemplate<>();
        t.setConnectionFactory(factory);
        t.setKeySerializer(new StringRedisSerializer());
        t.setValueSerializer(redisSerializer());
        t.setHashKeySerializer(new StringRedisSerializer());
        t.setHashValueSerializer(redisSerializer());
        t.afterPropertiesSet();
        return t;
    }

    /**
     * CacheManager con TTL diferenciado por nombre de cache.
     * Cada cache corresponde a un tipo de dato de las APIs externas.
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofSeconds(ttlContribuyente))
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(redisSerializer()))
            .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();

        // contribuyente-cache: datos del SRI (1 hora)
        cacheConfigs.put("contribuyente-cache",
            defaultConfig.entryTtl(Duration.ofSeconds(ttlContribuyente)));

        // vehiculo-cache: datos del vehículo (24 horas - cambian poco)
        cacheConfigs.put("vehiculo-cache",
            defaultConfig.entryTtl(Duration.ofSeconds(ttlVehiculo)));

        // licencia-ant-cache: puntos de licencia ANT (1 hora)
        cacheConfigs.put("licencia-ant-cache",
            defaultConfig.entryTtl(Duration.ofSeconds(ttlLicenciaAnt)));

        // licencia-ant-fallback-cache: datos de ANT cuando el servicio falla (12 horas)
        // Este es el cache crítico para la baja disponibilidad de ANT
        cacheConfigs.put("licencia-ant-fallback-cache",
            defaultConfig.entryTtl(Duration.ofSeconds(ttlAntFallback)));

        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigs)
            .build();
    }
}
