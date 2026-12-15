package com.huake.erp.system;

import jodd.util.ThreadUtil;

import java.util.concurrent.atomic.AtomicInteger;

public class LockTest {

    public static void main(String[] args) {
        AtomicInteger flag = new AtomicInteger(0);
        new Thread(() -> {
            try {
                flag.getAndIncrement();
                ThreadUtil.sleep(3000);
            } finally {
                flag.getAndDecrement();
            }
        }).start();
        ThreadUtil.sleep(2000);
        System.out.println(flag.get());
    }
}
