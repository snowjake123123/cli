package com.huake.erp.system.menu;

import cn.hutool.core.text.CharSequenceUtil;
import org.junit.Test;

public class StrTest {


    @Test
    public void isEmpty() {
        String str = " ";
        System.out.println(CharSequenceUtil.isEmpty(str));
        System.out.println(CharSequenceUtil.isBlank(str));
    }

}
