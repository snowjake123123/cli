package com.huake.erp.system.menu;

import com.huake.erp.common.redis.util.RedissonUtil;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
@ActiveProfiles(value = "dev")
public class RedissonTest {

    @Test
    public void getLock() {
        RedissonUtil.lock("test_lock", 10);
        System.out.println(RedissonUtil.tryLock("test_lock", 3, 10));
        System.out.println(RedissonUtil.tryLock("test_lock", 3, 10));
        RedissonUtil.unlock("test_lock");
    }

}
