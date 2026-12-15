package com.huake.erp.system.service.rule;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleHistory;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.model.system.enums.CodeRuleTypeEnum;
import com.huake.erp.system.dao.SysCodeRuleHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 流水号历史记录表(SysCodeRuleHistory)表服务实现类
 *
 * @author xiaokang
 * @since 2025-06-11
 */
@Slf4j
@Service
public class SysCodeRuleHistoryService extends ServiceImpl<SysCodeRuleHistoryMapper, SysCodeRuleHistory> {

    /**
     * 获取流水号历史记录
     *
     * @param uniqueSegmentKey 编码规则
     * @param orgId            编码规则
     * @return 流水号历史记录
     */
    public SysCodeRuleHistory getCodeRuleHistoryByKey(String uniqueSegmentKey, Long orgId) {
        return baseMapper.queryByUniqueSegmentKey(uniqueSegmentKey, orgId);
    }


    /**
     * 查询编码规则流水号历史记录如果不存在会新增
     *
     * @param codeRuleBill 编码规则
     * @return #{@return SysCodeRuleHistory}
     */
    public List<SysCodeRuleHistory> getSysCodeRuleHistoriesIfAbsent(SysCodeRuleBill codeRuleBill) {
        List<SysCodeRuleSegment> serialSegments = codeRuleBill.getSortSegmentList().stream().filter(v -> CodeRuleTypeEnum.SERIAL.getValue().equals(v.getSegmentType())).collect(Collectors.toList());
        List<SysCodeRuleHistory> codeRuleHistoryList = new ArrayList<>();
        if (CollUtil.isNotEmpty(serialSegments)) {
            codeRuleHistoryList = getCodeRuleHistoryList(serialSegments, codeRuleBill.getOrgId());
            Map<String, SysCodeRuleHistory> codeRuleHistoryMap = codeRuleHistoryList.stream().collect(Collectors.toMap(SysCodeRuleHistory::getUniqueSegmentKey, a -> a));
            for (SysCodeRuleSegment segment : serialSegments) {
                SysCodeRuleHistory codeRuleHistory = codeRuleHistoryMap.get(segment.getUniqueSegmentKey());
                if (codeRuleHistory == null) {
                    codeRuleHistory = getCodeRuleHistoryIfAbsent(codeRuleBill, segment);
                    codeRuleHistoryList.add(codeRuleHistory);
                }
            }
        }
        return codeRuleHistoryList;
    }


    /**
     * 获取流水号历史记录
     *
     * @param serialSegments 编码规则
     * @param orgId          组织ID
     * @return 流水号历史记录
     */
    public List<SysCodeRuleHistory> getCodeRuleHistoryList(List<SysCodeRuleSegment> serialSegments, Long orgId) {
        Set<String> uniqueSegmentKey = serialSegments.stream().map(SysCodeRuleSegment::getUniqueSegmentKey).collect(Collectors.toSet());
        return baseMapper.queryByUniqueSegmentKeys(uniqueSegmentKey, orgId);
    }

    /**
     * 获取流水号历史记录
     *
     * @param codeRuleBill 编码规则
     * @return 流水号历史记录
     */
    public SysCodeRuleHistory getCodeRuleHistoryIfAbsent(SysCodeRuleBill codeRuleBill, SysCodeRuleSegment codeRuleSegment) {
        SysCodeRuleHistory ruleHistory = getCodeRuleHistoryByKey(codeRuleSegment.getUniqueSegmentKey(), codeRuleBill.getOrgId());
        return ruleHistory == null ? initCodeRuleHistory(codeRuleBill, codeRuleSegment) : ruleHistory;
    }


    /**
     * 初始化流水号历史记录
     *
     * @param codeRuleBill 编码规则
     * @return 流水号历史记录
     */
    public SysCodeRuleHistory initCodeRuleHistory(SysCodeRuleBill codeRuleBill, SysCodeRuleSegment codeRuleSegment) {
        SysCodeRuleHistory codeRuleHistory = new SysCodeRuleHistory();
        codeRuleHistory.setId(IdWorker.getId());
        codeRuleHistory.setUniqueSegmentKey(codeRuleSegment.getUniqueSegmentKey());
        codeRuleHistory.setTenantId(codeRuleBill.getTenantId());
        codeRuleHistory.setOrgId(codeRuleBill.getOrgId());
        codeRuleHistory.setLastNumber(0L);
        codeRuleHistory.setCreateTime(new Date());
        codeRuleHistory.setUpdateTime(new Date());
        return codeRuleHistory;
    }


    /**
     * 更新流水号历史记录
     *
     * @param codeRuleHistory 流水号历史记录
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateCodeHistory(SysCodeRuleHistory codeRuleHistory) {
        Date currentTime = new Date();
        codeRuleHistory.setUpdateTime(currentTime);
        boolean updated = false;
        if (JHLongUtil.isNotNullOrZero(codeRuleHistory.getId())) {
            updated = baseMapper.updateCodeHistoryById(codeRuleHistory) > 0;
        }
        if (!updated) {
            baseMapper.insertCodeHistory(codeRuleHistory);
        }
    }


    /**
     * 更新流水号历史记录
     *
     * @param codeRuleHistorys 流水号历史记录
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateCodeHistory(List<SysCodeRuleHistory> codeRuleHistorys) {
        if (CollUtil.isNotEmpty(codeRuleHistorys)) {
            super.saveOrUpdateBatch(codeRuleHistorys);
        }
    }

    public List<SysCodeRuleHistory> getAllHistory() {
        return baseMapper.getAllHistory();
    }

    public void setUniqueSegmentKey(List<SysCodeRuleHistory> codeHistorys) {
        baseMapper.setUniqueSegmentKey(codeHistorys);
    }

    public void updateBatchByRecordId(List<SysCodeRuleHistory> allHistory) {
        baseMapper.updateBatchByRecordId(allHistory);
    }
}




