package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationTradeModeVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 电子报关单主表数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsDeclarationMapper extends JhBaseMapper<FmsTaxRefundCustomsDeclaration> {
    /**
     * 查询当前事务连接 ID，用于关联 MySQL 等待锁与持锁事务。
     */
    @Select("select connection_id()")
    Long selectConnectionId();

    @AccessControl
    Page<CustomsDeclarationPageRespVo> findPage(@Param("req") CustomsDeclarationPageReqVo req, Page<CustomsDeclarationPageRespVo> page);

    @AccessControl
    Page<DownListVo> customerFunnel(@Param("req") CustomsDeclarationPageReqVo req, Page<DownListVo> page);

    @AccessControl
    Page<DownListVo> salesPreparedFunnel(@Param("req") CustomsDeclarationPageReqVo req, Page<DownListVo> page);

    @AccessControl
    Page<CustomsDeclarationTradeModeVo> tradeModeFunnel(@Param("req") CustomsDeclarationPageReqVo req, Page<CustomsDeclarationTradeModeVo> page);

    @AccessControl
    Page<SysUserListVo> createUserFunnel(@Param("req") CustomsDeclarationPageReqVo req, Page<SysUserListVo> page);

    FmsTaxRefundCustomsDeclaration selectByCustomsNo(@Param("orgId") Long orgId, @Param("customsNo") String customsNo);

    List<FmsTaxRefundCustomsDeclaration> selectByIdsAndOrg(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    List<FmsTaxRefundCustomsDeclaration> lockByIdsAndOrg(@Param("tenantId") Long tenantId,
                                                        @Param("orgId") Long orgId,
                                                        @Param("ids") List<Long> ids);

    int updateMatchStatus(@Param("id") Long id, @Param("orgId") Long orgId, @Param("status") Integer status);

    /**
     * 人工保存配单时按确认的金额写入总预计退税金额。
     */
    int updateEstimatedRefundAmount(@Param("id") Long id, @Param("orgId") Long orgId,
                                    @Param("estimatedRefundAmount") BigDecimal estimatedRefundAmount);

    int updateMatchInfo(@Param("declaration") FmsTaxRefundCustomsDeclaration declaration);

    /**
     * 手动匹配完成后按提交时的主表版本更新快照，保证整个手动匹配过程不会覆盖并发修改。
     */
    int updateManualMatchInfoByVersion(@Param("declaration") FmsTaxRefundCustomsDeclaration declaration,
                                       @Param("expectedVersion") Integer expectedVersion);

    int logicalDeleteByIds(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    int physicalDeleteByIds(@Param("orgId") Long orgId,
                            @Param("tenantId") Long tenantId,
                            @Param("ids") List<Long> ids);

    int countReportedByIds(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    int updateRemark(@Param("id") Long id,
                     @Param("orgId") Long orgId,
                     @Param("remark") String remark,
                     @Param("updateBy") Long updateBy);

    List<FmsTaxRefundCustomsDeclaration> selectByCustomsNos(@Param("orgId") Long orgId, @Param("customsNos") List<String> customsNos);

    int updateDeclarationRefundInfo(@Param("id") Long id,
                                    @Param("orgId") Long orgId,
                                    @Param("declarationStatus") Integer declarationStatus,
                                    @Param("declarationPeriod") String declarationPeriod,
                                    @Param("taxRefundBatchNo") String taxRefundBatchNo);
}
