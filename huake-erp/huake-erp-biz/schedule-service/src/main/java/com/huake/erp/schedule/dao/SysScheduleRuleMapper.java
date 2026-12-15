package com.huake.erp.schedule.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.schedule.vo.ScheduleJobVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 周期规则表 Mapper 接口
 *
 * @author lwk
 * @date 2024/10/07
 */
@Mapper
public interface SysScheduleRuleMapper extends BaseMapper<SysScheduleRule> {

    @InterceptorIgnore(tenantLine = "true")
    List<SysScheduleRule> selectValidScheduleRule();

    Integer deleteBatchObjectIds(@Param("objectIds") List<Long> objectIds,
                                 @Param("objType") Integer objType,
                                 @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateLastJobId(@Param("scheduleJobVos") List<ScheduleJobVo> scheduleJobVos);

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchValid(@Param("list") List<SysScheduleRule> list);
}




