package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsDeclarationOrderBase;
import com.huake.erp.wms.vo.req.WmsDeclarationOrderQueryReq;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationOrderPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationOrderProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报关单基础信息(WmsDeclarationOrderBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Mapper
public interface WmsDeclarationOrderMapper extends BaseMapper<WmsDeclarationOrderBase> {

    /**
     * 查询报关单分页列表
     *
     * @param queryReq 筛选条件
     * @param page 分页
     * @return 查询结果
     */
    @DataScope(tableAlias = "wdob", tableColumn = "create_by")
    Page<WmsDeclarationOrderPageVo> getOrderList(@Param("queryReq") WmsDeclarationOrderQueryReq queryReq,
                                                 Page<WmsDeclarationOrderPageVo> page,
                                                 @Param("orgId") Long orgId);

    /**
     * 根据报关单id获取产品信息
     *
     * @param sourceContractId 报关单id
     * @return 产品信息列表
     */
    List<WmsDeclarationOrderProductResp> getProducts(@Param("contractId") Long sourceContractId);


    /**
     * 根据模板id查询模板是否被引用
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(@Param("templateId") Long templateId);
}
