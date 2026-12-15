package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考核规则快照表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfExaminationRuleSnapshotMapper extends BaseMapper<PerfExaminationRuleSnapshot> {

    /**
     * 根据规则数据获取快照
     *
     * @param ruleData 绩效设置快照
     * @return 快照列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfExaminationRuleSnapshot> getRuleData(@Param("ruleData") String ruleData);


    /**
     * 批量查询快照信息
     *
     * @param snapshotIdList 快照ids
     * @return 快照列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfExaminationRuleSnapshot> getSnapshotByIds(@Param("snapshotIdList") List<Long> snapshotIdList);
}
