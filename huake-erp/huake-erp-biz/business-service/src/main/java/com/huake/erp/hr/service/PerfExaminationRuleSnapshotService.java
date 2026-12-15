package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.PerfExaminationRuleSnapshotMapper;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考核规则快照表 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
public class PerfExaminationRuleSnapshotService extends ServiceImpl<PerfExaminationRuleSnapshotMapper, PerfExaminationRuleSnapshot> {

    @Resource
    private PerfExaminationRuleService perfExaminationRuleService;

    /**
     * 根据内容匹配绩效设置数据
     *
     * @param orgId 组织id
     * @return 匹配到的快照信息
     */
    public PerfExaminationRuleSnapshot getSnapshotId(Long orgId) {
        PerfExaminationRuleData rule = perfExaminationRuleService.getRuleIgnoreUser(orgId);
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            String ruleJsonStr = objectMapper.writeValueAsString(rule);
            List<PerfExaminationRuleSnapshot> ruleDataList = baseMapper.getRuleData(ruleJsonStr);
            // 有数据返回数据
            if (CollUtil.isNotEmpty(ruleDataList)) {
                for (PerfExaminationRuleSnapshot snapshot : ruleDataList) {
                    if (ruleJsonStr.equals(objectMapper.writeValueAsString(snapshot.getRuleData()))) {
                        return snapshot;
                    }
                }
            }

            // 新增数据
            PerfExaminationRuleSnapshot snapshot = new PerfExaminationRuleSnapshot();
            snapshot.setRuleData(rule);
            save(snapshot);
            return snapshot;
        } catch (JsonProcessingException e) {
            throw new ServiceException(HrErrorCode.E72439);
        }
    }


    /**
     * 根据快照id获取快照map
     *
     * @param snapshotIdList 快照id列表
     * @return 快照map
     */
    public Map<Long, PerfExaminationRuleSnapshot> getRuleSnapshotMap(List<Long> snapshotIdList) {
        List<PerfExaminationRuleSnapshot> snapshotList = baseMapper.getSnapshotByIds(snapshotIdList);
        return snapshotList.stream().collect(Collectors.toMap(PerfExaminationRuleSnapshot::getRuleSnapshotId, Function.identity()));
    }


    /**
     * 根据快照id获取快照map
     *
     * @param snapshotIdList 快照id列表
     * @return 快照map
     */
    public Map<Long, PerfExaminationRuleData> getRuleDataSnapshotMap(List<Long> snapshotIdList) {
        if (CollUtil.isEmpty(snapshotIdList)) {
            return new HashMap<>();
        }
        List<PerfExaminationRuleSnapshot> snapshotList = baseMapper.getSnapshotByIds(snapshotIdList);
        return snapshotList.stream().collect(Collectors.toMap(PerfExaminationRuleSnapshot::getRuleSnapshotId, PerfExaminationRuleSnapshot::getRuleData));
    }

    /**
     * 判断评估快照是否开启自评
     *
     * @return true or false
     */
    public Boolean enableSelfEvaluation(Long snapshotId) {
        PerfExaminationRuleData rule = getRuleSnapshotById(snapshotId);
        return rule.getScoreSetting().getScoreInfo().getEnableSelfEvaluation();
    }

    /**
     * 查询绩效规则是否开启自评
     *
     * @param snapshot 快照
     * @return true or false
     */
    public Boolean getEnableSelfEvaluation(PerfExaminationRuleSnapshot snapshot) {
        PerfExaminationRuleData rule = snapshot.getRuleData();
        return rule.getScoreSetting().getScoreInfo().getEnableSelfEvaluation();
    }

    /**
     * 根据快照信息获取绩效规则
     *
     * @param snapshotId 快照id
     * @return 绩效规则
     */
    public PerfExaminationRuleData getRuleSnapshotById(Long snapshotId) {
        // 查询绩效规则快照
        PerfExaminationRuleSnapshot snapshot = super.getById(snapshotId);
        if (Objects.isNull(snapshot)) {
            throw new ServiceException(HrErrorCode.E72441);
        }
        return snapshot.getRuleData();
    }

}
