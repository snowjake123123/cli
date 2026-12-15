package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.entity.CoWorkTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 工作时间设置
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface CoWorkTimeMapper extends JhBaseMapper<CoWorkTime> {
    void updateByCondition(@Param("coWorkTime") CoWorkTime coWorkTime);

    @InterceptorIgnore(tenantLine = "true")
    CoWorkTime getWorkTimeByOrgId(@Param("tenatId") Long tenatId, @Param("orgId") Long orgId);
}

