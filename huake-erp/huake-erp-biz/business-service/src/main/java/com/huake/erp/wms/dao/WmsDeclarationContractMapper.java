package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsDeclarationContractBase;
import com.huake.erp.wms.vo.req.WmsDeclarationContractPageQueryReq;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationContractPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationContractProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报关合同基础信息表(WmsDeclarationContractBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Mapper
public interface WmsDeclarationContractMapper extends BaseMapper<WmsDeclarationContractBase> {

    /**
     * 查询报关合同分页列表
     *
     * @param queryReq 筛选条件
     * @param page 分页
     * @return 查询结果
     */
    @DataScope(tableAlias = "wdcb", tableColumn = "create_by")
    Page<WmsDeclarationContractPageVo> getContractList(@Param("queryReq") WmsDeclarationContractPageQueryReq queryReq,
                                                       Page<WmsDeclarationContractPageVo> page,
                                                       @Param("orgId") Long orgId);

    /**
     * 根据报关合同id获取产品信息
     *
     * @param contractId 报关合同id
     * @return 产品信息列表
     */
    List<WmsDeclarationContractProductResp> getProducts(@Param("contractId") Long contractId);


    /**
     * 根据模板id获得使用次数
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(@Param("templateId") Long templateId);

}
