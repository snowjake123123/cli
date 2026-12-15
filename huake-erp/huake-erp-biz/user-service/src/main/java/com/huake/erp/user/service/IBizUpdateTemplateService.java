package com.huake.erp.user.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;

/**
 * @author alan
 * @since 2024-05-16
 */
public interface IBizUpdateTemplateService {

    /**
     * 统一修改打印模板信息接口
     * @param billUpdateTemplateVo 修改单据打印模板vo
     */
    BaseResult<?> updateBillTemplate(BillUpdateTemplateVo billUpdateTemplateVo);
}
