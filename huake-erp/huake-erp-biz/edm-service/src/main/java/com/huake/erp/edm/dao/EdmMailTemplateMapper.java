package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.edm.vo.EdmMailTemplateRespVo;
import com.huake.erp.model.edm.entity.EdmMailTemplate;
import com.huake.erp.model.edm.vo.EdmMailTemplateSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销模板信息表(EdmMailTemplate)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface EdmMailTemplateMapper extends JhBaseMapper<EdmMailTemplate> {


    /**
     * 查询邮件营销模板列表
     *
     * @param keywordVo 筛选条件
     * @return 查询结果
     */
    List<EdmMailTemplate> getTemplateList(@Param("condition") EdmMailTemplateSearchVo keywordVo);

    /**
     * 分页查询邮件营销模板列表
     *
     * @param page   分页对象
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    Page<EdmMailTemplateRespVo> getTemplatePage(Page<EdmMailTemplateRespVo> page, @Param("condition") EdmMailTemplateSearchVo pageVO);

    /**
     * 校验是否可删除
     *
     * @param templateType 模板类型
     * @param idList       模板ids
     * @return 不能删除的模板
     */
    List<EdmMailTemplate> checkCanDelete(@Param("templateType") Integer templateType, @Param("idList") List<Long> idList);

    @InterceptorIgnore(tenantLine = "true")
    List<EdmMailTemplate> queryBuildInTemplate();

}

