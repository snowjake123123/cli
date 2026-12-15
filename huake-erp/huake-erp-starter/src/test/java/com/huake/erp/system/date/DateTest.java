package com.huake.erp.system.date;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * @author xiaokang
 * @since 2025-12-29
 */
public class DateTest {


    public static void main(String[] args) {
        String sectionValue = "YYMMdd";
        System.out.println(LocalDate.now().format(DateTimeFormatter.ofPattern(sectionValue)));
        sectionValue = "yyMMdd";
        System.out.println(LocalDate.now().format(DateTimeFormatter.ofPattern(sectionValue)));
    }

}
