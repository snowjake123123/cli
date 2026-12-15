package com.huake.erp.report.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.resp.AmountStatisticsRespVo;
import com.huake.erp.fms.vo.resp.ReceivedAmountRankRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 财务报表统计
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Slf4j
@Service
public class FmsReportStatisticService {

    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;

    /**
     * 到账业绩排行榜【团队】
     * @param request
     * @return
     */
    public BaseResult<List<ReceivedAmountRankRespVo>> receivedAmountRankTeam(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.receivedAmountRankTeam(request));
    }

    /**
     * 到账业绩排行榜【员工】
     * @param request
     * @return
     */
    public BaseResult<List<ReceivedAmountRankRespVo>> receivedAmountRankEmployee(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.receivedAmountRankEmployee(request, null));
    }

    /**
     * 收款认领统计-金额统计【三】
     * <pre>
     *     1. 收汇手续费总金额
     *     2. 收汇手续费总金额同比
     *     3. 收汇手续费总金额环比
     *     4. 结汇手续费总金额
     *     5. 结汇手续费总金额同比
     *     6. 结汇手续费总金额环比
     *     7. 手续费总金额
     *     8. 手续费总金额同比
     *     9. 手续费总金额环比
     * </pre>
     * @param request
     * @return
     */
    public BaseResult<AmountStatisticsRespVo> amountStatisticsThree(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.amountStatisticsThree(request));
    }


    /**
     * 收款认领统计-金额统计【二】
     * <pre>
     *     1. 出口总金额
     *     2. 出口总金额同比
     *     3. 出口总金额环比
     *     4. 内销总金额
     *     5. 内销总金额同比
     *     6. 内销总金额环比
     * </pre>
     * @param request
     * @return
     */
    public BaseResult<AmountStatisticsRespVo> amountStatisticsTwo(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.amountStatisticsTwo(request));
    }

    /**
     * 收款认领统计-金额统计【一】
     * <pre>
     *     1. 到账总金额
     *     2. 到账总金额同比
     *     3. 到账总金额环比
     *     4. 结汇总金额
     *     5. 结汇总金额同比
     *     6. 结汇总金额环比
     *     7. 实收总金额
     *     8. 实收总金额同比
     *     9. 实收总金额环比
     * </pre>
     * @param request
     * @return
     */
    public BaseResult<AmountStatisticsRespVo> amountStatisticsOne(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.amountStatisticsOne(request));
    }

    /**
     * 收款认领统计-漏斗【认领人】
     * @param request
     * @return
     */
    public BaseResult<List<SysUserListVo>> funnelClaimantIdName(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.listClaimantIdName(request));
    }

    /**
     * 收款认领统计-漏斗【所属部门】
     * @param request
     * @return
     */
    public BaseResult<List<DeptIdName>> funnelDept(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.listDept(request));
    }

    /**
     * 收款认领统计-漏斗【国家】
     * @param request
     * @return
     */
    public BaseResult<List<String>> funnelCountryName(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.listCountryName(request));
    }

    /**
     * 收款认领统计-漏斗【客户名称】
     * @param request
     * @return
     */
    public BaseResult<List<String>> funnelSaleOrderCustomerName(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.listSaleOrderCustomerName(request));
    }

    /**
     * 收款认领统计
     *
     * @param request 查询条件
     * @return #{@link FmsCollectionPageRespVo}
     */
    public BaseResult<Page<StatTimeOrderCollection>> collectionClaim(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.collectionClaim(request));
    }


    /**
     * 收款认领统计-制单人列表
     *
     * @param request 查询条件
     * @return #{@link FmsCollectionPageRespVo}
     *
     */
    public BaseResult<List<SysUserListVo>> createUser(FmsCollectionClaimReqVo request) {
        return BaseResult.ofSuccess(statTimeOrderCollectionService.createUser(request));
    }

}


