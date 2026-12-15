package com.huake.erp.business.service;

import com.huake.erp.business.util.PrintTemplateContext;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * @author wangkai
 * @since 2023-08-08
 */
@Service
public class BizPrintTemplateService {
    @Resource
    private PrintTemplateContext printTemplateContext;

    /**
     * 查询打印数据
     *
     * @param billCode 单据代码
     * @param dataCode 数据源代码
     * @return 打印数据
     */
    public Map<String, Object> getData(String billCode, String dataCode) {
//        printTemplateContext.getData(billCode);
        return new HashMap<>();
    }
}
