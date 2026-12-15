package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsDeclarationElementsBase;
import com.huake.erp.wms.vo.req.WmsBoxingOrderQueryReq;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationElementsPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationElementsProductResp;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationEntrustPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 申报要素基础信息表(WmsDeclarationElementsBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-03
 */
@Mapper
public interface WmsDeclarationElementsMapper extends BaseMapper<WmsDeclarationElementsBase> {

    /**
     * 查询申报要素分页列表
     *
     * @param queryReq 筛选条件
     * @param page     分页
     * @return 查询结果
     */
    @DataScope(tableAlias = "wdeb", tableColumn = "create_by")
    Page<WmsDeclarationElementsPageVo> getElementsList(@Param("queryReq") WmsBoxingOrderQueryReq queryReq,
                                                       Page<WmsDeclarationEntrustPageVo> page,
                                                       @Param("orgId") Long orgId);

    /**
     * 根据报关合同id获取产品信息
     *
     * @param sourceContractId 报关合同id
     * @return 产品信息列表
     */
    List<WmsDeclarationElementsProductResp> getProducts(@Param("contractId") Long sourceContractId);
    /**
     * 根据模板id查询模板是否被引用
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(Long templateId);
}
