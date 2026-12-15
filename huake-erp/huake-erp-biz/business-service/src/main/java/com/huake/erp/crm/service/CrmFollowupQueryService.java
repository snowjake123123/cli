package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.enums.CrmFollowupReasonTypeEnum;
import com.huake.erp.crm.vo.CrmFollowupMailParticipantVo;
import com.huake.erp.i18n.constant.crm.I18nCrmParamsConstant;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmFollowupReasonRecordsPageReqVo;
import com.huake.erp.crm.vo.req.CrmFollowupReasonsReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmFollowupOwnerRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupReasonRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupReasonSummaryRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSourceRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRowVo;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.model.base.i18n.I18nField;
import com.huake.erp.model.base.i18n.I18nFieldProperty;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.CrmFollowupItemMapper;
import com.huake.erp.system.service.CrmFollowupSourceAccessService;
import com.huake.erp.system.service.CrmFollowupSettingsService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 客户商机待跟进原因查询与客户分页筛选处理。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Slf4j
@Service
public class CrmFollowupQueryService {

    @Resource
    private CrmFollowupSourceAccessService sourceAccessService;

    @Resource
    private CrmFollowupItemMapper followupItemMapper;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private MessageSource messageSource;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private CrmFollowupSettingsService followupSettingsService;

    /**
     * 校验并规范化五类原因筛选，装载该次查询共用的组织参数。
     *
     * @param request 客户动态分页条件
     * @return 是否按待跟进原因筛选
     */
    public boolean normalizeDynamicFilters(CrmCustomerBaseDynamicDataPageSelVo request) {
        if (request.getType() == null) {
            request.setType(2);
        }
        List<Integer> reasonTypes = request.getReasonTypes();
        List<Integer> legacyTypes = request.getFollowedUpTypeList();
        boolean hasReasonTypes = CollUtil.isNotEmpty(reasonTypes);
        boolean filterNewReasons = Boolean.TRUE.equals(request.getFollowedUp()) || hasReasonTypes || CollUtil.isNotEmpty(legacyTypes);
        prepareSettings(request);
        request.setReleaseHighSea(Boolean.TRUE.equals(request.getParams().get("followupOpenPool")));
        if (!filterNewReasons) {
            return false;
        }

        Set<Integer> newReasonSet = toReasonSet(reasonTypes);
        Set<Integer> legacyReasonSet = toReasonSetFromLegacy(legacyTypes);
        if (hasReasonTypes && CollUtil.isNotEmpty(legacyTypes) && !newReasonSet.equals(legacyReasonSet)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!hasReasonTypes && CollUtil.isNotEmpty(legacyTypes)) {
            newReasonSet = legacyReasonSet;
            request.setReasonTypes(new ArrayList<>(newReasonSet));
        } else if (Boolean.TRUE.equals(request.getFollowedUp()) && !hasReasonTypes) {
            newReasonSet = Arrays.stream(CrmFollowupReasonTypeEnum.values())
                    .map(CrmFollowupReasonTypeEnum::getValue)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            request.setReasonTypes(new ArrayList<>(newReasonSet));
        }
        if (hasReasonTypes) {
            request.setReasonTypes(new ArrayList<>(newReasonSet));
        }
        // 多选条件统一转成五类实时原因。
        request.setFollowedUpTypeList(null);
        return true;
    }

    /**
     * 为客户列表当前页批量补充原因摘要。
     *
     * @param request 已完成公共权限参数设置的客户动态分页条件
     * @param customerIds 当前页客户 ID
     * @return 客户 ID 到待跟进原因摘要的映射
     */
    public Map<Long, CrmFollowupSummaryRespVo> summaryByCustomer(
            CrmCustomerBaseDynamicDataPageSelVo request, List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Map.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<CrmFollowupSummaryRowVo> rows = followupItemMapper.selectSummaryRows(
                request, customerIds, simpleUser.getOrgId(), simpleUser.getTenantId());
        Map<Long, List<CrmFollowupSummaryRowVo>> customerRows = rows.stream()
                .collect(Collectors.groupingBy(CrmFollowupSummaryRowVo::getCustomerId, LinkedHashMap::new,
                        Collectors.toList()));
        Map<Long, CrmFollowupSummaryRespVo> result = new LinkedHashMap<>();
        customerRows.forEach((customerId, customerItems) ->
                result.put(customerId, buildSummary(customerItems)));
        return result;
    }

    /**
     * 为 ES 已选出的本页补齐实时释放日期，时间随本次请求的规则参数变化。
     *
     * @param request 已完成统一参数设置的待跟进查询
     * @param records 本页客户
     */
    public void fillPageReleaseDates(CrmCustomerBaseDynamicDataPageSelVo request, List<CrmCustomerListVo> records) {
        if (!Boolean.TRUE.equals(request.getReleaseHighSea()) || records.isEmpty()) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> ids = records.stream().map(CrmCustomerListVo::getCustomerId).toList();
        Map<Long, Date> dates = followupItemMapper.selectPageReleaseDates(request, ids, simpleUser.getOrgId(), simpleUser.getTenantId())
                .stream().filter(row -> row.getDeadlineAt() != null)
                .collect(Collectors.toMap(CrmFollowupSummaryRowVo::getCustomerId, CrmFollowupSummaryRowVo::getDeadlineAt));
        records.forEach(record -> record.setReleaseDate(dates.get(record.getCustomerId())));
    }

    /**
     * 查询指定客户当前权限范围内的待跟进原因分组。
     *
     * @param request 原因分组请求
     * @return 当前可见原因分组
     */
    public BaseResult<List<CrmFollowupReasonRespVo>> reasons(CrmFollowupReasonsReqVo request) {
        long startedAt = System.nanoTime();
        // 1. 准备当前用户的查询范围和组织参数。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CrmCustomerBaseDynamicDataPageSelVo scope = new CrmCustomerBaseDynamicDataPageSelVo();
        scope.setType(request.getScopeType());
        scope.setCurrentUserId(simpleUser.getUserId());
        scope.setUserId(simpleUser.getUserId());
        scope.setCustomerIds(List.of(request.getCustomerId()));
        crmCustomerBaseTwoService.setPageParam(scope);
        long scopeReadyAt = System.nanoTime();
        prepareSettings(scope);
        long settingsReadyAt = System.nanoTime();

        // 2. 查询原因摘要并组装返回结果。
        List<CrmFollowupSummaryRowVo> rows = followupItemMapper.selectSummaryRows(
                scope, scope.getCustomerIds(), simpleUser.getOrgId(), simpleUser.getTenantId());
        long queriedAt = System.nanoTime();
        List<CrmFollowupReasonRespVo> reasons = buildReasons(rows);
        long finishedAt = System.nanoTime();
        log.info("待跟进原因查询耗时 customerId={}, scopeType={}, scopeMs={}, settingsMs={}, mapperMs={}, buildMs={}, totalMs={}",
                request.getCustomerId(), request.getScopeType(), TimeUnit.NANOSECONDS.toMillis(scopeReadyAt - startedAt),
                TimeUnit.NANOSECONDS.toMillis(settingsReadyAt - scopeReadyAt), TimeUnit.NANOSECONDS.toMillis(queriedAt - settingsReadyAt),
                TimeUnit.NANOSECONDS.toMillis(finishedAt - queriedAt), TimeUnit.NANOSECONDS.toMillis(finishedAt - startedAt));
        return BaseResult.ofSuccess(reasons);
    }

    /**
     * 分页查询指定客户及原因类别下仍有效的来源记录。
     *
     * @param request 原因记录分页条件
     * @return 来源记录分页
     */
    public BaseResult<Page<CrmFollowupSourceRecordRespVo>> recordsPage(
            CrmFollowupReasonRecordsPageReqVo request) {
        // 1. 沿用客户与人员范围进行数据库分页。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        request.setCurrentUserId(simpleUser.getUserId());
        Page<CrmFollowupSourceRecordRespVo> page = new Page<>(request.getPageNum(), request.getPageSize());
        if (Objects.equals(request.getReasonType(), 5)) {
            prepareSettings(request);
            if (request.getParams().get("scheduleStartAt") == null) {
                return BaseResult.ofSuccess(page);
            }
            page = followupItemMapper.selectTeamScheduleRecordsPage(page, request, simpleUser.getOrgId());
        } else {
            page = followupItemMapper.selectRecordsPage(page, request, simpleUser.getOrgId());
        }
        // 2. 补齐日程完整内容、邮件姓名，并判断原模块查看能力。
        fillScheduleContent(page.getRecords());
        fillMailParticipants(page.getRecords(), request.getCustomerId(), simpleUser.getOrgId());
        fillViewCapabilities(page.getRecords());
        log.debug("查询待跟进来源记录完成，customerId={}, reasonType={}, count={}",
                request.getCustomerId(), request.getReasonType(), page.getRecords().size());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 服务端按当前组织装载查询配置，覆盖请求中同名的内部参数。
     */
    private void prepareSettings(PermissionParamVo request) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        followupSettingsService.prepare(request, user.getOrgId(), user.getTenantId());
    }

    /**
     * 日程内容沿用原模块的国际化转换，完整内容与轻量摘要分开返回。
     */
    private void fillScheduleContent(List<CrmFollowupSourceRecordRespVo> records) {
        i18nConverter.convertData(records, CrmFollowupSourceRecordRespVo::getScheduleContentI18n,
                CrmFollowupSourceRecordRespVo::setScheduleContent, UserLocaleContextHolder.getLocale().getLanguage());
        for (CrmFollowupSourceRecordRespVo record : records) {
            if (Objects.equals(record.getSourceType(), 4)) {
                record.setSummary(StringUtils.left(record.getScheduleContent(), 255));
            }
        }
    }

    /**
     * 邮件头可能只有邮箱，批量匹配客户联系人与邮箱所属人员后生成展示姓名。
     */
    private void fillMailParticipants(List<CrmFollowupSourceRecordRespVo> records, Long customerId, Long orgId) {
        List<CrmFollowupSourceRecordRespVo> mails = records.stream()
                .filter(record -> Objects.equals(record.getSourceType(), 2)).toList();
        Map<String, List<InternetAddress>> participants = mails.stream()
                .flatMap(record -> Stream.of(record.getMailFrom(), record.getMailTo()))
                .filter(StringUtils::isNotBlank).distinct()
                .collect(Collectors.toMap(value -> value, this::parseMailParticipants));
        List<String> addresses = participants.values().stream().flatMap(List::stream)
                .map(address -> address.getAddress().trim().toLowerCase(Locale.ROOT)).distinct().toList();
        if (addresses.isEmpty()) {
            return;
        }
        Map<String, String> names = followupItemMapper.selectMailParticipants(addresses, customerId, orgId).stream()
                .filter(participant -> StringUtils.isNotBlank(participant.getName()))
                .collect(Collectors.groupingBy(CrmFollowupMailParticipantVo::getAddress, LinkedHashMap::new,
                        Collectors.mapping(CrmFollowupMailParticipantVo::getName,
                                Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new),
                                        values -> String.join("、", values)))));
        for (CrmFollowupSourceRecordRespVo mail : mails) {
            mail.setMailFromName(mailParticipantNames(participants.getOrDefault(mail.getMailFrom(), List.of()),
                    names, mail.getMailFromName()));
            mail.setMailToName(mailParticipantNames(participants.getOrDefault(mail.getMailTo(), List.of()), names, null));
        }
    }

    /**
     * 使用邮件标准解析多收件人；旧摘要格式异常时保留可识别邮箱，不影响整页查询。
     */
    private List<InternetAddress> parseMailParticipants(String value) {
        try {
            List<InternetAddress> participants = new ArrayList<>();
            for (InternetAddress address : InternetAddress.parse(value, false)) {
                if (address.isGroup()) {
                    participants.addAll(Arrays.asList(address.getGroup(false)));
                } else {
                    participants.add(address);
                }
            }
            return participants;
        } catch (AddressException exception) {
            log.warn("待跟进邮件往来摘要格式异常，使用邮箱提取结果展示");
            return MailIdUtil.formatEmail(value).stream().map(address -> {
                InternetAddress participant = new InternetAddress();
                participant.setAddress(address);
                return participant;
            }).toList();
        }
    }

    /**
     * 优先展示档案姓名，其次使用原邮件姓名；无法确认时展示邮箱，不能用分管人冒充收件人。
     */
    private String mailParticipantNames(List<InternetAddress> participants, Map<String, String> names, String fromPerson) {
        String senderName = participants.size() == 1 ? fromPerson : null;
        String result = participants.stream().map(participant -> StringUtils.firstNonBlank(
                        names.get(participant.getAddress().trim().toLowerCase(Locale.ROOT)), senderName,
                        participant.getPersonal(), participant.getAddress()))
                .distinct().collect(Collectors.joining("、"));
        return StringUtils.defaultIfBlank(result, null);
    }

    /**
     * 建议和日程批量判断查看能力，邮件复用原模块入口。
     */
    private void fillViewCapabilities(List<CrmFollowupSourceRecordRespVo> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> guides = sourceAccessService.readable(records.stream().filter(record -> record.getSourceType() == 3)
                .map(CrmFollowupSourceRecordRespVo::getSourceId).distinct().toList(), 3);
        Set<Long> schedules = sourceAccessService.readable(records.stream().filter(record -> record.getSourceType() == 4)
                .map(CrmFollowupSourceRecordRespVo::getSourceId).distinct().toList(), 4);
        for (CrmFollowupSourceRecordRespVo record : records) {
            boolean canView = switch (record.getSourceType()) {
                // 邮件沿用原模块查看行为，不在客户商机额外计算正文权限。
                case 2 -> true;
                case 3 -> guides.contains(record.getSourceId());
                case 4 -> schedules.contains(record.getSourceId());
                default -> false;
            };
            record.setCanView(canView);
        }
    }

    private CrmFollowupSummaryRespVo buildSummary(List<CrmFollowupSummaryRowVo> rows) {
        Map<Integer, List<CrmFollowupSummaryRowVo>> byReason = rows.stream()
                .collect(Collectors.groupingBy(CrmFollowupSummaryRowVo::getReasonType, LinkedHashMap::new,
                        Collectors.toList()));
        CrmFollowupSummaryRespVo summary = new CrmFollowupSummaryRespVo();
        summary.setCategoryCount(byReason.size());
        if (byReason.size() == 1) {
            Map.Entry<Integer, List<CrmFollowupSummaryRowVo>> only = byReason.entrySet().iterator().next();
            summary.setSingleReason(buildSingleReason(only.getKey(), only.getValue()));
        }
        return summary;
    }

    private CrmFollowupReasonSummaryRespVo buildSingleReason(
            Integer reasonType, List<CrmFollowupSummaryRowVo> rows) {
        boolean legacyOnly = rows.stream().allMatch(row -> Boolean.TRUE.equals(row.getLegacyOnly()));
        CrmFollowupReasonSummaryRespVo reason = new CrmFollowupReasonSummaryRespVo();
        reason.setReasonType(reasonType);
        reason.setReasonName(reasonDisplayName(reasonType, rows));
        reason.setLegacyOnly(legacyOnly);
        if (!legacyOnly && isRecordReason(reasonType)) {
            reason.setRecordCount(rows.stream()
                    .filter(row -> !Boolean.TRUE.equals(row.getLegacyOnly()))
                    .map(CrmFollowupSummaryRowVo::getRecordCount)
                    .filter(Objects::nonNull)
                    .mapToLong(Long::longValue)
                    .sum());
        }
        return reason;
    }

    private List<CrmFollowupReasonRespVo> buildReasons(List<CrmFollowupSummaryRowVo> rows) {
        if (CollUtil.isEmpty(rows)) {
            return List.of();
        }
        Map<Integer, List<CrmFollowupSummaryRowVo>> byReason = rows.stream()
                .collect(Collectors.groupingBy(CrmFollowupSummaryRowVo::getReasonType, LinkedHashMap::new,
                        Collectors.toList()));
        List<CrmFollowupReasonRespVo> result = new ArrayList<>();
        for (Map.Entry<Integer, List<CrmFollowupSummaryRowVo>> entry : byReason.entrySet()) {
            List<CrmFollowupSummaryRowVo> owners = entry.getValue();
            boolean legacyOnly = owners.stream().allMatch(row -> Boolean.TRUE.equals(row.getLegacyOnly()));
            CrmFollowupReasonRespVo reason = new CrmFollowupReasonRespVo();
            reason.setReasonType(entry.getKey());
            reason.setReasonName(reasonDisplayName(entry.getKey(), owners));
            reason.setLegacyOnly(legacyOnly);
            if (!legacyOnly && isRecordReason(entry.getKey())) {
                reason.setRecordCount(owners.stream()
                        .filter(row -> !Boolean.TRUE.equals(row.getLegacyOnly()))
                        .map(CrmFollowupSummaryRowVo::getRecordCount)
                        .filter(Objects::nonNull)
                        .mapToLong(Long::longValue)
                        .sum());
            }
            reason.setOwners(buildOwners(owners));
            result.add(reason);
        }
        result.sort(Comparator.comparing((CrmFollowupReasonRespVo reason) -> byReason.get(reason.getReasonType()).stream()
                        .map(CrmFollowupSummaryRowVo::getLatestTriggeredAt).filter(Objects::nonNull)
                        .max(Comparator.naturalOrder()).orElse(null), Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    /**
     * 期限原因统一展示强开规则，天数沿用原配置，不计算实际已过天数。
     */
    private String reasonDisplayName(Integer reasonType, List<CrmFollowupSummaryRowVo> rows) {
        if (reasonType != 1 && reasonType != 2) {
            return reasonName(reasonType);
        }
        String names = rows.stream().map(this::deadlineReasonName).filter(name -> name != null && !name.isBlank())
                .distinct().collect(Collectors.joining("；"));
        return names.isEmpty() ? reasonName(reasonType) : names;
    }

    /**
     * 将期限原因转换为当前语言的两类强开规则文案，历史缺少天数时保留原文。
     *
     * @param row 当前可见的期限原因
     * @return 规则文案或可确认的历史原因文案
     */
    private String deadlineReasonName(CrmFollowupSummaryRowVo row) {
        String days = deadlineDays(row);
        if (days != null) {
            String key = row.getReasonType() == 1 ? "crm.followup.rule.no_followup" : "crm.followup.rule.no_order";
            return messageSource.getMessage(key, new Object[]{days}, UserLocaleContextHolder.getLocale());
        }
        return Boolean.TRUE.equals(row.getLegacyOnly()) ? row.getFollowedUpReason() : null;
    }

    /**
     * 新事项读取配置快照；旧标记读取原国际化参数中的 day，避免解析已翻译的原因字符串。
     *
     * @param row 当前可见的期限原因
     * @return 已确认的非负整数天数字符串，缺失或无效时为空
     */
    private String deadlineDays(CrmFollowupSummaryRowVo row) {
        if (!Boolean.TRUE.equals(row.getLegacyOnly())) {
            return row.getThresholdDays() != null && row.getThresholdDays() >= 0
                    ? row.getThresholdDays().toString() : null;
        }
        if (row.getFollowedUpReasonI18n() == null || row.getFollowedUpReasonI18n().getFieldList() == null) {
            return null;
        }
        return row.getFollowedUpReasonI18n().getFieldList().stream().filter(Objects::nonNull)
                .filter(field -> I18nCrmParamsConstant.CRM_DAY.equals(field.getFiled()))
                .map(I18nField::getProperty).filter(Objects::nonNull)
                .map(I18nFieldProperty::getValue).filter(Objects::nonNull)
                .filter(value -> value.matches("[0-9]+"))
                .findFirst().orElse(null);
    }

    /**
     * 原因面板按人员聚合。
     */
    private List<CrmFollowupOwnerRespVo> buildOwners(List<CrmFollowupSummaryRowVo> rows) {
        return rows.stream()
                .sorted(Comparator.comparing(CrmFollowupSummaryRowVo::getLatestTriggeredAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.groupingBy(CrmFollowupSummaryRowVo::getUserId, LinkedHashMap::new, Collectors.toList()))
                .values().stream().map(this::toOwner).toList();
    }

    /**
     * 组装同一原因下的人员信息，期限取查询已为该人员选出的规则。
     */
    private CrmFollowupOwnerRespVo toOwner(List<CrmFollowupSummaryRowVo> rows) {
        CrmFollowupSummaryRowVo row = rows.get(0);
        Integer reasonType = row.getReasonType();
        CrmFollowupOwnerRespVo owner = new CrmFollowupOwnerRespVo();
        owner.setUserId(row.getUserId());
        owner.setUserName(row.getUserName());
        Integer thresholdDays = row.getThresholdDays();
        if ((CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue().equals(reasonType)
                || CrmFollowupReasonTypeEnum.NO_ORDER.getValue().equals(reasonType))
                && thresholdDays != null && thresholdDays >= 0) {
            owner.setThresholdDays(thresholdDays);
        }
        if (isRecordReason(reasonType)
                && rows.stream().anyMatch(item -> !Boolean.TRUE.equals(item.getLegacyOnly()))) {
            owner.setRecordCount(rows.stream()
                    .filter(item -> !Boolean.TRUE.equals(item.getLegacyOnly()))
                    .map(CrmFollowupSummaryRowVo::getRecordCount)
                    .filter(Objects::nonNull).mapToLong(Long::longValue).sum());
        }
        owner.setWarningAt(rows.stream().map(CrmFollowupSummaryRowVo::getWarningAt)
                .filter(Objects::nonNull).min(Date::compareTo).orElse(null));
        owner.setDeadlineAt(rows.stream().map(CrmFollowupSummaryRowVo::getDeadlineAt)
                .filter(Objects::nonNull).min(Date::compareTo).orElse(null));
        return owner;
    }

    private Set<Integer> toReasonSet(List<Integer> reasonTypes) {
        if (CollUtil.isEmpty(reasonTypes)) {
            return new LinkedHashSet<>();
        }
        Set<Integer> result = new LinkedHashSet<>(reasonTypes);
        if (result.stream().anyMatch(value -> CrmFollowupReasonTypeEnum.getByValue(value) == null)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return result;
    }

    private Set<Integer> toReasonSetFromLegacy(List<Integer> legacyTypes) {
        if (CollUtil.isEmpty(legacyTypes)) {
            return new LinkedHashSet<>();
        }
        Set<Integer> result = new LinkedHashSet<>();
        for (Integer value : legacyTypes) {
            if (value == null) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            Integer reasonType = switch (value) {
                case 0, 1, 3 -> 1;
                case 2, 4 -> 2;
                case 6 -> 3;
                case 5 -> 4;
                case 7 -> 5;
                default -> null;
            };
            if (reasonType == null) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            result.add(reasonType);
        }
        return result;
    }

    private String reasonName(Integer reasonType) {
        CrmFollowupReasonTypeEnum reason = CrmFollowupReasonTypeEnum.getByValue(reasonType);
        Locale locale = UserLocaleContextHolder.getLocale();
        return messageSource.getMessage(reason.getI18nKey(), null, locale);
    }

    private boolean isRecordReason(Integer reasonType) {
        return reasonType >= 3 && reasonType <= 5;
    }
}
