package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.ExcelExportUtil;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.ExportDataTypeEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmContactRecordService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmStatOpenSeaService;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.req.CrmTypeStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordStatisticVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordTotalVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordUserVo;
import com.huake.erp.crm.vo.resp.CrmCountReportDataVo;
import com.huake.erp.crm.vo.resp.CrmCustomerTypeStatisticVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticChartVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CrmUserContactRecordVo;
import com.huake.erp.crm.vo.resp.CustomerAreaDistributionVo;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.MailResponseRateDto;
import com.huake.erp.mail.api.feign.RemoteMailCommonService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveInfoService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.feign.RemoteMailSendInfoService;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.MailResponseRateVo;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.dao.CrmReportStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户报表统计
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Slf4j
@Service
public class CrmReportStatisticService extends ServiceImpl<CrmReportStatisticMapper, CrmOperationStatisticVo> {

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    @Resource
    private RemoteMailCommonService remoteMailCommonService;

    @Resource
    private RemoteMailReceiveInfoService remoteMailReceiveInfoService;

    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;

    @Resource
    private RemoteMailSendInfoService remoteMailSendInfoService;

    @Resource
    private CrmStatOpenSeaService crmStatOpenSeaService;

    @Resource
    private SysGeographicalAreaService areaService;

    @Resource
    private CrmCustomerBaseService customerBaseService;

    @Resource
    private CrmChargeUserService crmChargeUserService;

    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private CrmContactRecordService crmContactRecordService;

    @Resource
    private SysDictTypeService sysDictTypeService;

    @Resource
    private SysDeptService sysDeptService;

    /**
     * 客户运营统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<Page<CrmOperationStatisticVo>> getOperationStatistic(CrmOperationStatisticReqVo request) {
        // 1、按条件查询当前用户的数据权限范围
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUserListVo> userListVos = userAuthScopeService.getAuthScopeUserByCondition(user, request);
        if (CollUtil.isEmpty(userListVos)) {
            return BaseResult.ofSuccess(new Page<>());
        }
        // 2、查询数据权限范围的用户的客户运营统计数据
        Page<SysUserListVo> userPage = PageUtil.getPage(userListVos, request.getPageNum(), request.getPageSize());
        List<SysUserListVo> userVos = userPage.getRecords();
        Page<CrmOperationStatisticVo> page = new Page<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        List<Long> userIds = userVos.stream().map(SysUserListVo::getUserId).toList();
        List<CrmOperationStatisticVo> statisticVoList = Lists.newArrayList();
        Long orgId = user.getOrgId();
        request.setOrgId(orgId);
        userIds.forEach(userId -> {
            request.setUserId(userId);
            statisticVoList.add(baseMapper.getOperationStatistic(request));
        });
        // 设置 未建档客户数
        setUnArchivesCustomNumber(statisticVoList, orgId, userIds);
        // 设置 邮件跟进客户数
        setMailCustomNumber(statisticVoList, orgId, request);
        // 设置 公海客户数
        setPublicCustomNumber(statisticVoList, userIds);
        // 设置 邮件统计数据（收件数量和邮件回复率）
        setMailStatistics(statisticVoList, orgId, userIds, request);
        page.setRecords(statisticVoList);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 客户运营统计图表
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<CrmOperationStatisticChartVo> getOperationStatisticChart(CrmOperationStatisticReqVo request) {
        // 1、按条件查询当前用户的数据权限范围
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUserListVo> userListVos = userAuthScopeService.getAuthScopeUserByCondition(user, request);
        CrmOperationStatisticChartVo statisticChartVo = new CrmOperationStatisticChartVo();
        if (CollUtil.isEmpty(userListVos)) {
            return BaseResult.ofSuccess(statisticChartVo);
        }
        // 2、查询数据权限范围的用户的客户运营统计数据
        List<Long> userIds = userListVos.stream().map(SysUserListVo::getUserId).toList();
        Long orgId = user.getOrgId();
        request.setOrgId(orgId);
        request.setUserIdStr(CollUtil.join(userIds, ","));
        statisticChartVo = baseMapper.getOperationStatisticChart(request);
        Map<Long, Long> seaStatMap = crmStatOpenSeaService.customerOpenSeaStat(userIds);
        // 设置 公海客户数
        statisticChartVo.setPublicCustomNumber(Collections.max(seaStatMap.values()));
        // 设置 未建档客户数
        statisticChartVo.setUnArchivesCustomNumber(getUnArchivesCustomNumber(orgId, userIds));

        long allCustomerNumber = statisticChartVo.getDealCustomNumber() + statisticChartVo.getUnDealCustomNumber();
        if (allCustomerNumber == 0) {
            return BaseResult.ofSuccess(statisticChartVo);
        }

        long newAddCustomNumber = statisticChartVo.getNewAddCustomNumber();
        statisticChartVo.setNewAddCustomRate(new BigDecimal(newAddCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        long optimizeCustomNumber = statisticChartVo.getOptimizeCustomNumber();
        statisticChartVo.setOptimizeCustomRate(new BigDecimal(optimizeCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));


        long dealCustomNumber = statisticChartVo.getDealCustomNumber();
        statisticChartVo.setDealCustomRate(new BigDecimal(dealCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        int unDealCustomNumber = statisticChartVo.getUnDealCustomNumber();
        statisticChartVo.setUnDealCustomRate(new BigDecimal(unDealCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));


        long publicCustomNumber = statisticChartVo.getPublicCustomNumber();
        statisticChartVo.setPublicCustomRate(new BigDecimal(publicCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        long privateCustomNumber = statisticChartVo.getPrivateCustomNumber();
        statisticChartVo.setPrivateCustomRate(new BigDecimal(privateCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        long releaseCustomNumber = statisticChartVo.getReleaseCustomNumber();
        statisticChartVo.setReleaseCustomRate(new BigDecimal(releaseCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        long receiveCustomNumber = statisticChartVo.getReceiveCustomNumber();
        statisticChartVo.setReceiveCustomRate(new BigDecimal(receiveCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));


        long forceCustomNumber = statisticChartVo.getForceCustomNumber();
        statisticChartVo.setForceCustomRate(new BigDecimal(forceCustomNumber)
                .divide(new BigDecimal(allCustomerNumber), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)));

        List<CrmOperationStatisticVo> operationStatisticVos = crmChargeUserService.getChargeUserDealCustomerRank(orgId, userIds);
        statisticChartVo.setChildren(operationStatisticVos);
        return BaseResult.ofSuccess(statisticChartVo);
    }

    /**
     * 设置 未建档客户数
     *
     * @param statisticVoList list
     */
    private void setUnArchivesCustomNumber(List<CrmOperationStatisticVo> statisticVoList, Long orgId, List<Long> userIds) {
        if (CollUtil.isEmpty(statisticVoList)) {
            return;
        }
        // 用户->邮箱map
        List<MailUserMailFromVo> userFromVos = remoteMailReceiveRecordService.getMailFromByUserIds(userIds, orgId).getData();
        Map<Long, List<MailUserMailFromVo>> userMailFromsMap =
                userFromVos.stream().collect(Collectors.groupingBy(MailUserMailFromVo::getUserId));
        if (CollUtil.isEmpty(userMailFromsMap)) {
            return;
        }
        Set<String> allFroms = userFromVos.stream().map(MailUserMailFromVo::getFromAddress).collect(Collectors.toSet());
        // 邮箱 -> 客户建档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap = remoteMailCommonService.searchMailFromArchivesInfo(allFroms, false).getData();
        if (CollUtil.isEmpty(mailFromArchivesMap)) {
            return;
        }
        Map<Long, CrmOperationStatisticVo> statisticVoMap = statisticVoList.stream()
                .collect(Collectors.toMap(CrmOperationStatisticVo::getUserId, Function.identity()));
        // 遍历所有用户
        for (Map.Entry<Long, CrmOperationStatisticVo> entry : statisticVoMap.entrySet()) {
            Long userId = entry.getKey();
            List<MailUserMailFromVo> mailFroms = userMailFromsMap.getOrDefault(userId, new ArrayList<>());
            CrmOperationStatisticVo statisticVo = entry.getValue();
            Long unArchivesCustomNumber = 0L;
            for (MailUserMailFromVo mailFrom : mailFroms) {
                MailFromArchivesVo archivesVo = mailFromArchivesMap.get(mailFrom.getFromAddress());
                if (Objects.nonNull(archivesVo) && Boolean.FALSE.equals(archivesVo.getIsArchives())) {
                    unArchivesCustomNumber++;
                }
            }
            statisticVo.setUnArchivesCustomNumber(unArchivesCustomNumber);
        }
    }

    /**
     * 设置 未建档客户数
     *
     * @param orgId   组织ID
     * @param userIds 用户ids
     */
    private Long getUnArchivesCustomNumber(Long orgId, List<Long> userIds) {
        // 用户->邮箱map
        List<MailUserMailFromVo> userFromVos = remoteMailReceiveRecordService.getMailFromByUserIds(userIds, orgId).getData();
        AtomicLong atomicInteger = new AtomicLong(0);
        if (CollUtil.isEmpty(userFromVos)) {
            return atomicInteger.get();
        }
        Set<String> allFroms = userFromVos.stream().map(MailUserMailFromVo::getFromAddress).collect(Collectors.toSet());
        // 邮箱 -> 客户建档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap = remoteMailCommonService.searchMailFromArchivesInfo(allFroms, false).getData();
        if (CollUtil.isEmpty(mailFromArchivesMap)) {
            return atomicInteger.get();
        }
        for (Map.Entry<String, MailFromArchivesVo> mailFrom : mailFromArchivesMap.entrySet()) {
            String mailFromKey = mailFrom.getKey();
            MailFromArchivesVo archivesVo = mailFromArchivesMap.get(mailFromKey);
            if (Objects.nonNull(archivesVo) && Boolean.FALSE.equals(archivesVo.getIsArchives())) {
                atomicInteger.getAndIncrement();
            }
        }
        return atomicInteger.get();
    }

    /**
     * 设置 公海客户数
     *
     * @param statisticList list
     */
    private void setPublicCustomNumber(List<CrmOperationStatisticVo> statisticList, List<Long> userIds) {
        Map<Long, CrmOperationStatisticVo> statisticVoMap = statisticList.stream()
                .collect(Collectors.toMap(CrmOperationStatisticVo::getUserId, Function.identity()));
        Map<Long, Long> seaStatMap = crmStatOpenSeaService.customerOpenSeaStat(userIds);
        statisticVoMap.forEach((userId, vo) -> vo.setPublicCustomNumber(seaStatMap.getOrDefault(userId, 0L)));
    }

    /**
     * 设置 邮件统计数据（收件数量和邮件回复率）
     *
     * @param statisticList 统计列表
     * @param orgId         组织ID
     * @param userIds       用户ID列表
     * @param request       请求参数
     */
    private void setMailStatistics(List<CrmOperationStatisticVo> statisticList, Long orgId, List<Long> userIds, CrmOperationStatisticReqVo request) {
        if (CollUtil.isEmpty(statisticList)) {
            return;
        }

        // 构建收件数量统计请求参数
        CountByReceivedNumDto countReqDto = new CountByReceivedNumDto();
        countReqDto.setOrgId(orgId);
        countReqDto.setUserIds(userIds);
        countReqDto.setStartDate(request.getStartDate());
        countReqDto.setEndDate(request.getEndDate());

        // 构建邮件回复率统计请求参数
        MailResponseRateDto responseRateReqDto = new MailResponseRateDto();
        responseRateReqDto.setOrgId(orgId);
        responseRateReqDto.setUserIds(userIds);
        responseRateReqDto.setStartDate(request.getStartDate());
        responseRateReqDto.setEndDate(request.getEndDate());

        try {
            // 调用Feign接口获取收件数量统计
            BaseResult<List<CountByReceivedNumVo>> countResult = remoteMailReceiveInfoService.countByReceivedNum(countReqDto);
            Map<Long, Long> receiveCountMap = Maps.newHashMap();
            if (countResult.isSuccess() && CollUtil.isNotEmpty(countResult.getData())) {
                receiveCountMap = countResult.getData().stream()
                        .collect(Collectors.toMap(CountByReceivedNumVo::getId, CountByReceivedNumVo::getValue));
            }

            // 调用Feign接口获取邮件回复率统计
            BaseResult<List<MailResponseRateVo>> responseRateResult = remoteMailReceiveInfoService.mailResponseRate(responseRateReqDto);
            Map<Long, String> responseRateMap = Maps.newHashMap();
            if (responseRateResult.isSuccess() && CollUtil.isNotEmpty(responseRateResult.getData())) {
                responseRateMap = responseRateResult.getData().stream()
                        .collect(Collectors.toMap(MailResponseRateVo::getId, MailResponseRateVo::getValue));
            }

            // 设置统计数据
            Map<Long, CrmOperationStatisticVo> statisticVoMap = statisticList.stream()
                    .collect(Collectors.toMap(CrmOperationStatisticVo::getUserId, Function.identity()));

            for (Map.Entry<Long, CrmOperationStatisticVo> entry : statisticVoMap.entrySet()) {
                Long userId = entry.getKey();
                CrmOperationStatisticVo statisticVo = entry.getValue();

                // 设置收件数量
                Long receiveCount = receiveCountMap.getOrDefault(userId, 0L);
                statisticVo.setReceiveMailNumber(receiveCount);

                // 设置邮件回复率
                String responseRate = responseRateMap.getOrDefault(userId, "0.00%");
                statisticVo.setMailResponseRate(responseRate);
            }
        } catch (Exception e) {
            log.error("获取邮件统计数据失败", e);
            // 发生异常时，设置默认值
            for (CrmOperationStatisticVo statisticVo : statisticList) {
                statisticVo.setReceiveMailNumber(0L);
                statisticVo.setMailResponseRate("0.00%");
            }
        }
    }

    /**
     * 设置 邮件跟进客户数  【用邮件跟进的客户数量之和】
     *
     * @param statisticList list
     */
    private void setMailCustomNumber(List<CrmOperationStatisticVo> statisticList, Long orgId, CrmOperationStatisticReqVo request) {
        List<Long> userIds = statisticList.stream().map(CrmOperationStatisticVo::getUserId).toList();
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
        List<String> sendFroms = mailFromVos.stream().map(MailUserMailFromVo::getFromAddress).filter(CharSequenceUtil::isNotEmpty).toList();
        // 所有联系过的邮箱账号
        Set<String> allFroms = Sets.newHashSet();
        sendFroms.forEach(sendFrom -> allFroms.addAll(Arrays.asList(sendFrom.split(StrPool.COMMA))));

        Map<Long, List<MailUserMailFromVo>> userMailFromsMap =
                mailFromVos.stream().collect(Collectors.groupingBy(MailUserMailFromVo::getUserId));

        // 2、 查询客户建档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap = remoteMailCommonService.searchMailFromArchivesInfo(allFroms, false).getData();
        if (CollUtil.isEmpty(mailFromArchivesMap)) {
            return;
        }

        Map<Long, CrmOperationStatisticVo> statisticVoMap = statisticList.stream()
                .collect(Collectors.toMap(CrmOperationStatisticVo::getUserId, Function.identity()));
        // 遍历所有用户
        for (Map.Entry<Long, CrmOperationStatisticVo> entry : statisticVoMap.entrySet()) {
            Long userId = entry.getKey();
            List<MailUserMailFromVo> mailFroms = userMailFromsMap.getOrDefault(userId, new ArrayList<>());
            CrmOperationStatisticVo statisticVo = entry.getValue();
            Set<String> hasRelationFrom = Sets.newHashSet();
            for (MailUserMailFromVo mailFrom : mailFroms) {
                String[] froms = mailFrom.getFromAddress().split(StrPool.COMMA);
                for (String from : froms) {
                    MailFromArchivesVo archivesVo = mailFromArchivesMap.get(from);
                    if (Objects.nonNull(archivesVo) && Boolean.TRUE.equals(archivesVo.getIsArchives())) {
                        hasRelationFrom.add(from);
                    }
                }
            }
            statisticVo.setMailCustomNumber((long) CollUtil.size(hasRelationFrom));
        }
    }

    /**
     * 客户运营统计导出
     *
     * @param request request
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<Page<CrmOperationStatisticVo>> exportOperationStatistic(CrmOperationStatisticReqVo request,
                                                                              HttpServletResponse response) {
        request.setPageNum(1);
        request.setPageSize(Integer.MAX_VALUE);
        BaseResult<Page<CrmOperationStatisticVo>> operationStatistic = this.getOperationStatistic(request);
        if (!operationStatistic.isSuccess()) {
            return operationStatistic;
        }
        List<CrmOperationStatisticVo> statisticData = operationStatistic.getData().getRecords();
        ExcelExportUtil.export("客户运营-统计分析", CrmOperationStatisticVo.class, statisticData, response);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户分布报表统计-按洲
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<List<CustomerAreaDistributionVo>> getDistributionStatistic(CrmOperationStatisticReqVo request) {

        // 1、查询所有的洲
        List<DownListVo> continents = areaService.continents();
        // 2、组装数据
        List<CustomerAreaDistributionVo> resultList = Lists.newArrayList();
        for (DownListVo vo : continents) {
            CustomerAreaDistributionVo distributionVo = new CustomerAreaDistributionVo(vo.getId(), vo.getValue());
            resultList.add(distributionVo);
        }

        // 3、查询当前登录用户 授权范围内用户所分管的客户ids
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCustomerIds = customerBaseService.getAuthCustomerIds(user, request);
        if (CollUtil.isEmpty(authCustomerIds)) {
            return BaseResult.ofSuccess(resultList);
        }

        request.setCustomerIds(authCustomerIds);
        request.setOrgId(user.getOrgId());
        List<CustomerAreaDistributionVo> distributionVos = baseMapper.getDistributionStatistic(request);
        Map<Long, CustomerAreaDistributionVo> distributionVoMap = distributionVos.stream()
                .collect(Collectors.toMap(CustomerAreaDistributionVo::getAreaId, Function.identity()));

        // 4、组装数据
        for (CustomerAreaDistributionVo vo : resultList) {
            CustomerAreaDistributionVo distributionVo = distributionVoMap.get(vo.getAreaId());
            if (Objects.nonNull(distributionVo)) {
                BeanUtil.copyProperties(distributionVo, vo);
            }
        }
        return BaseResult.ofSuccess(resultList);
    }

    /**
     * 客户分布报表统计-按国家
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<List<CustomerAreaDistributionVo>> getDistributionStatisticByCountry(
            CrmOperationStatisticReqVo request) {
        // 1、按条件查询当前用户的数据权限范围
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCustomerIds = customerBaseService.getAuthCustomerIds(user, request);
        if (CollUtil.isEmpty(authCustomerIds)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        request.setCustomerIds(authCustomerIds);
        request.setOrgId(user.getOrgId());
        return BaseResult.ofSuccess(baseMapper.getDistributionStatisticByCountry(request));
    }

    /**
     * 客户来源分析统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    public BaseResult<List<CustomerAreaDistributionVo>> getSourceStatistic(CrmOperationStatisticReqVo request) {
        // 1、按条件查询当前用户的数据权限范围
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCustomerIds = customerBaseService.getAuthCustomerIds(user, request);

        // 2、查询辅助资料设置的客户来源信息
        Map<Long, String> auxiliaryMap = sysAuxiliaryService.customerSourceMap();

        // 3、 查询汇总数据
        List<CustomerAreaDistributionVo> distributionVos = Lists.newArrayList();
        if (CollUtil.isNotEmpty(authCustomerIds)) {
            request.setCustomerIds(authCustomerIds);
            request.setOrgId(user.getOrgId());
            distributionVos = baseMapper.getSourceStatistic(request);
        }
        // 4、 组装数据
        Map<Long, CustomerAreaDistributionVo> distributionVoMap = distributionVos.stream()
                .collect(Collectors.toMap(CustomerAreaDistributionVo::getAreaId, Function.identity()));
        List<CustomerAreaDistributionVo> resultList = Lists.newArrayList();
        auxiliaryMap.forEach((key, value) -> {
            CustomerAreaDistributionVo vo = new CustomerAreaDistributionVo(key, value);
            CustomerAreaDistributionVo distributionVo = distributionVoMap.get(key);
            if (Objects.nonNull(distributionVo)) {
                vo.setDealCount(distributionVo.getDealCount());
                vo.setAllCount(distributionVo.getAllCount());
            }
            resultList.add(vo);
        });
        if (distributionVoMap.containsKey(-1L)) {
            CustomerAreaDistributionVo distributionVo = distributionVoMap.get(-1L);
            distributionVo.setAreaName("其他");
            resultList.add(distributionVo);
        }
        return BaseResult.ofSuccess(resultList);
    }

    /**
     * 客户分类统计
     *
     * @param request 筛选条件
     * @return 客户分类统计
     */
    public BaseResult<CrmCustomerTypeStatisticVo> getCrmTypeStatistic(CrmTypeStatisticReqVo request) {
        log.info("crm type statistic：{}", request);
        SecurityUserInfo user = SecurityUtil.getUser();
        request.setOrgId(user.getOrgId());
        CrmCustomerTypeStatisticVo result = new CrmCustomerTypeStatisticVo();
        // 1、按条件查询当前用户的数据权限范围
        List<Long> authUserIds = userAuthScopeService.getAuthScopeUserIdsByCondition(user, request);
        if (CollUtil.isEmpty(authUserIds)) {
            return BaseResult.ofSuccess();
        }
        // 2、按照数据范围查询客户数据
        List<Long> authCustomerIds = crmChargeUserService.getCustomerIdsByUserIds(authUserIds, user.getOrgId());
        log.info("crm type statistic authCustomerIds：{}", authCustomerIds);
        // 3.如果是公海或全部，再查询公海客户（需要考虑系统参数：公海客户是否仅团队范围可见）
        if (request.getCrmType() == 0 || request.getCrmType() == 2) {
            // 3.1、查询未全部客户
            List<Long> openSeaCrmIds = crmStatOpenSeaService.getOpenSeaCrmIds(authUserIds);
            // 3.2、合并数据
            if (CollUtil.isNotEmpty(openSeaCrmIds)) {
                authCustomerIds.addAll(openSeaCrmIds);
            }
        }
        if (CollUtil.isEmpty(authCustomerIds)) {
            return BaseResult.ofSuccess();
        }
        List<CrmCountReportDataVo> dataVos = baseMapper.getCrmData(request, CollUtil.newHashSet(authCustomerIds));
        if (CollUtil.isEmpty(dataVos)) {
            return BaseResult.ofSuccess();
        }
        extracted(dataVos, result);

        return BaseResult.ofSuccess(result);
    }

    private static void extracted(List<CrmCountReportDataVo> dataVos, CrmCustomerTypeStatisticVo result) {
        //按地理区域分类
        Map<Long, List<CrmCountReportDataVo>> regionMap = dataVos.stream().collect(Collectors.groupingBy(CrmCountReportDataVo::getRegion));
        // 根据regionMap计算结果并设置给result对象的regionReportVos属性
        result.setRegionReportVos(CollUtil.trans(regionMap.keySet(), r -> {
            // 获取当前区域对应的crmCountReportDataVos列表
            List<CrmCountReportDataVo> crmCountReportDataVos = regionMap.get(r);
            // 如果crmCountReportDataVos列表非空
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(crmCountReportDataVos.get(0).getRegionName());
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            // 如果crmCountReportDataVos列表为空，则返回null
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());

        //按客户等级分类
        Map<Integer, List<CrmCountReportDataVo>> levelMap = dataVos.stream().collect(Collectors.groupingBy(CrmCountReportDataVo::getCustomerLevel));
        // 设置result对象的levelReportVos属性值
        result.setLevelReportVos(CollUtil.trans(levelMap.keySet(), r -> {
            // 获取当前key对应的value值
            List<CrmCountReportDataVo> crmCountReportDataVos = levelMap.get(r);
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(CustomerLevelEnum.getLevelByValue(r));
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());

        //按客户来源分类 :
        Map<Long, List<CrmCountReportDataVo>> sourceMap = dataVos.stream().filter(c -> ObjectUtil.isNotNull(c.getCustomerSource()))
                .collect(Collectors.groupingBy(CrmCountReportDataVo::getCustomerSource));
        // 根据sourceMap中的键集合transformation为List<CrmCountReportDataVo>，并进行判断处理
        result.setSourceReportVos(CollUtil.trans(sourceMap.keySet(), r -> {
            // 获取当前r对应的List<CrmCountReportDataVo>集合
            List<CrmCountReportDataVo> crmCountReportDataVos = sourceMap.get(r);
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(crmCountReportDataVos.get(0).getCustomerSourceName());
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());

        //按客户类型分类
        Map<String, List<CrmCountReportDataVo>> typeMap = dataVos.stream().collect(Collectors.groupingBy(CrmCountReportDataVo::getCustomerType));
        //获取客户类型字典map
        Map<String, String> customerTypeNameMap = DictUtils.selectDictByType(DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        // 设置result的typeReportVos属性为typeMap键值对应的值的列表
        result.setTypeReportVos(CollUtil.trans(typeMap.keySet(), r -> {
            // 获取typeMap中键对应的值的列表
            List<CrmCountReportDataVo> crmCountReportDataVos = typeMap.get(r);
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(customerTypeNameMap.getOrDefault(r, crmCountReportDataVos.get(0).getCustomerTypeName()));
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());

        //按业务类型分类
        Map<Long, List<CrmCountReportDataVo>> businessTypeMap = dataVos.stream().filter(c -> ObjectUtil.isNotNull(c.getBusinessType()))
                .collect(Collectors.groupingBy(CrmCountReportDataVo::getBusinessType));
        // 根据业务类型Map生成报表数据
        result.setBusinessTypeReportVos(CollUtil.trans(businessTypeMap.keySet(), r -> {
            // 获取当前业务类型的统计数据列表
            List<CrmCountReportDataVo> crmCountReportDataVos = businessTypeMap.get(r);
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(crmCountReportDataVos.get(0).getBusinessTypeName());
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                // 计算报告对象的占比，将统计数据列表的大小除以数据列表的大小，并转换为百分比
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());

        //按跟进状态分类
        Map<String, List<CrmCountReportDataVo>> traceStatusMap = dataVos.stream()
                .collect(Collectors.groupingBy(CrmCountReportDataVo::getTraceStatusName));
        // 根据traceStatusMap计算TraceStatusReportVos，并将其赋值给result的traceStatusReportVos列表
        result.setTraceStatusReportVos(CollUtil.trans(traceStatusMap.keySet(), r -> {
            // 获取当前r对应的crmCountReportDataVos列表
            List<CrmCountReportDataVo> crmCountReportDataVos = traceStatusMap.get(r);
            if (CollUtil.isNotEmpty(crmCountReportDataVos)) {
                CrmCustomerTypeStatisticVo.CrmTypeReportVo crmTypeReportVo = new CrmCustomerTypeStatisticVo.CrmTypeReportVo();
                crmTypeReportVo.setName(r);
                crmTypeReportVo.setCount(crmCountReportDataVos.size());
                crmTypeReportVo.setPercent(BigDecimal.valueOf(NumberUtil.div(crmCountReportDataVos.size(),
                        dataVos.size(), NumberConstants.TWO, RoundingMode.HALF_UP)));
                return crmTypeReportVo;
            }
            return null;
        }).stream().filter(ObjectUtil::isNotNull).toList());
    }

    /**
     * 客户跟进方式统计
     *
     * @param request 查询条件
     * @return #{@link CrmContactRecordStatisticVo}
     */
    public BaseResult<CrmContactRecordStatisticVo> getFollowUpStatistic(CrmOperationStatisticReqVo request) {
        CrmContactRecordStatisticVo result = new CrmContactRecordStatisticVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUserListVo> authUsers = userAuthScopeService.getAuthScopeUserByCondition(user, request);
        if (CollUtil.isEmpty(authUsers)) {
            return BaseResult.ofSuccess(result);
        }

        // 1、查询当前用户的数据权限范围
        Map<Long, SysUserListVo> userListVoMap = authUsers.stream()
                .collect(Collectors.toMap(SysUserListVo::getUserId, Function.identity()));
        List<Long> userIds = userListVoMap.keySet().stream().toList();
        // 2、查询时间段内授权范围内人员的客户跟进记录
        List<CrmUserContactRecordVo> statisticVos = crmContactRecordService.getRecordByUserIds(userIds, request);
        List<CrmContactRecordUserVo> resultList = getUserCrmCount(statisticVos, authUsers, userIds);

        // 用户数据
        result.setUserRecords(resultList);
        // 成交数据
        result.setDealRecord(getCrmTotalVo(statisticVos, ExportDataTypeEnum.TRANSACTION_STATUS));
        // 总数据
        result.setTotalRecord(getCrmTotalVo(statisticVos, ExportDataTypeEnum.ALL_CUSTOMER_STATUS));
        return BaseResult.ofSuccess(result);
    }


    /**
     * 客户跟进方式统计导出
     *
     * @param request  查询条件
     * @param response 响应
     * @throws IOException IO异常
     */
    public void followUpStatisticExport(CrmOperationStatisticReqVo request, HttpServletResponse response)
            throws IOException {
        ExcelUtil.setMetaData(response);
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysUserListVo> authUsers = userAuthScopeService.getAuthScopeUserByCondition(user, request);
        List<CrmContactRecordUserVo> resultList = new ArrayList<>();
        if (CollUtil.isNotEmpty(authUsers)) {
            // 1、查询当前用户的数据权限范围
            Map<Long, SysUserListVo> userListVoMap = authUsers.stream()
                    .collect(Collectors.toMap(SysUserListVo::getUserId, Function.identity()));
            List<Long> userIds = userListVoMap.keySet().stream().toList();
            // 2、查询时间段内授权范围内人员的客户跟进记录
            List<CrmUserContactRecordVo> statisticVos = crmContactRecordService.getRecordByUserIds(userIds, request);
            resultList = getUserCrmCount(statisticVos, authUsers, userIds);
        }

        // 标题
        List<List<String>> heads = getHeads();

        // 数据
        List<List<Object>> datas = getDatas(resultList);

        EasyExcelFactory.write(response.getOutputStream())
                .head(heads)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("客户跟进方式统计")
                .doWrite(datas);
        ExcelUtil.close(null, response);
    }

    /**
     * 获取用户的跟进统计数据
     *
     * @param statisticVos 待跟进记录
     * @param userIds      用户id
     * @param authUsers    用户信息
     * @return 统计结果
     */
    private List<CrmContactRecordUserVo> getUserCrmCount(List<CrmUserContactRecordVo> statisticVos,
                                                         List<SysUserListVo> authUsers, List<Long> userIds) {
        // 1、查询当前用户的数据权限范围
        Map<Long, List<CrmUserContactRecordVo>> statisticMap = statisticVos.stream()
                .collect(Collectors.groupingBy(CrmUserContactRecordVo::getUserId));
        List<SysUserDeptRespVo> userDeptList = sysDeptService
                .getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), Sets.newHashSet(userIds));
        List<CrmContactRecordUserVo> resultList = Lists.newArrayList();

        for (SysUserListVo authUser : authUsers) {
            List<CrmUserContactRecordVo> crmUserContactRecordVos = statisticMap
                    .getOrDefault(authUser.getUserId(), Lists.newArrayList());

            // 更新数量
            CrmContactRecordTotalVo totalVo = getCrmContactRecordTotalVo(crmUserContactRecordVos);
            CrmContactRecordUserVo crmContactRecordUserVo =
                    BeanUtil.copyProperties(totalVo, CrmContactRecordUserVo.class);
            crmContactRecordUserVo.setUserId(authUser.getUserId());
            crmContactRecordUserVo.setUserName(authUser.getRealName());

            crmContactRecordUserVo.setDeptNames(StringUtils.EMPTY);
            SysUserDeptRespVo sysUserDeptRespVo = userDeptList.stream()
                    .filter(us -> Objects.equals(us.getUserId(), authUser.getUserId()))
                    .findFirst().orElse(null);
            if (Objects.nonNull(sysUserDeptRespVo) && CollUtil.isNotEmpty(sysUserDeptRespVo.getDepts())) {
                String deptNames = sysUserDeptRespVo.getDepts().stream()
                        .map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA));
                crmContactRecordUserVo.setDeptNames(deptNames);
            }

            resultList.add(crmContactRecordUserVo);
        }
        return resultList;
    }

    /**
     * 获取跟进记录的统计数据
     *
     * @param crmUserContactRecordVos 跟进记录
     * @return 统计结果
     */
    private CrmContactRecordTotalVo getCrmContactRecordTotalVo(List<CrmUserContactRecordVo> crmUserContactRecordVos) {
        Map<String, String> dictTypeMap =
                sysDictTypeService.selectDictByType(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        CrmContactRecordTotalVo result = new CrmContactRecordTotalVo();
        for (Map.Entry<String, String> entry : dictTypeMap.entrySet()) {
            result.addName(entry.getValue());
            long value = crmUserContactRecordVos.stream()
                    .filter(r -> StringUtils.equals(r.getFollowUpModeId(), entry.getKey()))
                    .map(CrmUserContactRecordVo::getCustomerId)
                    .count();
            result.addValue(value);
        }
        return result;
    }

    /**
     * 获取跟进记录的统计数据
     *
     * @param crmUserContactRecordVos 跟进记录
     * @param exportDataTypeEnum      类型
     * @return 统计结果
     */
    private CrmContactRecordTotalVo getCrmTotalVo(List<CrmUserContactRecordVo> crmUserContactRecordVos,
                                                  ExportDataTypeEnum exportDataTypeEnum) {
        Map<String, String> dictTypeMap =
                sysDictTypeService.selectDictByType(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        CrmContactRecordTotalVo result = new CrmContactRecordTotalVo();
        for (Map.Entry<String, String> entry : dictTypeMap.entrySet()) {
            result.addName(entry.getValue());

            long value = crmUserContactRecordVos.stream()
                    .filter(r -> StringUtils.equals(r.getFollowUpModeId(), entry.getKey()))
                    .filter(r -> Objects.equals(CustomerDealStatusEnum.CLOSED.getDealStatus(), r.getDealStatus()))
                    .map(CrmUserContactRecordVo::getCustomerId)
                    .distinct()
                    .count();

            if (Objects.equals(ExportDataTypeEnum.ALL_CUSTOMER_STATUS.getValue(), exportDataTypeEnum.getValue())) {
                value = crmUserContactRecordVos.stream()
                        .filter(r -> StringUtils.equals(r.getFollowUpModeId(), entry.getKey()))
                        .map(CrmUserContactRecordVo::getCustomerId)
                        .distinct()
                        .count();
            }
            result.addValue(value);
        }
        return result;
    }

    /**
     * 导出的列名称
     *
     * @return 列名称
     */
    private List<List<String>> getHeads() {
        List<List<String>> heads = Lists.newArrayList(
                Lists.newArrayList("用户名称"),
                Lists.newArrayList("所属部门")
        );
        Map<String, String> dictTypeMap =
                sysDictTypeService.selectDictByType(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        for (Map.Entry<String, String> entry : dictTypeMap.entrySet()) {
            heads.add(Lists.newArrayList(entry.getValue()));
        }
        return heads;
    }

    /**
     * 获取数据
     *
     * @param resultList 数据
     * @return 导出的数据
     */
    private List<List<Object>> getDatas(List<CrmContactRecordUserVo> resultList) {
        List<List<Object>> datas = Lists.newArrayList();
        for (CrmContactRecordUserVo crmContactRecordUserVo : resultList) {
            List<Object> data = new ArrayList<>();
            data.add(crmContactRecordUserVo.getUserName());
            data.add(crmContactRecordUserVo.getDeptNames());
            data.addAll(crmContactRecordUserVo.getValueList());
            datas.add(Lists.newArrayList(data));
        }
        return datas;
    }
}


