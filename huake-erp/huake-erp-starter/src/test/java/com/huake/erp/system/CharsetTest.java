package com.huake.erp.system;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class CharsetTest {

    public static void main(String[] args) {
//        SortedMap<String, Charset> charsetsMap = Charset.availableCharsets();
//        System.out.println("Supported charsets:");
//        for (String name : charsetsMap.keySet()) {
//            System.out.println(name);
//        }

        DateTime startTime = DateUtil.beginOfDay(DateUtil.offsetWeek(new Date(), -1));

        System.out.println(DateUtil.offsetMonth(startTime, -120));
        System.out.println(DateUtil.offsetWeek(startTime, -1));
        System.out.println(DateUtil.offsetWeek(startTime, -1));


        String account = "jenkins@ideerso.com";
        Map<String, String> map = new HashMap<>();
        map.put(account, "123456");
        System.out.println(map.get("jenkins@ideerso.com"));
    }

}
