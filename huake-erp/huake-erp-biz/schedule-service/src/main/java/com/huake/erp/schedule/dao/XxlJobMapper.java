package com.huake.erp.schedule.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.job.entity.XxlJobInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * xxl-job info
 *
 * @author lwk
 * @date 2024/10/10
 */
@Mapper
public interface XxlJobMapper extends BaseMapper<XxlJobInfo> {
    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("xxlJobInfos") List<XxlJobInfo> xxlJobInfos);

    @InterceptorIgnore(tenantLine = "true")
    int batchDeleteByDate(@Param("jobGroupId") Integer jobGroupId);
}
