package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoTaskStateLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务状态修改日志表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoTaskStateLogMapper extends BaseMapper<CoTaskStateLog> {


    void deleteByTaskIds(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);
}
