package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.vo.req.SysPrintTemplateReqVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplatePageRespVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 打印模板表(SysPrintTemplate)表数据库访问层
 *
 * @author sunxk
 * @since 2023-07-24
 */
@Mapper
public interface SysPrintTemplateMapper extends BaseMapper<SysPrintTemplate> {

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    SysPrintTemplate queryById(@Param("templateId") Long templateId, @Param("orgId") Long orgId);

    /**
     * 查询分页数据
     *
     * @param page   分页对象
     * @param billId 单据id
     * @param orgId  组织ID
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<SysPrintTemplatePageRespVo> getPage(@Param("condition") SysPrintTemplateReqVo pageVO,
                                             Page<SysPrintTemplatePageRespVo> page,
                                             @Param("billId") Long billId,
                                             @Param("orgId") Long orgId);


    /**
     * 通过ID查询单条数据
     *
     * @param billId 主键
     * @return 实例对象
     */
    List<SysPrintTemplateResp> listForMenu(@Param("billId") Long billId,
                                           @Param("orgId") Long orgId,
                                           @Param("language") Integer language);

    /**
     * 根據模板id集合查询模板信息
     *
     * @param templateIds 模板id
     * @param orgId       当前组织id
     * @return 模板信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysPrintTemplatePageRespVo> selectByIds(@Param("templateIds") List<Long> templateIds,
                                                 @Param("orgId") Long orgId);

    /**
     * 内置打印模板获取
     *
     * @param billId           单据id
     * @param templateLanguage 语言
     * @return 内置打印模板
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysPrintTemplate> queryBuiltInTemplate(@Param("billId") Long billId, @Param("orgId") Long orgId,
                                                @Param("templateLanguage") Integer templateLanguage);

    Integer getSaleQuotationSheetById(@Param("orderId") Long orderId);

    void updateMPrintTemplateStatus(@Param("templateStatus") Integer templateStatus, @Param("templateId") Long templateId);
}

