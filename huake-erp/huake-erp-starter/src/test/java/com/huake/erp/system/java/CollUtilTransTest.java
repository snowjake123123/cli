package com.huake.erp.system.java;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.user.entity.SysUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 测试 CollUtil.trans
 *
 * @author xiaokang
 * @since 2025-05-16
 */
public class CollUtilTransTest {

    public static void main(String[] args) {

        List<SysUser> list = Lists.newArrayList();
        SysUser user = new SysUser();
        user.setRealName("张三");
        list.add(user);

        Collection<SysUser> test2 = CollUtil.trans(list, c -> {
            c.setUserId(IdWorker.getId());
            System.out.println("test2---");
            return c;
        });
        System.out.println("test2");
        System.out.println(test2);
        System.out.println(test2);

        Collection<SysUser> test3 = CollUtil.trans(list, c -> {
            c.setUserId(IdWorker.getId());
            System.out.println("test3---");
            return c;
        }).stream().toList();
        System.out.println("test3");
        System.out.println(test3);
        System.out.println(test3);

    }


}
