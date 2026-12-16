package com.huake.erp.common.redis.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import jodd.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.TimeoutUtils;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.lang.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.util.concurrent.TimeUnit.SECONDS;

/**
 * redis 工具类
 *
 * @author Liuzhouyang
 * @since 2022-11-15
 */
@Slf4j
@SuppressWarnings(value = "all")
public class RedisUtil {
    private static final String SYMBOL = "*";

    private static final String COLONS = ":";

    /**
     * 按模式分批删除时，SCAN 每次建议返回的键数，也是每批 UNLINK 的键数
     */
    private static final int UNLINK_BATCH_SIZE = 1000;

    public static String getLikeKey(String key, LikeType likeType) {
        if (CharSequenceUtil.isBlank(key) || ObjectUtil.isNull(likeType)) {
            return null;
        }
        switch (likeType) {
            case AFTER -> key = key + SYMBOL;
            case BEFORE -> key = SYMBOL + key;
            case ALL -> key = SYMBOL + key + SYMBOL;
            case ONLINE_DEFINED -> key = key + COLONS + SYMBOL;
            default -> {
                return null;
            }
        }
        return key;
    }

    public static Set<String> getScanKeys(String key, LikeType likeType, Long redisScanCount) {
        String realKey = getLikeKey(key, likeType);
        if (StringUtil.isNotEmpty(realKey)) {
            try {
                return redisTemplate().execute((RedisCallback<Set<String>>) connection -> {
                    Set<String> binaryKeys = new HashSet<>();
                    try (Cursor<byte[]> cursor = connection.scan(ScanOptions.scanOptions().match(realKey).count(redisScanCount).build())) {
                        while (cursor.hasNext()) {
                            binaryKeys.add(new String(cursor.next()));
                        }
                        return binaryKeys;
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            } catch (Throwable e) {
                log.error("redis getScanKeys scan error:" + e.toString());
            }
        }
        return new HashSet<>();
    }

    private static <K, V> RedisTemplate<K, V> redisTemplate() {
        return SpringUtil.getBean("redisTemplate");
    }

    /**
     * 设置 key 的过期时间
     *
     * @param key  key
     * @param time 时间 秒
     * @return 成功返回true ,否则返回false
     */
    public static Boolean setExpireByKey(String key, long time) {
        try {
            return redisTemplate().expire(key, time, SECONDS);
        } catch (Exception ex) {
            log.error(ex.toString());
            return false;
        }

    }

    /**
     * 判断 key 是否存在
     *
     * @param key key
     * @return true| false
     */
    public static Boolean hasKey(String key) {
        try {
            return redisTemplate().hasKey(key);
        } catch (Exception ex) {
            log.error(ex.toString());
            return false;
        }

    }

    /**
     * 根据key 删除缓存
     *
     * @param key redis key
     * @return 成功返回true, 否则返回false
     */
    public static Boolean delete(String key) {
        try {
            return redisTemplate().delete(key);
        } catch (Exception ex) {
            log.error(ex.toString());
            return false;
        }
    }

    /**
     * 根据key 删除缓存
     *
     * @param pattern 正则匹配模式
     * @return 已删除的Key的数目
     */
    public static Long delByPattern(String pattern, LikeType likeType) {
        if (CharSequenceUtil.isNotBlank(pattern)) {
            Set<Object> keys = getKeys(pattern, likeType);
            if (CollUtil.isNotEmpty(keys)) {
                return delete(keys);
            }
        }
        return 0L;
    }

    /**
     * 按模式分批删除缓存：SCAN 遍历、每批 UNLINK，不用 KEYS 和单条大 DEL，键再多也不会长时间阻塞 Redis
     *
     * @param pattern Redis 匹配模式，原样使用，不追加通配符
     * @return 已删除的Key的数目
     */
    public static long unlinkByPattern(String pattern) {
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(UNLINK_BATCH_SIZE).build();
        Long deleted = redisTemplate().execute((RedisCallback<Long>) connection -> {
            long count = 0;
            List<byte[]> batch = new ArrayList<>(UNLINK_BATCH_SIZE);
            try (Cursor<byte[]> cursor = connection.scan(options)) {
                while (cursor.hasNext()) {
                    batch.add(cursor.next());
                    if (batch.size() == UNLINK_BATCH_SIZE) {
                        count += unlink(connection, batch);
                    }
                }
            }
            return count + unlink(connection, batch);
        });
        return deleted == null ? 0 : deleted;
    }

    /**
     * UNLINK 一批键并清空批次
     *
     * @param connection Redis 连接
     * @param batch      待删除的键
     * @return 已删除的Key的数目
     */
    private static long unlink(RedisConnection connection, List<byte[]> batch) {
        if (batch.isEmpty()) {
            return 0;
        }
        Long deleted = connection.unlink(batch.toArray(new byte[0][]));
        batch.clear();
        return deleted == null ? 0 : deleted;
    }

    public static Set<Object> getKeys(String key, LikeType likeType) {
        if (CharSequenceUtil.isBlank(key) || ObjectUtil.isNull(likeType)) {
            return new LinkedHashSet<>();
        }
        switch (likeType) {
            case AFTER -> key = key + "*";
            case BEFORE -> key = "*" + key;
            case ALL -> key = "*" + key + "*";
            default -> {
                return new LinkedHashSet<>();
            }
        }
        return redisTemplate().keys(key);
    }

    /**
     * 根据key 删除缓存
     *
     * @param keys redis key
     * @return 已删除的Key的数目
     */
    public static Long delete(Collection<Object> keys) {
        try {
            return redisTemplate().delete(keys);
        } catch (Exception ex) {
            log.error(ex.toString());
            return 0L;
        }
    }

    /**
     * 移除指定key 的过期时间
     *
     * @param key key
     * @return 成功 true 失败false
     */
    public static Boolean removeExpireByKey(String key) {
        try {
            return redisTemplate().boundValueOps(key).persist();
        } catch (Exception ex) {
            log.error(ex.toString());
            return false;
        }

    }

    /**
     * 根据key 删除 对象
     *
     * @param key key
     * @return 删除成功返回true, 否则返回false
     */
    public static Boolean strDelByKey(String key) {
        return redisTemplate().delete(key);
    }

    /**
     * 删除key
     *
     * @param keys key
     * @return Boolean
     */
    public static boolean strDelByKeys(List<String> keys) {
        if (CollUtil.isEmpty(keys)) {
            return false;
        }
        Collection<Object> collKeys = keys.stream().collect(Collectors.toCollection(ArrayList::new));
        Long result = redisTemplate().delete(collKeys);
        if (null != result) {
            return result >= 0;
        } else {
            return false;
        }
    }

    /*================================= str 操作 ===================================*/

    /**
     * 删除 key
     *
     * @param keys key
     * @return Boolean
     */
    public static boolean strDelByKeys(String... keys) {
        return strDelByKeys(List.of(keys));
    }

    /**
     * 判断key 是否存在
     *
     * @param key key
     * @return Boolean
     */
    public static Boolean strExistKey(String key) {
        return redisTemplate().hasKey(key);
    }

    /**
     * 根据key获取值
     *
     * @param key 键
     * @return 值
     */
    public static <V> V strGet(String key) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 读取字符串原始字节（不经 Jackson 反序列化）
     * <p>GGXM-7458 D-11：INCR/DECR 与 {@link #strIncrement(String)} 直接按 Redis 字符串写入纯数字，
     * 而默认 value 序列化器为 Jackson（开启 default typing），用 {@link #strGet(String)} 反序列化纯数字
     * 会抛异常并回落数据库得到 0。计数类 Key 统一通过本方法按原始字符串读取。</p>
     *
     * @param key redis 键
     * @return 原始字符串值，不存在返回 null
     */
    @SuppressWarnings("unchecked")
    public static String strGetRaw(String key) {
        RedisSerializer<String> keySerializer =
                (RedisSerializer<String>) redisTemplate().getKeySerializer();
        byte[] rawKey = keySerializer.serialize(key);
        byte[] rawValue = redisTemplate().execute((RedisCallback<byte[]>) connection ->
                connection.stringCommands().get(rawKey));
        return Objects.isNull(rawValue) ? null : new String(rawValue, StandardCharsets.UTF_8);
    }

    /**
     * 读取计数/时间戳类 Long 值
     * <p>与 {@link #strIncrement(String, long)}、{@code strSet(key, Long)} 写入的纯数字对齐，
     * 避免 Jackson default typing 反序列化失败；历史 Jackson 值做一次兼容回退。</p>
     *
     * @param key redis 键
     * @return Long 值；不存在或非数字返回 null
     */
    public static Long strGetLong(String key) {
        String raw = strGetRaw(key);
        if (Objects.isNull(raw) || raw.isEmpty()) {
            return null;
        }
        String text = raw.trim();
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            Object legacy = strGet(key);
            if (Objects.isNull(legacy)) {
                return null;
            }
            try {
                return Long.parseLong(String.valueOf(legacy));
            } catch (NumberFormatException ignore) {
                return null;
            }
        }
    }

    /**
     * 登录会话等大数据缓存专用：序列化 -> gzip -> base64 后落库，避免超大 JSON（如 1MB+ 的 access_user）
     * 在 READ 时解压还原。与 strSet/strGet 共用同一套 Jackson 序列化器，保证跨版本反序列化一致。
     * 写入失败时回退普通 strSet，保证登录不受影响。
     *
     * @param key   缓存键
     * @param value 待缓存对象
     */
    @SuppressWarnings("unchecked")
    public static <V> void strSetGzip(String key, V value) {
        try {
            RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate().getValueSerializer();
            byte[] json = valueSerializer.serialize(value);
            byte[] gz = gzip(json);
            String b64 = java.util.Base64.getEncoder().encodeToString(gz);
            redisTemplate().opsForValue().set(key, b64);
        } catch (Throwable e) {
            log.error("redis strSetGzip error, fallback to strSet. key=" + key, e);
            strSet(key, value);
        }
    }

    /**
     * 与 {@link #strSetGzip} 配套的读取：base64 -> gunzip -> 反序列化。
     * 兼容旧格式：若当前值不是 gzip 格式（历史未压缩数据），自动走普通 strGet 解析。
     *
     * @param key 缓存键
     * @return 反序列化后的对象；Redis 中无值或解析失败且无旧格式可回退时返回 null
     */
    @SuppressWarnings("unchecked")
    public static <V> V strGetGzip(String key) {
        try {
            RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate().getValueSerializer();
            Object raw = redisTemplate().opsForValue().get(key);
            if (raw == null) {
                return null;
            }
            if (raw instanceof CharSequence) {
                // gzip 格式：base64 -> gunzip -> 反序列化
                String b64 = raw.toString();
                try {
                    byte[] gz = java.util.Base64.getDecoder().decode(b64);
                    byte[] json = gunzip(gz);
                    return (V) valueSerializer.deserialize(json);
                } catch (Throwable e) {
                    // gzip 数据损坏（例如内存紧张导致解压失败），返回 null 交由调用方走重新登录，绝不回退为 String
                    log.warn("redis strGetGzip gzip decode failed. key=" + key + ", err=" + e);
                    return null;
                }
            }
            // 旧格式：直接是反序列化后的对象（如 SecurityUserInfo）
            return (V) raw;
        } catch (Throwable e) {
            log.error("redis strGetGzip error. key=" + key, e);
            return null;
        }
    }

    private static byte[] gzip(byte[] data) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        try (java.util.zip.GZIPOutputStream gz = new java.util.zip.GZIPOutputStream(bos)) {
            gz.write(data);
        }
        return bos.toByteArray();
    }

    private static byte[] gunzip(byte[] data) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        try (java.util.zip.GZIPInputStream gz = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(data))) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = gz.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
        }
        return bos.toByteArray();
    }

    /**
     * getKeyTtl
     *
     * @param key 键
     * @return 值
     */
    public static Long getKeyTtl(String key) {
        return redisTemplate().opsForValue().getOperations().getExpire(key);
    }

    /**
     * 将值放入缓存
     *
     * @param key   键
     * @param value 值
     */
    public static <V> void strSet(String key, V value) {
        redisTemplate().opsForValue().set(key, value);
    }

    /**
     * 将值放入缓存
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间
     */
    public static <V> void strSet(String key, V value, long time) {
        if (time > 0) {
            redisTemplate().opsForValue().set(key, value, time, SECONDS);
        } else {
            strSet(key, value);
        }
    }

    /**
     * 批量添加 key (重复的键会覆盖)
     *
     * @param keyAndValue key value
     */
    public static <V> void strBatchSet(Map<String, V> keyAndValue) {
        redisTemplate().opsForValue().multiSet(keyAndValue);
    }

    /**
     * pipeline 管道批量添加 并且设置失效时间
     *
     * @param map
     * @param seconds
     */
    @SuppressWarnings(value = "unchecked")
    public static <V> void batchSetWithExpire(Map<String, V> map, Long seconds) {
        RedisSerializer<String> keySerializer = (StringRedisSerializer) redisTemplate().getKeySerializer();
        Jackson2JsonRedisSerializer<Object> valueSerializer = (Jackson2JsonRedisSerializer<Object>) redisTemplate().getValueSerializer();
        redisTemplate().executePipelined((RedisCallback<String>) connection -> {
            map.forEach((key, value) -> {
                connection.set(keySerializer.serialize(key),
                        valueSerializer.serialize(value),
                        Expiration.seconds(seconds),
                        RedisStringCommands.SetOption.UPSERT);
            });
            return null;
        }, valueSerializer);
    }

    /**
     * 批量添加 key-value 只有在键不存在时,才添加
     * map 中只要有一个key存在,则全部不添加
     *
     * @param keyAndValue key value 键值对
     */
    public static <V> Boolean strBatchSetIfAbsent(Map<String, V> keyAndValue) {
        return redisTemplate().opsForValue().multiSetIfAbsent(keyAndValue);
    }

    /**
     * 如果键不存在则新增,存在则不改变已经有的值。
     *
     * @param key   key
     * @param value value
     */
    public static <V> Boolean strSetIfAbsent(String key, V value) {
        return redisTemplate().opsForValue().setIfAbsent(key, value);
    }

    /**
     * 如果键不存在则新增,存在则不改变已经有的值。
     *
     * @param key   key
     * @param value value
     * @param time  过期时间
     */
    public static <V> Boolean strSetIfAbsent(String key, V value, Long time) {
        if (time != null && time.intValue() > 0) {
            return redisTemplate().opsForValue().setIfAbsent(key, value, time, SECONDS);
        }
        return strSetIfAbsent(key, value);
    }

    /**
     * 返回所有指定键的值。对于不包含字符串值或不存在的每个键，将nil返回特殊值。因此，操作永远不会失败。
     *
     * @param keys keys
     * @return 返回所有指定键的值
     */
    public static <V> List<V> strBatchGet(Collection<String> keys) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForValue().multiGet(keys);
    }

    /**
     * 如果key已经存在并且是字符串，则此命令将value在字符串的末尾附加。如果key不存在，则会创建它并将其设置为空字符串，
     * 因此APPEND在这种特殊情况下 将类似于SET。
     *
     * @param key   key
     * @param value 追加操作后字符串的长度
     */
    public static Integer strAppend(String key, String value) {
        return redisTemplate().opsForValue().append(key, value);
    }

    /**
     * 整数递增
     * <p>
     * 对 Redis 中指定 key 的字符串值进行递增操作，默认递增步长为 1。
     * 如果 key 不存在，会先初始化为 0 再进行递增。
     * 如果当前值不是数字格式，将抛出异常。
     * </p>
     *
     * @param key Redis 键
     * @return 递增后的值；如果值不是数字格式将抛出异常
     */
    public static Long strIncrement(String key) {
        return redisTemplate().opsForValue().increment(key);
    }


    /**
     * 整数递增
     * <p>
     * 对 Redis 中指定 key 的字符串值进行递增操作，支持自定义递增量。
     * 如果 key 不存在，会先初始化为 0 再进行递增。
     * 如果当前值不是数字格式，将抛出异常。
     * </p>
     *
     * @param key   Redis 键
     * @param delta 递增的值，必须为正整数
     * @return 递增后的值；如果值不是数字格式将抛出异常
     */
    public static Long strIncrement(String key, long delta) {
        return redisTemplate().opsForValue().increment(key, delta);
    }

    /**
     * 整数递减
     * <p>
     * 对 Redis 中指定 key 的字符串值进行递减操作，递减步长为 1。
     * 如果 key 不存在，会先初始化为 0 再进行递减。
     * 如果当前值不是数字格式，将抛出异常。
     * </p>
     *
     * @param key Redis 键
     * @return 递减后的值；如果值不是数字格式将抛出异常
     */
    public static Long strDecrement(String key) {
        return redisTemplate().opsForValue().decrement(key);
    }

    public static Long strDecrement(String key, long delta) {
        return redisTemplate().opsForValue().decrement(key, delta);
    }

    /**
     * 数据写入redis hash 数据类型中。
     *
     * @param key  key
     * @param map  map
     * @param time 过期时间
     */
    public static <HK, HV> Boolean hashSet(String key, Map<HK, HV> map, Long time) {
        boolean result = true;
        if (MapUtil.isEmpty(map)) {
            return false;
        }
        try {
            redisTemplate().opsForHash().putAll(key, map);
            if (time != null) {
                return setExpireByKey(key, time);
            }
        } catch (Exception ex) {
            log.error("Redis 操作失败,key{},value{},错误信息", key, map);
            result = false;
        }
        return result;
    }

    /**
     * 数据写入redis hash 数据类型中。
     *
     * @param key key
     * @param map map
     */
    public static <HK, HV> boolean hashSet(String key, Map<HK, HV> map) {
        return hashSet(key, map, null);
    }
    /*================================= Hash 操作 ===================================*/

    /**
     * 数据写入redis hash 数据类型中。
     *
     * @param key    key
     * @param mapKey mapKey
     * @param value  value
     */
    public static <HV> boolean hashSet(String key, String mapKey, HV value) {
        return hashSet(key, mapKey, value, null);
    }

    /**
     * 数据写入redis hash 数据类型中。
     *
     * @param key    redis key
     * @param mapKey mapKey
     * @param value  value
     * @param time   过期时间
     */
    public static <HV> boolean hashSet(String key, String mapKey, HV value, Long time) {
        boolean result = true;
        try {
            redisTemplate().opsForHash().put(key, mapKey, value);
            if (time != null) {
                setExpireByKey(key, time);
            }
        } catch (Exception exception) {
            log.error(exception.getMessage());
            result = false;
        }
        return result;
    }

    /**
     * 根据 redis key 和 hashKey 获取值
     *
     * @param key     redis key
     * @param hashKey hashKey
     * @return Object
     */
    public static <HV> HV hashGet(String key, Object hashKey) {
        return redisTemplate().<String, HV>opsForHash().get(key, hashKey);
    }

    /**
     * 根据key 获取hash 数据
     *
     * @param key key
     * @return Map
     */
    public static <HK, HV> Map<HK, HV> hashGet(String key) {
        return redisTemplate().<HK, HV>opsForHash().entries(key);
    }

    /**
     * 根据key 和 hashKey 删除hash表中的值
     *
     * @param key     key
     * @param hashKey hashKey
     */
    public static Long hashDelByKeyAndHashKey(String key, Object... hashKey) {
        return redisTemplate().opsForHash().delete(key, hashKey);
    }

    /**
     * 根据key和hashKey 判断hash表是否存在
     *
     * @param key     key
     * @param hashKey hashKey
     * @return true/false
     */
    public static boolean hasHKey(String key, Object hashKey) {
        return redisTemplate().opsForHash().hasKey(key, hashKey);
    }

    /**
     * 递增
     *
     * @param key     key
     * @param hashKey hashKey
     * @param delta   delta
     * @return 递增 delta 后的长度
     */

    public static Long hashIncrement(String key, String hashKey, Long delta) {
        return redisTemplate().opsForHash().increment(key, hashKey, delta);
    }

    /**
     * 递增
     *
     * @param key     key
     * @param hashKey hashKey
     * @param delta   delta
     * @return 递增 delta 后的长度
     */

    public static Long hashIncrement(String key, String hashKey, int delta) {
        return hashIncrement(key, hashKey, (long) delta);
    }

    /**
     * 递增
     *
     * @param key     key
     * @param hashKey hashKey
     * @param delta   delta
     * @return 递增 delta 后的长度
     */

    public static Double hashIncrement(String key, String hashKey, Double delta) {
        return redisTemplate().opsForHash().increment(key, hashKey, delta);
    }

    /**
     * 根据key 获取当前key 中所有hash表的值
     *
     * @param key key
     * @return values
     */
    public static <HV> List<HV> hashGetValues(String key) {
        return redisTemplate().<String, HV>opsForHash().values(key);
    }

    /**
     * 根据key 获取当前key 中所有hash表的key
     *
     * @param key redis key
     * @return redis hash key
     */
    @SuppressWarnings(value = "unchecked")
    public static <HV> Set<HV> hashGetKeys(String key) {
        RedisTemplate<String, HV> redisTemplate = redisTemplate();
        return (Set<HV>) redisTemplate.opsForHash().keys(key);
    }

    /**
     * 根据Key 获取hash 表的长度
     *
     * @param key key
     * @return hash 表长度
     */
    public static Long hashGetSize(String key) {
        return redisTemplate().opsForHash().size(key);
    }

    /**
     * 根据 key,hashKey设置值HashValue 仅当 hashKey 不存在时设置。
     *
     * @param key       key
     * @param hashKey   hasKey
     * @param hashValue hashValue
     * @return true/false
     */
    public static <HV> boolean hashPutIfAbsent(String key, String hashKey, HV hashValue) {
        return redisTemplate().opsForHash().putIfAbsent(key, hashKey, hashValue);
    }

    /**
     * 根据key和多个hashKey找出对应的多个值
     *
     * @param key     key
     * @param hashKey hashKey
     * @return key和多个hashKey找出对应的多个值
     */
    public static <HV> List<HV> hashMultiGet(String key, Collection<String> hashKey) {
        List<HV> hvs = redisTemplate().<String, HV>opsForHash().multiGet(key, hashKey);
        // 由于multiGet允许有空值，可能结果包含空值 此处过滤掉null
        return hvs.stream().filter(Objects::nonNull).toList();
    }

    /**
     * 根据key和hash表key 获取值的长度。 如果 key 和hashKey 都不存在则返回0；
     *
     * @param key     redis key
     * @param hashKey hash 表key
     * @return 长度
     */
    public static Long hashGetLengthByKey(String key, String hashKey) {
        return redisTemplate().opsForHash().lengthOfValue(key, hashKey);
    }

    public static Set<Object> hashKeys(String key) {
        return redisTemplate().opsForHash().keys(key);
    }

    /**
     * 获取指定区间的值。获取列表指定范围内的元素(start开始位置, 0是开始位置，end 结束位置, -1返回所有)。
     *
     * @param key   key
     * @param start start开始位置
     * @param end   end 结束位置,-1返回所有
     * @return List<V>
     */
    public static <V> List<V> listRange(String key, long start, long end) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().range(key, start, end);
    }

    /**
     * 让列表只保留指定区间内的元素，不在指定区间之内的元素都将被删除。
     * 下标 0 表示列表的第一个元素，以 1 表示列表的第二个元素，以此类推。
     * 你也可以使用负数下标，以 -1 表示列表的最后一个元素， -2 表示列表的倒数第二个元素，以此类推。
     *
     * @param key   key
     * @param start 开始位置
     * @param end   结束位置
     */
    public static void listTrim(String key, long start, long end) {
        redisTemplate().opsForList().trim(key, start, end);
    }

//
//    /*================================= List 操作 ===================================*/

    /**
     * 命令用于返回列表的长度。 如果列表 key 不存在，则 key 被解释为一个空列表，返回 0 。 如果 key 不是列表类型，返回一个错误。
     *
     * @param key key
     * @return 列表长度
     */
    public static Long listSize(String key) {
        return redisTemplate().opsForList().size(key);
    }

    /**
     * 将一个值插入到列表头部。 如果 key 不存在，一个空列表会被创建并执行 L PUSH 操作。
     * 当 key 存在但不是列表类型时，返回一个错误。
     *
     * @param key   key
     * @param value 要插入的值
     * @return 插入后列表的长度
     */

    public static <V> Long listLeftPush(String key, V value) {

        return redisTemplate().opsForList().leftPush(key, value);
    }

    /**
     * 将一个或多个值插入到列表头部。 如果 key 不存在，一个空列表会被创建并执行 L PUSH 操作。
     * 当 key 存在但不是列表类型时，返回一个错误。
     *
     * @param key    key
     * @param values 要插入的值
     * @return 插入后列表的长度
     */
    public static <V> Long listLeftPushAll(String key, V[] values) {
        return redisTemplate().opsForList().leftPushAll(key, values);
    }

    /**
     * 将一个或多个值插入到列表头部。 如果 key 不存在，一个空列表会被创建并执行 L PUSH 操作。
     * 当 key 存在但不是列表类型时，返回一个错误。
     *
     * @param key    key
     * @param values 要插入的值
     * @return 插入后列表的长度
     */
    public static <K, V> Long listLeftPushAll(K key, Collection<V> values) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().leftPushAll(key, values);
    }

    /**
     * 将一个值插入到已存在的列表头部，列表不存在时操作无效。
     *
     * @param key   key
     * @param value value
     * @return push操作后列表的长度。
     */
    public static <V> Long listLeftPushIfPresent(String key, V value) {
        return redisTemplate().opsForList().leftPushIfPresent(key, value);
    }

    /**
     * 在列表的元素前或者后插入元素。当指定元素不存在于列表中时，不执行任何操作。
     * 当列表不存在时，被视为空列表，不执行任何操作。
     *
     * @param key   key
     * @param pivot 列表元素
     * @param value 要插入的值
     * @return 插入操作后或找不到-1 或返回插入后的列表的长度pivot。
     */
    public static <V> Long listLeftPush(String key, V pivot, V value) {
        return redisTemplate().opsForList().leftPush(key, pivot, value);
    }

    /**
     * 用于将一个或多个值插入到列表的尾部(最右边)。
     * 如果列表不存在，一个空列表会被创建并执行 R PUSH 操作。 当列表存在但不是列表类型时，返回一个错误。
     *
     * @param key   key
     * @param value 要插入的值
     * @return 执行 R PUSH 操作后，列表的长度。
     */


    public static <V> Long listRightPush(String key, V value) {
        return redisTemplate().opsForList().rightPush(key, value);
    }

    /**
     * 用于将一个或多个值插入到列表的尾部(最右边)。
     * 如果列表不存在，一个空列表会被创建并执行 R PUSH 操作。 当列表存在但不是列表类型时，返回一个错误。
     *
     * @param key    key
     * @param values 要插入的值
     * @return 执行 R PUSH 操作后，列表的长度。
     */
    public static <V> Long listRightPushAll(String key, List<V> values) {
        return redisTemplate().opsForList().rightPushAll(key, values.toArray());
    }

    /**
     * 用于将一个或多个值插入到列表的尾部(最右边)。
     * 如果列表不存在，一个空列表会被创建并执行 R PUSH 操作。 当列表存在但不是列表类型时，返回一个错误。
     *
     * @param key    key
     * @param values 要插入的值
     * @return 执行 R PUSH 操作后，列表的长度。
     */

    public static <V> Long listRightPushAll(String key, Collection<V> values) {
        return redisTemplate().opsForList().rightPushAll(key, values.toArray());
    }

    /**
     * 用于将一个值插入到已存在的列表尾部(最右边)。如果列表不存在，操作无效。
     *
     * @param key   key
     * @param value value
     * @return 操作后，列表的长度。
     */
    public static <V> Long rightPushIfPresent(String key, V value) {
        return redisTemplate().opsForList().rightPushIfPresent(key, value);
    }

    /**
     * 用于在列表的元素前或者后插入元素。当指定元素不存在于列表中时，不执行任何操作。
     * 当列表不存在时，被视为空列表，不执行任何操作。
     * 如果 key 不是列表类型，返回一个错误。
     * 将值 value 插入到列表 key 当中，位于值 pivot 之前或之后。
     *
     * @param key   key
     * @param pivot value
     * @param value value
     * @return 操作后，列表的长度。
     */
    public static <V> Long listRightPush(String key, V pivot, V value) {
        return redisTemplate().opsForList().rightPush(key, pivot, value);
    }

    /**
     * 通过索引来设置元素的值。
     * 当索引参数超出范围，或对一个空列表进行 L SET 时，返回一个错误。
     *
     * @param key   key
     * @param index 索引
     * @param value 值
     */
    public static <V> void listSet(String key, long index, V value) {
        try {
            redisTemplate().opsForList().set(key, index, value);
        } catch (RuntimeException e) {
            log.error("通过索引来设置元素的值出错:" + e);
        }

    }

    /**
     * 从存储在键中的列表中删除等于值的元素的第一个计数事件。count> 0：删除等于从左到右移动的值的第一个元素；
     * count< 0：删除等于从右到左移动的值的第一个元素；count = 0：删除等于value的所有元素。
     *
     * @param key   key
     * @param count count
     * @param value value
     * @return 被移除元素的数量。 列表不存在时返回 0 。
     */
    public static <V> Long listRemove(String key, long count, V value) {
        return redisTemplate().opsForList().remove(key, count, value);
    }

    /**
     * 用于通过索引获取列表中的元素。你也可以使用负数下标，以 -1
     * 表示列表的最后一个元素， -2 表示列表的倒数第二个元素，以此类推。
     *
     * @param key   key
     * @param index 下标
     * @return 列表中下标为指定索引值的元素。 如果指定索引值不在列表的区间范围内，返回 nil 。
     */
    public static <V> V listIndex(String key, long index) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().index(key, index);
    }

    /**
     * 根据key 返回指定元素 Value 默认从头到尾扫描，返回第一次匹配value的位置 的索引位置 since:6.0.6
     *
     * @param key   key
     * @param value value
     * @return 索引位置 找不到返回null
     */
    public static <V> Long listIndexOf(String key, V value) {
        return redisTemplate().opsForList().indexOf(key, value);
    }

    /**
     * 返回列表中指定值在{@code key}处最后一次出现的索引。
     *
     * @param key   key
     * @param value value
     * @return 最后一次匹配的位置 找不到返回null
     */
    public static <V> Long listLastIndexOf(String key, V value) {
        return redisTemplate().opsForList().lastIndexOf(key, value);
    }

    /**
     * 移除集合中的左边第一个元素。
     *
     * @param key key
     * @return 移除元说的值
     */
    public static <V> V listLeftPop(String key) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().leftPop(key);
    }

    /**
     * 移除集合中的左边0-n个元素。
     *
     * @param key key
     * @return 移除元说的值
     */
    public static <V> List<V> listLeftPop(String key, long count) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().leftPop(key, count);
    }

    /**
     * 移出并获取列表的第一个元素， 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止。
     *
     * @param key     key
     * @param timeout 超时时间
     * @param unit    超时单位
     * @return 如果列表为空，返回一个 nil 。 否则，返回一个含有两个元素的列表，
     * 第一个元素是被弹出元素所属的 key ，第二个元素是被弹出元素的值。
     */

    public static <V> V listLeftPop(String key, long timeout, TimeUnit unit) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().leftPop(key, timeout, unit);
    }

    /**
     * 移出并获取列表的第一个元素， 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止
     *
     * @param key     key
     * @param timeout 过期时间
     * @return 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止，
     * 如果列表为空，返回一个 nil 。 否则，返回一个含有两个元素的列表，第一个元素是被弹出元素所属的 key ，第二个元素是被弹出元素的值。
     */
    public static <V> V listLeftPop(String key, Duration timeout) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().leftPop(key, TimeoutUtils.toSeconds(timeout), TimeUnit.SECONDS);
    }

    /**
     * 移除列表的最后一个元素，返回值为移除的元素。
     *
     * @param key key
     * @return 返回值为移除的元素
     */
    public static <V> V listRightPop(String key) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPop(key);
    }

    /**
     * 移出并获取列表的最后一个元素， 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止。
     *
     * @param key     key
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return 假如在指定时间内没有任何元素被弹出，则返回一个 nil 和等待时长。 反之，返回一个含有两个元素的列表，
     * 第一个元素是被弹出元素所属的 key ，第二个元素是被弹出元素的值。
     */
    public static <V> V listRightPop(String key, long timeout, TimeUnit unit) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPop(key, timeout, unit);
    }

    /**
     * 移出并获取列表的最后一个元素， 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止。
     *
     * @param key     key
     * @param timeout 超时时间
     * @return 假如在指定时间内没有任何元素被弹出，则返回一个 nil 和等待时长。 反之，返回一个含有两个元素的列表，
     * 第一个元素是被弹出元素所属的 key ，第二个元素是被弹出元素的值。
     */
    public static <V> V listRightPop(String key, Duration timeout) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPop(key, TimeoutUtils.toSeconds(timeout), TimeUnit.SECONDS);
    }

    /**
     * 移除列表的最后一个元素，并将该元素添加到另一个列表并返回。
     *
     * @param sourceKey      源列表key
     * @param destinationKey 目标列key
     * @return 目标列key
     */
    public static <V> V listRightPopAndLeftPush(String sourceKey, String destinationKey) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPopAndLeftPush(sourceKey, destinationKey);
    }

    /**
     * 从列表中取出最后一个元素，并插入到另外一个列表的头部； 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止。
     *
     * @param sourceKey      源列表key
     * @param destinationKey 目标列key
     * @param timeout        超时时间
     * @param unit           超时单位
     * @return 假如在指定时间内没有任何元素被弹出，则返回一个 nil 和等待时长。 反之，返回一个含有两个元素的列表，
     * 第一个元素是被弹出元素的值，第二个元素是等待时长。
     */
    public static <V> V listRightPopAndLeftPush(String sourceKey, String destinationKey, long timeout, TimeUnit unit) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPopAndLeftPush(sourceKey, destinationKey, timeout, unit);
    }

    /**
     * 从列表中取出最后一个元素，并插入到另外一个列表的头部； 如果列表没有元素会阻塞列表直到等待超时或发现可弹出元素为止。
     *
     * @param sourceKey      源列表key
     * @param destinationKey 目标列key
     * @param timeout        超时时间
     * @return 假如在指定时间内没有任何元素被弹出，则返回一个 nil 和等待时长。 反之，返回一个含有两个元素的列表，
     * 第一个元素是被弹出元素的值，第二个元素是等待时长。
     */
    public static <V> V listRightPopAndLeftPush(String sourceKey, String destinationKey, Duration timeout) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForList().rightPopAndLeftPush(sourceKey, destinationKey, TimeoutUtils.toSeconds(timeout), TimeUnit.SECONDS);
    }

    /**
     * 加锁
     **/
    public static <V> Boolean tryLock(String key, V value, long timeout, TimeUnit unit) {
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * 释放锁
     **/
    public static <V> void unlock(String key, Object value) {
        String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";
        RedisScript<Long> redisScript = new DefaultRedisScript<>(luaScript, Long.class);
        RedisTemplate<String, V> redisTemplate = redisTemplate();
        redisTemplate.execute(redisScript, Collections.singletonList(key), value);
    }

    /**
     * Redis Sadd 命令将一个或多个成员元素加入到集合中，已经存在于集合的成员元素将被忽略.
     * 假如集合 key 不存在，则创建一个只包含添加的元素作成员的集合。 当集合 key 不是集合类型时，返回一个错误。
     *
     * @param key   key
     * @param value 需要添加的value
     */
    public static <K> boolean setAdd(K key, Object... value) {
        if (Objects.isNull(value)) {
            return false;
        }
        try {
            redisTemplate().opsForSet().add(key, value);
            return true;
        } catch (Exception ex) {
            log.error("redis 添加set 出错:" + ex.toString());
            return false;
        }
    }

    /**
     * Redis Sadd 命令将一个或多个成员元素加入到集合中，已经存在于集合的成员元素将被忽略.
     * 假如集合 key 不存在，则创建一个只包含添加的元素作成员的集合。 当集合 key 不是集合类型时，返回一个错误。
     *
     * @param key     key
     * @param seconds 过期时间 单位：s
     * @param value   需要添加的value
     */
    public static <K> boolean setAddWithExpire(K key, Long seconds, Object... value) {
        if (Objects.isNull(value)) {
            return false;
        }
        try {
            redisTemplate().opsForSet().add(key, value);
            redisTemplate().expire(key, seconds, TimeUnit.SECONDS);
            return true;
        } catch (Exception ex) {
            log.error("redis 添加set 出错:" + ex.toString());
            return false;
        }
    }



    /*==============================================Set=========================================================**/

    /**
     * Redis Sdiff 命令返回给定集合之间的差集。不存在的集合 key 将视为空集。
     *
     * @param key      Key
     * @param otherKey other
     * @return 集合之间的差集
     */
    public static <K, V> Set<V> setDifference(K key, K otherKey) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().difference(key, otherKey);
    }

    /**
     * Redis Sdiff 命令返回给定集合之间的差集。不存在的集合 key 将视为空集。
     *
     * @param key        redis 中已存在的集合
     * @param collection 给定的集合
     * @return 集合之间的差集
     */
    public static <K, V> Set<V> setDifference(K key, Collection<K> collection) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().difference(key, collection);
    }

    /**
     * Redis Sdiff 命令返回给定集合之间的差集。不存在的集合 key 将视为空集。
     *
     * @param collection 给定的Key的集合
     * @return 集合之间的差集
     */
    public static <K, V> Set<V> setDifference(Collection<K> collection) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().difference(collection);
    }

    /**
     * Redis Sdiffstore 命令将给定集合之间的差集存储在指定的集合中。如果指定的集合 key 已存在，则会被覆盖。
     *
     * @param key      给定的第一个集合key
     * @param otherKey 给定的其他集合的key
     * @param destKey  目标集合的key
     * @return 存储成功的集合数量
     */
    public static <K> Long setDifferenceAndStore(K key, K otherKey, K destKey) {
        return redisTemplate().opsForSet().differenceAndStore(key, otherKey, destKey);
    }

    /**
     * Redis Sdiffstore 命令将给定集合之间的差集存储在指定的集合中。如果指定的集合 key 已存在，则会被覆盖。
     *
     * @param key       给定的第一个集合key
     * @param otherKeys 给定的其他集合的key
     * @param destKey   目标集合的key
     * @return 存储成功的集合数量
     */
    public static <K> Long setDifferenceAndStore(K key, Collection<K> otherKeys, K destKey) {
        return redisTemplate().opsForSet().differenceAndStore(key, otherKeys, destKey);
    }

    /**
     * Redis Sdiffstore 命令将给定集合之间的差集存储在指定的集合中。如果指定的集合 key 已存在，则会被覆盖。
     *
     * @param keys    给定的第一个集合keys
     * @param destKey 目标集合的key
     * @return 存储成功的集合数量
     */
    @Nullable
    public static <K, V> Long setDifferenceAndStore(Collection<K> keys, K destKey) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().differenceAndStore(keys, destKey);
    }

    /**
     * Redis Smembers 命令返回集合中的所有的成员。 不存在的集合 key 被视为空集合。
     *
     * @param key must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     * @see <a href="https://redis.io/commands/smembers">Redis Documentation: SMEMBERS</a>
     */
    public static <K, V> Set<V> getSetMembers(K key) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * Redis Smembers 命令返回集合中的所有的成员数量
     */
    public static <K, V> Long getSetSize(K key) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().size(key);
    }

    /**
     * 查询元素是否存在集合中
     */
    public static <K, V> Boolean isMember(K key, Object member) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().isMember(key, member);
    }

    /**
     * 移除set中一个或多个元素
     */
    public static <K, V> Boolean removeMember(K key, Object... members) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().remove(key, members) > 0;
    }

    /**
     * Redis Srandmember 命令用于返回集合中的一个随机元素。
     * 如果 count 为正数，且小于集合基数，那么命令返回一个包含 count 个元素的数组，数组中的元素各不相同。如果 count 大于等于集合基数，那么返回整个集合。
     * 如果 count 为负数，那么命令返回一个数组，数组中的元素可能会重复出现多次，而数组的长度为 count 的绝对值。
     * 该操作和 SPOP 相似，但 SPOP 将随机元素从集合中移除并返回，而 Srandmember 则仅仅返回随机元素，而不对集合进行任何改动。
     *
     * @param key must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     * @see <a href="https://redis.io/commands/srandmember">Redis Documentation: SRANDMEMBER</a>
     */
    public static <K, V> V setRandomMember(K key) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().randomMember(key);
    }

    /**
     * Redis Srandmember 命令用于返回集合中的一个随机元素。
     * 如果 count 为正数，且小于集合基数，那么命令返回一个包含 count 个元素的数组，数组中的元素各不相同。如果 count 大于等于集合基数，那么返回整个集合。
     * 如果 count 为负数，那么命令返回一个数组，数组中的元素可能会重复出现多次，而数组的长度为 count 的绝对值。
     * 该操作和 SPOP 相似，但 SPOP 将随机元素从集合中移除并返回，而 Srandmember 则仅仅返回随机元素，而不对集合进行任何改动。
     *
     * @param key must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     * @see <a href="https://redis.io/commands/srandmember">Redis Documentation: SRANDMEMBER</a>
     */
    public static <K, V> Set<V> setDistinctRandomMembers(K key, long count) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().distinctRandomMembers(key, count);
    }

    /**
     * Redis Srandmember 命令用于返回集合中的一个随机元素。
     * 如果 count 为正数，且小于集合基数，那么命令返回一个包含 count 个元素的数组，数组中的元素各不相同。如果 count 大于等于集合基数，那么返回整个集合。
     * 如果 count 为负数，那么命令返回一个数组，数组中的元素可能会重复出现多次，而数组的长度为 count 的绝对值。
     * 该操作和 SPOP 相似，但 SPOP 将随机元素从集合中移除并返回，而 Srandmember 则仅仅返回随机元素，而不对集合进行任何改动。
     *
     * @param key must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     * @see <a href="https://redis.io/commands/srandmember">Redis Documentation: SRANDMEMBER</a>
     */
    public static <K, V> List<V> setRandomMembers(K key, long count) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        return redisTemplate.opsForSet().randomMembers(key, count);
    }

    /**
     * zAdd命令 zSet的key中添加一条缓存
     *
     * @param key   键
     * @param value 值
     * @param score 分值
     * @return 是否添加成功
     */
    public static <K, V> boolean zAdd(K key, V value, double score) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        try {
            return redisTemplate.opsForZSet().add(key, value, score);
        } catch (Exception e) {
            log.error("redis zAdd error:" + e.toString());
            return false;
        }
    }

    /**
     * zAdd命令 zSet的key中添加多条缓存
     *
     * @param key    键
     * @param values 值
     * @return 添加的数量
     */
    @SuppressWarnings(value = "unchecked")
    public static <K, V> long zAdd(K key, V values) {
        RedisTemplate<K, V> redisTemplate = redisTemplate();
        try {
            return redisTemplate.opsForZSet().add(key, (Set<ZSetOperations.TypedTuple<V>>) values);
        } catch (Exception e) {
            log.error("redis zAdd error:" + e.toString());
            return 0;
        }
    }



    /*==============================================ZSet=========================================================**/

    /**
     * zRem命令 删除一个或多个值
     *
     * @param key    键
     * @param values 要删除的值的集合
     * @return 删除的个数
     */
    @SuppressWarnings(value = "unchecked")
    public static <K, V> long zRem(K key, V... values) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().remove(key, values);
        } catch (Exception e) {
            log.error("redis zRem error:" + e.toString());
            return 0;
        }
    }

    /**
     * zRemRangeByScore命令 按分值区间删除元素
     *
     * @param key 键
     * @param min 最小分值
     * @param max 最大分值
     * @return 删除的个数
     */
    public static Long zRemRangeByScore(String key, double min, double max) {
        try {
            return redisTemplate().opsForZSet().removeRangeByScore(key, min, max);
        } catch (Exception e) {
            log.error("redis zRemRangeByScore error:" + e.toString());
            return 0L;
        }
    }

    /**
     * zCard命令 获取集合大小
     *
     * @param key    键
     * @param values 要删除的值的集合
     * @return 删除的个数
     */
    public static long zCard(String key) {
        try {
            return redisTemplate().opsForZSet().zCard(key);
        } catch (Exception e) {
            log.error("redis zCard error:" + e.toString());
            return 0;
        }
    }

    /**
     * zRange命令 按索引返回一组元素集合 排名是以 0 开始
     *
     * @param key   键
     * @param start 开始索引
     * @param end   结束索引
     * @return 一组元素集合
     */
    public static <K, V> Set<V> zRange(K key, long start, long end) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().range(key, start, end);
        } catch (Exception e) {
            log.error("redis zRange error:" + e.toString());
            return Collections.emptySet();
        }
    }

    /**
     * 获取集合的元素及其分数，按分数从小到大排序
     *
     * @param key   有序集合
     * @param start 开始位置
     * @param end   结束位置
     * @return 指定区间的元素及其分数的元组集合
     */
    public static Set<ZSetOperations.TypedTuple<Object>> zRangeWithScores(String key, long start, long end) {
        return redisTemplate().opsForZSet().rangeWithScores(key, start, end);
    }

    /**
     * zReverseRange命令 按索引返回一组元素集合 排名是以最大值开始
     *
     * @param key   键
     * @param start 开始索引
     * @param end   结束索引
     * @return 一组元素集合
     */
    public static <K, V> Set<V> zReverseRange(K key, long start, long end) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().reverseRange(key, start, end);
        } catch (Exception e) {
            log.error("redis zReverseRange error:" + e);
            return Collections.emptySet();
        }
    }

    /**
     * zRangeByScore命令 按索引返回一组元素集合 排名是以 0 开始
     *
     * @param key   键
     * @param start 开始索引
     * @param end   结束索引
     * @return 一组元素集合
     */
    public static <K, V> Set<V> zRangeByScore(K key, long start, long end) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().rangeByScore(key, start, end);
        } catch (Exception e) {
            log.error("redis zReverseRange error:" + e);
            return Collections.emptySet();
        }
    }

    /**
     * reverseRangeWithScores命令 按索引返回制定分数之间的一组元素集合 排名是以最大值开始
     *
     * @param key        键
     * @param start      开始索引
     * @param limitScore 结束索引
     * @return 一组元素集合
     */
    public static <K, V> Set<V> reverseRangeByScore(K key, double startScore, double limitScore) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().reverseRangeByScore(key, startScore, limitScore);
        } catch (Exception e) {
            log.error("redis reverseRangeByScore error:" + e.toString());
            return Collections.emptySet();
        }
    }

    /**
     * 根据 score 值查询集合元素, 从大到小排序
     *
     * @param key 有序集合
     * @param min 分数最小值
     * @param max 分数最大值
     * @return 分数在 min 与 max 之间的元素的集合, 按分数倒序
     */
    public static Set<Object> zReverseRangeByScore(String key, double min, double max) {
        return redisTemplate().opsForZSet().reverseRangeByScore(key, min, max);
    }

    /**
     * 获取集合的元素, 从大到小排序, 并返回 score 值
     *
     * @param key   有序集合
     * @param start 开始位置
     * @param end   结束位置
     * @return 指定区间的元素及其分数的元组的集合
     */
    public static Set<ZSetOperations.TypedTuple<Object>> zReverseRangeWithScores(String key, long start, long end) {
        return redisTemplate().opsForZSet().reverseRangeWithScores(key, start, end);
    }

    /**
     * 根据 score 值查询集合元素, 从大到小排序
     *
     * @param key 有序集合
     * @param min 分数最小值
     * @param max 分数最大值
     * @return 分数在 min 与 max 之间的元素与分数的元组的集合, 按分数倒序
     */
    public static Set<ZSetOperations.TypedTuple<Object>> zReverseRangeByScoreWithScores(String key, double min, double max) {
        return redisTemplate().opsForZSet().reverseRangeByScoreWithScores(key, min, max);
    }

    public static void setValueSerializer() {
        redisTemplate().setValueSerializer(RedisSerializer.java());
    }

    /**
     * 获取 ZSET 中分数最小的元素及其分数
     *
     * @param key ZSET 的 key
     * @return 分数最小的元素及其分数（如果不存在元素，则返回 null）
     */
    public static Double getMinElementWithScore(String key) {
        // 获取分数最小的元素（从 0 开始，获取 1 个元素）
        Set<ZSetOperations.TypedTuple<Object>> tuples = redisTemplate().opsForZSet()
                .reverseRangeByScoreWithScores(key, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, 0, 1);

        if (CollUtil.isEmpty(tuples)) {
            return null;
        }
        // 如果集合不为空，返回第一个元素（即分数最小的元素）
        return tuples.iterator().next().getScore();
    }

    /**
     * 批量添加
     *
     * @param key
     * @return
     */
    public static void zsetBatchAdd(String key, Set<ZSetOperations.TypedTuple<Object>> typedTupleSet) {
        redisTemplate().opsForZSet().add(key, typedTupleSet);
    }

    /**
     * 批量删除
     *
     * @param key
     * @param values
     */
    public static void zsetRemove(String key, Object... values) {
        redisTemplate().opsForZSet().remove(key, values);
    }

    /**
     * 获得zset中排序最小的数据
     *
     * @param key
     */
    public static void zsetPopMin(String key) {
        redisTemplate().opsForZSet().popMin(key);
    }

    /**
     * 获得zset中所有数据
     *
     * @param key
     * @return
     */
    public static <K, V> Set<V> getAllZSetMembers(K key) {
        try {
            RedisTemplate<K, V> redisTemplate = redisTemplate();
            return redisTemplate.opsForZSet().range(key, 0, -1);
        } catch (Exception e) {
            log.error("redis getAllZSetMembers error:" + e.toString());
            return Collections.emptySet();
        }
    }

    /**
     * Zset现有元素的分数增加一个值
     *
     * @param key
     * @return
     */
    public static Double incrementScoreInZSet(String key, String member, double delta) {
        return redisTemplate().opsForZSet().incrementScore(key, member, delta);
    }

    /**
     * Zset中是否存在key
     *
     * @param key
     * @return
     */
    public static boolean isMemberOfZSet(String key, String value) {
        return redisTemplate().hasKey(key) && redisTemplate().opsForZSet().score(key, value) != null;
    }

    /**
     * 获得zset中排序最大的数据
     *
     * @param key
     */
    public static void zsetPopMax(String key) {
        redisTemplate().opsForZSet().popMax(key);
    }

    /**
     * 获得zset中排序最大的数据
     *
     * @param key
     */
    public static void zsetPopMax(String key, long count) {
        redisTemplate().opsForZSet().popMax(key, count);
    }

    /**
     * 获得zset中排序最小的数据
     *
     * @param key
     */
    public static void zsetPopMin(String key, long count) {
        redisTemplate().opsForZSet().popMin(key, count);
    }

    /**
     * todo 待测试
     * 获取不存在的key
     *
     * @param keys
     * @return 不存在key的集合
     */
    public static List<String> getNotExistsKeys(List<String> keys) {
        RedisSerializer<String> keySer = (RedisSerializer<String>) redisTemplate().getKeySerializer();

        List<Object> raw = redisTemplate().executePipelined((RedisCallback<Object>) conn -> {
            for (String key : keys) {
                byte[] serializeKey = keySer.serialize(key);
                conn.keyCommands().exists(serializeKey);
            }
            return null;
        });

        List<String> notExistKeys = new ArrayList<>();

        for (int i = 0; i < keys.size(); i++) {
            Object v = raw.get(i);
            boolean exists = (v instanceof Boolean) ? (Boolean) v
                    : (v instanceof Number && ((Number) v).intValue() == 1);
            if (!exists) {
                notExistKeys.add(keys.get(i));
            }
        }
        return notExistKeys;
    }

    /**
     * 修改key名称
     *
     * @param oldKey 旧Key值
     * @param newKey 新Key值
     */
    public void renameKey(String oldKey, String newKey) {
        try {
            redisTemplate().rename(oldKey, newKey);
        } catch (Exception ex) {
            log.error(ex.toString());
        }
    }

    /**
     * 根据key前缀批量删除
     *
     * @param keyPrefix 键前缀字符串
     * @return 结果
     */
    public boolean delByPrefix(String keyPrefix) {
        if (keyPrefix != null) {
            Set<Object> keys = redisTemplate().keys(Pattern.matches("\\*$", keyPrefix) ? keyPrefix : keyPrefix + "*");
            redisTemplate().delete(keys);
            return true;
        }
        return false;
    }


    public enum LikeType {
        AFTER, BEFORE, ALL, ONLINE_DEFINED
    }
}
