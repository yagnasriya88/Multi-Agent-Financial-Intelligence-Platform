package com.finai.platform.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CACHE_PREFIX = "embedding:";
    private static final long CACHE_TTL_HOURS = 72;

    public float[] generateEmbedding(String text) {
        String cacheKey = CACHE_PREFIX + hash(text);

        // Check Redis cache
        @SuppressWarnings("unchecked")
        List<Double> cached = (List<Double>) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Embedding cache hit for text hash: {}", cacheKey);
            float[] result = new float[cached.size()];
            for (int i = 0; i < cached.size(); i++) {
                result[i] = cached.get(i).floatValue();
            }
            return result;
        }

        // Generate embedding
        float[] embedding = embeddingModel.embed(text);

        // Cache the result
        List<Double> toCache = new java.util.ArrayList<>();
        for (float v : embedding) {
            toCache.add((double) v);
        }
        redisTemplate.opsForValue().set(cacheKey, toCache, CACHE_TTL_HOURS, TimeUnit.HOURS);

        return embedding;
    }

    public String embeddingToString(float[] embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(embedding[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    private String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes());
            return HexFormat.of().formatHex(digest).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
