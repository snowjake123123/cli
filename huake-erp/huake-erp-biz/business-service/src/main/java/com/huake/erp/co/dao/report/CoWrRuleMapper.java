package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.vo.req.report.CoWrRulePageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRulePageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-规则主表 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRuleMapper extends BaseMapper<CoWrRule> {

    /**
     * 规则列表分页查询
     *
     * @param page   分页参数
     * @param reqVo  查询参数
     * @return 规则分页结果
     */
    @DataScope(tableAlias = "r", tableColumn = "create_by")
    Page<CoWrRulePageRespVo> page(Page<CoWrRulePageRespVo> page, @Param("reqVo") CoWrRulePageReqVo reqVo);

    /**
     * 规则列表动态漏斗查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    @DataScope(tableAlias = "r", tableColumn = "create_by")
    Page<CoWrFunnelItemVo> funnel(Page<CoWrFunnelItemVo> page, @Param("reqVo") CoWrRulePageReqVo reqVo);

    /**
     * 查询启用状态的规则候选集
     *
     * @param orgId      组织ID
     * @param reportType 报告类型
     * @return 启用规则集合
     */
    List<CoWrRule> selectEnabledRule(@Param("orgId") Long orgId, @Param("reportType") Integer reportType);

    /**
     * 统计同报告类型下的规则名称数量（排除指定规则）
     *
     * @param orgId           组织ID
     * @param reportType      报告类型
     * @param ruleName        规则名称
     * @param excludeRuleId   排除的规则ID
     * @return 数量
     */
    Long countByRuleName(@Param("orgId") Long orgId, @Param("reportType") Integer reportType,
                         @Param("ruleName") String ruleName, @Param("excludeRuleId") Long excludeRuleId);

    /**
     * 物理清理同唯一键的历史已删除规则
     * <p>逻辑删除会把 delete_flag 置为 1，若历史已存在同名已删除规则，会撞唯一索引 uk_ten_org_type_name，
     * 故删除前先清理同名已删除记录。</p>
     *
     * @param tenantId   租户ID
     * @param orgId      组织ID
     * @param reportType 报告类型
     * @param ruleName   规则名称
     * @return 影响行数
     */
    int physicalDeleteDeletedDuplicates(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                        @Param("reportType") Integer reportType, @Param("ruleName") String ruleName);
}
