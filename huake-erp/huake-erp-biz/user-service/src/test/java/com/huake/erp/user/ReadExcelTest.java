//package com.huake.erp.user;
//
//import cn.hutool.json.JSONUtil;
//import com.alibaba.excel.EasyExcel;
//import com.alibaba.excel.read.listener.PageReadListener;
//import com.huake.erp.user.vo.resp.SysUserVo;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.Test;
//
//@Slf4j
//public class ReadExcelTest {
//
//
//    @Test
//    public void readTest() {
//        String fileName = "D:\\user.xlsx";
//        // 这里默认每次会读取100条数据 然后返回过来 直接调用使用数据就行
//        // 具体需要返回多少行可以在`PageReadListener`的构造函数设置
//        EasyExcel.read(fileName, SysUserVo.class, new PageReadListener<SysUserVo>(dataList -> {
//            for (SysUserVo demoData : dataList) {
//                log.info("读取到一条数据{}", JSONUtil.toJsonStr(demoData));
//            }
//        })).sheet().doRead();
//    }
//
//
//}
