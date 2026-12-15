package com.huake.erp.user.service;

import com.huake.erp.model.base.model.PrintModel;

/**
 * 打印服务-公共数据源
 *
 * @author wangkai
 * @since 2023-08-07
 */
public interface ICommonPrintService {

    /**
     * 查询通用数据
     *
     * @param model 参数
     * @return 数据
     */
    Object getPrintData(PrintModel model);
}
