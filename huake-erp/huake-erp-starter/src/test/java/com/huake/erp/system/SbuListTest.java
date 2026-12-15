package com.huake.erp.system;

import org.junit.Test;

import java.util.List;

/**
 * @author heyangyang
 * @since 2024-04-03
 */
public class SbuListTest {

    @Test
    public void test() {

        List<String> list = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14");

        System.out.println(list.subList(0, 2));
        System.out.println(list.subList(1, 3));

    }

}
