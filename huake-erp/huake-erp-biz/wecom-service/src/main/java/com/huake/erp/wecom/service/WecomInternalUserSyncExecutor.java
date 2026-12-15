package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomDeptMapper;
import com.huake.erp.wecom.dao.WecomInternalUserBindMapper;
import com.huake.erp.wecom.dao.WecomInternalUserDeptMapper;
import com.huake.erp.wecom.dao.WecomInternalUserMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDept;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.entity.WecomInternalUserBind;
import com.huake.erp.wecom.entity.WecomInternalUserDept;
import com.huake.erp.wecom.entity.WecomOrgBind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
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
 * 企业微信内部员工及员工部门关系同步执行器。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomInternalUserSyncExecutor {

    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomDeptMapper deptMapper;
    @Resource
    private WecomInternalUserMapper internalUserMapper;
    @Resource
    private WecomInternalUserDeptMapper internalUserDeptMapper;
    @Resource
    private WecomInternalUserBindMapper internalUserBindMapper;

    /**
     * 同步企微内部员工及其部门关系。
     *
     * <p>手机号和邮箱仅在企微实际返回对应字段时以明文保存。</p>
     *
     * @param orgBind     ERP组织与企微组织绑定
     * @param app         企微自建应用
     * @param accessToken 企微访问凭证
     * @param syncTaskId  全量任务标识；增量同步时为空
     * @return 成功处理的员工数量
     */
    public int execute(WecomOrgBind orgBind, WecomCorpApp app, String accessToken, Long syncTaskId) {
        Map<String, Object> userList = wecomApiClient.getSimpleUserList(accessToken, 1L);
        Set<String> userIds = new LinkedHashSet<>();
        for (Map<String, Object> simpleUser : wecomApiClient.list(userList, "userlist")) {
            String userId = wecomApiClient.asString(simpleUser.get("userid"));
            if (userId != null && !userId.isBlank()) {
                userIds.add(userId);
            }
        }
        log.info("开始同步企微内部员工，orgBindId = {}, corpAppId = {}, tenantId = {}, receivedCount = {}",
                orgBind.getOrgBindId(), app.getCorpAppId(), app.getTenantId(), userIds.size());
        Map<String, WecomInternalUser> existingByWecomUserId = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (WecomInternalUser internalUser : internalUserMapper.selectByWecomUserIds(
                    app.getCorpAppId(), new ArrayList<>(userIds), app.getTenantId())) {
                existingByWecomUserId.put(internalUser.getWecomUserId(), internalUser);
            }
        }

        Date now = new Date();
        int count = 0;
        int mobileReturnedCount = 0;
        int emailReturnedCount = 0;
        int avatarReturnedCount = 0;
        int genderReturnedCount = 0;
        int aliasReturnedCount = 0;
        int positionReturnedCount = 0;
        for (String userId : userIds) {
            Map<String, Object> data = wecomApiClient.getUser(accessToken, userId);
            WecomInternalUser entity = existingByWecomUserId.get(userId);
            boolean created = entity == null;
            // 激活状态: 1=已激活，2=已禁用，4=未激活，5=退出企业。
            Integer memberStatus = asInteger(data.get("status"));
            if (memberStatus == 4) {
                log.warn("企微内部员工 {} 未激活，跳过同步", userId);
                continue;
            }
            if (entity == null) {
                entity = new WecomInternalUser();
                entity.setInternalUserId(IdWorker.getId());
                entity.setCorpAppId(app.getCorpAppId());
                entity.setWecomUserId(userId);
                entity.setTenantId(app.getTenantId());
                entity.setSensitiveAuthStatus(0);
            }
            entity.setUserName(wecomApiClient.asString(data.get("name")));
            if (data.containsKey("alias")) {
                entity.setAlias(wecomApiClient.asString(data.get("alias")));
                aliasReturnedCount++;
            }
            if (data.containsKey("position")) {
                entity.setPosition(wecomApiClient.asString(data.get("position")));
                positionReturnedCount++;
            }
            if (data.containsKey("avatar")) {
                entity.setAvatarUrl(wecomApiClient.asString(data.get("avatar")));
                avatarReturnedCount++;
            }
            if (data.containsKey("gender")) {
                entity.setGender(asInteger(data.get("gender")));
                genderReturnedCount++;
            }
            entity.setMemberStatus(asInteger(data.get("status")));
            // 已禁用或已激活，都设置为在职 未激活 退出企业 设置为离职
            entity.setIsActive((Integer.valueOf(1).equals(entity.getMemberStatus()) || Integer.valueOf(2).equals(entity.getMemberStatus())) ? 1 : 0);
            if (data.containsKey("mobile")) {
                entity.setMobile(wecomApiClient.asString(data.get("mobile")));
                mobileReturnedCount++;
            }
            if (data.containsKey("email")) {
                entity.setEmail(wecomApiClient.asString(data.get("email")));
                emailReturnedCount++;
            }
            entity.setRawData(wecomApiClient.toJson(data));
            entity.setLastSyncTime(now);
            entity.setLastSeenTaskId(syncTaskId);
            if (created) {
                prepareSystemInsert(entity);
                internalUserMapper.insertInternalUser(entity);
            } else {
                prepareSystemUpdate(entity);
                internalUserMapper.updateInternalUser(entity);
            }

            syncInternalUserDepartments(entity, app.getCorpAppId(), data);
            ensureInternalUserBind(orgBind, entity);
            count++;
        }
        log.info("企微内部员工同步完成，orgBindId = {}, corpAppId = {}, tenantId = {}, syncedCount = {}, "
                        + "mobileReturnedCount = {}, emailReturnedCount = {}, avatarReturnedCount = {}, "
                        + "genderReturnedCount = {}, aliasReturnedCount = {}, positionReturnedCount = {}",
                orgBind.getOrgBindId(), app.getCorpAppId(), app.getTenantId(), count,
                mobileReturnedCount, emailReturnedCount, avatarReturnedCount, genderReturnedCount,
                aliasReturnedCount, positionReturnedCount);
        if (count > 0 && mobileReturnedCount == 0) {
            log.warn("企微内部员工同步未收到任何手机号字段。新建自建/代开发应用调用/user/get默认不返回手机、邮箱、头像、性别等敏感字段；"
                            + "请在企微管理端完成管理员授权，并由员工通过OAuth手工授权后重新同步。corpAppId = {}, tenantId = {}, syncedCount = {}",
                    app.getCorpAppId(), app.getTenantId(), count);
        }
        return count;
    }

    /**
     * 根据成员的部门、部门内排序和负责人标识更新员工部门镜像关系。
     */
    private void syncInternalUserDepartments(
            WecomInternalUser internalUser, Long corpAppId, Map<String, Object> userData) {
        List<Long> departmentIds = longList(userData.get("department"));
        if (departmentIds.isEmpty()) {
            return;
        }
        Map<Long, WecomDept> deptByWecomId = new HashMap<>();
        for (WecomDept dept : deptMapper.selectByWecomDeptIds(
                corpAppId, departmentIds, internalUser.getTenantId())) {
            deptByWecomId.put(dept.getWecomDeptId(), dept);
        }
        List<Integer> orders = integerList(userData.get("order"));
        List<Integer> leaders = integerList(userData.get("is_leader_in_dept"));
        Long mainDeptId = null;
        for (int index = 0; index < departmentIds.size(); index++) {
            WecomDept dept = deptByWecomId.get(departmentIds.get(index));
            if (dept == null) {
                continue;
            }
            if (mainDeptId == null) {
                mainDeptId = dept.getDeptId();
            }
            WecomInternalUserDept relation = internalUserDeptMapper.selectRelation(
                    internalUser.getInternalUserId(), dept.getDeptId(), internalUser.getTenantId());
            boolean created = relation == null;
            if (relation == null) {
                relation = new WecomInternalUserDept();
                relation.setInternalUserDeptId(IdWorker.getId());
                relation.setInternalUserId(internalUser.getInternalUserId());
                relation.setWecomDeptId(dept.getDeptId());
                relation.setTenantId(internalUser.getTenantId());
            }
            relation.setDeptOrder(index < orders.size() ? orders.get(index) : null);
            relation.setIsLeader(index < leaders.size() ? leaders.get(index) : 0);
            if (created) {
                prepareSystemInsert(relation);
                internalUserDeptMapper.insertRelation(relation);
            } else {
                prepareSystemUpdate(relation);
                internalUserDeptMapper.updateRelation(relation);
            }
        }
        internalUser.setMainWecomDeptId(mainDeptId);
        internalUserMapper.updateMainDept(
                internalUser.getInternalUserId(), corpAppId, internalUser.getTenantId(),
                mainDeptId, CommonConstants.SYSTEM_BY, new Date());
    }

    /**
     * 为新同步员工创建待匹配关系，已存在记录不在同步过程中覆盖。
     */
    private void ensureInternalUserBind(
            WecomOrgBind orgBind, WecomInternalUser internalUser) {
        WecomInternalUserBind bind = internalUserBindMapper.selectByOrgAndInternalUser(
                orgBind.getOrgBindId(), internalUser.getInternalUserId(), orgBind.getTenantId());
        if (bind != null) {
            return;
        }
        bind = new WecomInternalUserBind();
        bind.setInternalUserBindId(IdWorker.getId());
        bind.setOrgBindId(orgBind.getOrgBindId());
        bind.setInternalUserId(internalUser.getInternalUserId());
        bind.setMatchStatus(WecomConstants.InternalUserMatchStatus.UNMATCHED.getValue());
        bind.setBindStatus(WecomConstants.InternalUserBindStatus.NONE.getValue());
        bind.setTenantId(orgBind.getTenantId());
        prepareSystemInsert(bind);
        try {
            internalUserBindMapper.insertInternalUserBind(bind);
        } catch (DuplicateKeyException duplicate) {
            log.info("企微员工绑定镜像已由其他同步任务创建，跳过重复插入：orgBindId = {}, internalUserId = {}",
                    orgBind.getOrgBindId(), internalUser.getInternalUserId());
        }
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

    private List<Long> longList(Object value) {
        if (!(value instanceof List<?>)) {
            return List.of();
        }
        return ((List<?>) value).stream()
                .map(item -> Long.valueOf(String.valueOf(item))).toList();
    }

    private List<Integer> integerList(Object value) {
        if (!(value instanceof List<?>)) {
            return List.of();
        }
        return ((List<?>) value).stream()
                .map(item -> Integer.valueOf(String.valueOf(item))).toList();
    }

    private Integer asInteger(Object value) {
        return value == null || String.valueOf(value).isBlank()
                ? null : Integer.valueOf(String.valueOf(value));
    }
}
