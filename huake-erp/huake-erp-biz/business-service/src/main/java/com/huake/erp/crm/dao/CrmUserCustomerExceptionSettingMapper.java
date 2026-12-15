package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmUserCustomerExceptionSetting;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.resp.CrmUserCustomerExceptionSettingVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-06-26
 */
@Mapper
public interface CrmUserCustomerExceptionSettingMapper extends BaseMapper<CrmUserCustomerExceptionSetting> {

    @InterceptorIgnore(tenantLine = "true")
    List<CrmUserCustomerExceptionSettingVo> selectExceptionSettingList(@Param("selVo") CrmThresholdSelVo thresholdSelVo);


    @InterceptorIgnore(tenantLine = "true")
    List<CrmUserCustomerExceptionSetting> getOrgList(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);
}
