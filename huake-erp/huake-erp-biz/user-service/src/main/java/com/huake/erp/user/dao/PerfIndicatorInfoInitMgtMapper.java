package com.huake.erp.user.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.perf.PerfIndicatorInfoManagement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指标权重服务
 *
 * @author heyangyang
 * @since 2024-12-09
 */
@Mapper
public interface PerfIndicatorInfoInitMgtMapper extends JhBaseMapper<PerfIndicatorInfoManagement> {
}
