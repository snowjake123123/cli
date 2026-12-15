package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Sets;
import com.huake.erp.bp.vo.resp.SupplyChainReportStatisticTopVo;
import com.huake.erp.bp.vo.resp.SupplyChainReportStatisticVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.TotalBySendDto;
import com.huake.erp.mail.api.feign.RemoteMailCommonService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveInfoService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.feign.RemoteMailSendInfoService;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.CountBySendNumVo;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.dao.SupplyChainReportStatisticMapper;
import com.huake.erp.report.enums.SupplyChainReportEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2023-12-14
 */
@Slf4j
@Service
public class SupplyChainReportStatisticService {

    @Resource
    private SupplyChainReportStatisticMapper supplyChainReportStatisticMapper;
    @Resource
    private RemoteMailSendInfoService remoteMailSendInfoService;
    @Resource
    private RemoteMailCommonService remoteMailCommonService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;
    @Resource
    private RemoteMailReceiveInfoService remoteMailReceiveInfoService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    public BaseResult<SupplyChainReportStatisticTopVo> getStatisticTotal(StatisticCommonReqVo request) {
        SecurityUserInfo user = requestParamHandle(request);
        // 查询当前查询条件下满足条件的用户和部门信息
        List<SupplyChainReportStatisticVo> records =
                supplyChainReportStatisticMapper.selectUserAndDeptWithPage(request);
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(new SupplyChainReportStatisticTopVo());
        }

        Set<Long> userIds = records.stream().map(SupplyChainReportStatisticVo::getUserId).collect(Collectors.toSet());
        request.setUserIds(userIds);
        // 新增产品总数
        long newPdTotal = supplyChainReportStatisticMapper.totalByNewPd(request);
        // 新增主营行业总数
        long newIndustryTotal = supplyChainReportStatisticMapper.totalByNewIndustry(request);
        // 新增供应商总数
        long newSupplierTotal = supplyChainReportStatisticMapper.totalByNewSupplier(request);
        // 面谈跟进数
        long interviewFollowUpTotal = supplyChainReportStatisticMapper.totalByInterviewFollowUp(request);
        // 发件总数
        TotalBySendDto totalBySendDto = new TotalBySendDto();
        totalBySendDto.setOrgId(request.getOrgId());
        totalBySendDto.setUserIds(userIds);
        totalBySendDto.setStartDate(request.getStartDate());
        totalBySendDto.setEndDate(request.getEndDate());
        long sendTotal = remoteMailSendInfoService.totalBySend(totalBySendDto).getData();
        // 未建档数量
        int unArchivesTotal = setUnArchivesCustomNumber(records, user);
        SupplyChainReportStatisticTopVo resp = new SupplyChainReportStatisticTopVo();
        resp.setNewPdTotal(newPdTotal);
        resp.setNewIndustryTotal(newIndustryTotal);
        resp.setNewSupplierTotal(newSupplierTotal);
        resp.setInterviewFollowUpTotal(interviewFollowUpTotal);
        resp.setShipmentTotal(sendTotal);
        resp.setUndocumentedTotal(unArchivesTotal);
        return BaseResult.ofSuccess(resp);
    }


    public BaseResult<Page<SupplyChainReportStatisticVo>> getStatistic(StatisticCommonReqVo request) {
        SecurityUserInfo user = requestParamHandle(request);
        // 查询当前查询条件下满足条件的用户和部门信息
        Page<SupplyChainReportStatisticVo> page = new Page<>(request.getPageNum(), request.getPageSize());
        Page<SupplyChainReportStatisticVo> supplyChainReportStatisticVos =
                supplyChainReportStatisticMapper.selectUserAndDeptWithPage(page, request);
        if (CollUtil.isEmpty(supplyChainReportStatisticVos.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        List<SupplyChainReportStatisticVo> records = supplyChainReportStatisticVos.getRecords();
        Set<Long> userIds = records.stream().map(SupplyChainReportStatisticVo::getUserId).collect(Collectors.toSet());
        request.setUserIds(userIds);

        Map<Integer, Map<Long, String>> resultMap = new HashMap<>();
        Map<Integer, Map<Long, List<DownListVo>>> completionRateMap = new HashMap<>();
        List<Future<Void>> futures = new ArrayList<>();
        // 多个线程同时查询
        threadOne(request, resultMap, futures);

        threadTwo(request, resultMap, records, user, futures);

        threadThree(request, completionRateMap, futures);

        // 等待所有任务完成
        try {
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            log.error("getStatistic.error", e);
        }
        buildResponseResult(resultMap, records, completionRateMap);
        return BaseResult.ofSuccess(page);
    }

    private void threadThree(StatisticCommonReqVo request,
                             Map<Integer, Map<Long, List<DownListVo>>> completionRateMap,
                             List<Future<Void>> futures) {
        Future<Void> futureRate = threadPoolTaskExecutor.submit(() -> {
            // 供货商档案完善率
            List<DownListVo> supplierCompletionRate =
                    supplyChainReportStatisticMapper.supplierCompletionRateByUserId(request);
            Map<Long, List<DownListVo>> supplierCompletionRateMap =
                    supplierCompletionRate.stream().collect(Collectors.groupingBy(DownListVo::getId));
            completionRateMap
                    .put(SupplyChainReportEnum.SUPPLIER_ARCHIVES_PERFECTION_RATE.getValue(), supplierCompletionRateMap);
            // 产品档案完善率
            List<DownListVo> productCompletionRate =
                    supplyChainReportStatisticMapper.productCompletionRateByUserId(request);
            Map<Long, List<DownListVo>> pdCompletionRateMap =
                    productCompletionRate.stream().collect(Collectors.groupingBy(DownListVo::getId));
            completionRateMap
                    .put(SupplyChainReportEnum.PRODUCT_ARCHIVES_PERFECTION_RATE.getValue(), pdCompletionRateMap);
            return null;
        });
        futures.add(futureRate);
    }

    private void threadTwo(StatisticCommonReqVo request,
                           Map<Integer, Map<Long, String>> resultMap,
                           List<SupplyChainReportStatisticVo> records,
                           SecurityUserInfo user, List<Future<Void>> futures) {
        Future<Void> futureTwo = threadPoolTaskExecutor.submit(() -> {
            // 收件数量
            setReceivedCountMap(request, resultMap);
            // 发件数量
            setSendCountMap(request, resultMap);
            // 设置 未建档客户数
            setUnArchivesCustomNumber(records, user);
            // 邮件跟进数
            setMailCustomNumber(records, user.getOrgId(), request);
            return null;
        });
        futures.add(futureTwo);
    }

    private void threadOne(StatisticCommonReqVo request,
                           Map<Integer, Map<Long, String>> resultMap,
                           List<Future<Void>> futures) {
        Future<Void> futureOne = threadPoolTaskExecutor.submit(() -> {
            // 新增产品数
            setNewPdCountMap(request, resultMap);
            // 查询优化产品总数
            setPdEditCountMap(request, resultMap);
            // 创建的主营行业总数
            setNewMainIndustryCountMap(request, resultMap);
            // 优化行业数量
            setMainIndustryEditCountMap(request, resultMap);
            // 应用方案数量
            setMainIndustryFileCountMap(request, resultMap);
            // 新增供应商数量
            setNewSupplierCountMap(request, resultMap);
            // 优化供应商数量
            setSupplierEditCountMap(request, resultMap);
            // 供货商和客户的电话跟进
            setPhoneFollowUpCountMap(request, resultMap);
            // 供货商和客户的在线跟进数量
            setOnlineFollowUpCountMap(request, resultMap);
            // 供货商和客户的面谈跟进数量
            setInterviewFollowUpCountMap(request, resultMap);
            return null;
        });
        futures.add(futureOne);
    }

    private static final String ZERO_RATE = "0.00%";

    private void buildResponseResult(Map<Integer, Map<Long, String>> resultMap,
                                     List<SupplyChainReportStatisticVo> records,
                                     Map<Integer, Map<Long, List<DownListVo>>> completionRateMap) {
        // 新增产品
        Map<Long, String> newPdCountMap = resultMap.get(SupplyChainReportEnum.NEW_PRODUCT.getValue());
        // 优化产品
        Map<Long, String> pdEditCountMap = resultMap.get(SupplyChainReportEnum.OPTIMIZE_PRODUCT.getValue());
        // 新增行业
        Map<Long, String> newMainIndustryCountMap = resultMap.get(SupplyChainReportEnum.NEW_MAIN_INDUSTRY.getValue());
        // 优化行业
        Map<Long, String> mainIndustryEditCountMap =
                resultMap.get(SupplyChainReportEnum.OPTIMIZE_MAIN_INDUSTRY.getValue());
        // 应用方案
        Map<Long, String> mainIndustryFileCountMap = resultMap.get(SupplyChainReportEnum.APPLICATIONS_NUM.getValue());
        // 新增供货商
        Map<Long, String> newSupplierCountMap = resultMap.get(SupplyChainReportEnum.NEW_SUPPLIER.getValue());
        // 优化供货商
        Map<Long, String> supplierEditCountMap = resultMap.get(SupplyChainReportEnum.OPTIMIZE_SUPPLIER.getValue());
        // 电话跟进
        Map<Long, String> phoneFollowUpCountMap = resultMap.get(SupplyChainReportEnum.PHONE_FOLLOW_UP.getValue());
        // 在线跟进
        Map<Long, String> onlineFollowUpCountMap = resultMap.get(SupplyChainReportEnum.ONLINE_FOLLOW_UP.getValue());
        // 面谈跟进
        Map<Long, String> interviewFollowUpCountMap =
                resultMap.get(SupplyChainReportEnum.INTERVIEW_FOLLOW_UP.getValue());
        // 收件数量
        Map<Long, String> receivedCountMap = resultMap.get(SupplyChainReportEnum.RECEIVE_NUM.getValue());
        // 发件数量
        Map<Long, String> sendCountMap = resultMap.get(SupplyChainReportEnum.SENG_NUM.getValue());
        // 供货商完善率
        Map<Long, List<DownListVo>> supplierCompletionRateMap =
                completionRateMap.get(SupplyChainReportEnum.SUPPLIER_ARCHIVES_PERFECTION_RATE.getValue());
        // 产品档案完善率
        Map<Long, List<DownListVo>> pdCompletionRateMap =
                completionRateMap.get(SupplyChainReportEnum.PRODUCT_ARCHIVES_PERFECTION_RATE.getValue());
        records.forEach(i -> {
            Long userId = i.getUserId();
            // 新增产品数
            setNewProductNum(i, newPdCountMap, userId);
            // 优化产品数
            setOptimizedProductNum(i, pdEditCountMap, userId);
            // 新增行业数量
            setNewMainIndustyNum(i, newMainIndustryCountMap, userId);
            // 优化行业数量
            setOptimizedIndustryNum(i, mainIndustryEditCountMap, userId);
            // 应用方案数量
            setIndustryFileNum(i, mainIndustryFileCountMap, userId);

            // 新增供货商数量
            setNewSupplierNum(i, newSupplierCountMap, userId);

            // 优化供应商数
            setOptimizedSupplierNum(i, supplierEditCountMap, userId);

            // 邮件跟进
            if (Objects.isNull(i.getMailFollowUpNum())) {
                i.setMailFollowUpNum(NumberConstants.ZERO);
            }

            // 电话跟进
            setPhoneFollowUpNum(i, phoneFollowUpCountMap, userId);

            // 在线跟进
            setOnlineFollowUpNum(i, onlineFollowUpCountMap, userId);

            // 面谈跟进
            setInterviewFollowUpNum(i, interviewFollowUpCountMap, userId);

            // 收件数量
            setReceivedNum(i, receivedCountMap, userId);

            // 发件数量
            setShipmentNum(i, sendCountMap, userId);

            // 邮件回复率
            setEmailResponseRate(i);
            // 供货商档案完善率
            setSupplierCompletionRate(supplierCompletionRateMap, i, userId);
            // 产品档案完善率
            setProductCompletionRate(pdCompletionRateMap, i, userId);
        });
    }

    private void setShipmentNum(SupplyChainReportStatisticVo i, Map<Long, String> sendCountMap, Long userId) {
        if (CollUtil.isNotEmpty(sendCountMap)) {
            String sendNum = sendCountMap.getOrDefault(userId, "0");
            i.setShipmentNum(setBlankStr(sendNum));
        } else {
            i.setShipmentNum(NumberConstants.ZERO);
        }
    }

    private void setReceivedNum(SupplyChainReportStatisticVo i, Map<Long, String> receivedCountMap, Long userId) {
        if (CollUtil.isNotEmpty(receivedCountMap)) {
            String receivedNum = receivedCountMap.getOrDefault(userId, "0");
            i.setReceivedNum(setBlankStr(receivedNum));
        } else {
            i.setReceivedNum(NumberConstants.ZERO);
        }
    }

    private void setInterviewFollowUpNum(SupplyChainReportStatisticVo i,
                                         Map<Long, String> interviewFollowUpCountMap,
                                         Long userId) {
        if (CollUtil.isNotEmpty(interviewFollowUpCountMap)) {
            String interviewFollowUpNum = interviewFollowUpCountMap.getOrDefault(userId, "0");
            i.setInterviewFollowUpNum(setBlankStr(interviewFollowUpNum));
        } else {
            i.setInterviewFollowUpNum(NumberConstants.ZERO);
        }
    }

    private void setOnlineFollowUpNum(SupplyChainReportStatisticVo i,
                                      Map<Long, String> onlineFollowUpCountMap,
                                      Long userId) {
        if (CollUtil.isNotEmpty(onlineFollowUpCountMap)) {
            String onlineFollowUpNum = onlineFollowUpCountMap.getOrDefault(userId, "0");
            i.setOnlineFollowUpNum(setBlankStr(onlineFollowUpNum));
        } else {
            i.setOnlineFollowUpNum(NumberConstants.ZERO);
        }
    }

    private void setPhoneFollowUpNum(SupplyChainReportStatisticVo i,
                                     Map<Long, String> phoneFollowUpCountMap,
                                     Long userId) {
        if (CollUtil.isNotEmpty(phoneFollowUpCountMap)) {
            String phoneFollowUpNum = phoneFollowUpCountMap.getOrDefault(userId, "0");
            i.setPhoneFollowUpNum(setBlankStr(phoneFollowUpNum));
        } else {
            i.setPhoneFollowUpNum(NumberConstants.ZERO);
        }
    }

    private void setOptimizedSupplierNum(SupplyChainReportStatisticVo i,
                                         Map<Long, String> supplierEditCountMap,
                                         Long userId) {
        if (CollUtil.isNotEmpty(supplierEditCountMap)) {
            String supplierEditNum = supplierEditCountMap.getOrDefault(userId, "0");
            i.setOptimizedSupplierNum(setBlankStr(supplierEditNum));
        } else {
            i.setOptimizedSupplierNum(NumberConstants.ZERO);
        }
    }

    private void setNewSupplierNum(SupplyChainReportStatisticVo i, Map<Long, String> newSupplierCountMap, Long userId) {
        if (CollUtil.isNotEmpty(newSupplierCountMap)) {
            String newSupplierNum = newSupplierCountMap.getOrDefault(userId, "0");
            i.setNewSupplierNum(setBlankStr(newSupplierNum));
        } else {
            i.setNewSupplierNum(NumberConstants.ZERO);
        }
    }

    private void setIndustryFileNum(SupplyChainReportStatisticVo i,
                                    Map<Long, String> mainIndustryFileCountMap,
                                    Long userId) {
        if (CollUtil.isNotEmpty(mainIndustryFileCountMap)) {
            String mainIndustryFileNum = mainIndustryFileCountMap.getOrDefault(userId, "0");
            i.setIndustryFileNum(setBlankStr(mainIndustryFileNum));
        } else {
            i.setIndustryFileNum(NumberConstants.ZERO);
        }
    }

    private void setOptimizedIndustryNum(SupplyChainReportStatisticVo i,
                                         Map<Long, String> mainIndustryEditCountMap,
                                         Long userId) {
        if (CollUtil.isNotEmpty(mainIndustryEditCountMap)) {
            String mainIndustryEditNum = mainIndustryEditCountMap.getOrDefault(userId, "0");
            i.setOptimizedIndustryNum(setBlankStr(mainIndustryEditNum));
        } else {
            i.setOptimizedIndustryNum(NumberConstants.ZERO);
        }
    }

    private void setNewMainIndustyNum(SupplyChainReportStatisticVo i,
                                      Map<Long, String> newMainIndustryCountMap,
                                      Long userId) {
        if (CollUtil.isNotEmpty(newMainIndustryCountMap)) {
            String mainIndustryNum = newMainIndustryCountMap.getOrDefault(userId, "0");
            i.setNewIndustryNum(setBlankStr(mainIndustryNum));
        } else {
            i.setNewIndustryNum(NumberConstants.ZERO);
        }
    }

    private void setOptimizedProductNum(SupplyChainReportStatisticVo i,
                                        Map<Long, String> pdEditCountMap,
                                        Long userId) {
        if (CollUtil.isNotEmpty(pdEditCountMap)) {
            String pdEditNum = pdEditCountMap.getOrDefault(userId, "0");
            i.setOptimizedPdNum(setBlankStr(pdEditNum));
        } else {
            i.setOptimizedPdNum(NumberConstants.ZERO);
        }
    }

    private void setNewProductNum(SupplyChainReportStatisticVo i,
                                  Map<Long, String> newPdCountMap,
                                  Long userId) {
        if (CollUtil.isNotEmpty(newPdCountMap)) {
            String pdNum = newPdCountMap.getOrDefault(userId, "0");
            i.setNewPdNum(setBlankStr(pdNum));
        } else {
            i.setNewPdNum(NumberConstants.ZERO);
        }
    }

    private static void setProductCompletionRate(Map<Long, List<DownListVo>> pdCompletionRateMap,
                                                 SupplyChainReportStatisticVo i,
                                                 Long userId) {
        List<DownListVo> product = pdCompletionRateMap.get(userId);
        if (CollUtil.isNotEmpty(product)) {
            BigDecimal pdRate = product.stream().map(DownListVo::getValue)
                    .map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);
            i.setPdCompletionRate(pdRate
                    .divide(new BigDecimal(product.size()), NumberConstants.TWO, RoundingMode.HALF_UP) + "%");
        } else {
            i.setPdCompletionRate(ZERO_RATE);
        }
    }

    private static void setSupplierCompletionRate(Map<Long, List<DownListVo>> supplierCompletionRateMap,
                                                  SupplyChainReportStatisticVo i,
                                                  Long userId) {
        List<DownListVo> supplier = supplierCompletionRateMap.get(userId);
        if (CollUtil.isNotEmpty(supplier)) {
            BigDecimal supplierRate = supplier.stream().map(DownListVo::getValue)
                    .map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);
            i.setSupplierCompletionRate(supplierRate
                    .divide(new BigDecimal(supplier.size()), NumberConstants.TWO, RoundingMode.HALF_UP) + "%");
        } else {
            i.setSupplierCompletionRate(ZERO_RATE);
        }
    }

    private static void setEmailResponseRate(SupplyChainReportStatisticVo i) {
        if (Objects.isNull(i.getShipmentNum()) || NumberConstants.INTEGER_ZERO.equals(i.getShipmentNum())) {
            i.setMailResponseRate(ZERO_RATE);
        } else {
            // todo 百分比不做格式化
            BigDecimal reply = new BigDecimal(i.getReceivedNum())
                    .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                    .divide(new BigDecimal(i.getShipmentNum()), NumberConstants.TWO, RoundingMode.HALF_UP);
            if (new BigDecimal("100").compareTo(reply) < 0) {
                reply = NumberConstants.DECIMAL_ONE_HUNDRED;
            }
            i.setMailResponseRate(reply + "%");
        }
    }

    private void setSendCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        CountBySendNumDto reqDto = new CountBySendNumDto();
        reqDto.setOrgId(request.getOrgId());
        reqDto.setUserIds(new ArrayList<>(request.getUserIds()));
        reqDto.setStartDate(request.getStartDate());
        reqDto.setEndDate(request.getEndDate());
        BaseResult<List<CountBySendNumVo>> listBaseResult = remoteMailSendInfoService.countBySendNum(reqDto);
        if (listBaseResult == null || !listBaseResult.isSuccess()) {
            log.error("获取发送数量统计失败, reqDto: {}, listBaseResult: {}", reqDto, listBaseResult);
            return;
        }
        List<CountBySendNumVo> sendCount = listBaseResult.getData();
        Map<Long, String> sendCountMap = sendCount.stream()
                .collect(Collectors.toMap(CountBySendNumVo::getId, vo -> String.valueOf(vo.getValue()), (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.SENG_NUM.getValue(), sendCountMap);
    }


    private void setReceivedCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        CountByReceivedNumDto reqDto = new CountByReceivedNumDto();
        reqDto.setOrgId(request.getOrgId());
        reqDto.setUserIds(new ArrayList<>(request.getUserIds()));
        reqDto.setStartDate(request.getStartDate());
        reqDto.setEndDate(request.getEndDate());

        BaseResult<List<CountByReceivedNumVo>> listBaseResult = remoteMailReceiveInfoService.countByReceivedNum(reqDto);
        if (listBaseResult == null || !listBaseResult.isSuccess()) {
            log.error("获取收件数量统计失败, reqDto: {}, listBaseResult: {}", reqDto, listBaseResult);
            return;
        }
        List<CountByReceivedNumVo> receivedCount = listBaseResult.getData();
        Map<Long, String> receivedCountMap = receivedCount.stream()
                .collect(Collectors.toMap(CountByReceivedNumVo::getId, vo -> String.valueOf(vo.getValue()), (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.RECEIVE_NUM.getValue(), receivedCountMap);
    }

    private void setInterviewFollowUpCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        request.setFollowUpType(1);
        List<DownListVo> interviewFollowUpCount = supplyChainReportStatisticMapper.countFollowUpByType(request);
        Map<Long, String> interviewFollowUpCountMap = interviewFollowUpCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.INTERVIEW_FOLLOW_UP.getValue(), interviewFollowUpCountMap);
    }

    private void setOnlineFollowUpCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        request.setFollowUpType(2);
        List<DownListVo> onlineFollowUpCount = supplyChainReportStatisticMapper.countFollowUpByType(request);
        Map<Long, String> onlineFollowUpCountMap = onlineFollowUpCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.ONLINE_FOLLOW_UP.getValue(), onlineFollowUpCountMap);
    }

    private void setPhoneFollowUpCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        request.setFollowUpType(0);
        List<DownListVo> phoneFollowUpCount = supplyChainReportStatisticMapper.countFollowUpByType(request);
        Map<Long, String> phoneFollowUpCountMap = phoneFollowUpCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.PHONE_FOLLOW_UP.getValue(), phoneFollowUpCountMap);
    }

    private void setSupplierEditCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> supplierEditCount = supplyChainReportStatisticMapper.countByEditSupplierNum(request);
        Map<Long, String> supplierEditCountMap = supplierEditCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.OPTIMIZE_SUPPLIER.getValue(), supplierEditCountMap);
    }

    private void setNewSupplierCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> newSupplierCount = supplyChainReportStatisticMapper.countByNewSupplier(request);
        Map<Long, String> newSupplierCountMap = newSupplierCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.NEW_SUPPLIER.getValue(), newSupplierCountMap);
    }

    private void setMainIndustryFileCountMap(StatisticCommonReqVo request, Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> mainIndustryFileCount = supplyChainReportStatisticMapper.countByMainIndustryFile(request);
        Map<Long, String> mainIndustryFileCountMap = mainIndustryFileCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.APPLICATIONS_NUM.getValue(), mainIndustryFileCountMap);
    }

    private void setMainIndustryEditCountMap(StatisticCommonReqVo request,
                                             Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> mainIndustryEditCount = supplyChainReportStatisticMapper.countByEditIndustryNum(request);
        Map<Long, String> mainIndustryEditCountMap = mainIndustryEditCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.OPTIMIZE_MAIN_INDUSTRY.getValue(), mainIndustryEditCountMap);
    }

    private void setNewMainIndustryCountMap(StatisticCommonReqVo request,
                                            Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> newMainIndustryCount = supplyChainReportStatisticMapper.countByNewMainIndustry(request);
        Map<Long, String> newMainIndustryCountMap = newMainIndustryCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.NEW_MAIN_INDUSTRY.getValue(), newMainIndustryCountMap);
    }

    private void setPdEditCountMap(StatisticCommonReqVo request,
                                   Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> pdEditCount = supplyChainReportStatisticMapper.countByEditPdNum(request);
        Map<Long, String> pdEditCountMap = pdEditCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.OPTIMIZE_PRODUCT.getValue(), pdEditCountMap);
    }

    private void setNewPdCountMap(StatisticCommonReqVo request,
                                  Map<Integer, Map<Long, String>> resultMap) {
        List<DownListVo> newPdCount = supplyChainReportStatisticMapper.countByNewPdNum(request);
        Map<Long, String> newPdCountMap = newPdCount.stream()
                .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
        resultMap.put(SupplyChainReportEnum.NEW_PRODUCT.getValue(), newPdCountMap);
    }

    private SecurityUserInfo requestParamHandle(StatisticCommonReqVo request) {
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            request.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询当前登录用户权限范围
        Set<Long> currentUserAuthScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        request.setUserIds(currentUserAuthScopeUserIds);
        request.setUserId(user.getUserId());
        request.setOrgId(user.getOrgId());
        if (user.isOrgGeneralManager()) {
            request.setUserIds(null);
        }
        return user;
    }

    private Integer setBlankStr(String num) {
        if (CharSequenceUtil.isBlank(num)) {
            return 0;
        }
        try {
            return Integer.valueOf(num);
        } catch (Exception e) {
            return 0;
        }
    }

    private int setUnArchivesCustomNumber(List<SupplyChainReportStatisticVo> statisticVoList,
                                          SecurityUserInfo user) {
        if (CollUtil.isEmpty(statisticVoList)) {
            return 0;
        }

        List<Long> userIds = statisticVoList.stream().map(SupplyChainReportStatisticVo::getUserId).toList();
        // 根据用户id查询每个用户收件的发件人邮箱
        List<MailUserMailFromVo> userFromVos =
                remoteMailReceiveRecordService.getMailFromByUserIds(userIds, user.getOrgId()).getData();
        if (CollUtil.isEmpty(userFromVos)) {
            return 0;
        }
        // k：用户id v：用户收件的发件人邮箱
        Map<Long, List<MailUserMailFromVo>> userMailFromsMap =
                userFromVos.stream().collect(Collectors.groupingBy(MailUserMailFromVo::getUserId));
        if (CollUtil.isEmpty(userMailFromsMap)) {
            return 0;
        }
        Set<String> allFroms = userFromVos.stream().map(MailUserMailFromVo::getFromAddress).collect(Collectors.toSet());
        // 邮箱 -> 供货商建档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap =
                remoteMailCommonService.searchMailFromSupplierArchivesInfo(allFroms).getData();
        if (CollUtil.isEmpty(mailFromArchivesMap)) {
            return 0;
        }

        for (SupplyChainReportStatisticVo statisticVo : statisticVoList) {
            Long userId = statisticVo.getUserId();
            List<MailUserMailFromVo> mailFroms = userMailFromsMap.getOrDefault(userId, new ArrayList<>());
            int unArchivesCustomNumber = 0;
            for (MailUserMailFromVo mailFrom : mailFroms) {
                MailFromArchivesVo archivesVo = mailFromArchivesMap.get(mailFrom.getFromAddress());
                if (Objects.nonNull(archivesVo) && Boolean.FALSE.equals(archivesVo.getIsArchives())
                        && CollUtil.isEmpty(archivesVo.getArchiveInfos())) {
                    unArchivesCustomNumber++;
                }
            }
            statisticVo.setUndocumentedNum(unArchivesCustomNumber);
        }
        return statisticVoList.stream().mapToInt(SupplyChainReportStatisticVo::getUndocumentedNum).sum();
    }

    /**
     * 设置 邮件跟进客户数  【用邮件跟进的客户数量之和】
     *
     * @param statisticList list
     */
    private void setMailCustomNumber(List<SupplyChainReportStatisticVo> statisticList,
                                     Long orgId, StatisticCommonReqVo request) {
        List<Long> userIds = statisticList.stream().map(SupplyChainReportStatisticVo::getUserId).toList();
        // 1、 批量查询用户 指定时间段联系过的邮箱
        CountBySendNumDto reqDto = new CountBySendNumDto();
        reqDto.setOrgId(orgId);
        reqDto.setUserIds(userIds);
        reqDto.setStartDate(request.getStartDate());
        reqDto.setEndDate(request.getEndDate());
        List<MailUserMailFromVo> mailFromVos = remoteMailSendInfoService.getMailFromByUserIds(reqDto).getData();
        if (CollUtil.isEmpty(mailFromVos)) {
            return;
        }
        List<String> sendFroms = mailFromVos.stream()
                .map(MailUserMailFromVo::getFromAddress).filter(CharSequenceUtil::isNotEmpty).toList();
        // 所有联系过的邮箱账号
        Set<String> allFroms = Sets.newHashSet();
        sendFroms.forEach(sendFrom -> allFroms.addAll(Arrays.asList(sendFrom.split(StrPool.COMMA))));

        Map<Long, List<MailUserMailFromVo>> userMailFromsMap =
                mailFromVos.stream().collect(Collectors.groupingBy(MailUserMailFromVo::getUserId));

        // 2、 查询客户建档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap =
                remoteMailCommonService.searchMailFromArchivesInfo(allFroms, false).getData();
        if (CollUtil.isEmpty(mailFromArchivesMap)) {
            return;
        }

        for (SupplyChainReportStatisticVo statisticVo : statisticList) {
            Long userId = statisticVo.getUserId();
            List<MailUserMailFromVo> mailFroms = userMailFromsMap.getOrDefault(userId, new ArrayList<>());
            Set<String> hasRelationFrom = Sets.newHashSet();
            for (MailUserMailFromVo mailFrom : mailFroms) {
                if (StringUtils.isBlank(mailFrom.getFromAddress())) {
                    continue;
                }
                String[] froms = mailFrom.getFromAddress().split(StrPool.COMMA);
                for (String from : froms) {
                    MailFromArchivesVo archivesVo = mailFromArchivesMap.get(from);
                    if (Objects.nonNull(archivesVo) && Boolean.TRUE.equals(archivesVo.getIsArchives())) {
                        hasRelationFrom.add(from);
                    }
                }
            }
            statisticVo.setMailFollowUpNum(CollUtil.size(hasRelationFrom));
        }
    }

}
