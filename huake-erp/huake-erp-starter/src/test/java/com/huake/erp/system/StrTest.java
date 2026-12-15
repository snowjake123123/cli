package com.huake.erp.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;

import java.math.BigDecimal;
import java.util.Date;

public class StrTest {


    public static void main(String[] args) {
        BigDecimal a = new BigDecimal("91.6500");
        BigDecimal b1 = new BigDecimal("91.6480");
        BigDecimal b2 = new BigDecimal("91.6549");


        BigDecimal abs = a.subtract(b2).abs();
        System.out.println(abs);
        BigDecimal bigDecimal = new BigDecimal("0.005");
        System.out.println(abs.compareTo(bigDecimal) <= 0);


        System.out.println(DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MINUTE_PATTERN));

    }
}
