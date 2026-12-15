package com.huake.erp.business.service.cancel;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.dao.BizOrderCancelFlowMapper;
import com.huake.erp.business.dao.BizOrderCancelFlowRelMapper;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlowRel;
import com.huake.erp.business.entity.cancel.BizOrderCancelTask;
import com.huake.erp.business.enums.BizCancelApprovalResultEnum;
import com.huake.erp.business.enums.BizCancelFlowStatusEnum;
import com.huake.erp.business.util.BizOrderCancelUtil;
import com.huake.erp.business.util.RevokeHandlerContext;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelApprovalVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelCheckReqVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelReqVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelApprovalLimitVO;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.service.BizCommonOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizCommonOrderInfo;
import com.huake.erp.fms.service.cancel.FmsCollectionClaimCancelService;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 订单作废发起记录表(BizOrderCancelFlow)表服务接口
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Slf4j
@Service
public class BizOrderCancelFlowService extends ServiceImpl<BizOrderCancelFlowMapper, BizOrderCancelFlow> {


    @Resource
    private BizOrderCancelFlowRelMapper orderCancelFlowRelMapper;
    @Resource
    private BizOrderCancelTaskService orderCancelTaskService;
    @Resource
    private BizExportOrderCancelService exportOrderCancelService;
    @Resource
    private BizDomesticOrderCancelService domesticOrderCancelService;
    @Resource
    private BizPurchaseOrderCancelService purchaseOrderCancelService;
    @Resource
    private FmsCollectionClaimCancelService fmsCollectionClaimCancelService;
    @Resource
    private BizCommonOrderQueryService bizCommonOrderQueryService;
    @Resource
    private RevokeHandlerContext revokeHandlerContext;
    @Resource
    private OrderCancelInventoryCheckService orderCancelInventoryCheckService;

    /**
     * 校验销售订单是否收款
     */
    public BaseResult<Object> checkCollection(BizOrderCancelCheckReqVo cancelReqVo) {
        log.info("cancel order check param = {}", JSONObject.toJSONString(cancelReqVo));
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        BaseResult<Object> result;
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)
            || BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            result = fmsCollectionClaimCancelService.checkCollection(sourceOrderId);
        } else {
            result = BaseResult.ofSuccess();
        }
        return result;
    }

    /**
     * 订单发起作废
     *
     * @param cancelReqVo 订单信息
     * @return 是否可以发起
     */
    public BaseResult<BizOrderCancelFlow> doCheckCancel(BizOrderCancelCheckReqVo cancelReqVo) {
        log.info("cancel order check param = {}", JSONObject.toJSONString(cancelReqVo));
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        BaseResult<BizOrderCancelFlow> result;
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            result = exportOrderCancelService.checkOrderCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            result = domesticOrderCancelService.checkOrderCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            result = purchaseOrderCancelService.checkOrderCancel(sourceOrderId, sourceOrderType);
        } else {
            result = BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_CANCELLATION);
        }
        if (result.isSuccess()) {
            // 先完成原有权限、状态及业务校验，再只读检查全部级联入库批次的外单引用。
            orderCancelInventoryCheckService.check(sourceOrderId, sourceOrderType);
        }
        log.info("订单作废前置校验结束，orderId={}，orderType={}，success={}", sourceOrderId, sourceOrderType, result.isSuccess());
        return result;
    }

    /**
     * 作废-查询下游订单需要发送待办的制单人
     *
     * @param cancelReqVo 订单信息
     * @return 下游订单需要发送待办的制单人
     */
    public List<BizOrderCreatorVO> doGetOrderCreatorByCancel(BizOrderCancelReqVo cancelReqVo) {
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        List<BizOrderCreatorVO> creatorVOS = new ArrayList<>();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = exportOrderCancelService.getOrderCreatorByCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = domesticOrderCancelService.getOrderCreatorByCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = purchaseOrderCancelService.getOrderCreatorByCancel(sourceOrderId, sourceOrderType);
        }
        if (CollUtil.isNotEmpty(creatorVOS)) {
            // 剔除系统制单人
            creatorVOS = creatorVOS.stream().filter(d -> Objects.nonNull(d.getCreateBy()) && !CommonConstants.SYSTEM_BY.equals(d.getCreateBy())).collect(Collectors.toList());
        }
        return creatorVOS;
    }


    /**
     * 关闭-查询下游订单需要发送待办的制单人
     *
     * @param cancelReqVo 订单信息
     * @return 下游订单需要发送待办的制单人
     */
    public List<BizOrderCreatorVO> doGetOrderCreatorByClose(BizOrderCancelReqVo cancelReqVo) {
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        List<BizOrderCreatorVO> creatorVOS = new ArrayList<>();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = exportOrderCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = domesticOrderCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            creatorVOS = purchaseOrderCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType);
        }
        if (CollUtil.isNotEmpty(creatorVOS)) {
            // 剔除系统制单人
            creatorVOS = creatorVOS.stream().filter(d -> Objects.nonNull(d.getCreateBy()) && !CommonConstants.SYSTEM_BY.equals(d.getCreateBy())).collect(Collectors.toList());
        }
        return creatorVOS;
    }


    /**
     * 订单发起作废 采购订单校验可以发起后直接发起作废；销售订单校验可以发起时，需要判断下游出库单是否已出库，如已出库，需要给上级主管发送审批待办，待上级审批后才冻结下游订单
     * 1、校验订单是否可以发起作废
     * 2、修改订单状态、修改下游订单状态
     * 3、生成待办
     * 4、发送待办消息
     *
     * @param cancelReqVo 作废订单参数
     * @return 是否发起成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizOrderCancelFlow> cancelStart(BizOrderCancelReqVo cancelReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("cancel order start param = {}, userId = {}", JSONObject.toJSONString(cancelReqVo), user.getUserId());
        // 校验订单是否可以发起作废
        BaseResult<BizOrderCancelFlow> baseResult = doCheckCancel(cancelReqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        // 发起作废加锁 防止重复发起
        String lockKey = BizOrderCancelUtil.getStartLockKey(cancelReqVo.getSourceOrderId());
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CHANGE_DOING);
        }
        try {
            // 生成待办
            BizOrderCancelFlow orderCancelFlow = baseResult.getData();
            saveCancelFlow(cancelReqVo, orderCancelFlow, user);
            // 修改订单状态、修改下游订单状态
            doFreezeOrderByCancel(cancelReqVo);
            // 查询要发送待办制单人信息
            List<BizOrderCreatorVO> creatorList = doGetOrderCreatorByCancel(cancelReqVo);
            // 下发待办
            if (CollUtil.isNotEmpty(creatorList)) {
                List<BizOrderCancelTask> cancelTasks = orderCancelTaskService.saveCancelTask(creatorList, orderCancelFlow);
                // 发送待办消息
                cancelTasks = cancelTasks.stream().filter(BizOrderCancelTask::getIsEnable).collect(Collectors.toList());
                pushTaskMsg(cancelTasks, user);
            } else {
                // 直接作废流程
                agreeCancelOrder(orderCancelFlow);
            }
            return BaseResult.ofSuccess(orderCancelFlow);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
    }


    /**
     * 保存取消订单流程
     *
     * @param cancelReqVo     取消订单的请求对象，包含用户提交的取消订单信息
     * @param orderCancelFlow 订单取消流程对象，用于记录取消订单的流程信息
     * @param user            当前操作用户信息，用于记录操作者相关的数据
     */
    private void saveCancelFlow(BizOrderCancelReqVo cancelReqVo, BizOrderCancelFlow orderCancelFlow, SecurityUserInfo user) {
        BeanUtil.copyProperties(cancelReqVo, orderCancelFlow);
        orderCancelFlow.setOrgId(user.getOrgId());
        orderCancelFlow.setCreateName(user.getOriginalUser().getRealName());
        // 设置处理人为当前登录人 如果切换了账号 则获取切换前用户信息
        orderCancelFlow.setUpdateBy(user.getOriginalUser().getCreateBy());
        orderCancelFlow.setUpdateName(user.getOriginalUser().getRealName());
        // 任务状态 进行中
        orderCancelFlow.setFlowStatus(BizCancelFlowStatusEnum.IN_PROGRESS.getValue());
        baseMapper.insert(orderCancelFlow);
        List<BizOrderCancelFlowRel> flowRels = orderCancelFlow.getFlowRels();
        for (BizOrderCancelFlowRel cancelFlowRel : flowRels) {
            cancelFlowRel.setRelId(IdWorker.getId());
            cancelFlowRel.setFlowId(orderCancelFlow.getFlowId());
            cancelFlowRel.setTenantId(orderCancelFlow.getTenantId());
            cancelFlowRel.setOrgId(orderCancelFlow.getOrgId());
        }
        orderCancelFlowRelMapper.insertBatch(flowRels);
    }

    private void pushAllTaskMsg(Long flowId, SecurityUserInfo user) {
        List<BizOrderCancelTask> cancelTasks = orderCancelTaskService.getTaskNodeByFlowId(flowId);
        pushTaskMsg(cancelTasks, user);
    }

    private void pushRejectMsg(BizOrderCancelFlow cancelFlow, List<BizOrderCancelFlowRel> flowRelList) {
        BizOrderCancelFlowRel masterOrderRel = null;
        for (BizOrderCancelFlowRel cancelFlowRel : flowRelList) {
            if (Boolean.TRUE.equals(cancelFlowRel.getIsMasterOrder())) {
                masterOrderRel = cancelFlowRel;
                break;
            }
        }
        if (Objects.isNull(masterOrderRel)) {
            return;
        }
        // 发送消息
        List<Long> userIds = Lists.newArrayList(cancelFlow.getCreateBy());
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(masterOrderRel.getSourceOrderType());
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messageBodyParam.setContentParams(new Object[]{billTypeEnum.getDesc(), masterOrderRel.getSourceOrderCode()});
        MessagePushParam pushParam = new MessagePushParam(userIds);
        pushParam.setBodyParam(messageBodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(masterOrderRel.getSourceOrderId(), billTypeEnum, masterOrderRel.getSourceOrderCode(), cancelFlow.getCreateBy()));
        MessageKeyEnum keyEnum = MessageKeyEnum.CANCEL_REJECT_MSG;
        // 区分作废和关闭
        if (cancelFlow.getFlowType().equals(1)) {
            keyEnum = MessageKeyEnum.CLOSE_REJECT_MSG;
        }
        MessagePushUtil.syncPushMessage(keyEnum, pushParam);
    }

    private void pushAgreeMsg(BizOrderCancelFlow cancelFlow, Long orderId, Integer orderType) {
        if (Objects.isNull(cancelFlow)) {
            return;
        }
        BizCommonOrderInfo bizCommonOrderInfo = bizCommonOrderQueryService.queryOrderInfo(orderId, orderType);
        if (Objects.isNull(bizCommonOrderInfo)) {
            return;
        }
        // 发送消息
        Set<Long> userIds = Sets.newHashSet(cancelFlow.getCreateBy(), bizCommonOrderInfo.getCreateBy(), bizCommonOrderInfo.getPreparedBy());
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(orderType);
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messageBodyParam.setContentParams(new Object[]{CommonI18nParamUtil.getCurlyBracesParam(orderType), bizCommonOrderInfo.getOrderCode()});
        MessagePushParam pushParam = new MessagePushParam(userIds);
        pushParam.setBodyParam(messageBodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(orderId, billTypeEnum, bizCommonOrderInfo.getOrderCode(), cancelFlow.getCreateBy()));
        MessageKeyEnum keyEnum = MessageKeyEnum.CANCEL_AGREE_MSG;
        // 区分作废和关闭
        if (cancelFlow.getFlowType().equals(1)) {
            keyEnum = MessageKeyEnum.CLOSE_AGREE_MSG;
        }
        MessagePushUtil.syncPushMessage(keyEnum, pushParam);
    }

    /**
     * 订单作废消息提醒（该消息前端无需弹窗，只需刷新待办列表接口即可）
     */
    private void pushTaskMsg(List<BizOrderCancelTask> cancelTasks, SecurityUserInfo user) {
        if (CollUtil.isEmpty(cancelTasks)) {
            return;
        }
        // 发送消息
        List<Long> userIds = cancelTasks.stream().map(BizOrderCancelTask::getCreateBy).toList();
        Object[] contentParams = {};
        MessagePushParam pushParam = new MessagePushParam(userIds, user.getTenantId(), user.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setIsPersistence(Boolean.FALSE);
        pushParam.setPushType(MessagePushEnum.RELOAD_PUSH.getKey());
        MessagePushUtil.asyncPushNoTemplateMessage(MessageKeyEnum.ORDER_CANCEL_TASK, pushParam);
    }


    /**
     * 源单作废中-并冻结下游订单
     *
     * @param cancelReqVo 作废订单参数
     */
    public void doFreezeOrderByCancel(BizOrderCancelReqVo cancelReqVo) {
        Long orderId = cancelReqVo.getSourceOrderId();
        Integer orderType = cancelReqVo.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.toCancelOrderAndFreezeBackwardOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.toCancelOrderAndFreezeBackwardOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            purchaseOrderCancelService.toCancelOrderAndFreezeBackwardOrder(orderId, orderType);
        }
    }


    /**
     * 源单关闭中-并冻结下游订单
     *
     * @param cancelReqVo 作废订单参数
     */
    public void doFreezeOrderByClose(BizOrderCancelReqVo cancelReqVo) {
        Long orderId = cancelReqVo.getSourceOrderId();
        Integer orderType = cancelReqVo.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.toCloseOrderAndFreezeBackwardOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.toCloseOrderAndFreezeBackwardOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            purchaseOrderCancelService.toCloseOrderAndFreezeBackwardOrder(orderId, orderType);
        }
    }


    /**
     * 审核作废待办
     *
     * @param approvalVo 作废订单参数
     * @return 是否发起成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelApproval(BizOrderCancelApprovalVo approvalVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("cancel order approval param = {}, userId = {}", JSONObject.toJSONString(approvalVo), user.getUserId());
        Long taskId = approvalVo.getTaskId();
        BizOrderCancelTask task = orderCancelTaskService.getById(taskId);
        if (Objects.isNull(task)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_NO_EXIST);
        }
        if (!BizCancelApprovalResultEnum.UN_APPROVAL.getValue().equals(task.getApprovalResult())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_APPROVAL);
        }
        Long flowId = task.getFlowId();
        BizOrderCancelFlow cancelFlow = getCancelFlow(flowId);
        // 校验作废流程是否有效
        if (Objects.isNull(cancelFlow) || !BizCancelFlowStatusEnum.IN_PROGRESS.getValue().equals(cancelFlow.getFlowStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_FLOW_INVALID);
        }

        String lockKey = BizOrderCancelUtil.getApprovalLockKey(flowId);
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_BUSYING);
        }
        try {
            // 如果是上级审批 同意后需要启用其余节点，拒绝后流程回滚
            if (Boolean.TRUE.equals(task.getIsSuperiors())) {
                boolean isAgree = BizCancelApprovalResultEnum.AGREE.getValue().equals(approvalVo.getApprovalResult());
                if (isAgree) {
                    // 启用其余节点 并发送消息
                    List<BizOrderCancelTask> orderCancelTasks = orderCancelTaskService.getTaskNotSuperiorsNode(flowId);
                    if (CollUtil.isNotEmpty(orderCancelTasks)) {
                        // 启用其余任务节点
                        orderCancelTaskService.enableTaskNode(orderCancelTasks);
                    } else {
                        // 同意流程
                        agreeCancelOrder(cancelFlow);
                    }
                } else {
                    rejectApprovalOrderByCancel(cancelFlow);
                }
            } else {
                // 判断是否第一个驳回或最后一个同意 中间环节审批只需要更新审批状态
                BizOrderCancelApprovalLimitVO approvalLimit = orderCancelTaskService.isLastAgreeOrFirstReject(approvalVo, flowId);
                if (approvalLimit.isFirstReject() || approvalLimit.isLastAgree()) {
                    // 需要终止流程 第一个驳回，则终止流程 最后一个同意 则作废单据
                    if (approvalLimit.isFirstReject()) {
                        // 拒绝流程
                        rejectApprovalOrderByCancel(cancelFlow);
                    }
                    if (approvalLimit.isLastAgree()) {
                        // 同意流程
                        agreeCancelOrder(cancelFlow);
                    }
                }
            }
            BeanUtil.copyProperties(approvalVo, task);
            task.setApprovalTime(new Date());
            // 设置处理人为当前登录人 如果切换了账号 则获取切换前用户信息
            task.setApprovalBy(user.getOriginalUser().getUserId());
            task.setApprovalName(user.getOriginalUser().getRealName());
            orderCancelTaskService.getBaseMapper().updateById(task);
            // 推送刷新消息
            pushAllTaskMsg(flowId, user);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 更新作废流程状态
     *
     * @param flowId     作废流程Id
     * @param flowStatus 状态
     */
    private void updateFlowStatus(Long flowId, Integer flowStatus) {
        BizOrderCancelFlow orderCancelFlow = new BizOrderCancelFlow();
        orderCancelFlow.setFlowId(flowId);
        orderCancelFlow.setFlowStatus(flowStatus);
        baseMapper.updateById(orderCancelFlow);
    }


    private BizOrderCancelFlow getCancelFlow(Long flowId) {
        return baseMapper.selectById(flowId);
    }

    /**
     * 审批拒绝作废流程
     */
    private void rejectApprovalOrderByCancel(BizOrderCancelFlow cancelFlow) {
        List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(cancelFlow.getFlowId());
        BizOrderCancelFlowRel cancelFlowRel = flowRelList.get(0);
        Integer orderType = cancelFlowRel.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.rejectCancelOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.rejectCancelOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            Set<Long> sourceOrderIds = flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet());
            purchaseOrderCancelService.rejectCancelOrder(sourceOrderIds, flowRelList);
        }
        // 更新流程状态为已完成
        updateFlowStatus(cancelFlow.getFlowId(), BizCancelFlowStatusEnum.COMPLETED.getValue());
        // 审批驳回后推送消息
        pushRejectMsg(cancelFlow, flowRelList);
    }

    /**
     * 审批拒绝关闭流程
     */
    private void rejectApprovalOrderByClose(BizOrderCancelFlow cancelFlow) {
        List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(cancelFlow.getFlowId());
        BizOrderCancelFlowRel cancelFlowRel = flowRelList.get(0);
        Integer orderType = cancelFlowRel.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.rejectCloseOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.rejectCloseOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            Set<Long> sourceOrderIds = flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet());
            purchaseOrderCancelService.rejectCloseOrder(sourceOrderIds, flowRelList);
        }
        // 更新流程状态为已完成
        updateFlowStatus(cancelFlow.getFlowId(), BizCancelFlowStatusEnum.COMPLETED.getValue());
        // 审批驳回后推送消息
        pushRejectMsg(cancelFlow, flowRelList);
    }

    /**
     * 同意作废流程
     *
     * @param orderCancelFlow 已完成审批、即将执行级联作废的流程
     */
    public void agreeCancelOrder(BizOrderCancelFlow orderCancelFlow) {
        Long flowId = orderCancelFlow.getFlowId();
        BizOrderCancelFlowRel flowRel = getFlowMasterRel(flowId);
        Long orderId = flowRel.getSourceOrderId();
        Integer orderType = flowRel.getSourceOrderType();
        log.info("执行作废审批结果，flowId={}，orderId={}，orderType={}", flowId, orderId, orderType);
        // 审批等待期间引用可能变化，必须在任何级联作废写入和 Saga 登记前重新检查。
        orderCancelInventoryCheckService.check(orderId, orderType);
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            // 先作废
            exportOrderCancelService.doCancelOrder(orderId, orderType, orderCancelFlow.getCreateName());
            // 再解冻
            exportOrderCancelService.unFreezeOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            // 先作废
            domesticOrderCancelService.doCancelOrder(orderId, orderType, orderCancelFlow.getCreateName());
            // 再解冻
            domesticOrderCancelService.unFreezeOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            // 先作废
            purchaseOrderCancelService.doCancelOrder(orderId, orderCancelFlow.getCreateName());
            // 再解冻
            List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(flowId);
            purchaseOrderCancelService.unFreezeOrder(flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet()));
        }
        // 更新流程状态为已完成
        updateFlowStatus(flowId, BizCancelFlowStatusEnum.COMPLETED.getValue());
        // 推送作废成功消息
        pushAgreeMsg(orderCancelFlow, orderId, orderType);
        log.info("作废审批执行完成，flowId={}，orderId={}，orderType={}", flowId, orderId, orderType);
    }


    public BizOrderCancelFlowRel getFlowMasterRel(Long flowId) {
        return orderCancelFlowRelMapper.selectOne(new LambdaQueryWrapper<BizOrderCancelFlowRel>()
                .eq(BizOrderCancelFlowRel::getFlowId, flowId)
                .eq(BizOrderCancelFlowRel::getIsMasterOrder, true));
    }

    public List<BizOrderCancelFlowRel> getFlowRelList(Long flowId) {
        return orderCancelFlowRelMapper.selectList(new LambdaQueryWrapper<BizOrderCancelFlowRel>()
                .eq(BizOrderCancelFlowRel::getFlowId, flowId));
    }

    /**
     * 通过作废单据ID查询作废流程任务
     *
     * @param sourceOrderIds 作废单据ID
     * @return 作废流程对象
     */
    public List<BizOrderCancelFlow> getFlowBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getFlowBySourceOrderId(sourceOrderIds);
    }


    /**
     * 订单撤回校验
     */
    public BaseResult<Object> doCheckRevoke(BizOrderCancelCheckReqVo checkReqVo) {
        log.info("order revoke check param = {}", JSONObject.toJSONString(checkReqVo));
        Long sourceOrderId = checkReqVo.getSourceOrderId();
        Integer sourceOrderType = checkReqVo.getSourceOrderType();
        IOrderRevokeService handler = revokeHandlerContext.getRevokeHandler(sourceOrderType);
        if (handler == null) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        return handler.doCheckRevoke(sourceOrderId, sourceOrderType);
    }


    /**
     * 订单撤回
     *
     * @param checkReqVo 订单信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revokeStart(BizOrderCancelCheckReqVo checkReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("order revoke param = {}, userId = {}", JSONObject.toJSONString(checkReqVo), user.getUserId());
        // 校验订单是否可以撤回
        BaseResult<Object> baseResult = doCheckRevoke(checkReqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Long sourceOrderId = checkReqVo.getSourceOrderId();
        Integer sourceOrderType = checkReqVo.getSourceOrderType();
        IOrderRevokeService handler = revokeHandlerContext.getRevokeHandler(sourceOrderType);
        if (handler == null) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 发起撤回加锁 防止重复发起
        String lockKey = BizOrderCancelUtil.getStartLockKey(checkReqVo.getSourceOrderId());
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CHANGE_DOING);
        }
        try {
            // 执行撤回逻辑
            return handler.doRevoke(sourceOrderId, sourceOrderType);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 校验订单是否可以关闭
     *
     * @param checkReqVo 订单信息
     * @return 是否可以关闭
     */
    public BaseResult<BizOrderCancelFlow> doCheckClose(BizOrderCancelCheckReqVo checkReqVo) {
        log.info("close order check param = {}", JSONObject.toJSONString(checkReqVo));
        Long sourceOrderId = checkReqVo.getSourceOrderId();
        Integer sourceOrderType = checkReqVo.getSourceOrderType();
        BaseResult<BizOrderCancelFlow> result;
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            result = exportOrderCancelService.checkOrderClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            result = domesticOrderCancelService.checkOrderClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            result = purchaseOrderCancelService.checkOrderClose(sourceOrderId, sourceOrderType);
        } else {
            result = BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_CLOSE);
        }
        return result;
    }


    /**
     * 订单关闭
     *
     * @param reqVo 订单信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizOrderCancelFlow> closeStart(BizOrderCancelReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("close order start param = {}, userId = {}", JSONObject.toJSONString(reqVo), user.getUserId());
        // 校验订单是否可以发起关闭
        BaseResult<BizOrderCancelFlow> baseResult = doCheckClose(reqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        // 发起作废加锁 防止重复发起
        String lockKey = BizOrderCancelUtil.getStartLockKey(reqVo.getSourceOrderId());
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CHANGE_DOING);
        }
        try {
            // 生成待办
            BizOrderCancelFlow orderCancelFlow = baseResult.getData();
            saveCancelFlow(reqVo, orderCancelFlow, user);
            // 修改订单状态、修改下游订单状态
            doFreezeOrderByClose(reqVo);
            // 查询要发送待办制单人信息
            List<BizOrderCreatorVO> creatorList = doGetOrderCreatorByClose(reqVo);
            // 下发待办
            if (CollUtil.isNotEmpty(creatorList)) {
                List<BizOrderCancelTask> cancelTasks = orderCancelTaskService.saveCancelTask(creatorList, orderCancelFlow);
                // 发送待办消息
                cancelTasks = cancelTasks.stream().filter(BizOrderCancelTask::getIsEnable).collect(Collectors.toList());
                pushTaskMsg(cancelTasks, user);
            } else {
                // 直接关闭单据流程
                agreeCloseOrder(orderCancelFlow);
            }
            return BaseResult.ofSuccess(orderCancelFlow);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 审核关闭待办
     *
     * @param approvalVo 关闭订单参数
     * @return 是否审核成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> closeApproval(BizOrderCancelApprovalVo approvalVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("cancel close approval param = {}, userId = {}", JSONObject.toJSONString(approvalVo), user.getUserId());
        Long taskId = approvalVo.getTaskId();
        BizOrderCancelTask task = orderCancelTaskService.getById(taskId);
        if (Objects.isNull(task)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_NO_EXIST);
        }
        if (!BizCancelApprovalResultEnum.UN_APPROVAL.getValue().equals(task.getApprovalResult())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_TASK_APPROVAL);
        }
        Long flowId = task.getFlowId();
        BizOrderCancelFlow cancelFlow = getCancelFlow(flowId);
        // 校验关闭流程是否有效
        if (Objects.isNull(cancelFlow) || !BizCancelFlowStatusEnum.IN_PROGRESS.getValue().equals(cancelFlow.getFlowStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_FLOW_INVALID);
        }

        String lockKey = BizOrderCancelUtil.getApprovalLockKey(flowId);
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_BUSYING);
        }
        try {
            // 如果是上级审批 同意后需要启用其余节点，拒绝后流程回滚
            if (Boolean.TRUE.equals(task.getIsSuperiors())) {
                boolean isAgree = BizCancelApprovalResultEnum.AGREE.getValue().equals(approvalVo.getApprovalResult());
                if (isAgree) {
                    // 启用其余节点 并发送消息
                    List<BizOrderCancelTask> orderCancelTasks = orderCancelTaskService.getTaskNotSuperiorsNode(flowId);
                    if (CollUtil.isNotEmpty(orderCancelTasks)) {
                        // 启用其余任务节点
                        orderCancelTaskService.enableTaskNode(orderCancelTasks);
                    } else {
                        // 同意关闭流程
                        agreeCloseOrder(cancelFlow);
                    }
                } else {
                    rejectApprovalOrderByClose(cancelFlow);
                }
            } else {
                // 判断是否第一个驳回或最后一个同意 中间环节审批只需要更新审批状态
                BizOrderCancelApprovalLimitVO approvalLimit = orderCancelTaskService.isLastAgreeOrFirstReject(approvalVo, flowId);
                if (approvalLimit.isFirstReject() || approvalLimit.isLastAgree()) {
                    // 需要终止流程 第一个驳回，则终止流程 最后一个同意 则作废单据
                    if (approvalLimit.isFirstReject()) {
                        // 拒绝流程
                        rejectApprovalOrderByClose(cancelFlow);
                    }
                    if (approvalLimit.isLastAgree()) {
                        // 同意关闭流程
                        agreeCloseOrder(cancelFlow);
                    }
                }
            }
            BeanUtil.copyProperties(approvalVo, task);
            task.setApprovalTime(new Date());
            // 设置处理人为当前登录人 如果切换了账号 则获取切换前用户信息
            task.setApprovalBy(user.getOriginalUser().getUserId());
            task.setApprovalName(user.getOriginalUser().getRealName());
            orderCancelTaskService.getBaseMapper().updateById(task);
            // 推送刷新消息
            pushAllTaskMsg(flowId, user);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 同意关闭流程
     */
    public void agreeCloseOrder(BizOrderCancelFlow orderCancelFlow) {
        Long flowId = orderCancelFlow.getFlowId();
        BizOrderCancelFlowRel flowRel = getFlowMasterRel(flowId);
        Long orderId = flowRel.getSourceOrderId();
        Integer orderType = flowRel.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            // 先关闭
            exportOrderCancelService.doCloseOrder(orderId, orderType, orderCancelFlow.getCreateName());
            // 再解冻
            exportOrderCancelService.unFreezeOrder(orderId, orderType);

        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            // 先关闭
            domesticOrderCancelService.doCloseOrder(orderId, orderType, orderCancelFlow.getCreateName());
            // 再解冻
            domesticOrderCancelService.unFreezeOrder(orderId, orderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            // 先关闭
            purchaseOrderCancelService.doCloseOrder(orderId, orderType, orderCancelFlow.getCreateName());
            // 再解冻
            List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(flowId);
            purchaseOrderCancelService.unFreezeOrder(flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet()));
        }
        // 更新流程状态为已完成
        updateFlowStatus(flowId, BizCancelFlowStatusEnum.COMPLETED.getValue());
        // 推送关闭成功消息
        pushAgreeMsg(orderCancelFlow, orderId, orderType);
    }

    /**
     * 校验订单是否可以撤回作废
     *
     * @param cancelReqVo 订单信息
     * @return 是否可以发起
     */
    public BaseResult<Object> doCheckRevokeCancel(BizOrderCancelCheckReqVo cancelReqVo) {
        log.info("cancel order check param = {}", JSONObject.toJSONString(cancelReqVo));
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        BaseResult<Object> result;
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            result = exportOrderCancelService.checkOrderRevokeCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            result = domesticOrderCancelService.checkOrderRevokeCancel(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            result = purchaseOrderCancelService.checkOrderRevokeCancel(sourceOrderId);
        } else {
            result = BaseResult.ofFail(OrderCancelErrorCode.BIZ_SELECTED_DATA_NOT_REVOKE_CANCEL);
        }
        return result;
    }

    /**
     * 订单撤回作废
     *
     * @param reqVo 作废订单参数
     * @return 是否发起成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revokeCancel(BizOrderCancelCheckReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("revoke cancel order start param = {}, userId = {}", JSONObject.toJSONString(reqVo), user.getUserId());
        // 校验订单是否可以撤回作废
        BaseResult<Object> baseResult = doCheckRevokeCancel(reqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Long sourceOrderId = reqVo.getSourceOrderId();
        // 查询作废的流程任务
        List<BizOrderCancelFlow> orderCancelFlows = getFlowBySourceIdAndType(Lists.newArrayList(sourceOrderId), NumberConstants.ZERO,
                BizCancelFlowStatusEnum.IN_PROGRESS.getValue(), true);
        if (CollUtil.isEmpty(orderCancelFlows)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_FLOW_INVALID);
        }
        if (orderCancelFlows.size() > NumberConstants.ONE) {
            return BaseResult.ofFail(OrderCancelErrorCode.CANCEL_FLOW_NOT_EXISTS);
        }
        BizOrderCancelFlow cancelFlow = orderCancelFlows.get(0);
        Long flowId = cancelFlow.getFlowId();
        // 作废审批加锁 防止与发起作废、作废审批冲突
        String lockKey = BizOrderCancelUtil.getApprovalLockKey(flowId);
        boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_BUSYING);
        }
        try {
            // 回滚订单
            rollbackToCancelOrder(flowId);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
        // 推送刷新消息
        pushAllTaskMsg(flowId, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验订单撤回关闭校验
     *
     * @param cancelReqVo 订单信息
     * @return 是否可以发起
     */
    public BaseResult<Object> doCheckRevokeClose(BizOrderCancelCheckReqVo cancelReqVo) {
        log.info("cancel order check param = {}", JSONObject.toJSONString(cancelReqVo));
        Long sourceOrderId = cancelReqVo.getSourceOrderId();
        Integer sourceOrderType = cancelReqVo.getSourceOrderType();
        BaseResult<Object> result;
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            result = exportOrderCancelService.checkOrderRevokeClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            result = domesticOrderCancelService.checkOrderRevokeClose(sourceOrderId, sourceOrderType);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            result = purchaseOrderCancelService.checkOrderRevokeClose(sourceOrderId, sourceOrderType);
        } else {
            result = BaseResult.ofFail(OrderCancelErrorCode.BIZ_SELECTED_DATA_NOT_REVOKE_CLOSE);
        }
        return result;
    }

    /**
     * 订单撤回关闭
     *
     * @param reqVo 订单信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revokeClose(BizOrderCancelCheckReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("revoke close order start param = {}, userId = {}", JSONObject.toJSONString(reqVo), user.getUserId());
        // 校验订单是否可以撤回作废
        BaseResult<Object> baseResult = doCheckRevokeClose(reqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Long sourceOrderId = reqVo.getSourceOrderId();
        // 查询作废的流程任务
        List<BizOrderCancelFlow> orderCancelFlows = getFlowBySourceIdAndType(Lists.newArrayList(sourceOrderId), NumberConstants.ONE,
                BizCancelFlowStatusEnum.IN_PROGRESS.getValue(), true);
        if (CollUtil.isEmpty(orderCancelFlows)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_FLOW_INVALID);
        }
        if (orderCancelFlows.size() > NumberConstants.ONE) {
            return BaseResult.ofFail(OrderCancelErrorCode.CLOSE_FLOW_NOT_EXISTS);
        }
        BizOrderCancelFlow cancelFlow = orderCancelFlows.get(0);
        Long flowId = cancelFlow.getFlowId();
        // 作废审批加锁 防止与发起作废、作废审批冲突
        String lockKey = BizOrderCancelUtil.getApprovalLockKey(flowId);
        Boolean tryLock = RedissonUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(tryLock)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_BUSYING);
        }
        try {
            // 回滚订单
            rollbackToCloseOrder(flowId);
        } finally {
            // 最后释放锁
            RedissonUtil.unlock(lockKey);
        }
        // 推送刷新消息
        pushAllTaskMsg(flowId, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 通过作废单据ID查询作废流程任务
     *
     * @param sourceOrderIds 作废单据ID
     * @return 作废流程对象
     */
    public List<BizOrderCancelFlow> getFlowBySourceIdAndType(List<Long> sourceOrderIds, Integer flowType, Integer flowStatus, Boolean isMasterOrder) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getFlowBySourceIdAndType(sourceOrderIds, flowType, flowStatus, isMasterOrder);
    }

    /**
     * 回滚作废中的订单
     *
     * @param flowId 作废流程ID
     */
    public void rollbackToCancelOrder(Long flowId) {
        List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(flowId);
        BizOrderCancelFlowRel cancelFlowRel = flowRelList.get(0);
        Integer orderType = cancelFlowRel.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.revokeCancelOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.revokeCancelOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            Set<Long> sourceOrderIds = flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet());
            purchaseOrderCancelService.revokeCancelOrder(sourceOrderIds, flowRelList);
        }
        // 更新流程状态为已完成
        updateFlowStatus(flowId, BizCancelFlowStatusEnum.COMPLETED.getValue());
    }

    public void rollbackToCloseOrder(Long flowId) {
        List<BizOrderCancelFlowRel> flowRelList = getFlowRelList(flowId);
        BizOrderCancelFlowRel cancelFlowRel = flowRelList.get(0);
        Integer orderType = cancelFlowRel.getSourceOrderType();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
            exportOrderCancelService.revokeCloseOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
            domesticOrderCancelService.revokeCloseOrder(flowRelList);
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
            Set<Long> sourceOrderIds = flowRelList.stream()
                    .map(BizOrderCancelFlowRel::getSourceOrderId).collect(Collectors.toSet());
            purchaseOrderCancelService.revokeCloseOrder(sourceOrderIds, flowRelList);
        }
        // 更新流程状态为已完成
        updateFlowStatus(flowId, BizCancelFlowStatusEnum.COMPLETED.getValue());
    }
}
