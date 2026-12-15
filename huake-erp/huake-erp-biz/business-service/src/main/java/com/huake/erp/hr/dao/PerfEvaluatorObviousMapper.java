package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 绩效评估人分数表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfEvaluatorObviousMapper extends JhBaseMapper<PerfEvaluatorObvious> {


    /**
     * 批量新增
     *
     * @param perfEvaluatorObviousList 绩效评估人分数
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("perfEvaluatorObviousList") List<PerfEvaluatorObvious> perfEvaluatorObviousList);
}
