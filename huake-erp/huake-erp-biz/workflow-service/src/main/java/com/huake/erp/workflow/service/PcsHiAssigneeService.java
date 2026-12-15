package com.huake.erp.workflow.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.workflow.entity.PcsHiAssignee;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.workflow.dao.PcsHiAssigneeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 历史-待办任务(PcsHiTask)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsHiAssigneeService")
public class PcsHiAssigneeService extends ServiceImpl<PcsHiAssigneeMapper, PcsHiAssignee> {

    /**
     * 保存历史待办任务
     *
     * @param ruAssigneeList 实时用户待办任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(List<PcsRuAssignee> ruAssigneeList) {
        List<PcsHiAssignee> hiAssigneeList = BeanUtil.copyToList(ruAssigneeList, PcsHiAssignee.class);
        this.saveBatch(hiAssigneeList);
    }

    /**
     * 保存历史待办任务
     *
     * @param ruAssignee 实时用户待办任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(PcsRuAssignee ruAssignee) {
        PcsHiAssignee hiAssignee = BeanUtil.copyProperties(ruAssignee, PcsHiAssignee.class);
        this.baseMapper.insert(hiAssignee);
    }

    /**
     * 查询流程运行实例的所有任务
     *
     * @param executionId 流程执行实例ID
     * @return 任务
     */
    public List<PcsHiAssignee> getAllForExecution(Long executionId) {
        return this.baseMapper.selectList(
                new QueryWrapper<PcsHiAssignee>()
                        .eq("execution_id", executionId)
                        .orderBy(true, true,
                                "IF(ISNULL(approve_time),1,0), approve_time, create_time "));
    }

    /**
     * 校验单据是否通过审核，如果有多级节点，通过第一级节点也算通过审核
     *
     * @param formId 业务单据id
     * @return true-未通过审批或未通过第一级节点的审批
     */
    public Boolean checkWhetherFormApproved(Long formId) {
        long count = count(new LambdaQueryWrapper<PcsHiAssignee>()
                .eq(PcsHiAssignee::getFormId, formId)
                .eq(PcsHiAssignee::getApproveResult, PcsApproveResultEnum.AGREED.getCode())
                .eq(PcsHiAssignee::getIsEnabled, 1));
        return count < NumberConstants.LONG_TWO;
    }

    /**
     * 查询业务单据中我的审批状态
     *
     * @param formIdList 业务单据id列表
     * @param userId     用户id
     * @return 我的审批状态
     */
    public List<PcsHiAssignee> listPcsHiAssigneeByFormIdList(List<Long> formIdList, Long userId) {
        return baseMapper.selectEnabledListByFormIdList(formIdList, userId);
    }
}

