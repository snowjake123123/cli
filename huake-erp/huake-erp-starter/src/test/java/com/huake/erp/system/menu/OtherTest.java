package com.huake.erp.system.menu;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.user.vo.req.SysMenuUpsertVo;
import org.junit.Test;

import java.lang.reflect.Method;

public class OtherTest {
    String bracket = "( )";

    @Test
    public void generateGetSet() {
        Class<SysMenuUpsertVo> cls = SysMenuUpsertVo.class;
        Method[] methods = cls.getDeclaredMethods();
        for (var method : methods) {
            String methodName = method.getName();
            if (StrUtil.startWith(methodName, "set")) {

                System.out.println("menu." + methodName + bracket + ";");
            }

        }
    }
}
