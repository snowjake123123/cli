package com.huake.erp.user.service;

import com.huake.erp.model.system.vo.req.SysPrintTemplateDeleteVo;

import java.util.List;

public interface IPrintTemplateCheckService {


    /**
     * 根据模板id检查是否被引用
     * @param deleteVoList 需要检查的模板id和billId集合
     * @return 是否可以被操作
     */
    Boolean checkTemplateByIds(List<SysPrintTemplateDeleteVo> deleteVoList);
}
