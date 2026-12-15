package com.huake.erp.system.java;

import java.math.BigDecimal;

public class BigDecimalTest {

    public static void main(String[] args) {
        BigDecimal a = new BigDecimal("0.01");
        BigDecimal b = new BigDecimal("0.02");
        System.out.println(a.compareTo(b));
        System.out.println(b.compareTo(a));

        System.out.println(a.compareTo(b));
        System.out.println(b.compareTo(a));
        System.out.println(a.compareTo(b) > 0);
    }

}
