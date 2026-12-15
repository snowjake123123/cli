package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysCodeRuleHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 流水号历史记录表(SysCodeRuleHistory)表数据库访问层
 *
 * @author xiaokang
 * @since 2025-06-11
 */
@Mapper
public interface SysCodeRuleHistoryMapper extends JhBaseMapper<SysCodeRuleHistory> {

    @InterceptorIgnore(tenantLine = "true")
    SysCodeRuleHistory queryByUniqueSegmentKey(@Param("uniqueSegmentKey") String uniqueSegmentKey, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleHistory> queryByUniqueSegmentKeys(@Param("keySet") Set<String> uniqueSegmentKey, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    int updateCodeHistoryById(@Param("record") SysCodeRuleHistory codeRuleHistory);

    @InterceptorIgnore(tenantLine = "true")
    int insertCodeHistory(@Param("record") SysCodeRuleHistory codeRuleHistory);

    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleHistory> getAllHistory();

    @InterceptorIgnore(tenantLine = "true")
    void setUniqueSegmentKey(@Param("records") List<SysCodeRuleHistory> codeRuleSegments);

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchByRecordId(@Param("records") List<SysCodeRuleHistory> allHistory);


}
