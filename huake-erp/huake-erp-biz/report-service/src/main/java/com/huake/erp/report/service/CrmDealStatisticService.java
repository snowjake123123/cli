package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.huake.erp.business.vo.req.crm.CrmDealStatisticReqVo;
import com.huake.erp.business.vo.resp.crm.CrmCustomerDealStatisticRespVo;
import com.huake.erp.business.vo.resp.crm.CrmDealStatisticCountRespVo;
import com.huake.erp.business.vo.resp.crm.CrmDealStatisticRespVo;
import com.huake.erp.business.vo.resp.crm.CrmStatisticCountRespVo;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.CrmDealStatisticMapper;
import com.huake.erp.user.entity.SysUser;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 成交客户分析表服务类
 *
 * @author heyangyang
 * @since 2025-05-15
 */

@Service
public class CrmDealStatisticService {

    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private UserReportPermissionService userReportPermissionService;
    @Resource
    private CrmDealStatisticMapper crmDealStatisticMapper;

    private static final int TOP_N = 10;
    private static final String DEFAULT_NAME = "无来源";
    private static final String OTHER_NAME = "其他";

    /**
     * 成交客户分析表
     *
     * @param reqVo 请求参数
     * @return 返回成交客户分析表信息
     */
    public BaseResult<CrmDealStatisticRespVo> getDealStatistic(CrmDealStatisticReqVo reqVo) {
        userReportPermissionService.setParam(reqVo);
        setParam(reqVo);

        // 获取客户数据
        List<CrmCustomerDealStatisticRespVo> dealStatistic = crmDealStatisticMapper.getDealStatistic(reqVo);

        CrmDealStatisticRespVo crmDealStatisticRespVo = new CrmDealStatisticRespVo();
        if (CollUtil.isEmpty(dealStatistic)) {
            return BaseResult.ofSuccess(crmDealStatisticRespVo);
        }

        // 客户id
        List<Long> customerIdList = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getCustomerId).toList();
        // 查询的主营行业信息
        List<String> mainIndustryList = crmDealStatisticMapper.getMainIndustry(customerIdList);

        // 组装数据
        assemblyData(crmDealStatisticRespVo, dealStatistic, mainIndustryList);

        return BaseResult.ofSuccess(crmDealStatisticRespVo);
    }

    /**
     * 组装返回的数据
     *
     * @param crmDealStatisticRespVo 返回数据
     * @param dealStatistic          客户数据调整
     * @param mainIndustryList       主营行业数据
     */
    private void assemblyData(CrmDealStatisticRespVo crmDealStatisticRespVo, List<CrmCustomerDealStatisticRespVo> dealStatistic,
                              List<String> mainIndustryList) {
        // 获取国家信息
        Map<String, Long> countryGroup = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getCountryName).filter(StringUtils::isNotBlank)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setCountry(createStatisticRespVo(countryGroup));

        // 获取客户来源
        Map<String, Long> customerSourceGroup = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getCustomerSourceName)
                .map(str -> StringUtils.isBlank(str) ? DEFAULT_NAME : str)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setCustomerSource(createStatisticRespVo(customerSourceGroup));

        // 关注产品
        Map<String, Long> attentionProductGroup = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getFocusProduct)
                .flatMap(item -> Stream.of(item.split(StrPool.COMMA)))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setAttentionProduct(createStatisticRespVo(attentionProductGroup));

        // 主营行业
        Map<String, Long> mainBusinessIndustryGroup = mainIndustryList.stream()
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setMainBusinessIndustry(createStatisticRespVo(mainBusinessIndustryGroup));

        // 客户类型
        Map<String, Long> customerTypeGroup = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getCustomerTypeName)
                .map(str -> StringUtils.isBlank(str) ? DEFAULT_NAME : str)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setCustomerType(createStatisticRespVo(customerTypeGroup));

        // 业务类型
        Map<String, Long> businessTypeGroup = dealStatistic.stream().map(CrmCustomerDealStatisticRespVo::getBusinessTypeName)
                .map(str -> StringUtils.isBlank(str) ? DEFAULT_NAME : str)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        crmDealStatisticRespVo.setBusinessType(createStatisticRespVo(businessTypeGroup));
    }

    /**
     * 获取返回数据
     *
     * @param group 分组后的数据
     * @return 返回数据
     */
    private CrmDealStatisticCountRespVo createStatisticRespVo(Map<String, Long> group) {
        // 客户来源(国家信息)
        CrmDealStatisticCountRespVo statistic = new CrmDealStatisticCountRespVo();
        // 1. 分组并计算数量
        // 2. 计算总数
        long totalCount = group.values().stream().mapToLong(Long::longValue).sum();
        // 3. 转换为列表并按数量降序排序
        List<Map.Entry<String, Long>> sortedEntries = group.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .toList();

        // 设置前10的数据
        List<CrmStatisticCountRespVo> top10CountryList = Lists.newArrayList();
        long otherCount = 0L;
        for (Map.Entry<String, Long> entry : sortedEntries) {
            BigDecimal percentage = new BigDecimal(entry.getValue())
                    .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                    .divide(BigDecimal.valueOf(totalCount), NumberConstants.TWO, RoundingMode.HALF_UP);
            if (top10CountryList.size() < TOP_N) {
                CrmStatisticCountRespVo statisticCountRespVo = new CrmStatisticCountRespVo();
                statisticCountRespVo.setName(entry.getKey());
                statisticCountRespVo.setCount(Math.toIntExact(entry.getValue()));
                statisticCountRespVo.setProportion(percentage);
                top10CountryList.add(statisticCountRespVo);
                continue;
            }
            otherCount += entry.getValue();
        }
        statistic.setStatisticList(top10CountryList);

        // 国家其他信息
        if (otherCount > 0) {
            BigDecimal percentage = new BigDecimal(otherCount)
                    .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                    .divide(BigDecimal.valueOf(totalCount), NumberConstants.TWO, RoundingMode.HALF_UP);
            CrmStatisticCountRespVo otherData = new CrmStatisticCountRespVo();
            otherData.setName(OTHER_NAME);
            otherData.setCount(Math.toIntExact(otherCount));
            otherData.setProportion(percentage);
            statistic.setOtherData(otherData);
        }
        return statistic;
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    private void setParam(CrmDealStatisticReqVo reqVo) {
        // 存在传入的用户信息则不查询公海
        if (CollUtil.isNotEmpty(reqVo.getUserIdList())) {
            reqVo.setOpenPool(false);
        }

        // 部门数据获取
        if (CollUtil.isNotEmpty(reqVo.getDeptIdList()) && CollUtil.isEmpty(reqVo.getUserIdList())) {
            List<SysUser> userList = userReportPermissionService.getQueryUserIds(reqVo);
            if (CollUtil.isNotEmpty(userList)) {
                List<Long> userIdList = userList.stream().map(SysUser::getUserId).toList();
                reqVo.setUserIdList(userIdList);
            } else {
                reqVo.setUserIdList(Collections.singletonList(-1L));
            }
        }

        // 校验是否查询公海客户
        if (Boolean.TRUE.equals(reqVo.getOpenPool())) {
            List<Long> allDeptIds = Lists.newArrayList(crmOpenPoolService.getAllDeptIds());
            if (CollUtil.isNotEmpty(reqVo.getDeptIdList()) && CollUtil.isEmpty(allDeptIds)) {
                allDeptIds = reqVo.getDeptIdList();
            } else if (CollUtil.isNotEmpty(reqVo.getDeptIdList()) && CollUtil.isNotEmpty(allDeptIds)) {
                allDeptIds = allDeptIds.stream().filter(deptId -> reqVo.getDeptIdList().contains(deptId)).toList();
                // 没有可查询的部门信息
                if (CollUtil.isEmpty(allDeptIds)) {
                    reqVo.setOpenPool(false);
                }
            }
            reqVo.setDeptIdList(allDeptIds);
        }

    }
}
