package com.huake.base.user;


import com.google.common.collect.Lists;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author xiaokang
 * @since 2023-04-01
 */
public class StreamForeachPeekTest {

    private final ArrayList<Integer> list = Lists.newArrayList(1, 2, 3, 4, 5, null);

    @Test
    public void forEachTest() {
        list.forEach(System.out::println);
        System.out.println("forEachTest 执行完毕");
    }


    @Test
    public void peekTest() {
        list.stream().peek(System.out::println);
        System.out.println("peekTest 执行完毕");
    }


    @Test
    public void peekTest2() {
        list.stream().peek(System.out::println).count();
        System.out.println("peekTest2 执行完毕");
    }

    /**
     * @return void
     * @Description: peek 方法应用
     * <br> 观察 filter , map 方法处理后的最终结果
     * @version v1.0
     * @author wu
     * @date 2022/8/13 23:13
     */
    @Test
    public void peekTest3() {
        List<Integer> collect = list.stream().filter(Objects::nonNull)
                .peek(System.out::println)
                .toList();
        System.out.println(collect);
        System.out.println("peekTest3 执行完毕");
    }


}
