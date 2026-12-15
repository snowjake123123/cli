package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignOperationTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailTemplateVariableEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignBasicInfoReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientSaveVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UMail营销活动收件人支撑服务
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Slf4j
@Service
public class EdmUmailCampaignRecipientSupportService {

    @Resource
    private EdmUmailCampaignGroupMemberMapper groupSnapshotMapper;

    @Resource
    private EdmUmailCampaignGroupMemberMapper campaignGroupMemberMapper;

    @Resource
    private EdmUmailCustomerGroupService edmUmailCustomerGroupService;

    /**
     * 按操作类型校验目标配置
     */
    public BaseResult<Void> validateCampaignTargetSelection(EdmUmailCampaignBasicInfoReq req,
                                                            EdmUmailCampaignOperationTypeEnum operationType) {
        if (!Objects.equals(operationType, EdmUmailCampaignOperationTypeEnum.NEXT_STEP)) {
            return BaseResult.ofSuccess();
        }
        boolean hasGroups = req != null && CollUtil.isNotEmpty(req.getGroupIds());
        boolean hasRecipients = req != null && hasConfiguredCustomRecipients(req.getCustomRecipients());
        if (hasGroups && hasRecipients) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_EXCLUSIVE_INVALID);
        }
        Integer recipientType = req == null ? null : req.getRecipientType();
        if (recipientType == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_REQUIRED);
        }
        if (Objects.equals(recipientType, 1)) {
            return hasGroups
                    ? BaseResult.ofSuccess()
                    : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_GROUP_EMPTY);
        }
        if (Objects.equals(recipientType, 2)) {
            return hasRecipients
                    ? BaseResult.ofSuccess()
                    : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_REQUIRED);
        }
        return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_REQUIRED);
    }

    /**
     * 是否存在有效的自定义收件人原始配置
     */
    public boolean hasConfiguredCustomRecipients(EdmUmailCampaignRecipientSaveVo customRecipients) {
        if (customRecipients == null) {
            return false;
        }
        if (CollUtil.isNotEmpty(customRecipients.getCustomerProfile())
                || CollUtil.isNotEmpty(customRecipients.getContactProfile())
                || CollUtil.isNotEmpty(customRecipients.getFollowUpProfile())
                || CollUtil.isNotEmpty(customRecipients.getInterestProfile())
                || CollUtil.isNotEmpty(customRecipients.getDealProfile())
                || CollUtil.isNotEmpty(customRecipients.getClueProfile())
                || CollUtil.isNotEmpty(customRecipients.getManualMembers())
                || CollUtil.isNotEmpty(customRecipients.getImportMembers())) {
            return true;
        }
        if (customRecipients.getCustomerMembers() != null
                && (Boolean.TRUE.equals(customRecipients.getCustomerMembers().getSelectAll())
                || CollUtil.isNotEmpty(customRecipients.getCustomerMembers().getDatas())
                || CollUtil.isNotEmpty(customRecipients.getCustomerMembers().getExcludeDatas())
                || Boolean.FALSE.equals(customRecipients.getCustomerMembers().getReFilter()))) {
            return true;
        }
        return customRecipients.getClueMembers() != null
                && (Boolean.TRUE.equals(customRecipients.getClueMembers().getSelectAll())
                || CollUtil.isNotEmpty(customRecipients.getClueMembers().getDatas())
                || CollUtil.isNotEmpty(customRecipients.getClueMembers().getExcludeDatas())
                || Boolean.FALSE.equals(customRecipients.getClueMembers().getReFilter()));
    }

    /**
     * 是否存在解析后的有效自定义收件人
     */
    public boolean hasValidCustomRecipients(List<EdmUmailCampaignRecipientReq> customRecipients) {
        if (CollUtil.isEmpty(customRecipients)) {
            return false;
        }
        for (EdmUmailCampaignRecipientReq customRecipient : customRecipients) {
            if (customRecipient != null && StrUtil.isNotBlank(customRecipient.getMail())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 启动前校验快照目标，只能是纯客群或纯收件人
     */
    public BaseResult<Void> validateSnapshotTargetSelection(List<EdmUmailCampaignGroupMember> snapshots) {
        if (CollUtil.isEmpty(snapshots)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_EMPTY);
        }
        boolean hasGroups = false;
        boolean hasRecipients = false;
        for (EdmUmailCampaignGroupMember snapshot : snapshots) {
            if (snapshot == null || StrUtil.isBlank(snapshot.getMail())) {
                continue;
            }
            if (snapshot.getGroupId() == null) {
                hasRecipients = true;
            } else {
                hasGroups = true;
            }
            if (hasGroups && hasRecipients) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TARGET_EXCLUSIVE_INVALID);
            }
        }
        if (!hasGroups && !hasRecipients) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_EMPTY);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 是否为客群发送模式
     */
    public boolean hasGroupSnapshots(List<EdmUmailCampaignGroupMember> snapshots) {
        if (CollUtil.isEmpty(snapshots)) {
            return false;
        }
        return snapshots.stream().anyMatch(snapshot -> snapshot != null && snapshot.getGroupId() != null);
    }

    /**
     * 统一计算活动总目标收件人数，口径与实际发送链路保持一致
     */
    public long countTargetRecipients(Long campaignId) {
        if (campaignId == null) {
            return 0L;
        }
        List<EdmUmailCampaignGroupMember> snapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignGroupMember::getId));
        return countTargetRecipients(snapshots);
    }

    /**
     * 统一计算目标收件人数：客群模式按跨客群去重后人数，自定义模式按邮箱去重后人数
     */
    public long countTargetRecipients(List<EdmUmailCampaignGroupMember> snapshots) {
        if (CollUtil.isEmpty(snapshots)) {
            return 0L;
        }
        if (hasGroupSnapshots(snapshots)) {
            return flattenOrderedGroupMemberMap(buildOrderedGroupMemberMap(snapshots)).size();
        }
        return distinctMembersByMail(snapshots).size();
    }

    public List<EdmUmailCampaignRecipientReq> filterNewRecipientsByOldData(Long campaignId,
                                                                           EdmUmailCampaignRecipientSaveVo req,
                                                                           List<EdmUmailCampaignRecipientReq> newRecipients) {
        if (CollUtil.isEmpty(newRecipients)) {
            return newRecipients;
        }

        boolean customerReFilter = req.getCustomerMembers() != null && Boolean.TRUE.equals(req.getCustomerMembers().getReFilter());
        boolean clueReFilter = req.getClueMembers() != null && Boolean.TRUE.equals(req.getClueMembers().getReFilter());

        List<Integer> retainSources = new ArrayList<>();
        if (!customerReFilter) {
            retainSources.add(1); // 1 = CUSTOMER
        }
        if (!clueReFilter) {
            retainSources.add(2); // 2 = CLUE
        }

        if (CollUtil.isEmpty(retainSources)) {
            return newRecipients;
        }

        List<EdmUmailCampaignGroupMember> oldSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
                        .isNull(EdmUmailCampaignGroupMember::getGroupId)
                        .in(EdmUmailCampaignGroupMember::getSource, retainSources)
        );

        if (CollUtil.isEmpty(oldSnapshots)) {
            return newRecipients;
        }

        Set<String> oldMails = oldSnapshots.stream()
                .filter(m -> StrUtil.isNotBlank(m.getMail()))
                .map(m -> m.getMail().trim().toLowerCase())
                .collect(Collectors.toSet());

        return newRecipients.stream()
                .filter(r -> {
                    if (StrUtil.isBlank(r.getMail())) {
                        return false;
                    }
                    return !oldMails.contains(r.getMail().trim().toLowerCase());
                })
                .collect(Collectors.toList());
    }

    /**
     * 重建客群快照
     */
    public void rebuildSnapshot(EdmUmailCampaign campaign, EdmUmailCampaignBasicInfoReq req, Integer oldRecipientType) {
        Long campaignId = campaign.getId();
        if (campaignId == null) {
            return;
        }

        // 仅删除需要更新/全量的快照，保留未重筛的老快照
        deleteSnapshotsForUpdate(campaignId, req, oldRecipientType);

        List<EdmUmailCampaignGroupMember> snapshots = buildSnapshots(campaignId, req.getCampaignRecipientReqs());

        // 如果没有需要保存的数据直接返回，否则由于上游已经处理好过滤了，这里直接全部插入即可
        batchInsertCampaignSnapshots(snapshots);
    }

    private void deleteSnapshotsForUpdate(Long campaignId, EdmUmailCampaignBasicInfoReq req, Integer oldRecipientType) {
        Integer newRecipientType = req.getRecipientType();

        // 只有「修改前=自定义(2) 且 修改后=自定义(2)」时，才走选择性删除（保留未重筛的老快照）
        if (Objects.equals(oldRecipientType, 2) && Objects.equals(newRecipientType, 2) && req.getCustomRecipients() != null) {
            EdmUmailCampaignRecipientSaveVo customRecipients = req.getCustomRecipients();
            boolean customerReFilter = customRecipients.getCustomerMembers() != null && Boolean.TRUE.equals(customRecipients.getCustomerMembers().getReFilter());
            boolean clueReFilter = customRecipients.getClueMembers() != null && Boolean.TRUE.equals(customRecipients.getClueMembers().getReFilter());

            if (customerReFilter) {
                groupSnapshotMapper.physicalDeleteByCondition(campaignId, List.of(1));
            }
            if (clueReFilter) {
                groupSnapshotMapper.physicalDeleteByCondition(campaignId, List.of(2));
            }
            // 手动+导入每次都重建
            groupSnapshotMapper.physicalDeleteByCondition(campaignId, List.of(3, 4));
        } else {
            // 类型发生变化、客群模式、或新建：全量物理清除旧快照
            groupSnapshotMapper.physicalDeleteByCampaignIds(List.of(campaignId));
        }
    }

    /**
     * 按邮箱去重，保留同一邮箱在活动中的首次出现记录
     */
    public List<EdmUmailCampaignGroupMember> distinctMembersByMail(List<EdmUmailCampaignGroupMember> members) {
        if (CollUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        Set<String> existMailSet = new HashSet<>();
        List<EdmUmailCampaignGroupMember> distinctMembers = new ArrayList<>();
        for (EdmUmailCampaignGroupMember member : members) {
            if (member == null || StrUtil.isBlank(member.getMail())) {
                continue;
            }
            String normalizedMail = StrUtil.trim(member.getMail()).toLowerCase();
            if (existMailSet.add(normalizedMail)) {
                distinctMembers.add(member);
            }
        }
        return distinctMembers;
    }

    /**
     * 构造去重后的收件邮箱列表
     */
    public List<String> buildDistinctEmailList(List<EdmUmailCampaignGroupMember> members) {
        return distinctMembersByMail(members).stream()
                .map(member -> StrUtil.trim(member.getMail()))
                .collect(Collectors.toList());
    }

    /**
     * 按客群创建时间升序组织客群成员，并在客群间做全局邮箱去重
     */
    public LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> buildOrderedGroupMemberMap(
            List<EdmUmailCampaignGroupMember> snapshots) {
        Map<Long, List<EdmUmailCampaignGroupMember>> rawGroupMemberMap = snapshots.stream()
                .filter(snapshot -> snapshot != null && snapshot.getGroupId() != null)
                .collect(Collectors.groupingBy(EdmUmailCampaignGroupMember::getGroupId,
                        LinkedHashMap::new, Collectors.toList()));
        LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(rawGroupMemberMap)) {
            return orderedGroupMemberMap;
        }

        List<Long> orderedGroupIds = sortGroupIdsByCreateTime(rawGroupMemberMap.keySet());
        Set<String> sentMailSet = new HashSet<>();
        for (Long groupId : orderedGroupIds) {
            List<EdmUmailCampaignGroupMember> rawMembers = rawGroupMemberMap.get(groupId);
            if (CollUtil.isEmpty(rawMembers)) {
                continue;
            }
            List<EdmUmailCampaignGroupMember> distinctMembers = new ArrayList<>();
            for (EdmUmailCampaignGroupMember rawMember : rawMembers) {
                if (rawMember == null || StrUtil.isBlank(rawMember.getMail())) {
                    continue;
                }
                String normalizedMail = StrUtil.trim(rawMember.getMail()).toLowerCase();
                if (sentMailSet.add(normalizedMail)) {
                    distinctMembers.add(rawMember);
                }
            }
            if (CollUtil.isNotEmpty(distinctMembers)) {
                orderedGroupMemberMap.put(groupId, distinctMembers);
            }
        }
        return orderedGroupMemberMap;
    }

    /**
     * 将按客群排序后的成员映射拍平成有序收件人列表，供智能优选按批次承接
     */
    public List<EdmUmailCampaignGroupMember> flattenOrderedGroupMemberMap(
            LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap) {
        if (orderedGroupMemberMap == null || orderedGroupMemberMap.isEmpty()) {
            return Collections.emptyList();
        }
        List<EdmUmailCampaignGroupMember> orderedRecipients = new ArrayList<>();
        for (List<EdmUmailCampaignGroupMember> members : orderedGroupMemberMap.values()) {
            if (CollUtil.isNotEmpty(members)) {
                orderedRecipients.addAll(members);
            }
        }
        return orderedRecipients;
    }

    /**
     * 构建 UMail 批量上传收件人行数据
     * 格式：邮箱;名称;性别;生日;手机;地区;var1;var2;...var10
     */
    public String buildRecipientLines(List<EdmUmailCampaignGroupMember> members,
                                      List<EdmUmailCampaignVariableConfig> variableConfigs,
                                      String senderName) {
        Map<Integer, String> varSlotMap = buildVarSlotMap(variableConfigs);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < members.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(buildRecipientLine(members.get(i), varSlotMap, senderName));
        }
        return sb.toString();
    }

    /**
     * 生成UMail文件导入所需的临时地址文件，避免大批量场景下长文本反复传输
     */
    public File buildRecipientTempFile(List<EdmUmailCampaignGroupMember> members,
                                       List<EdmUmailCampaignVariableConfig> variableConfigs,
                                       String senderName) {
        Map<Integer, String> varSlotMap = buildVarSlotMap(variableConfigs);
        try {
            Path tempFilePath = Files.createTempFile("umail-recipient-", ".txt");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFilePath, StandardCharsets.UTF_8)) {
                for (int i = 0; i < members.size(); i++) {
                    if (i > 0) {
                        writer.write("\n");
                    }
                    writer.write(buildRecipientLine(members.get(i), varSlotMap, senderName));
                }
            }
            return tempFilePath.toFile();
        } catch (IOException e) {
            log.error("生成UMail收件人导入文件失败", e);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
    }

    /**
     * 替换模板主题/正文中的变量占位符
     * 将 #变量名称# 替换为 {VAR1}（UMail模板变量格式）
     */
    public String replaceVariablePlaceholders(String text, List<EdmUmailCampaignVariableConfig> variableConfigs) {
        if (StrUtil.isBlank(text) || CollUtil.isEmpty(variableConfigs)) {
            return text;
        }
        String result = text;
        for (EdmUmailCampaignVariableConfig config : variableConfigs) {
            String code = StrUtil.trim(config.getCode());
            if (StrUtil.isBlank(code)) {
                continue;
            }
            // 将业务编码转为UMail变量编码（如 recipientNickname → var1）
            String umailVarCode = EdmUmailTemplateVariableEnum.getUmailVarByCode(code);
            if (StrUtil.isBlank(umailVarCode)) {
                log.warn("未知的变量编码，跳过占位符替换: code={}", code);
                continue;
            }
            String umailVar = buildUmailPlaceholder(umailVarCode);
            for (String placeholder : buildTemplatePlaceholders(config)) {
                result = result.replace(placeholder, umailVar);
            }
        }
        return result;
    }

    /**
     * 添加静态客群快照
     */
    private List<EdmUmailCampaignGroupMember> buildSnapshots(Long campaignId, List<EdmUmailCampaignRecipientReq> campaignRecipientReqs) {
        if (CollUtil.isEmpty(campaignRecipientReqs)) {
            return Collections.emptyList();
        }
        List<EdmUmailCampaignGroupMember> snapshots = new ArrayList<>();
        for (EdmUmailCampaignRecipientReq relation : campaignRecipientReqs) {
            if (StrUtil.isBlank(relation.getMail())) {
                continue;
            }
            EdmUmailCampaignGroupMember snapshot = new EdmUmailCampaignGroupMember();
            snapshot.setCampaignId(campaignId);
            snapshot.setGroupId(relation.getGroupId());
            snapshot.setSource(relation.getSource());
            snapshot.setMail(relation.getMail());
            snapshot.setName(relation.getName());
            snapshot.setSex(relation.getSex());
            snapshot.setDuty(relation.getDuty());
            snapshot.setCountry(relation.getCountry());
            snapshot.setDataId(relation.getDataId());
            snapshot.setDataName(relation.getDataName());
            snapshot.setDataStatus(relation.getDataStatus());
            snapshot.setMailType(relation.getMailType());
            snapshots.add(snapshot);
        }
        return snapshots;
    }

    /**
     * 统一保存活动快照
     */
    private void batchInsertCampaignSnapshots(List<EdmUmailCampaignGroupMember> snapshots) {
        if (CollUtil.isEmpty(snapshots)) {
            return;
        }
        List<List<EdmUmailCampaignGroupMember>> partition = ListUtil.partition(snapshots, 1000);
        for (List<EdmUmailCampaignGroupMember> campaignGroupMembers : partition) {
            campaignGroupMemberMapper.insertAllBatch(campaignGroupMembers);
        }
    }

    /**
     * 客群发送顺序按客群创建时间升序，创建时间相同按ID升序
     */
    private List<Long> sortGroupIdsByCreateTime(Set<Long> groupIds) {
        List<Long> orderedGroupIds = new ArrayList<>(groupIds);
        if (CollUtil.isEmpty(orderedGroupIds)) {
            return orderedGroupIds;
        }
        List<EdmUmailCustomerGroup> groups = edmUmailCustomerGroupService.listByIds(orderedGroupIds);
        Map<Long, EdmUmailCustomerGroup> groupMap = groups.stream()
                .collect(Collectors.toMap(EdmUmailCustomerGroup::getId, group -> group));
        orderedGroupIds.sort((leftGroupId, rightGroupId) ->
                compareGroupOrder(groupMap.get(leftGroupId), leftGroupId, groupMap.get(rightGroupId), rightGroupId));
        return orderedGroupIds;
    }

    /**
     * 比较客群发送顺序
     */
    private int compareGroupOrder(EdmUmailCustomerGroup leftGroup, Long leftGroupId,
                                  EdmUmailCustomerGroup rightGroup, Long rightGroupId) {
        Date leftCreateTime = leftGroup != null ? leftGroup.getCreateTime() : null;
        Date rightCreateTime = rightGroup != null ? rightGroup.getCreateTime() : null;
        if (leftCreateTime == null && rightCreateTime == null) {
            return leftGroupId.compareTo(rightGroupId);
        }
        if (leftCreateTime == null) {
            return 1;
        }
        if (rightCreateTime == null) {
            return -1;
        }
        int compareResult = leftCreateTime.compareTo(rightCreateTime);
        if (compareResult != 0) {
            return compareResult;
        }
        return leftGroupId.compareTo(rightGroupId);
    }

    /**
     * 构建单条收件人行
     * 邮箱;名称;性别;生日;手机;地区;var1;var2;...var10
     */
    private String buildRecipientLine(EdmUmailCampaignGroupMember member,
                                      Map<Integer, String> varSlotMap,
                                      String senderName) {
        StringBuilder line = new StringBuilder();
        line.append(sanitizeRecipientField(StrUtil.trim(member.getMail())));
        line.append(";");
        line.append(sanitizeRecipientField(member.getName()));
        line.append(";");
        line.append(sanitizeRecipientField(member.getSex()));
        line.append(";");
        line.append(";");
        line.append(";");
        line.append(sanitizeRecipientField(member.getCountry()));
        for (int slot = 1; slot <= 10; slot++) {
            line.append(";");
            String fieldName = varSlotMap.get(slot);
            if (StrUtil.isNotBlank(fieldName)) {
                line.append(sanitizeRecipientField(getMemberFieldValue(member, fieldName, senderName)));
            }
        }
        return line.toString();
    }

    /**
     * 将变量配置转换为 var槽位号→字段名 的映射
     * 通过枚举将业务编码（recipientNickname）转为UMail槽位号和收件人字段名
     */
    private Map<Integer, String> buildVarSlotMap(List<EdmUmailCampaignVariableConfig> variableConfigs) {
        Map<Integer, String> slotMap = new HashMap<>();
        if (CollUtil.isEmpty(variableConfigs)) {
            return slotMap;
        }
        for (EdmUmailCampaignVariableConfig config : variableConfigs) {
            String code = StrUtil.trim(config.getCode());
            EdmUmailTemplateVariableEnum varEnum = EdmUmailTemplateVariableEnum.getByCode(code);
            if (varEnum == null) {
                log.warn("未知的变量编码，跳过槽位映射: code={}", code);
                continue;
            }
            Integer slotNo = parseUmailVarSlotNo(varEnum.getUmailVar());
            if (slotNo == null) {
                log.warn("UMail变量编码格式不正确: {}", varEnum.getUmailVar());
                continue;
            }
            if (slotNo >= 1 && slotNo <= 10 && StrUtil.isNotBlank(varEnum.getFieldName())) {
                slotMap.put(slotNo, varEnum.getFieldName());
            }
        }
        return slotMap;
    }

    /**
     * 解析 UMail 变量槽位号，兼容 VAR1 / var1
     */
    private Integer parseUmailVarSlotNo(String umailVar) {
        if (StrUtil.isBlank(umailVar)) {
            return null;
        }
        String normalizedVar = StrUtil.trim(umailVar).toUpperCase(Locale.ROOT);
        if (!normalizedVar.startsWith("VAR")) {
            return null;
        }
        try {
            return Integer.parseInt(normalizedVar.substring(3));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 组装 UMail 模板变量占位符
     */
    private String buildUmailPlaceholder(String umailVarCode) {
        return "{" + StrUtil.trim(umailVarCode).toUpperCase(Locale.ROOT) + "}";
    }

    /**
     * 优先按枚举别名替换，兼容中英文名称和业务编码占位符；
     * 同时保留数据库中已存在的变量名占位符，避免历史数据行为回退。
     */
    private Set<String> buildTemplatePlaceholders(EdmUmailCampaignVariableConfig config) {
        Set<String> placeholderSet = new LinkedHashSet<>();
        if (config == null) {
            return placeholderSet;
        }
        EdmUmailTemplateVariableEnum templateVariableEnum = EdmUmailTemplateVariableEnum.getByCode(config.getCode());
        if (templateVariableEnum != null) {
            placeholderSet.addAll(templateVariableEnum.getPlaceholderAliases());
        }
        String variableName = EdmUmailTemplateVariableSupport.normalizeVariableName(config.getName());
        if (StrUtil.isNotBlank(variableName)) {
            placeholderSet.add("#" + variableName + "#");
        }
        return placeholderSet;
    }

    /**
     * 根据字段名从收件人快照获取值
     */
    private String getMemberFieldValue(EdmUmailCampaignGroupMember member, String fieldName,
                                       String senderName) {
        if (member == null || StrUtil.isBlank(fieldName)) {
            return "";
        }
        switch (fieldName) {
            case "name":
                return StrUtil.blankToDefault(member.getName(), "");
            case "mail":
                return StrUtil.blankToDefault(member.getMail(), "");
            case "sex":
                return StrUtil.blankToDefault(member.getSex(), "");
            case "duty":
                return StrUtil.blankToDefault(member.getDuty(), "");
            case "country":
                return StrUtil.blankToDefault(member.getCountry(), "");
            case "dataName":
                return StrUtil.blankToDefault(member.getDataName(), "");
            case "dataStatus":
                return Objects.nonNull(member.getDataStatus()) ? String.valueOf(member.getDataStatus()) : "";
            case "senderName":
                return StrUtil.blankToDefault(senderName, "");
            default:
                log.warn("未知的变量字段名: {}", fieldName);
                return "";
        }
    }

    /**
     * UMail批量导入采用分号分列、换行分行，这里统一清洗非法分隔符
     */
    private String sanitizeRecipientField(String value) {
        if (StrUtil.isBlank(value)) {
            return "";
        }
        return StrUtil.trim(value)
                .replace(";", " ")
                .replace("\r", " ")
                .replace("\n", " ");
    }
}
