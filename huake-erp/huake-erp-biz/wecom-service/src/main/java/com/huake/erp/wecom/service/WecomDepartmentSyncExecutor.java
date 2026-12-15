package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomApiConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomDeptMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDept;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 企业微信部门镜像同步执行器。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomDepartmentSyncExecutor {

    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomCorpAppMapper corpAppMapper;
    @Resource
    private WecomDeptMapper deptMapper;

    /**
     * 全量读取应用可见范围内的企微部门并更新本地镜像。
     *
     * @param app         企微自建应用
     * @param accessToken 企微访问凭证
     * @param syncTaskId  全量任务标识；增量同步时为空
     * @return 成功处理的部门数量
     */
    public int execute(WecomCorpApp app, String accessToken, Long syncTaskId) {
        Map<String, Object> result = wecomApiClient.getDepartmentList(accessToken);
        List<Map<String, Object>> departments = wecomApiClient.list(result, "department");
        log.info("开始同步企微部门，corpAppId = {}, tenantId = {}, receivedCount = {}",
                app.getCorpAppId(), app.getTenantId(), departments.size());
        int count = 0;
        String rootDeptName = null;
        Date now = new Date();
        List<Long> wecomDeptIds = departments.stream()
                .map(data -> wecomApiClient.asLong(data.get("id")))
                .filter(id -> id != null)
                .distinct()
                .toList();
        Map<Long, WecomDept> existingByWecomId = new HashMap<>();
        if (!wecomDeptIds.isEmpty()) {
            for (WecomDept dept : deptMapper.selectByWecomDeptIds(
                    app.getCorpAppId(), wecomDeptIds, app.getTenantId())) {
                existingByWecomId.put(dept.getWecomDeptId(), dept);
            }
        }
        List<WecomDept> inserts = new ArrayList<>();
        List<WecomDept> updates = new ArrayList<>();
        for (Map<String, Object> data : departments) {
            Long wecomDeptId = wecomApiClient.asLong(data.get("id"));
            if (wecomDeptId == null) {
                continue;
            }
            Long parentWecomDeptId = wecomApiClient.asLong(data.get("parentid"));
            String deptName = wecomApiClient.asString(data.get("name"));
            WecomDept entity = existingByWecomId.get(wecomDeptId);
            boolean created = entity == null;
            if (entity == null) {
                entity = new WecomDept();
                entity.setDeptId(IdWorker.getId());
                entity.setCorpAppId(app.getCorpAppId());
                entity.setWecomDeptId(wecomDeptId);
                entity.setTenantId(app.getTenantId());
            }
            entity.setParentWecomDeptId(parentWecomDeptId);
            entity.setDeptName(deptName);
            entity.setDeptNameEn(wecomApiClient.asString(data.get("name_en")));
            entity.setDeptOrder(asInteger(data.get("order")));
            entity.setDeptStatus(0);
            entity.setRawData(wecomApiClient.toJson(data));
            entity.setLastSyncTime(now);
            entity.setLastSeenTaskId(syncTaskId);
            if (created) {
                prepareSystemInsert(entity);
                inserts.add(entity);
            } else {
                prepareSystemUpdate(entity);
                updates.add(entity);
            }
            if (WecomApiConstants.WECOM_ROOT_DEPT_ID == wecomDeptId
                    && parentWecomDeptId != null
                    && WecomApiConstants.WECOM_ROOT_PARENT_DEPT_ID == parentWecomDeptId
                    && deptName != null
                    && !deptName.isBlank()) {
                rootDeptName = deptName;
            }
            count++;
        }
        if (!inserts.isEmpty()) {
            deptMapper.insertDeptBatch(inserts);
        }
        if (!updates.isEmpty()) {
            deptMapper.updateDeptBatch(updates);
        }
        updateCorpNameFromRootDepartment(app, rootDeptName);
        log.info("企微部门同步完成，corpAppId = {}, tenantId = {}, syncedCount = {}",
                app.getCorpAppId(), app.getTenantId(), count);
        return count;
    }

    /**
     * 企微根部门名称即企业名称，部门全部保存成功后同步更新应用配置。
     */
    private void updateCorpNameFromRootDepartment(WecomCorpApp app, String rootDeptName) {
        if (rootDeptName == null || rootDeptName.isBlank()) {
            log.warn("企微部门同步结果中未找到有效根部门，跳过更新企业名称，corpAppId = {}, tenantId = {}, rootDeptId = {}, rootParentDeptId = {}",
                    app.getCorpAppId(), app.getTenantId(),
                    WecomApiConstants.WECOM_ROOT_DEPT_ID,
                    WecomApiConstants.WECOM_ROOT_PARENT_DEPT_ID);
            return;
        }
        Date updateTime = new Date();
        int updated = corpAppMapper.updateCorpName(
                app.getCorpAppId(), app.getTenantId(), rootDeptName,
                CommonConstants.SYSTEM_BY, updateTime);
        if (updated == 0) {
            log.error("根据企微根部门更新企业名称失败，corpAppId = {}, tenantId = {}, corpName = {}",
                    app.getCorpAppId(), app.getTenantId(), rootDeptName);
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        app.setCorpName(rootDeptName);
        log.info("根据企微根部门更新企业名称完成，corpAppId = {}, tenantId = {}, corpName = {}",
                app.getCorpAppId(), app.getTenantId(), rootDeptName);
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

    private Integer asInteger(Object value) {
        return value == null || String.valueOf(value).isBlank()
                ? null : Integer.valueOf(String.valueOf(value));
    }
}
