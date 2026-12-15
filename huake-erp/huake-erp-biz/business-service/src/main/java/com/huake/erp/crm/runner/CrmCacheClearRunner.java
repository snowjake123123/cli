package com.huake.erp.crm.runner;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.RedisKeyCrmCacheUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * @author xiaokang
 * @since 2024-01-30
 */
@Slf4j
@Component
public class CrmCacheClearRunner implements CommandLineRunner {
    @Override
    public void run(String... args) {
        String removeKey = RedisKeyCrmCacheUtil.getAll();
        RedisUtil.delByPattern(removeKey, RedisUtil.LikeType.AFTER);
    }


}
