package com.huake.erp.system;

import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.RedisTemplate;

//@Component
public class RedisRunnerTest implements CommandLineRunner {

    //    @Resource
    private RedisTemplate<String, Object> stringRedisTemplate;

    //    @Resource
    private BatchRunRedisUtil batchRunRedisUtil;

    @Override
    public void run(String... args) throws Exception {
        //for循环批量添加
//        long startTime = System.currentTimeMillis();
//        for (int i = 0; i < 10000; i++) {
//            stringRedisTemplate.opsForValue().set("aaa:" + i, "a", 60);
//        }
//        long endTime = System.currentTimeMillis();
//        System.out.println("普通set消耗" + (endTime - startTime) + "毫秒");
//        //利用pipeline批量操作
//        long startTime2 = System.currentTimeMillis();
//        Map map = new HashMap<>(10000);
//        for (int i = 0; i < 10000; i++) {
//            map.put("bbb:" + i, "b");
//        }
//        batchRunRedisUtil.batchSetOrExpire(map, 60l);
//        long endTime2 = System.currentTimeMillis();
//        System.out.println("管道set消耗" + (endTime2 - startTime2) + "毫秒");
//        //multiSet()批量操作
//        long startTime3 = System.currentTimeMillis();
//        Map map2 = new HashMap<>(10000);
//        for (int i = 0; i < 10000; i++) {
//            map2.put("ccc:" + i, "b");
//        }
//        batchRunRedisUtil.batchSet(map2);
//        long endTime3 = System.currentTimeMillis();
//        System.out.println("批量set消耗" + (endTime3 - startTime3) + "毫秒");
    }

}
