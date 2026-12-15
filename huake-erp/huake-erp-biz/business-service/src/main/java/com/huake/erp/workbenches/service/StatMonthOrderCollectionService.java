package com.huake.erp.workbenches.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.vo.resp.CurrentMonthRefundApplyVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.workbenches.vo.resp.StatMonthOrderCollectionTopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 月收款信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Service
@Slf4j
public class StatMonthOrderCollectionService {

    @Resource
    private SysDeptService sysDeptService;

    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private ErpServiceFactory erpServiceFactory;

    /**
     * 获取当月top数据
     *
     * @return 当月top数据获取
     */
    public BaseResult<List<StatMonthOrderCollectionTopVo>> top() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        DateTime beginOfMonth = DateUtil.beginOfMonth(new Date());
        List<StatMonthOrderCollectionTopVo> top = erpService.top(orgId, beginOfMonth);
        return handlerData(top, orgId);

//        //查询当月有效内销退款单
//        List<CurrentMonthRefundApplyVo> domesticCurrentMonthRefundApplyList =
//                fmsRefundApplyBillService.domesticCurrentMonthRefundApplyList(orgId, beginOfMonth);
//
//        //查询当月有效外销退款单
//        List<CurrentMonthRefundApplyVo> exportCurrentMonthRefundApplyList =
//                fmsRefundApplyBillService.exportCurrentMonthRefundApplyList(orgId, beginOfMonth);

//        if (CollUtil.isEmpty(domesticCurrentMonthRefundApplyList) && CollUtil.isEmpty(exportCurrentMonthRefundApplyList)) {
//            return handlerData(top, orgId);
//
//        }
//        // 退款数据处理
//        handlerRefundData(top, domesticCurrentMonthRefundApplyList, exportCurrentMonthRefundApplyList);
//        return handlerData(top, orgId);
    }

    /**
     * 返回值数据处理
     *
     * @param top   需要处理的数据
     * @param orgId 当前组织id
     * @return 处理后的数据
     */
    private BaseResult<List<StatMonthOrderCollectionTopVo>> handlerData(List<StatMonthOrderCollectionTopVo> top, Long orgId) {
        if (CollUtil.isEmpty(top)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        //倒叙排序
        top.sort(Comparator.comparing(StatMonthOrderCollectionTopVo::getArrivalAmount).reversed());
        //如果当前月没有已经审核通过的退款单，直接返回
        List<StatMonthOrderCollectionTopVo> returnTopList = top;
        if (top.size() > NumberConstants.THREE) {
            returnTopList = top.subList(NumberConstants.ZERO, NumberConstants.THREE);
        }

        // 金额显示处理
        handlerShowAmount(returnTopList);

        // 封装部门信息
        if (CollUtil.isNotEmpty(returnTopList)) {
            // 设置部门信息
            handlerDept(orgId, returnTopList);
            // 设置人员信息
            handlerUser(returnTopList);
        }
        return BaseResult.ofSuccess(returnTopList);
    }

    /**
     * 设置人员信息
     *
     * @param returnTopList 返回值
     */
    private void handlerUser(List<StatMonthOrderCollectionTopVo> returnTopList) {
        if (CollUtil.isEmpty(returnTopList)) {
            return;
        }
        // 获取用户信息
        Map<Long, StatMonthOrderCollectionTopVo> userCollectionMap = returnTopList.stream().collect(
                Collectors.toMap(StatMonthOrderCollectionTopVo::getUserId, Function.identity()));

        // 设置用户信息
        List<SysUserAvatarVo> userAvatarVos = sysAccountService.getAvatarByUserIds(Lists.newArrayList(userCollectionMap.keySet()));
        Map<Long, SysUserAvatarVo> userAvatarMap = userAvatarVos.stream().collect(Collectors.toMap(SysUserAvatarVo::getUserId, Function.identity()));
        for (StatMonthOrderCollectionTopVo statMonthOrderCollectionTopVo : returnTopList) {
            SysUserAvatarVo sysUser = userAvatarMap.get(statMonthOrderCollectionTopVo.getUserId());
            if (Objects.isNull(sysUser)) {
                continue;
            }
            statMonthOrderCollectionTopVo.setRealName(sysUser.getRealName());
            statMonthOrderCollectionTopVo.setUserAvatar(sysUser.getAccountAvatarPath());
        }
    }

    /**
     * 设置部门信息
     *
     * @param orgId         组织id
     * @param returnTopList 返回值
     */
    private void handlerDept(Long orgId, List<StatMonthOrderCollectionTopVo> returnTopList) {
        if (Objects.isNull(orgId) || CollUtil.isEmpty(returnTopList)) {
            return;
        }
        Map<Long, StatMonthOrderCollectionTopVo> userMap = returnTopList.stream().collect(
                Collectors.toMap(StatMonthOrderCollectionTopVo::getUserId, Function.identity()));
        List<SysUserDeptRespVo> sysUserDeptRespVos = sysDeptService.getUserDeptByUserIds(orgId, userMap.keySet());
        Map<Long, List<SysDept>> userDeptMap =
                sysUserDeptRespVos.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));

        for (Map.Entry<Long, StatMonthOrderCollectionTopVo> entry : userMap.entrySet()) {
            entry.getValue().setSysDepts(userDeptMap.getOrDefault(entry.getKey(), Lists.newArrayList()));
        }
    }

    /**
     * 金额显示处理
     * <p>
     * 金額小于等于100000,直接展示具体数字，保留两位小数点
     * 金额大于100000,以万为单位，保留两位小数
     *
     * @param top 需要处理的数据
     */
    private void handlerShowAmount(List<StatMonthOrderCollectionTopVo> top) {
        if (CollUtil.isEmpty(top)) {
            return;
        }
        // 页面显示数据调整
        for (StatMonthOrderCollectionTopVo statMonthOrderCollectionTopVo : top) {
            // 小于等100000金额显示
            String showAmount = AmountUtil.setDecimalTwoScale(statMonthOrderCollectionTopVo.getArrivalAmount()).toString();
            if (statMonthOrderCollectionTopVo.getArrivalAmount()
                    .compareTo(NumberConstants.DECIMAL_ONE_HUNDRED_THOUSAND) > NumberConstants.ZERO) {
                // 大于100000金额的显示
                showAmount = String.valueOf(AmountUtil.setDecimalTwoScale(statMonthOrderCollectionTopVo.getArrivalAmount()
                        .divide(NumberConstants.DECIMAL_TEN_THOUSAND))).concat("万");
            }
            statMonthOrderCollectionTopVo.setShowAmount(showAmount);
        }
    }

    /**
     * 退款单数据处理
     *
     * @param top                                 top总数据
     * @param domesticCurrentMonthRefundApplyList 内销订单退款数据查询
     * @param exportCurrentMonthRefundApplyList   出口订单退款数据查询
     */
    private void handlerRefundData(List<StatMonthOrderCollectionTopVo> top,
                                   List<CurrentMonthRefundApplyVo> domesticCurrentMonthRefundApplyList,
                                   List<CurrentMonthRefundApplyVo> exportCurrentMonthRefundApplyList) {
        //如果有有效外销退款单(已经审核通过的退款单)
        Map<Long, List<CurrentMonthRefundApplyVo>> domesticOrderGroupMap = new HashMap<>();
        Map<Long, List<CurrentMonthRefundApplyVo>> exportOrderGroupMap = new HashMap<>();

        //内销单-根据人员匹配【制单人】
        if (CollUtil.isNotEmpty(domesticCurrentMonthRefundApplyList)) {
            domesticOrderGroupMap = domesticCurrentMonthRefundApplyList.stream()
                    .collect(Collectors.groupingBy(CurrentMonthRefundApplyVo::getPreparedBy));
        }
        //外销单-根据人员匹配【制单人】
        if (CollUtil.isNotEmpty(exportCurrentMonthRefundApplyList)) {
            exportOrderGroupMap = exportCurrentMonthRefundApplyList.stream()
                    .collect(Collectors.groupingBy(CurrentMonthRefundApplyVo::getPreparedBy));
        }


        //循环销售额
        salesProcessing(top, domesticOrderGroupMap, exportOrderGroupMap);
    }

    /**
     * 退款单数据处理
     *
     * @param top                   top总数据
     * @param domesticOrderGroupMap 内销订单退款数据查询
     * @param exportOrderGroupMap   出口订单退款数据查询
     */
    private static void salesProcessing(List<StatMonthOrderCollectionTopVo> top,
                                        Map<Long, List<CurrentMonthRefundApplyVo>> domesticOrderGroupMap,
                                        Map<Long, List<CurrentMonthRefundApplyVo>> exportOrderGroupMap) {
        for (StatMonthOrderCollectionTopVo statMonthOrderCollectionTopVo : top) {
            Long userId = statMonthOrderCollectionTopVo.getUserId();

            BigDecimal arrivalAmount = statMonthOrderCollectionTopVo.getArrivalAmount();
            //退款内销单金额去除
            if (domesticOrderGroupMap.containsKey(userId)) {
                BigDecimal domesticSum = domesticOrderGroupMap.get(userId).stream()
                        .map(CurrentMonthRefundApplyVo::getBaseCurrencyAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                arrivalAmount = arrivalAmount.subtract(domesticSum);
            }
            //退款外销单金额去除
            if (exportOrderGroupMap.containsKey(userId)) {
                BigDecimal exportSum = exportOrderGroupMap.get(userId)
                        .stream().map(CurrentMonthRefundApplyVo::getBaseCurrencyAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                arrivalAmount = arrivalAmount.subtract(exportSum);
            }
            arrivalAmount = AmountUtil.setSevenDecimalPlaces(arrivalAmount);
            statMonthOrderCollectionTopVo.setArrivalAmount(arrivalAmount);
        }
    }
}
