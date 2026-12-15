package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.vo.req.WmsDeclarationContractBaseQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationContractPageQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentCreateParamQueryVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateBaseParam;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateProduct;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateSourceOrdersRespVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-12-19
 */
@Mapper
public interface WmsDeclarationDocumentsMapper extends BaseMapper<WmsDeclarationDocumentsBase> {

    @DataScope(tableAlias = {"wddb", "wddb", "wdsr"}, tableColumn = {"create_by", "follower_id", "prepared_by"})
    Page<WmsDeclarationDocumentsPageVo> getDocumentsPage(@Param("queryReq") WmsDeclarationContractPageQueryReq queryReq,
                                                         @Param("page") Page<WmsDeclarationDocumentsPageVo> page);

    Page<WmsDeclarationDocumentsPageVo> getDocumentsPage(@Param("page") Page<WmsDeclarationDocumentsPageVo> page,
                                                         @Param("queryReq") WmsDeclarationContractPageQueryReq queryReq);

    @DataScope(tableAlias = {"wddb", "wddb", "wdsr"}, tableColumn = {"create_by", "follower_id", "prepared_by"})
    Page<SysUser> prepared(@Param("queryReq") WmsDeclarationContractBaseQueryReq reqVo,
                           @Param("orgId") Long orgId,
                           @Param("page") Page<SysUser> page);

    List<WmsDeclarationDocumentsPageVo> getDocumentsPageByParentIds(@Param("parentIds") List<Long> parentIds);

    Page<WmsDeclarationDocumentsCreateProduct> getExportOrderProducts(@Param("sourceOrderId") Long sourceOrderId,
                                                                      @Param("page") Page<WmsDeclarationDocumentsCreateProduct> page,
                                                                      @Param("orgId") Long orgId,
                                                                      @Param("keyword") String keyword);

    Page<WmsDeclarationDocumentsCreateProduct> getInvoiceSheetProducts(@Param("sourceOrderId") Long sourceOrderId,
                                                                       @Param("page") Page<WmsDeclarationDocumentsCreateProduct> page,
                                                                       @Param("orgId") Long orgId,
                                                                       @Param("keyword") String keyword);

    Page<WmsDeclarationDocumentsCreateProduct> getPackingSheetProducts(@Param("sourceOrderId") Long sourceOrderId,
                                                                       @Param("page") Page<WmsDeclarationDocumentsCreateProduct> page,
                                                                       @Param("orgId") Long orgId,
                                                                       @Param("keyword") String keyword);

    Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> queryExportOrders(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                            @Param("page") Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> page,
                                                                            @Param("orgId") Long orgId);

    Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> queryInvoiceOrders(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                             @Param("page") Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> page,
                                                                             @Param("orgId") Long orgId);

    Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> queryPackingOrders(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                             @Param("page") Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> page,
                                                                             @Param("orgId") Long orgId);

    WmsDeclarationDocumentsCreateBaseParam getExportCreateBaseParam(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                    @Param("orgId") Long orgId);

    WmsDeclarationDocumentsCreateBaseParam getInvoiceCreateBaseParam(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                     @Param("orgId") Long orgId);

    WmsDeclarationDocumentsCreateBaseParam getPackingCreateBaseParam(@Param("reqVo") WmsDeclarationDocumentCreateParamQueryVo reqVo,
                                                                     @Param("orgId") Long orgId);

    /**
     * 跟单员列表
     *
     * @param queryReq 查询参数
     * @param orgId    机构ID
     * @param page     分页参数
     * @return 跟单员列表
     */
    @DataScope(tableAlias = {"wddb", "wddb", "wdsr"}, tableColumn = {"create_by", "follower_id", "prepared_by"})
    Page<SysUser> follower(@Param("queryReq") WmsDeclarationContractPageQueryReq queryReq,
                           @Param("orgId") Long orgId,
                           @Param("page") Page<SysUser> page);

    /**
     * 查询报关单证id列表
     *
     * @param orderIdList 订单id列表
     * @return 报关单证id列表
     */
    List<Long> queryByOrderIdList(@Param("orderIdList") List<Long> orderIdList);

    @DataScope(tableAlias = {"wddb", "wddb", "wdsr"}, tableColumn = {"create_by", "follower_id", "prepared_by"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
