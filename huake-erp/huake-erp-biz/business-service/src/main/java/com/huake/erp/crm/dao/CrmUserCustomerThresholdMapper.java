package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 用户库容(CrmUserCustomerThreshold)表数据库访问层
 *
 * @author kimi
 * @since 2023-10-27
 */
@Mapper
public interface CrmUserCustomerThresholdMapper extends BaseMapper<CrmUserCustomerThreshold> {
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmUserCustomerThreshold> selectThresholdList(@Param("selVo") CrmThresholdSelVo selVo,
                                                       Page<CrmUserCustomerThreshold> page);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmUserCustomerThreshold> selectThresholdList(@Param("selVo") CrmThresholdSelVo selVo);

    int insertAll(@Param("thresholds") Collection<CrmUserCustomerThreshold> thresholds);
}

