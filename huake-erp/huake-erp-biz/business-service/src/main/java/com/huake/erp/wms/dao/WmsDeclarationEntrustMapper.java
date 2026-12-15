package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsDeclarationEntrustBase;
import com.huake.erp.wms.vo.req.WmsBoxingOrderQueryReq;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationEntrustPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationEntrustProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报关委托书基础信息表(WmsDeclarationEntrustBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-02
 */
@Mapper
public interface WmsDeclarationEntrustMapper extends BaseMapper<WmsDeclarationEntrustBase> {

    /**
     * 查询报关委托书分页列表
     *
     * @param queryReq 筛选条件
     * @param page     分页
     * @return 查询结果
     */
    @DataScope(tableAlias = "wdeb", tableColumn = "create_by")
    Page<WmsDeclarationEntrustPageVo> getEntrustList(@Param("queryReq") WmsBoxingOrderQueryReq queryReq,
                                                     Page<WmsDeclarationEntrustPageVo> page,
                                                     @Param("orgId") Long orgId);

    /**
     * 根据报关合同id获取产品信息
     *
     * @param sourceContractId 报关合同id
     * @return 产品信息列表
     */
    List<WmsDeclarationEntrustProductResp> getProducts(@Param("contractId") Long sourceContractId);
    /**
     * 根据模板id查询模板是否被引用
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(Long templateId);
}
