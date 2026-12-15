package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmDuplicateGroupItemMapper;
import com.huake.erp.crm.dao.CrmDuplicateGroupMapper;
import com.huake.erp.crm.dao.CrmMergeRelationMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmDuplicateGroup;
import com.huake.erp.crm.entity.CrmDuplicateGroupItem;
import com.huake.erp.crm.entity.CrmMergeRelation;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.CrmDuplicateGroupDetailReqVo;
import com.huake.erp.crm.vo.req.CrmDuplicateGroupReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateGroupDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateGroupRespVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateOverviewRespVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 重复客户服务
 *
 * @author lwk
 * @since 2026-03-05
 */
@Slf4j
@Service
public class CrmDuplicateService extends ServiceImpl<CrmDuplicateGroupMapper, CrmDuplicateGroup> {

    public static final String LAST_SCAN_TIME_KEY = "crm:duplicate:lastScanTime:%s:%s";

    @Resource
    private CrmDuplicateGroupItemMapper groupItemMapper;
    @Resource
    private CrmMergeRelationMapper mergeRelationMapper;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmOpenPoolDeptRelationService crmOpenPoolDeptRelationService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取概览统计
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 概览统计数据
     */
    public BaseResult<CrmDuplicateOverviewRespVo> getOverview(Long orgId, Long tenantId) {
        CrmDuplicateOverviewRespVo overview = baseMapper.selectOverview(orgId, tenantId);
        if (overview == null) {
            overview = new CrmDuplicateOverviewRespVo();
            overview.setTotalGroups(0);
            overview.setHighRiskCount(0);
            overview.setMediumRiskCount(0);
            overview.setTotalCustomers(0);
            overview.setPrivateSeaCount(0);
            overview.setPublicSeaCount(0);
        }
        // 获取上次扫描时间
        String lastScanTime = getLastScanTime(orgId, tenantId);
        overview.setLastScanTime(lastScanTime);
        // 计算私海/公海占比
        int total = overview.getTotalCustomers() != null ? overview.getTotalCustomers() : 0;
        int privateSea = overview.getPrivateSeaCount() != null ? overview.getPrivateSeaCount() : 0;
        int publicSea = overview.getPublicSeaCount() != null ? overview.getPublicSeaCount() : 0;
        if (total > 0) {
            overview.setPrivateSeaPercent(Math.round((float) privateSea * 100 / total));
            overview.setPublicSeaPercent(Math.round((float) publicSea * 100 / total));
        } else {
            overview.setPrivateSeaPercent(0);
            overview.setPublicSeaPercent(0);
        }

        // 合并客户数：总数、本月、上月
        Long mergeCount = mergeRelationMapper.selectCount(Wrappers.lambdaQuery());
        overview.setMergeCount(mergeCount);

        Date now = new Date();
        // 本月起始
        Date monthStart = DateUtil.beginOfMonth(now);
        Long mergeCountMonth = mergeRelationMapper.selectCount(
                Wrappers.<CrmMergeRelation>lambdaQuery()
                        .ge(CrmMergeRelation::getCreateDate, monthStart)
        );
        overview.setMergeCountMonth(mergeCountMonth);

        // 上月起始和结束
        Date lastMonthStart = DateUtil.beginOfMonth(DateUtil.offsetMonth(now, -1));
        Date lastMonthEnd = DateUtil.endOfMonth(DateUtil.offsetMonth(now, -1));
        Long mergeCountLastMonth = mergeRelationMapper.selectCount(
                Wrappers.<CrmMergeRelation>lambdaQuery()
                        .ge(CrmMergeRelation::getCreateDate, lastMonthStart)
                        .le(CrmMergeRelation::getCreateDate, lastMonthEnd)
        );
        overview.setMergeCountLastMonth(mergeCountLastMonth);

        // Top3 高频重复项
        List<CrmDuplicateOverviewRespVo.TopDuplicateItem> topItems = baseMapper.selectTopItems(orgId, tenantId);
        overview.setTopItems(topItems);
        return BaseResult.ofSuccess(overview);
    }

    /**
     * 分页查询冲突组列表（仅待处理 status=0）
     *
     * @param reqVo 分页查询条件
     * @return 冲突组分页数据
     */
    public BaseResult<Page<CrmDuplicateGroupRespVo>> getGroupList(CrmDuplicateGroupReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
        Page<CrmDuplicateGroup> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CrmDuplicateGroup> pageResult = baseMapper.selectGroupPage(page, reqVo);

        Page<CrmDuplicateGroupRespVo> resultPage = new Page<>(pageResult.getCurrent(), pageResult.getSize(), pageResult.getTotal());

        List<Long> groupIds = pageResult.getRecords().stream()
                .map(CrmDuplicateGroup::getGroupId)
                .collect(Collectors.toList());
        Map<Long, List<CrmDuplicateGroupRespVo.CustomerPreview>> previewsMap = getCustomerPreviewsBatch(groupIds, user.getOrgId(), user.getTenantId());

        List<CrmDuplicateGroupRespVo> records = pageResult.getRecords().stream().map(group -> {
            CrmDuplicateGroupRespVo vo = new CrmDuplicateGroupRespVo();
            vo.setGroupId(group.getGroupId());
            if (LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
                vo.setDuplicateField(group.getDuplicateFieldZn());
            } else {
                vo.setDuplicateField(group.getDuplicateFieldEn());
            }
            vo.setDuplicateValue(group.getDuplicateValue());
            vo.setCustomerCount(group.getCustomerCount());
            vo.setRiskLevel(group.getRiskLevel());
            vo.setProcessStatus(group.getProcessStatus());
            vo.setFoundTime(group.getFoundTime());
            vo.setDuplicateCode(group.getDuplicateCode());

            // 客户概览
            vo.setCustomerPreviews(previewsMap.getOrDefault(group.getGroupId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());
        resultPage.setRecords(records);
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 批量获取客户概览信息（所有客户名称 + 所有分管人）
     *
     * @param groupIds 冲突组ID列表
     * @return 客户概览Map (key: 冲突组ID, value: 客户概览列表)
     */
    private Map<Long, List<CrmDuplicateGroupRespVo.CustomerPreview>> getCustomerPreviewsBatch(List<Long> groupIds, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyMap();
        }

        List<CrmDuplicateGroupItem> items = groupItemMapper.selectItemsByGroupIds(groupIds);
        if (CollUtil.isEmpty(items)) {
            return Collections.emptyMap();
        }

        List<Long> customerIds = items.stream()
                .map(CrmDuplicateGroupItem::getCustomerId)
                .distinct()
                .collect(Collectors.toList());

        // 批量查询客户基础信息
        List<CrmCustomerBase> baseList = crmCustomerBaseService.getCustomerByCustomerIds(customerIds);
        Map<Long, CrmCustomerBase> baseMap = CollUtil.isEmpty(baseList) ? Collections.emptyMap() :
                baseList.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, b -> b));

        // 批量查询所有分管人
        List<CrmChargeUserVo> chargeUsers = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds, tenantId, orgId, null);
        Map<Long, String> chargeMap = CollUtil.isEmpty(chargeUsers) ? Collections.emptyMap() :
                chargeUsers.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                        Collectors.mapping(CrmChargeUserVo::getRealName, Collectors.joining("、"))));

        Map<Long, List<CrmDuplicateGroupRespVo.CustomerPreview>> resultMap = new HashMap<>();
        for (CrmDuplicateGroupItem item : items) {
            Long groupId = item.getGroupId();
            Long customerId = item.getCustomerId();

            CrmDuplicateGroupRespVo.CustomerPreview preview = new CrmDuplicateGroupRespVo.CustomerPreview();
            if (baseMap.containsKey(customerId)) {
                CrmCustomerBase base = baseMap.get(customerId);
                preview.setCustomerName(base.getCustomerName());
            }
            if (chargeMap.containsKey(customerId)) {
                preview.setChargeUserName(chargeMap.get(customerId));
            }
            resultMap.computeIfAbsent(groupId, k -> new ArrayList<>()).add(preview);
        }
        return resultMap;
    }

    /**
     * 获取冲突组详情（抽屉视图头信息）
     *
     * @param groupId 冲突组ID
     * @return 冲突组详情（不包含客户卡片）
     */
    public BaseResult<CrmDuplicateGroupDetailRespVo> getGroupDetail(Long groupId) {
        CrmDuplicateGroup group = this.getById(groupId);
        // 冲突组属于其它组织时按无数据处理，避免用其它组织的id查看冲突组
        if (group == null || !Objects.equals(group.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail("冲突组不存在");
        }

        CrmDuplicateGroupDetailRespVo detail = new CrmDuplicateGroupDetailRespVo();
        detail.setGroupId(group.getGroupId());
        detail.setDuplicateField(group.getDuplicateCode());
        detail.setDuplicateValue(group.getDuplicateValue());
        detail.setProcessStatus(group.getProcessStatus());

        CustomerConflictFieldEnum fieldEnum = CustomerConflictFieldEnum.getByFieldCode(group.getDuplicateCode());
        detail.setDuplicateFieldName(fieldEnum != null ? fieldEnum.getFieldName() : group.getDuplicateCode());

        return BaseResult.ofSuccess(detail);
    }

    /**
     * 获取冲突组内的客户卡片列表（支持滚动分页）
     *
     * @param reqVo 请求参数包含 groupId 和分页信息
     * @return 客户卡片分页列表
     */
    public BaseResult<Page<CrmDuplicateGroupDetailRespVo.CustomerCard>> getGroupCustomerCards(CrmDuplicateGroupDetailReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long groupId = reqVo.getGroupId();
        Page<CrmDuplicateGroupDetailRespVo.CustomerCard> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CrmDuplicateGroupDetailRespVo.CustomerCard> pageResult = groupItemMapper.selectCustomerPageByGroupId(page, groupId);

        List<CrmDuplicateGroupDetailRespVo.CustomerCard> cards = pageResult.getRecords();
        if (CollUtil.isEmpty(cards)) {
            return BaseResult.ofSuccess(pageResult);
        }

        List<Long> customerIds = cards.stream().map(CrmDuplicateGroupDetailRespVo.CustomerCard::getCustomerId).collect(Collectors.toList());

        // 1. 获取客户国家名称
        List<CrmCustomerDetail> details = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        Map<Long, String> countryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(details)) {
            String lang = UserLocaleContextHolder.getLocale().getLanguage();
            details.forEach(d -> countryMap.put(d.getCustomerId(), d.getLangCountryName(lang)));
        }

        // 2. 先获取所有分管人
        Map<Long, List<CrmChargeUserVo>> allChargeUserMap = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds)
                .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));

        // 3. 计算各个客户属于公海还是正常（包含私海/静默/黑名单通常适用公海或私海逻辑，此处依照标准处理）
        List<CrmDuplicateGroupDetailRespVo.CustomerCard> normalCards = cards.stream()
                .filter(c -> Objects.equals(c.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue()))
                .collect(Collectors.toList());
        List<CrmDuplicateGroupDetailRespVo.CustomerCard> publicCards = cards.stream()
                .filter(c -> Objects.equals(c.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue()))
                .collect(Collectors.toList());

        // 3.1 正常/私海客户 -> 通过关联的有效分管人取其部门
        Map<Long, List<SysDept>> normalDeptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(normalCards)) {
            Set<Long> userIds = new HashSet<>();
            normalCards.forEach(c -> {
                if (allChargeUserMap.containsKey(c.getCustomerId())) {
                    Set<Long> chargeUserIds = allChargeUserMap.get(c.getCustomerId()).stream().map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
                    if (CollUtil.isNotEmpty(chargeUserIds)) {
                        userIds.addAll(chargeUserIds);
                    }
                }
            });
            if (CollUtil.isNotEmpty(userIds)) {
                List<SysUserDeptRespVo> userDeptResps = sysDeptService.getUserDeptByUserIds(user.getOrgId(), userIds);
                normalDeptMap = userDeptResps.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts, (k1, k2) -> k1));
            }
        }
        // 3.2 公海客户 -> 通过 CrmOpenPoolDeptRelation 获取挂载的部门
        Map<Long, String> publicDeptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(publicCards)) {
            List<Long> publicCustomerIds = publicCards.stream().map(CrmDuplicateGroupDetailRespVo.CustomerCard::getCustomerId).collect(Collectors.toList());
            List<CrmOpenPoolDeptRelationVo> relations = crmOpenPoolDeptRelationService.getOpenPoolDeptsByCustomerIds(publicCustomerIds);
            if (CollUtil.isNotEmpty(relations)) {
                publicDeptMap = relations.stream().collect(Collectors.groupingBy(CrmOpenPoolDeptRelationVo::getCustomerId,
                        Collectors.mapping(CrmOpenPoolDeptRelationVo::getDeptName, Collectors.joining("、"))));
            }
        }

        // 4. 重组卡片详情
        for (CrmDuplicateGroupDetailRespVo.CustomerCard card : cards) {
            // 设置字典及国家
            card.setCountryName(countryMap.get(card.getCustomerId()));
            if (Objects.equals(card.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
                List<CrmChargeUserVo> chargeUsers = allChargeUserMap.getOrDefault(card.getCustomerId(), Collections.emptyList());
                String chargeUserNames = chargeUsers.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining("、"));
                card.setChargeUserName(chargeUserNames);
                Map<Long, List<SysDept>> finalNormalDeptMap = normalDeptMap;
                String deptNameStr = chargeUsers.stream()
                        .map(c -> finalNormalDeptMap.getOrDefault(c.getUserId(), Collections.emptyList()))
                        .flatMap(List::stream)
                        .collect(Collectors.collectingAndThen(Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(SysDept::getDeptId))), ArrayList::new))
                        .stream().map(SysDept::getDeptName).collect(Collectors.joining("、"));
                card.setDeptName(deptNameStr);
            } else if (Objects.equals(card.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue())) {
                String deptNameStr = publicDeptMap.getOrDefault(card.getCustomerId(), "");
                card.setDeptName(deptNameStr);
            }
        }
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 忽略冲突组
     *
     * @param groupId 冲突组ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> ignoreGroup(Long groupId) {
        CrmDuplicateGroup group = this.getById(groupId);
        if (group == null) {
            return BaseResult.ofFail("冲突组不存在");
        }

        group.setProcessStatus(1);
        this.updateById(group);

        groupItemMapper.update(new LambdaUpdateWrapper<CrmDuplicateGroupItem>()
                .set(CrmDuplicateGroupItem::getIgnoreTag, 1)
                .eq(CrmDuplicateGroupItem::getGroupId, groupId));

        return BaseResult.ofSuccess();
    }

    /**
     * 获取上次扫描时间
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 格式化的上次扫描时间字符串，无记录时返回null
     */
    public String getLastScanTime(Long orgId, Long tenantId) {
        String key = String.format(LAST_SCAN_TIME_KEY, orgId, tenantId);
        String value = RedisUtil.strGet(key);
        if (value != null) {
            long timestamp = Long.parseLong(value);
            return DateUtil.format(new Date(timestamp), DatePattern.NORM_DATE_FORMAT);
        }
        return null;
    }

    public BaseResult<Page<DownInfoListVo>> funnelDuplicateField(CrmDuplicateGroupReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
        reqVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
        Page<DownInfoListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownInfoListVo> pageResult = baseMapper.funnelDuplicateField(page, reqVo);
        return BaseResult.ofSuccess(pageResult);
    }
}
