package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrParamOrgSetting;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Mapper
public interface HrParamSettingMapper extends BaseMapper<HrParamOrgSetting> {
    List<HrParamSettingRespVo> getSettingsRespVoByModuleId(@Param("moduleIds") List<Integer> moduleIds,
                                                           @Param("orgId") Long orgId);
}
