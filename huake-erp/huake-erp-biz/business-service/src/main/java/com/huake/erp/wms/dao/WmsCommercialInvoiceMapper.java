package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsCommercialInvoiceBase;
import com.huake.erp.wms.vo.req.WmsCommercialInvoiceQueryReq;
import com.huake.erp.wms.vo.resp.WmsCommercialInvoicePageVo;
import com.huake.erp.wms.vo.resp.WmsCommercialInvoiceProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商业发票基础信息表(WmsCommercialInvoiceBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-01
 */
@Mapper
public interface WmsCommercialInvoiceMapper extends BaseMapper<WmsCommercialInvoiceBase> {


    /**
     * 查询商业发票分页列表
     *
     * @param queryReq 筛选条件
     * @param page     分页信息
     * @return 查询结果
     */
    @DataScope(tableAlias = "wcib", tableColumn = "create_by")
    Page<WmsCommercialInvoicePageVo> getInvoiceList(@Param("queryReq") WmsCommercialInvoiceQueryReq queryReq,
                                                    Page<WmsCommercialInvoicePageVo> page,
                                                    @Param("orgId") Long orgId);

    /**
     * 根据商业发票id获取产品信息
     *
     * @param sourceContractId 报关合同id
     * @return 产品信息列表
     */
    List<WmsCommercialInvoiceProductResp> getProducts(@Param("contractId") Long sourceContractId);


    /**
     * 根据模板id查询模板是否被引用
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(@Param("templateId") Long templateId);
}
