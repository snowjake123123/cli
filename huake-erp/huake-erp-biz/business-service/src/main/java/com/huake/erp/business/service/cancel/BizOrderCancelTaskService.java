package com.huake.erp.business.service.cancel;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizOrderCancelTaskMapper;
import com.huake.erp.business.dao.BizOrderCancelTaskRelMapper;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.entity.cancel.BizOrderCancelTask;
import com.huake.erp.business.entity.cancel.BizOrderCancelTaskRel;
import com.huake.erp.business.enums.BizCancelApprovalResultEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelApprovalVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelCheckSearchVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelApprovalLimitVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskDetailVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskVO;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 订单作废任务表(BizOrderCancelTask)表服务接口
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Slf4j
@Service
public class BizOrderCancelTaskService extends ServiceImpl<BizOrderCancelTaskMapper, BizOrderCancelTask> {

    @Resource
    private BizOrderCancelTaskRelMapper orderCancelTaskRelMapper;

    /**
     * 保存下游单据待办
     *
     * @param creatorList     制单人列表
     * @param orderCancelFlow 作废流程记录
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizOrderCancelTask> saveCancelTask(List<BizOrderCreatorVO> creatorList, BizOrderCancelFlow orderCancelFlow) {
        List<BizOrderCancelTask> cancelTasks = new ArrayList<>();
        Map<Long, List<BizOrderCreatorVO>> creatorMap = creatorList.stream().collect(Collectors.groupingBy(BizOrderCreatorVO::getCreateBy));
        // 是否包含上级审批
        List<BizOrderCreatorVO> superiorCreators = creatorList.stream().filter(BizOrderCreatorVO::getIsSuperiors).toList();
        List<Long> superiorCreatorIds = superiorCreators.stream().map(BizOrderCreatorVO::getCreateBy).toList();
        List<BizOrderCancelTaskRel> taskRelList = new ArrayList<>();
        creatorMap.forEach((creatorId, creatorOrders) -> {
            // 下发待办
            BizOrderCreatorVO creatorVO = creatorOrders.get(0);
            BizOrderCancelTask cancelTask = BeanUtil.copyProperties(creatorVO, BizOrderCancelTask.class);
            cancelTask.setTaskId(IdWorker.getId());
            cancelTask.setFlowId(orderCancelFlow.getFlowId());
            cancelTask.setApprovalResult(BizCancelApprovalResultEnum.UN_APPROVAL.getValue());
            cancelTask.setTenantId(orderCancelFlow.getTenantId());
            cancelTask.setIsSuperiors(superiorCreatorIds.contains(creatorId));
            if (CollUtil.size(superiorCreators) > 0) {
                cancelTask.setIsEnable(superiorCreatorIds.contains(creatorId));
            } else {
                cancelTask.setIsEnable(true);
            }
            cancelTask.setOrgId(orderCancelFlow.getOrgId());
            cancelTasks.add(cancelTask);

            Map<Boolean, List<BizOrderCreatorVO>> superiorsMap = creatorOrders.stream().collect(Collectors.groupingBy(BizOrderCreatorVO::getIsSuperiors));
            creatorOrders.forEach(item -> {
                // 如果是上级并且上级也是下游制单人时 忽略orderId空数据
                if (Boolean.TRUE.equals(cancelTask.getIsSuperiors()) && superiorsMap.containsKey(false) && Objects.isNull(item.getOrderId())) {
                    return;
                }
                BizOrderCancelTaskRel taskRel = new BizOrderCancelTaskRel();
                taskRel.setTaskId(cancelTask.getTaskId());
                taskRel.setOrderId(item.getOrderId());
                taskRel.setOrderType(item.getOrderType());
                taskRel.setOrderCode(item.getOrderCode());
                taskRel.setTenantId(orderCancelFlow.getTenantId());
                taskRel.setOrgId(orderCancelFlow.getOrgId());
                taskRelList.add(taskRel);
            });

        });
        orderCancelTaskRelMapper.insertBatch(taskRelList);
        baseMapper.insertBatch(cancelTasks);
        return cancelTasks;
    }


    /**
     * 作废待办列表查询接口
     *
     * @param pageVO 作废订单参数
     * @return 是否发起成功
     */
    public Page<BizOrderCancelTaskVO> getTaskPage(PageVO pageVO) {
        Page<BizOrderCancelTaskVO> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.getTaskPage(page, user.getUserId());
    }


    /**
     * 作废待办详情
     *
     * @param taskId 待办ID
     * @return 作废待办详情
     * @see BizOrderCancelTaskDetailVO
     */
    public BaseResult<BizOrderCancelTaskDetailVO> getTaskDetail(Long taskId) {
        // 组织参与查询条件，其它组织的任务查不到即按无数据处理
        BizOrderCancelTaskDetailVO taskDetail = baseMapper.getTaskDetail(taskId, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(taskDetail)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_NO_EXIST);
        }
        if (!BizCancelApprovalResultEnum.UN_APPROVAL.getValue().equals(taskDetail.getApprovalResult())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_APPROVAL);
        }
        return BaseResult.ofSuccess(taskDetail);
    }


    /**
     * 订单记录
     *
     * @param reqVo 查询条件
     * @return 订单记录
     */
    public Page<BizOrderCancelTaskDetailVO> getFlowTaskRecordPage(BizOrderCancelCheckSearchVo reqVo) {
        Page<BizOrderCancelTaskVO> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.getFlowTaskRecord(page, reqVo);
    }


    /**
     * 判断当前审批是最后一次同意还是第一次拒绝
     *
     * @param approvalVo 审批信息对象，包含当前审批的相关信息
     * @param flowId     流程ID，用于查询相关的审批任务
     * @return 返回一个包含是否为最后一次同意和是否为第一次拒绝的审批限制对象
     */
    public BizOrderCancelApprovalLimitVO isLastAgreeOrFirstReject(BizOrderCancelApprovalVo approvalVo, Long flowId) {
        BizOrderCancelApprovalLimitVO approvalLimit = new BizOrderCancelApprovalLimitVO();
        // 查询所有的待办
        List<BizOrderCancelTask> orderCancelTasks = baseMapper.getAllTaskByFlowId(flowId);
        Map<Integer, List<BizOrderCancelTask>> approvalResultMap = orderCancelTasks.stream().collect(Collectors.groupingBy(BizOrderCancelTask::getApprovalResult));
        // 如果本次是拒绝且没有拒绝过，则本次为第一次拒绝
        if (BizCancelApprovalResultEnum.REJECT.getValue().equals(approvalVo.getApprovalResult())
                && (!approvalResultMap.containsKey(BizCancelApprovalResultEnum.REJECT.getValue()))) {
            approvalLimit.setFirstReject(true);
        }
        // 如果本次是同意，且只差本次最后一个同意时，则本次为最后一次同意
        if (BizCancelApprovalResultEnum.AGREE.getValue().equals(approvalVo.getApprovalResult())
                && (CollUtil.size(approvalResultMap.get(BizCancelApprovalResultEnum.AGREE.getValue())) == (orderCancelTasks.size() - 1))) {
            approvalLimit.setLastAgree(true);
        }
        return approvalLimit;
    }


    /**
     * 查询非上级审批的节点
     *
     * @param flowId 作废流程ID
     * @return 非上级审批的节点
     */
    public List<BizOrderCancelTask> getTaskNotSuperiorsNode(Long flowId) {
        LambdaQueryWrapper<BizOrderCancelTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizOrderCancelTask::getFlowId, flowId);
        queryWrapper.eq(BizOrderCancelTask::getIsSuperiors, false);
        return baseMapper.selectList(queryWrapper);
    }


    /**
     * 启用其余任务节点
     *
     * @param cancelTasks 排除了上级的其余节点
     */
    public void enableTaskNode(List<BizOrderCancelTask> cancelTasks) {
        LambdaUpdateWrapper<BizOrderCancelTask> queryWrapper = new LambdaUpdateWrapper<>();
        queryWrapper.set(BizOrderCancelTask::getIsEnable, true);
        queryWrapper.in(BizOrderCancelTask::getTaskId, cancelTasks.stream().map(BizOrderCancelTask::getTaskId).toList());
        super.update(queryWrapper);
    }


    /**
     * 查询作废流程所有节点
     *
     * @param flowId 流程ID
     */
    public List<BizOrderCancelTask> getTaskNodeByFlowId(Long flowId) {
        LambdaQueryWrapper<BizOrderCancelTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizOrderCancelTask::getFlowId, flowId);
        return baseMapper.selectList(queryWrapper);
    }

}
