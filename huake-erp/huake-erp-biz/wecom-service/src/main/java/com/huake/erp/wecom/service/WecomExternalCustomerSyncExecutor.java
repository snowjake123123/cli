package com.huake.erp.wecom.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomExternalCustomerFollowMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerMapper;
import com.huake.erp.wecom.dao.WecomInternalUserMapper;
import com.huake.erp.wecom.dto.ExternalFollowSyncResult;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.entity.WecomExternalCustomerFollow;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.entity.WecomOrgBind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 企业微信外部联系人及跟进关系同步执行器。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomExternalCustomerSyncExecutor {

    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomInternalUserMapper internalUserMapper;
    @Resource
    private WecomExternalCustomerMapper externalCustomerMapper;
    @Resource
    private WecomExternalCustomerFollowMapper externalCustomerFollowMapper;
    @Resource
    private WecomExternalCustomerRelationService externalCustomerRelationService;

    /**
     * 以企微跟进人为入口同步外部联系人和跟进关系。
     *
     * @param orgBind     ERP组织与企微组织绑定
     * @param app         企微自建应用
     * @param accessToken 企微访问凭证
     * @param syncTaskId  全量任务标识；增量同步时为空
     * @return 成功处理的外部联系人数量
     */
    public int execute(WecomOrgBind orgBind, WecomCorpApp app, String accessToken, Long syncTaskId) {
        Map<String, Object> followers = wecomApiClient.getFollowUserList(accessToken);
        List<String> followUserIds = wecomApiClient.stringList(followers, "follow_user");
        if (followUserIds.isEmpty()) {
            log.warn("企微客户跟进人列表为空，外部联系人不会同步。请检查自建应用是否已开通客户联系权限、是否配置为客户联系可调用应用，以及成员是否在应用可见范围内。corpAppId = {}, tenantId = {}, responseKeys = {}",
                    app.getCorpAppId(), app.getTenantId(), followers.keySet());
            return 0;
        }
        log.info("开始同步企微外部联系人，corpAppId = {}, tenantId = {}, followUserCount = {}",
                app.getCorpAppId(), app.getTenantId(), followUserIds.size());
        Set<String> externalUserIds = new LinkedHashSet<>();
        for (String userId : followUserIds) {
            Map<String, Object> externalList = wecomApiClient.getExternalUserList(accessToken, userId);
            List<String> userExternalIds = wecomApiClient.stringList(externalList, "external_userid");
            if (userExternalIds.isEmpty()) {
                log.info("企微跟进人未返回可同步的外部联系人，继续处理其他跟进人。corpAppId = {}, followUserId = {}",
                        app.getCorpAppId(), maskIdentifier(userId));
            } else {
                log.info("读取企微跟进人外部联系人列表，corpAppId = {}, followUserId = {}, receivedCount = {}",
                        app.getCorpAppId(), maskIdentifier(userId), userExternalIds.size());
            }
            externalUserIds.addAll(userExternalIds);
        }
        if (externalUserIds.isEmpty()) {
            log.warn("企微跟进人未返回任何外部联系人，corpAppId = {}, tenantId = {}, followUserCount = {}",
                    app.getCorpAppId(), app.getTenantId(), followUserIds.size());
            return 0;
        }
        log.info("企微外部联系人待同步集合已生成，corpAppId = {}, tenantId = {}, uniqueExternalCustomerCount = {}",
                app.getCorpAppId(), app.getTenantId(), externalUserIds.size());

        Map<String, WecomExternalCustomer> customerByExternalUserId = new HashMap<>();
        for (WecomExternalCustomer customer : externalCustomerMapper.selectByExternalUserIds(
                app.getCorpAppId(), new ArrayList<>(externalUserIds), app.getTenantId())) {
            customerByExternalUserId.put(customer.getExternalUserId(), customer);
        }
        Map<String, WecomInternalUser> internalUserByWecomUserId = new HashMap<>();
        for (WecomInternalUser internalUser : internalUserMapper.selectByWecomUserIds(
                app.getCorpAppId(), followUserIds, app.getTenantId())) {
            internalUserByWecomUserId.put(internalUser.getWecomUserId(), internalUser);
        }

        int count = 0;
        int followRelationCount = 0;
        for (String externalUserId : externalUserIds) {
            Map<String, Object> data =
                    wecomApiClient.getExternalContact(accessToken, externalUserId, null);
            Map<String, Object> contact = map(data.get("external_contact"));
            if (contact.isEmpty()) {
                log.warn("企微外部联系人详情缺少external_contact，跳过落库。corpAppId = {}, externalUserId = {}, responseKeys = {}",
                        app.getCorpAppId(), maskIdentifier(externalUserId), data.keySet());
                continue;
            }
            WecomExternalCustomer customer = customerByExternalUserId.get(externalUserId);
            boolean created = customer == null;
            if (customer == null) {
                customer = new WecomExternalCustomer();
                customer.setExternalCustomerId(IdWorker.getId());
                customer.setCorpAppId(app.getCorpAppId());
                customer.setExternalUserId(externalUserId);
                customer.setTenantId(app.getTenantId());
            }
            String oldMobile1 = customer.getMobile1();
            String oldMobile2 = customer.getMobile2();
            customer.setCustomerName(wecomApiClient.asString(contact.get("name")));
            customer.setCustomerType(asInteger(contact.get("type")));
            customer.setAvatarUrl(wecomApiClient.asString(contact.get("avatar")));
            customer.setGender(asInteger(contact.get("gender")));
            customer.setUnionId(wecomApiClient.asString(contact.get("unionid")));
            customer.setCorpName(wecomApiClient.asString(contact.get("corp_name")));
            customer.setCorpFullName(wecomApiClient.asString(contact.get("corp_full_name")));
            customer.setPosition(wecomApiClient.asString(contact.get("position")));
            customer.setExternalStatus(0);
            customer.setRawData(wecomApiClient.toJson(data));
            customer.setLastSyncTime(new Date());
            customer.setLastSeenTaskId(syncTaskId);
            if (created) {
                prepareSystemInsert(customer);
                externalCustomerMapper.insertExternalCustomer(customer);
            }

            ExternalFollowSyncResult followResult = syncExternalCustomerFollows(
                    customer, app, accessToken, externalUserId, data, syncTaskId,
                    internalUserByWecomUserId);
            List<String> mobiles = followResult.getMobiles();
            customer.setMobile1(CollUtil.size(mobiles) > 0 ? mobiles.get(0) : null);
            customer.setMobile2(CollUtil.size(mobiles) > 1 ? mobiles.get(1) : null);
            customer.setMobileSource(mobiles.isEmpty() ? null : "WECOM_REMARK_MOBILES");
            prepareSystemUpdate(customer);
            externalCustomerMapper.updateExternalCustomer(customer);
            if (created || !java.util.Objects.equals(oldMobile1, customer.getMobile1())
                    || !java.util.Objects.equals(oldMobile2, customer.getMobile2())) {
                externalCustomerRelationService.rematch(orgBind, customer);
            }
            followRelationCount += followResult.getSyncedFollowCount();
            count++;
        }
        log.info("企微外部联系人同步完成，corpAppId = {}, tenantId = {}, syncedCustomerCount = {}, syncedFollowRelationCount = {}",
                app.getCorpAppId(), app.getTenantId(), count, followRelationCount);
        return count;
    }

    /**
     * 分页读取外部联系人的全部跟进资料。
     */
    private ExternalFollowSyncResult syncExternalCustomerFollows(
            WecomExternalCustomer customer, WecomCorpApp app, String accessToken,
            String externalUserId, Map<String, Object> firstPage, Long syncTaskId,
            Map<String, WecomInternalUser> internalUserByWecomUserId) {
        Set<String> mobiles = new LinkedHashSet<>();
        int syncedFollowCount = 0;
        Map<String, Object> currentPage = firstPage;
        Set<String> processedCursors = new LinkedHashSet<>();
        int pageNumber = 1;
        while (true) {
            ExternalFollowSyncResult pageResult =
                    extractAndSyncFollows(customer, app, currentPage, syncTaskId,
                            internalUserByWecomUserId);
            mobiles.addAll(pageResult.getMobiles());
            syncedFollowCount += pageResult.getSyncedFollowCount();

            String nextCursor = wecomApiClient.asString(currentPage.get("next_cursor"));
            if (nextCursor == null || nextCursor.isBlank()) {
                break;
            }
            if (!processedCursors.add(nextCursor)) {
                log.error("企微外部联系人详情分页游标重复，停止继续请求以避免死循环。corpAppId = {}, externalUserId = {}, cursor = {}, pageNumber = {}",
                        app.getCorpAppId(), maskIdentifier(externalUserId),
                        maskIdentifier(nextCursor), pageNumber);
                throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID);
            }
            pageNumber++;
            log.info("继续读取企微外部联系人跟进资料分页，corpAppId = {}, externalUserId = {}, nextPageNumber = {}",
                    app.getCorpAppId(), maskIdentifier(externalUserId), pageNumber);
            currentPage =
                    wecomApiClient.getExternalContact(accessToken, externalUserId, nextCursor);
        }
        return new ExternalFollowSyncResult(
                mobiles.stream().limit(2).toList(), syncedFollowCount);
    }

    /**
     * 提取单页跟进资料，并将备注手机号列表以明文 JSON 保存。
     */
    private ExternalFollowSyncResult extractAndSyncFollows(
            WecomExternalCustomer customer, WecomCorpApp app,
            Map<String, Object> data, Long syncTaskId,
            Map<String, WecomInternalUser> internalUserByWecomUserId) {
        List<String> mobiles = new ArrayList<>();
        int syncedFollowCount = 0;
        for (Map<String, Object> follow : wecomApiClient.list(data, "follow_user")) {
            String wecomUserId = wecomApiClient.asString(follow.get("userid"));
            if (wecomUserId == null || wecomUserId.isBlank()) {
                log.warn("企微外部联系人跟进资料缺少userid，跳过该条跟进关系。corpAppId = {}, externalCustomerId = {}",
                        app.getCorpAppId(), customer.getExternalCustomerId());
                continue;
            }
            WecomInternalUser internalUser = internalUserByWecomUserId.get(wecomUserId);
            if (internalUser == null) {
                internalUser = internalUserMapper.selectByWecomUserId(
                        app.getCorpAppId(), wecomUserId, app.getTenantId());
                if (internalUser != null) {
                    internalUserByWecomUserId.put(wecomUserId, internalUser);
                }
            }
            if (internalUser == null) {
                log.warn("企微外部联系人跟进人未同步到内部员工镜像，跳过跟进关系。corpAppId = {}, externalCustomerId = {}, followUserId = {}",
                        app.getCorpAppId(), customer.getExternalCustomerId(),
                        maskIdentifier(wecomUserId));
                continue;
            }
            WecomExternalCustomerFollow relation =
                    externalCustomerFollowMapper.selectRelation(
                            customer.getExternalCustomerId(),
                            internalUser.getInternalUserId(), app.getTenantId());
            boolean created = relation == null;
            if (relation == null) {
                relation = new WecomExternalCustomerFollow();
                relation.setExternalCustomerFollowId(IdWorker.getId());
                relation.setExternalCustomerId(customer.getExternalCustomerId());
                relation.setInternalUserId(internalUser.getInternalUserId());
                relation.setTenantId(app.getTenantId());
            }
            relation.setRemark(wecomApiClient.asString(follow.get("remark")));
            relation.setDescription(wecomApiClient.asString(follow.get("description")));
            relation.setRemarkCorpName(
                    wecomApiClient.asString(follow.get("remark_corp_name")));
            relation.setAddWay(asInteger(follow.get("add_way")));
            relation.setFollowCreateTime(new Date(asInteger(follow.get("createtime")) * 1000L));
            relation.setFollowStatus(WecomConstants.ExternalCustomerFollowStatus.NORMAL.getValue());
            relation.setTagsJson(wecomApiClient.toJson(follow.get("tags")));
            relation.setLastSeenTaskId(syncTaskId);
            List<String> followMobiles = stringList(follow.get("remark_mobiles"));
            relation.setRemarkMobilesJson(wecomApiClient.toJson(followMobiles));
            relation.setLastSyncTime(new Date());
            if (created) {
                prepareSystemInsert(relation);
                externalCustomerFollowMapper.insertRelation(relation);
            } else {
                prepareSystemUpdate(relation);
                externalCustomerFollowMapper.updateRelation(relation);
            }
            mobiles.addAll(followMobiles);
            syncedFollowCount++;
        }
        return new ExternalFollowSyncResult(
                new ArrayList<>(new LinkedHashSet<>(mobiles))
                        .stream().limit(2).toList(),
                syncedFollowCount);
    }

    private void prepareSystemInsert(BaseModel model) {
        Date now = new Date();
        model.setDeleteFlag(CommonConstants.ZERO);
        model.setCreateBy(CommonConstants.SYSTEM_BY);
        model.setCreateTime(now);
        model.setUpdateBy(CommonConstants.SYSTEM_BY);
        model.setUpdateTime(now);
    }

    private void prepareSystemUpdate(BaseModel model) {
        model.setUpdateBy(CommonConstants.SYSTEM_BY);
        model.setUpdateTime(new Date());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : Map.of();
    }

    private List<String> stringList(Object value) {
        if (!(value instanceof List<?>)) {
            return List.of();
        }
        return ((List<?>) value).stream()
                .map(String::valueOf)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private Integer asInteger(Object value) {
        return value == null || String.valueOf(value).isBlank()
                ? null : Integer.valueOf(String.valueOf(value));
    }

    private String maskIdentifier(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.length() <= 4) {
            return "***";
        }
        return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
    }
}
