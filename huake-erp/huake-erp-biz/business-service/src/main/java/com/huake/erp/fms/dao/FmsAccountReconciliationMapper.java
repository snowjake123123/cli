package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.FmsAccountReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsAccountReconciliationPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 往来对账持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-29
 */
@Mapper
public interface FmsAccountReconciliationMapper {

    /**
     * 列表查询
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 往来对账列表
     */
    Page<FmsAccountReconciliationPageVo> listAccountReconciliation(Page<FmsAccountReconciliationPageVo> page,
                                                                   @Param("reqVo") FmsAccountReconciliationReqVo reqVo);
}
