package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrTemplateScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-模板适用范围明细 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrTemplateScopeMapper extends BaseMapper<CoWrTemplateScope> {

    /**
     * 按模板ID集合查询适用范围明细
     *
     * @param templateIds 模板ID集合
     * @return 适用范围明细
     */
    List<CoWrTemplateScope> selectByTemplateIds(@Param("templateIds") List<Long> templateIds);

    /**
     * 按模板ID查询适用范围明细
     *
     * @param templateId 模板ID
     * @return 适用范围明细
     */
    List<CoWrTemplateScope> selectByTemplateId(@Param("templateId") Long templateId);

    /**
     * 按模板ID逻辑删除适用范围明细
     *
     * @param templateId 模板ID
     * @return 影响行数
     */
    int deleteByTemplateId(@Param("templateId") Long templateId);
}
