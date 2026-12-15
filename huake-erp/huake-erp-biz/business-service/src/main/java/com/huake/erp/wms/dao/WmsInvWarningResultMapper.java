package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInvWarningResult;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningStatisticalDetailsVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 库存预警当前结果持久化映射
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Mapper
public interface WmsInvWarningResultMapper extends BaseMapper<WmsInvWarningResult> {

    /**
     * 批量新增或更新规则产品当前结果
     *
     * @param results 当前结果集合
     * @return 影响行数
     */
    int upsertBatch(@Param("results") List<WmsInvWarningResult> results);

    /**
     * 物理删除已移出规则的产品结果
     *
     * @param ruleId 规则id
     * @param orgId 组织id
     * @param pdIds 当前产品id集合
     * @return 影响行数
     */
    int deleteRemovedProducts(@Param("ruleId") Long ruleId, @Param("orgId") Long orgId,
            @Param("pdIds") List<Long> pdIds);

    /**
     * 物理删除规则当前结果
     *
     * @param ruleIds 规则id集合
     * @param orgId 组织id
     * @return 影响行数
     */
    int deleteByRuleIds(@Param("ruleIds") List<Long> ruleIds, @Param("orgId") Long orgId);

    /**
     * 将禁用规则结果置为未命中
     *
     * @param ruleIds 规则id集合
     * @param orgId 组织id
     * @return 影响行数
     */
    int clearTriggerByRuleIds(@Param("ruleIds") List<Long> ruleIds, @Param("orgId") Long orgId);

    /**
     * 分页查询库存预警命中明细（结果表主表数据库分页）
     *
     * @param page 分页对象
     * @param req  查询条件
     * @return 库存预警命中明细分页
     */
    Page<WmsInvWarningStatisticalDetailsVo> selectWarningList(Page<?> page,
            @Param("req") WmsInvWarningStatisticalReq req);

    /**
     * 查询差异最大的前 20 条命中明细
     *
     * @param req 查询条件
     * @return 命中明细列表
     */
    List<WmsInvWarningStatisticalDetailsVo> selectWarningBarChart(@Param("req") WmsInvWarningStatisticalReq req);

    /**
     * 按六种预警级别类型统计命中数量
     *
     * @param req 查询条件
     * @return warningLevelType -> {warningLevelType, warningCount}
     */
    @MapKey("warningLevelType")
    Map<Integer, Map<String, Object>> selectWarningStats(@Param("req") WmsInvWarningStatisticalReq req);

    /**
     * 查询单规则命中明细（规则图表）
     *
     * @param ruleId 规则id
     * @param orgId  组织id
     * @return 命中明细列表
     */
    List<WmsInvWarningStatisticalDetailsVo> selectRuleWarningList(@Param("ruleId") Long ruleId,
            @Param("orgId") Long orgId);
}
