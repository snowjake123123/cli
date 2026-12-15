package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsRelatedDocument;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电子报关单单据级关联关系数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsRelatedDocumentMapper
        extends JhBaseMapper<FmsTaxRefundCustomsRelatedDocument> {

    List<CustomsRelatedDocumentRespVo> findByContractNos(@Param("orgId") Long orgId,
                                                          @Param("contractNos") List<String> contractNos,
                                                          @Param("salesOrderIds") List<Long> salesOrderIds,
                                                          @Param("stockEntrySources") List<SalesOrderEntryBillRespDto> stockEntrySources);


    List<CustomsRelatedDocumentRespVo> selectByDeclarationId(@Param("orgId") Long orgId,
                                                              @Param("declarationId") Long declarationId);

    List<FmsTaxRefundCustomsRelatedDocument> selectAllByDeclarationId(@Param("orgId") Long orgId,
                                                                       @Param("declarationId") Long declarationId);

    List<CustomsRelatedDocumentRespVo> selectByDeclarationIds(@Param("orgId") Long orgId,
                                                               @Param("declarationIds") List<Long> declarationIds);

    int logicalDeleteByDeclarationId(@Param("orgId") Long orgId,
                                     @Param("declarationId") Long declarationId);

    int logicalDeleteByDeclarationIds(@Param("orgId") Long orgId,
                                      @Param("declarationIds") List<Long> declarationIds);

    int logicalDeleteByIds(@Param("orgId") Long orgId,
                           @Param("ids") List<Long> ids);

    int physicalDeleteByIds(@Param("orgId") Long orgId,
                            @Param("tenantId") Long tenantId,
                            @Param("ids") List<Long> ids);

    int restoreById(@Param("entity") FmsTaxRefundCustomsRelatedDocument entity);

    int physicalDeleteByDeclarationIds(@Param("orgId") Long orgId,
                                       @Param("tenantId") Long tenantId,
                                       @Param("declarationIds") List<Long> declarationIds);
}
