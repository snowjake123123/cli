package com.huake.erp.workbenches.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserAndDeptStrVo;
import com.huake.erp.user.vo.resp.SysUserDeptReportVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.vo.resp.EmployeeDailyReportVo;
import com.huake.erp.workbenches.vo.resp.StatDailyReportVo;
import com.huake.erp.workbenches.vo.resp.StatDayOrderCollectionTopVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;

/**
 * 天收款信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Service
public class StatDayOrderCollectionService {

    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysUserDeptService userDeptService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;

    /**
     * 每日战报（团队）数据获取
     *
     * @return 每日战报（团队）数据获取
     */
    public BaseResult<StatDailyReportVo> teamDailyReport(String dateStr) {
        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        Date date;
        try {
            date = format.parse(dateStr);
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.DATE_FORMAT_ERROR);
        }
        List<StatTimeOrderCollection> statTimeOrderCollections =
                erpService.statDailyReportVoBaseResult(DateUtil.offsetDay(DateUtil.beginOfDay(date), NumberConstants.MINUS_THIRTY), DateUtil.endOfDay(date));
        List<Long> deptIds = statTimeOrderCollections.stream().map(StatTimeOrderCollection::getDeptId).distinct().toList();
        if (CollUtil.isEmpty(deptIds)) {
            return BaseResult.ofSuccess();
        }
        //获取到需要展示的部门及部门下人员信息
        List<SysUserDeptReportVo> sysUserDeptReportVos = userQueryService.selectUserDept(deptIds);
        //获取到所需日期的数据(可能存在用户的部门信息与当前用户的部门信息不一致的情况，即用户更换部门)
        Date finalDate = date;
        List<StatTimeOrderCollection> todayInfos = statTimeOrderCollections.stream()
                .filter(item -> DateUtil.isSameDay(item.getSubmitTime(), finalDate))
                .toList();
        Map<Long, List<StatTimeOrderCollection>> deptCollectionMap = todayInfos.stream()
                .collect(groupingBy(StatTimeOrderCollection::getDeptId));
        List<StatDayOrderCollectionTopVo> userCollectionVos = new ArrayList<>();
        List<StatTimeOrderCollection> deptChangeCollectionInfos = new ArrayList<>();
        if (!sysUserDeptReportVos.isEmpty()) {
            //将需要展示的人员信息根据部门分组
            Map<Long, List<SysUserDeptReportVo>> deptUserMap = sysUserDeptReportVos.stream()
                    .collect(groupingBy(SysUserDeptReportVo::getDeptId));
            StatDailyReportVo statDailyReportVo = new StatDailyReportVo();

            for (Map.Entry<Long, List<SysUserDeptReportVo>> longListEntry : deptUserMap.entrySet()) {
                List<SysUserDeptReportVo> needFillingUsers = longListEntry.getValue();
                //在当前遍历组织下的收款认领单信息根据用户分组
                Map<Long, List<StatTimeOrderCollection>> currentDeptCollectionMap = new HashMap<>();
                if (deptCollectionMap.containsKey(longListEntry.getKey())
                        && deptCollectionMap.get(longListEntry.getKey()) != null) {
                    //获取当前部门下今天存在金额的数据（此处的用户信息可能不在当前组织下）
                    currentDeptCollectionMap = deptCollectionMap.get(longListEntry.getKey()).stream()
                            .collect(groupingBy(StatTimeOrderCollection::getUserId));
                }
                //当前组织下的现有的所有用户
                List<Long> currentDeptNowUserIds = needFillingUsers.stream().map(SysUserDeptReportVo::getUserId).toList();
                //获取已变更组织的用户数据
                Set<Long> currentDeptCollectionUserIds = currentDeptCollectionMap.keySet();

                //过滤出已变更组织下的用户历史数据
                screenDeptChangedUserCollectionInfos(currentDeptCollectionUserIds, currentDeptNowUserIds,
                        currentDeptCollectionMap, deptChangeCollectionInfos);

                //遍历当前遍历的组织下需要展示的用户，填充数据
                for (SysUserDeptReportVo needFillingUser : needFillingUsers) {
                    StatDayOrderCollectionTopVo topVo = new StatDayOrderCollectionTopVo();
                    topVo.setDeptId(longListEntry.getKey());
                    topVo.setDeptName(needFillingUser.getDeptName());
                    topVo.setUserId(needFillingUser.getUserId());
                    topVo.setUserName(needFillingUser.getRealName());
                    topVo.setUserEnName(needFillingUser.getUserEnName());

                    //如果目标日期中包含本组织的数据信息，则填充数据，否则填充默认数据
                    if (currentDeptCollectionMap.containsKey(needFillingUser.getUserId())
                            && currentDeptCollectionMap.get(needFillingUser.getUserId()) != null) {
                        fillTeamAchievement(currentDeptCollectionMap.get(needFillingUser.getUserId()), topVo);
                        userCollectionVos.add(topVo);
                    } else {
                        userCollectionVos.add(topVo);
                    }
                }
            }

            //所选日期存在用户变更组织数据
            if (CollUtil.isNotEmpty(deptChangeCollectionInfos)) {
                fillDeptChangedUserCollectionInfos(deptChangeCollectionInfos, userCollectionVos);
            }

            //对当前组织下用户数据进行排序
            List<StatDayOrderCollectionTopVo> sortedInfos = userCollectionVos.stream()
                    .sorted(Comparator.comparing(StatDayOrderCollectionTopVo::getDeptId)
                            .thenComparing(StatDayOrderCollectionTopVo::getArrivalAmount, Comparator.reverseOrder()))
                    .toList();
            statDailyReportVo.setReports(sortedInfos);
            int singOrderTotal = userCollectionVos.stream().mapToInt(StatDayOrderCollectionTopVo::getOrderCount).sum();
            statDailyReportVo.setSignedOrderTotal(singOrderTotal);
            BigDecimal singOrderTotalAmount = userCollectionVos.stream().map(StatDayOrderCollectionTopVo::getArrivalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statDailyReportVo.setSignedOrderTotalAmount(singOrderTotalAmount);
            return BaseResult.ofSuccess(statDailyReportVo);
        }
        return BaseResult.ofSuccess();
    }

    private static void screenDeptChangedUserCollectionInfos(Set<Long> currentDeptCollectionUserIds,
                                                             List<Long> currentDeptNowUserIds,
                                                             Map<Long, List<StatTimeOrderCollection>> currentDeptCollectionMap,
                                                             List<StatTimeOrderCollection> deptChangeCollectionInfos) {
        //获取已经不在本组织的用户id
        List<Long> deptChangedUserIds = currentDeptCollectionUserIds.stream()
                .filter(userId -> !currentDeptNowUserIds.contains(userId)).toList();
        if (CollUtil.isNotEmpty(deptChangedUserIds)) {
            for (Long deptChangedUserId : deptChangedUserIds) {
                if (currentDeptCollectionMap.containsKey(deptChangedUserId)) {
                    deptChangeCollectionInfos.addAll(currentDeptCollectionMap.get(deptChangedUserId));
                }
            }
        }
    }

    private void fillDeptChangedUserCollectionInfos(List<StatTimeOrderCollection> deptChangeCollectionInfos,
                                                    List<StatDayOrderCollectionTopVo> userCollectionVos) {
        //获取所有用户信息
        List<Long> deptChangeUserIds = deptChangeCollectionInfos.stream().map(StatTimeOrderCollection::getUserId).distinct().toList();
        List<SysUserListVo> sysUserListVos = userQueryService.selectUserListByIds(deptChangeUserIds, SecurityUtil.getUser().getOrgId());
        Map<Long, SysUserListVo> userInfoMap = sysUserListVos.stream().collect(Collectors.toMap(SysUserListVo::getUserId, p -> p));

        //获取所有部门信息
        List<Long> userChangeDeptIds = deptChangeCollectionInfos.stream().map(StatTimeOrderCollection::getDeptId).distinct().toList();
        List<SysDeptListVo> deptInfos = deptService.getDeptListByIds(userChangeDeptIds);
        Map<Long, SysDeptListVo> deptInfoMap = deptInfos.stream().collect(Collectors.toMap(SysDeptListVo::getDeptId, p -> p));

        Map<Long, List<StatTimeOrderCollection>> userCollection = deptChangeCollectionInfos.stream().collect(groupingBy(StatTimeOrderCollection::getUserId));
        for (Map.Entry<Long, List<StatTimeOrderCollection>> longListEntry : userCollection.entrySet()) {
            List<StatTimeOrderCollection> userAllCollection = longListEntry.getValue();
            Map<Long, List<StatTimeOrderCollection>> userAllCollections = userAllCollection.stream().collect(groupingBy(StatTimeOrderCollection::getDeptId));
            for (Map.Entry<Long, List<StatTimeOrderCollection>> listEntry : userAllCollections.entrySet()) {
                StatDayOrderCollectionTopVo topVo = new StatDayOrderCollectionTopVo();
                topVo.setDeptId(listEntry.getKey());
                topVo.setDeptName(deptInfoMap.get(listEntry.getKey()).getDeptName());
                topVo.setUserId(longListEntry.getKey());
                topVo.setUserName(userInfoMap.get(longListEntry.getKey()).getRealName());
                topVo.setUserEnName(userInfoMap.get(longListEntry.getKey()).getUserEnName());
                fillTeamAchievement(listEntry.getValue(), topVo);
                userCollectionVos.add(topVo);
            }
        }
    }

    private static void fillTeamAchievement(List<StatTimeOrderCollection> userCollectionInfos,
                                            StatDayOrderCollectionTopVo topVo) {

        long exportCount = userCollectionInfos.stream().filter(item -> item.getSaleOrderType()
                .equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())).count();
        BigDecimal exportAmount = userCollectionInfos.stream()
                .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        long domesticCount = userCollectionInfos.stream().filter(item -> item.getSaleOrderType()
                .equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).count();
        BigDecimal domesticAmount = userCollectionInfos.stream()
                .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalNumberOfNewSigning = userCollectionInfos.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType()) && item.getSaleType() == 2).count();
        BigDecimal newSigningAmount = userCollectionInfos.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType()) && item.getSaleType() == 2)
                .map(StatTimeOrderCollection::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalNumberOfRepurchase = userCollectionInfos.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType())
                        && item.getSaleType() == NumberConstants.THREE).count();
        BigDecimal totalRepurchaseAmount = userCollectionInfos.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType())
                        && item.getSaleType() == NumberConstants.THREE)
                .map(StatTimeOrderCollection::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        topVo.setTotalNumberOfExport((int) exportCount);
        topVo.setTotalExportAmount(exportAmount);
        topVo.setTotalNumberOfDomestic((int) domesticCount);
        topVo.setTotalDomesticAmount(domesticAmount);
        topVo.setTotalNumberOfNewSignatures((int) totalNumberOfNewSigning);
        topVo.setNewSigningAmount(newSigningAmount);
        topVo.setTotalNumberOfRepurchases((int) totalNumberOfRepurchase);
        topVo.setTotalRepurchaseAmount(totalRepurchaseAmount);
        topVo.setOrderCount(userCollectionInfos.size());
        topVo.setArrivalAmount(userCollectionInfos.stream().map(StatTimeOrderCollection::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    /**
     * 每日战报（员工）数据获取
     *
     * @return 每日战报（员工）数据获取
     */
    public BaseResult<EmployeeDailyReportVo> employeeDailyReport(String dateStr) {
        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        Date date;
        try {
            date = format.parse(dateStr);
        } catch (ParseException e) {
            throw new RuntimeException("日期格式有误，请按照yyyy-MM-dd传递");
        }
        //获取过去30天收款认领单关联的所属部门
        List<StatTimeOrderCollection> todayEffectiveInfos = erpService.employeeDailyReport(DateUtil.beginOfDay(date), DateUtil.endOfDay(date));
        Map<Long, List<StatTimeOrderCollection>> todayMap = todayEffectiveInfos.stream()
                .collect(groupingBy(StatTimeOrderCollection::getUserId));
        if (CollUtil.isEmpty(todayEffectiveInfos)) {
            return BaseResult.ofSuccess();
        }
        //查询认领人信息
        List<SysUserAndDeptStrVo> authUserDeptInfos = userDeptService.getBaseMapper()
                .getUserDeptInfos(SecurityUtil.getUser().getOrgId(), todayMap.keySet());
        Map<Long, List<SysUserAndDeptStrVo>> userDeptMap = authUserDeptInfos.stream()
                .collect(groupingBy(SysUserAndDeptStrVo::getUserId));

        //获取存在数据的用户对应的部门信息
        Set<Long> deptIds = todayEffectiveInfos.stream().map(StatTimeOrderCollection::getDeptId).collect(Collectors.toSet());
        Map<Long, String> deptNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(deptIds)) {
            List<SysDept> sysDepts = deptService.getBaseMapper().selectList(new LambdaQueryWrapper<SysDept>().in(SysDept::getDeptId, deptIds));
            deptNameMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName));
        }

        EmployeeDailyReportVo employeeDailyReportVo = new EmployeeDailyReportVo();
        List<StatDayOrderCollectionTopVo> reports = new ArrayList<>();
        //根据用户进行聚合分组，遍历用户信息
        for (Map.Entry<Long, List<SysUserAndDeptStrVo>> userDeptEntity : userDeptMap.entrySet()) {
            StatDayOrderCollectionTopVo employeeReportVo = new StatDayOrderCollectionTopVo();
            List<SysUserAndDeptStrVo> userDeptInfos = userDeptEntity.getValue();
            employeeReportVo.setUserId(userDeptInfos.get(0).getUserId());
            employeeReportVo.setUserName(userDeptInfos.get(0).getRealName());
            employeeReportVo.setUserEnName(userDeptInfos.get(0).getUserEnName());
            String deptNameStr = userDeptInfos.stream().map(SysUserAndDeptStrVo::getDeptName).distinct()
                    .collect(Collectors.joining(","));
            employeeReportVo.setDeptName(deptNameStr);
            if (!todayMap.isEmpty() && todayMap.containsKey(userDeptEntity.getKey())) {
                //该员工目标日期内有业绩，需要查询并填充所有部门信息
                fillEmployeeAchievement(userDeptEntity, todayMap, employeeReportVo, deptNameMap);
            }
            reports.add(employeeReportVo);
        }
        //统计总单数和总金额
        int singOrderTotal = reports.stream().mapToInt(StatDayOrderCollectionTopVo::getOrderCount).sum();
        employeeDailyReportVo.setSignedOrderTotal(singOrderTotal);
        BigDecimal singOrderTotalAmount = reports.stream().map(StatDayOrderCollectionTopVo::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        employeeDailyReportVo.setSignedOrderTotalAmount(singOrderTotalAmount);
        List<StatDayOrderCollectionTopVo> sortedReports = reports.stream()
                .sorted(Comparator.comparing(StatDayOrderCollectionTopVo::getArrivalAmount).reversed()).toList();
        employeeDailyReportVo.setReports(sortedReports);
        return BaseResult.ofSuccess(employeeDailyReportVo);
    }

    private static void fillEmployeeAchievement(Map.Entry<Long, List<SysUserAndDeptStrVo>> userDeptEntity,
                                                Map<Long, List<StatTimeOrderCollection>> todayMap,
                                                StatDayOrderCollectionTopVo employeeReportVo,
                                                Map<Long, String> deptNameMap) {
        List<StatTimeOrderCollection> today = todayMap.get(userDeptEntity.getKey());

        //获取当前员工的有业绩的部门,拼接替换部门信息
        Set<Long> deptIds = today.stream().map(StatTimeOrderCollection::getDeptId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(deptIds) && !deptNameMap.isEmpty()) {
            String deptNameStr = deptIds.stream().filter(deptNameMap::containsKey).map(deptNameMap::get).collect(Collectors.joining(","));
            employeeReportVo.setDeptName(deptNameStr);
        }

        //获取出口订单相关信息
        long exportCount = today.stream().filter(item -> item.getSaleOrderType()
                .equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())).count();
        BigDecimal exportAmount = today.stream()
                .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        //获取内销订单相关信息
        long domesticCount = today.stream().filter(item -> item.getSaleOrderType()
                .equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).count();
        BigDecimal domesticAmount = today.stream()
                .filter(item -> item.getSaleOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        //获取新签订单相关信息
        long totalNumberOfNewSigning = today.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType()) && item.getSaleType() == 2).count();
        BigDecimal newSigningAmount = today.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType()) && item.getSaleType() == 2)
                .map(StatTimeOrderCollection::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        //获取复购订单相关信息
        long totalNumberOfRepurchase = today.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType())
                        && item.getSaleType() == NumberConstants.THREE).count();
        BigDecimal totalRepurchaseAmount = today.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getSaleType())
                        && item.getSaleType() == NumberConstants.THREE)
                .map(StatTimeOrderCollection::getArrivalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        employeeReportVo.setTotalNumberOfExport((int) exportCount);
        employeeReportVo.setTotalExportAmount(exportAmount);
        employeeReportVo.setTotalNumberOfDomestic((int) domesticCount);
        employeeReportVo.setTotalDomesticAmount(domesticAmount);
        employeeReportVo.setTotalNumberOfNewSignatures((int) totalNumberOfNewSigning);
        employeeReportVo.setNewSigningAmount(newSigningAmount);
        employeeReportVo.setTotalNumberOfRepurchases((int) totalNumberOfRepurchase);
        employeeReportVo.setTotalRepurchaseAmount(totalRepurchaseAmount);
        employeeReportVo.setOrderCount(today.size());
        employeeReportVo.setArrivalAmount(today.stream()
                .map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public List<StatTimeOrderCollection> getDeptBySaleOrder(Long orgId, Date start, Date end) {
        return statTimeOrderCollectionService.getBaseMapper().getDeptBySaleOrder(orgId, end, start);
    }
}
