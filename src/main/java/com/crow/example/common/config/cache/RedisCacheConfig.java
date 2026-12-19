package com.crow.example.common.config.cache;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Configuration
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager redisCacheConfiguration(RedisConnectionFactory cf) {
        return RedisCacheManager.builder(cf).cacheDefaults(
                RedisCacheConfiguration.defaultCacheConfig()
                        .computePrefixWith(cacheNames -> cacheNames + ":")
                        .serializeKeysWith(
                                RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer())
                        ).serializeValuesWith(RedisSerializationContext.SerializationPair
                                .fromSerializer(
                                        GenericJacksonJsonRedisSerializer.builder()
                                                .enableUnsafeDefaultTyping()
                                                .typePropertyName("@class")
                                                .build()
                                )
                        ).entryTtl(Duration.ofMinutes(30))
        ).build();
    }
}
