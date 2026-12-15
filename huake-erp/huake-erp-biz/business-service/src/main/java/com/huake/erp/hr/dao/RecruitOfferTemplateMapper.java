package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.recruit.RecruitOfferTemplate;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferTemplateSearchVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferTemplateRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * offer模板信息表(RecruitOfferTemplate)表数据库访问层
 * @author rex
 * @since 2025-02-27
 */
@Mapper
public interface RecruitOfferTemplateMapper extends JhBaseMapper<RecruitOfferTemplate> {


    /**
     * 查询offer模板列表
     *
     * @param keywordVo 筛选条件
     * @return 查询结果
     */
    List<RecruitOfferTemplate> getTemplateList(@Param("condition") RecruitOfferTemplateSearchVo keywordVo);

    /**
     * 分页查offer模板列表
     *
     * @param page   分页对象
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    @DataScope(tableAlias = {"emt"}, tableColumn = {"create_by"})
    Page<RecruitOfferTemplateRespVo> getTemplatePage(Page<RecruitOfferTemplateRespVo> page, @Param("condition") RecruitOfferTemplateSearchVo pageVO);

    /**
     * 校验是否可删除
     *
     * @param templateType 模板类型
     * @param idList       模板ids
     * @return 不能删除的模板
     */
    List<RecruitOfferTemplate> checkCanDelete(@Param("templateType") Integer templateType, @Param("idList") List<Long> idList);

}

