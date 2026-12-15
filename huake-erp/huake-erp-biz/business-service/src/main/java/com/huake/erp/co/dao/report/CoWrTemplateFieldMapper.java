package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrTemplateField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-模板字段定义 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrTemplateFieldMapper extends BaseMapper<CoWrTemplateField> {

    /**
     * 按模板ID与版本查询字段定义
     *
     * @param templateId 模板ID
     * @param version    模板版本
     * @return 字段定义集合
     */
    List<CoWrTemplateField> selectByTemplateId(@Param("templateId") Long templateId, @Param("version") Integer version);

    /**
     * 按模板ID查询最新版本字段定义
     *
     * @param templateId 模板ID
     * @return 字段定义集合
     */
    List<CoWrTemplateField> selectLatestByTemplateId(@Param("templateId") Long templateId);

    /**
     * 按模板ID逻辑删除字段定义
     *
     * @param templateId 模板ID
     * @return 影响行数
     */
    int deleteByTemplateId(@Param("templateId") Long templateId);
}
