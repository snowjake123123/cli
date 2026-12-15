package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsReVariable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsReVariableMapper extends BaseMapper<PcsReVariable> {

    /**
     * 根据单据id查询流程变量
     *
     * @param billId
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PcsReVariable> selectListByBillId(@Param("billId") Long billId);
}

