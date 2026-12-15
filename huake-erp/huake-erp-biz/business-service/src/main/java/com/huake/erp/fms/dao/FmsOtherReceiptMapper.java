package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.declaration.vo.req.WriteOffReceiptPageReqVo;
import com.huake.erp.fms.declaration.vo.resp.WriteOffReceiptCandidateRespVo;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.vo.req.FmsOtherReceiptFunnelPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 其他收付款单 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-07-19
 */
@Mapper
public interface FmsOtherReceiptMapper extends BaseMapper<FmsOtherReceiptBase> {

    /**
     * 其他收款单/其他付款单-分页
     *
     * @param page  分页数据
     * @param selVo 查询数据
     * @return 其他收款单/其他付款单-分页数据
     */
    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<FmsOtherPaymentReceipt> page(@Param("page") Page<FmsOtherPaymentReceipt> page,
                                      @Param("selVo") FmsOtherReceiptPageVo selVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<DownListVo> getCreatorFunnel(@Param("page") Page<DownListVo> page,
                                      @Param("funnelVo") FmsOtherReceiptFunnelPageVo funnelPageVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<DownListVo> getReceiptorFunnel(@Param("page") Page<DownListVo> page,
                                        @Param("funnelVo") FmsOtherReceiptFunnelPageVo funnelPageVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<DownListVo> getReceiptDeptFunnel(@Param("page") Page<DownListVo> page,
                                          @Param("funnelVo") FmsOtherReceiptFunnelPageVo funnelPageVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<DownListVo> getCurrencyFunnel(@Param("page") Page<DownListVo> page,
                                       @Param("funnelVo") FmsOtherReceiptFunnelPageVo funnelPageVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    Page<DownListVo> getSettlementMethodFunnel(@Param("page") Page<DownListVo> page,
                                               @Param("funnelVo") FmsOtherReceiptFunnelPageVo funnelPageVo);

    @DataScope(tableAlias = "forb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("selVo") BizOrderPermissionVo permissionVo);

    /**
     * 退税申报单-关联收款单弹框候选收款单列表：当前组织、单据已完成、剩余可核销金额大于0
     *
     * @param req 查询数据
     * @return 可核销收款单列表
     */
    List<WriteOffReceiptCandidateRespVo> findWriteOffCandidates(@Param("req") WriteOffReceiptPageReqVo req);

    /**
     * 退税申报单-关联收款单弹框-收款人动态漏斗，筛选条件与分页一致
     *
     * @param page 分页数据
     * @param req  查询数据
     * @return 收款人漏斗数据
     */
    Page<DownListVo> findReceiptorFunnel(@Param("page") Page<DownListVo> page,
                                         @Param("req") WriteOffReceiptPageReqVo req);

    /**
     * 退税核销-按ID查询可核销收款单：当前组织、单据已完成、剩余可核销金额大于0
     *
     * @param orgId      组织ID
     * @param receiptIds 收款单ID集合
     * @return 可核销收款单数据
     */
    List<WriteOffReceiptCandidateRespVo> selectWriteOffCandidateByIds(@Param("orgId") Long orgId,
                                                                      @Param("receiptIds") List<Long> receiptIds);

    /**
     * 退税核销-累加已核销金额，带剩余可核销金额并发防护，更新行数为0表示剩余可核销金额不足
     *
     * @param orgId     组织ID
     * @param receiptId 收款单ID
     * @param amount    本次核销金额
     * @return 影响行数
     */
    int increaseWrittenOffAmount(@Param("orgId") Long orgId, @Param("receiptId") Long receiptId,
                                 @Param("amount") BigDecimal amount);

    /**
     * 退税核销流水删除-反向冲减已核销金额，金额下限为0
     *
     * @param orgId     组织ID
     * @param receiptId 收款单ID
     * @param amount    本次冲减金额
     * @return 影响行数
     */
    int decreaseWrittenOffAmount(@Param("orgId") Long orgId, @Param("receiptId") Long receiptId,
                                 @Param("amount") BigDecimal amount);
}
