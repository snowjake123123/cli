package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.vo.req.HrTalkRulePageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkRulePageRespVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.Date;
import java.util.List;

/**
 * 面谈自动生成规则 Mapper
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Mapper
public interface HrTalkRuleMapper extends BaseMapper<HrTalkRule> {

    /**
     * 分页查询面谈规则（启用在前，再按更新时间倒序）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 规则分页数据
     */
    Page<HrTalkRulePageRespVo> page(Page<HrTalkRulePageRespVo> page, @Param("reqVo") HrTalkRulePageReqVo reqVo);

    /**
     * 按任务生成偏移日、时刻、创建时间升序查询启用规则，同时间按主键升序稳定排序。
     *
     * @param tenantId 租户id；跑批传空
     * @return 按匹配优先级排序的启用规则集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkRule> listEnabledForGeneration(@Param("tenantId") Long tenantId);

    /**
     * 仅回写规则最近生成时间，避免自动处理污染人工修改记录。
     *
     * @param ruleIds 规则主键集合，不能为空
     * @param lastGenerateTime 最近生成时间
     * @return 更新行数
     */
    int updateLastGenerateTime(@Param("ruleIds") List<Long> ruleIds,
                               @Param("lastGenerateTime") Date lastGenerateTime);
}
