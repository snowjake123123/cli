package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRule;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRulePageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRulePageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行政考勤加班规则 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttOvertimeRuleMapper extends BaseMapper<HrAttOvertimeRule> {

    /**
     * 分页查询加班规则列表（默认规则置顶）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttOvertimeRulePageRespVo> selectRulePage(Page<HrAttOvertimeRulePageRespVo> page,
                                                     @Param("reqVo") HrAttOvertimeRulePageReqVo reqVo);

    /**
     * 按组织+名称统计，用于名称唯一性校验（只校验当前生效版本行）。
     *
     * @param orgId    组织ID
     * @param ruleName 规则名称
     * @param excludeId 排除的主键ID（修改时使用，可为null）
     * @return 命中数量
     */
    int countByName(@Param("orgId") Long orgId,
                    @Param("ruleName") String ruleName,
                    @Param("excludeId") Long excludeId);

    /**
     * 统计当前生效的全公司默认规则数量（默认规则唯一）。
     *
     * @param orgId     组织ID
     * @param excludeId 排除的主键ID（修改时使用，可为null）
     * @return 命中数量
     */
    int countDefault(@Param("orgId") Long orgId, @Param("excludeId") Long excludeId);
}
