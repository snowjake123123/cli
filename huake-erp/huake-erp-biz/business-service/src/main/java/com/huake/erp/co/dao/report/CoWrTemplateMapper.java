package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.report.CoWrTemplate;
import com.huake.erp.co.vo.req.report.CoWrTemplatePageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplatePageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-报告模板 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrTemplateMapper extends BaseMapper<CoWrTemplate> {

    /**
     * 模板列表分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 模板分页结果
     */
    @DataScope(tableAlias = "t", tableColumn = "create_by")
    Page<CoWrTemplatePageRespVo> page(Page<CoWrTemplatePageRespVo> page, @Param("reqVo") CoWrTemplatePageReqVo reqVo);

    /**
     * 模板列表动态漏斗查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    @DataScope(tableAlias = "t", tableColumn = "create_by")
    Page<CoWrFunnelItemVo> funnel(Page<CoWrFunnelItemVo> page, @Param("reqVo") CoWrTemplatePageReqVo reqVo);

    /**
     * 查询启用状态的模板
     *
     * @param orgId      组织ID
     * @param reportType 报告类型
     * @return 启用模板集合
     */
    List<CoWrTemplate> selectEnabledTemplate(@Param("orgId") Long orgId, @Param("reportType") Integer reportType);

    /**
     * 统计同报告类型下的模板名称数量（排除指定模板）
     *
     * @param orgId               组织ID
     * @param reportType          报告类型
     * @param templateName        模板名称
     * @param excludeTemplateId   排除的模板ID
     * @return 数量
     */
    Long countByTemplateName(@Param("orgId") Long orgId, @Param("reportType") Integer reportType,
                             @Param("templateName") String templateName, @Param("excludeTemplateId") Long excludeTemplateId);
}
