package com.huake.erp.system.java;


import com.google.common.collect.Lists;

import java.util.ArrayList;
import java.util.List;

/**
 * 值传递和引用传递托尔斯泰
 *
 * @author xiaokang
 * @since 2024-12-10
 */
public class ReferenceTest {

    public static void changeValue(int x) {
        x = 10;
    }

    public static void main(String[] args) {
        int a = 5;
        changeValue(a);
        System.out.println(a); // 输出 5, 方法内部对x的改变不影响a

        List<Integer> list = Lists.newArrayList(a);
        changeObject(list);
        System.out.println(list); // 输出可能是10或5，取决于changeObject方法的具体实现
    }


    public static void changeObject(List<Integer> list) {
        list = new ArrayList<>();
        list.add(10);
    }


}
