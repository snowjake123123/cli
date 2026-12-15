package com.huake.erp.wms.migration.model;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 单一完整来源组的全有或全无成本补修计划。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
public class MigrationCostRepairPlan {
    /**
     * 对象审计结果。
     */
    private final InventoryRepairItemRespDto result = new InventoryRepairItemRespDto();
    /**
     * 公共层原值 CAS 扣减。
     */
    private final List<Map<String, Object>> layerUpdates = new ArrayList<>();
    /**
     * 复制完整来源元数据的新专项层。
     */
    private final List<Map<String, Object>> layerInserts = new ArrayList<>();
    /**
     * 公共和已有专项池原值 CAS。
     */
    private final List<Map<String, Object>> poolUpdates = new ArrayList<>();
    /**
     * 缺失专项池。
     */
    private final List<Map<String, Object>> poolInserts = new ArrayList<>();
    /**
     * 历史证据专用 CAS，不变更有效量额版本。
     */
    private final List<Map<String, Object>> evidenceUpdates = new ArrayList<>();
    /**
     * 已证明的算法金额和原载荷CAS订正；原业务金额保持不变。
     */
    private final List<Map<String, Object>> settlementUpdates = new ArrayList<>();
    /**
     * 已证明的历史成本层创建流水引用；只改来源，不变更任何量额。
     */
    private final List<Map<String, Object>> layerSourceUpdates = new ArrayList<>();
    /**
     * 已由原调出、原实收及冻结映射共同证明的在途仓别纠正，与成本引用共用原页回执。
     */
    private final List<Map<String, Object>> transitIdentityUpdates = new ArrayList<>();
    /**
     * 独立来源的全部诊断；不替代整组原子性校验。
     */
    private final List<JSONObject> issues = new ArrayList<>();

    /**
     * 保存事实诊断，缺少的值保留 NULL，不补造历史证据。
     *
     * @param code        原因码
     * @param sourceId    来源身份
     * @param field       冲突字段
     * @param targetValue 目标实际值
     * @param sourceValue 来源实际值
     * @param suggestion  后续核查建议
     */
    public void issue(String code, Object sourceId, String field, Object targetValue, Object sourceValue, String suggestion) {
        JSONObject issue = new JSONObject();
        issue.put("code", code);
        issue.put("sourceId", sourceId);
        issue.put("field", field);
        issue.put("targetValue", targetValue);
        issue.put("sourceValue", sourceValue);
        issue.put("suggestion", suggestion);
        if (!issues.contains(issue)) {
            issues.add(issue);
        }
    }

    /**
     * 合并诊断到原审计载荷，保留原前后事实字段。
     */
    public void attachIssues() {
        JSONObject after = result.getAfterPayload() == null ? new JSONObject() : JSON.parseObject(result.getAfterPayload());
        after.put("issues", issues);
        result.setAfterPayload(JSON.toJSONString(after, JSONWriter.Feature.WriteNulls));
    }
}
