package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OrderRemarkOperationEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsOrderRemarkMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderRemarkLog;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.vo.req.WmsOrderRemarkAddReq;
import com.huake.erp.wms.vo.req.WmsOrderRemarkEditReq;
import com.huake.erp.wms.vo.req.WmsOrderRemarkListReq;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkListByGroupVo;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkListVo;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

/**
 * 业务-订单备注传递表(WmsOrderRemark) 服务实现类
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Service
public class WmsOrderRemarkService extends ServiceImpl<WmsOrderRemarkMapper, WmsOrderRemark> {

    @Resource
    private WmsOrderTraceService wmsOrderTraceService;

    @Resource
    private WmsOrderRemarkLogService wmsOrderRemarkLogService;

    @Resource
    private BizPurchaseOrderService bizPurchaseOrderService;

    @Resource
    private WmsInvoiceService wmsInvoiceService;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor virThreadPoolExecutor;

    /**
     * 1.根据当前单据id调用WmsOrderTraceService.queryTrace获取当前单据所有关联单据
     * 2.比对备注传递表中orderId在关联单据中，已提交并且被传递单据id为空的数据
     * 3.更新查找出来的所有备注信息更新被传递的单据id数据
     * 4.保存本次新增的备注传递信息
     * 5.保存本次新增的备注传递信息记录信息
     *
     * @param orderId        当前订单id
     * @param orderCode      当前订单code
     * @param wmsOrderRemark 保存的备注信息
     */
    @Transactional(rollbackFor = Exception.class)
//    public void orderSaveAddRemark(Long orderId, String orderCode, List<WmsOrderRemark> wmsOrderRemark) {
//        SecurityUserInfo userInfo = SecurityUtil.getUser();
//        virThreadPoolExecutor.submit(() -> {
//            try {
//                HuakeSecurityContextHolder.setContext(userInfo);
    // 异步线程执行doSave方法， 方法中溯源的方法无法获取到上下游关系，导致无法实现正常的操作，此处先屏蔽，后续处理优化
//                doSave(orderId, orderCode, wmsOrderRemark);
//            } catch (Exception e) {
//                log.error("orderSaveAddRemark exception", e);
//            } finally {
//                HuakeSecurityContextHolder.clearContext();
//            }
//        });
//    }

    /**
     *
     * @param orderId        当前订单id
     * @param orderCode      当前订单code
     * @param wmsOrderRemark 保存的备注信息
     */
    public void orderSaveAddRemark(Long orderId, String orderCode, List<WmsOrderRemark> wmsOrderRemark) {
        // 当单据为手动新增时候时，需要对本单据的备注传递信息进行保存，新增备注传递信息操作记录
        //1.保存本次新增的备注传递信息(仅手动新增需要保存备注传递信息，提交生成只做关联显示)
        saveNewWmsOrderRemark(orderId, orderCode, wmsOrderRemark);

        // 当单据为提交生成时，需要对前置单据的备注传递信息进行 数据回填，操作记录也需要回填 ,
        // 单据为拆单时，需要对前置单据的备注传递信息进行 数据回填，操作记录也需要回填,  其次：需要生成本单据相关联的备注传递信息
        // 1.根据当前单据id调用WmsOrderTraceService.queryTrace获取当前单据所有关联单据
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTraceAll(null, orderId);
        if (!wmsOrderTraces.isEmpty()) {
            //获取当前单据类型
            List<Integer> list = wmsOrderTraces.stream()
                    .filter(item -> item.getOrderId().equals(orderId)).map(WmsOrderTrace::getOrderType).toList();
            Integer billType = list.get(0);
            //
            Set<Long> relationsTraces = wmsOrderTraces.stream().filter(item -> !item.getOrderId().equals(orderId))
                    .map(WmsOrderTrace::getOrderId).collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(relationsTraces) && CollUtil.isNotEmpty(list)) {
                //2.比对备注传递表中orderId在关联单据中
                List<WmsOrderRemark> relationsData = this.list(new LambdaQueryWrapper<WmsOrderRemark>()
                        .in(WmsOrderRemark::getOrderId, relationsTraces)
                        .eq(WmsOrderRemark::getOrderRemarkType, billType));
                //3.更新查找出来的所有备注信息更新被传递的单据id数据, 如果单据已有被传递id则需新增一条备注信息满足一对多的关系
                if (!relationsData.isEmpty()) {
                    //记录需要处理的备注
                    List<WmsOrderRemark> needProcessData = new ArrayList<>();
                    //记录需要处理的备注
                    List<WmsOrderRemark> fuzzyData = new ArrayList<>();
                    doProcessOrderRemark(orderId, orderCode, relationsData, relationsTraces, needProcessData, fuzzyData);
                    //对拆单的备注信息进行添加
                    saveFyzzyOrderRemark(orderId, orderCode, fuzzyData);

                    //未处理的备注过滤
                    if (CollUtil.isNotEmpty(needProcessData)) {
                        this.updateBatchById(needProcessData);
                    }

                    if (CollUtil.isNotEmpty(needProcessData)) {
                        //4.回填本次回填关联单据信息的相关历史操作记录中
                        backFillOrderRemarkLogs(needProcessData, billType);
                    }
                }

                //本单中新增的内部备注，需要执行与新增时同样的回填逻辑
                List<WmsOrderRemark> innerRemarkData = this.list(new LambdaQueryWrapper<WmsOrderRemark>()
                        .eq(WmsOrderRemark::getOrderId, orderId)
                        .eq(WmsOrderRemark::getOrderType, billType));

                if (CollUtil.isNotEmpty(innerRemarkData)) {
                    List<Integer> targetTypes = innerRemarkData.stream().map(WmsOrderRemark::getOrderRemarkType).toList();
                    List<WmsOrderTrace> relationTargetOrders = wmsOrderTraces.stream()
                            .filter(item -> targetTypes.contains(item.getOrderType())).toList();
                    Map<Integer, List<WmsOrderTrace>> orderTraceMap = relationTargetOrders.stream()
                            .collect(groupingBy(WmsOrderTrace::getOrderType, toList()));
                    List<WmsOrderRemark> insertRemarkList = new ArrayList<>();
                    List<WmsOrderRemarkLog> insertLogList = new ArrayList<>();
                    SecurityUserInfo user = SecurityUtil.getUser();
                    for (WmsOrderRemark innerRemarkDatum : innerRemarkData) {
                        Integer orderType = innerRemarkDatum.getOrderRemarkType();
                        if (orderTraceMap.containsKey(orderType)) {
                            if (orderTraceMap.get(orderType).size() == 1) {
                                innerRemarkDatum.setOrderRemarkId(orderTraceMap.get(orderType).get(0).getOrderId());
                                innerRemarkDatum.setOrderRemarkCode(orderTraceMap.get(orderType).get(0).getOrderCode());
                                innerRemarkDatum.setOrderRemarkType(orderTraceMap.get(orderType).get(0).getOrderType());
                                WmsOrderRemarkLog wmsOrderRemarkLog = new WmsOrderRemarkLog();
                                BeanUtils.copyProperties(innerRemarkDatum, wmsOrderRemarkLog);
                                wmsOrderRemarkLog.setOperationType(OrderRemarkOperationEnum.ADD.getValue());
                                wmsOrderRemarkLog.setId(IdWorker.getId());
                                wmsOrderRemarkLog.setRemarkId(innerRemarkDatum.getId());
                                insertLogList.add(wmsOrderRemarkLog);
                            } else {
                                List<WmsOrderTrace> targetOrderInfos = orderTraceMap.get(orderType);
                                for (int i = 0; i < targetOrderInfos.size(); i++) {
                                    WmsOrderRemarkLog wmsOrderRemarkLog = new WmsOrderRemarkLog();

                                    if (i == 0) {
                                        innerRemarkDatum.setOrderRemarkId(targetOrderInfos.get(0).getOrderId());
                                        innerRemarkDatum.setOrderRemarkCode(targetOrderInfos.get(0).getOrderCode());
                                        innerRemarkDatum.setOrderRemarkType(targetOrderInfos.get(0).getOrderType());
                                        BeanUtils.copyProperties(innerRemarkDatum, wmsOrderRemarkLog);
                                        wmsOrderRemarkLog.setOperationType(OrderRemarkOperationEnum.ADD.getValue());
                                        wmsOrderRemarkLog.setId(IdWorker.getId());
                                        wmsOrderRemarkLog.setRemarkId(innerRemarkDatum.getId());
                                        insertLogList.add(wmsOrderRemarkLog);
                                    } else {
                                        WmsOrderRemark insertEntity = new WmsOrderRemark();
                                        long remarkId = IdWorker.getId();
                                        insertEntity.setId(remarkId);
                                        insertEntity.setOrderId(orderId);
                                        insertEntity.setOrderCode(orderCode);
                                        insertEntity.setOrderType(innerRemarkDatum.getOrderType());
                                        insertEntity.setOrderRemarkId(targetOrderInfos.get(i).getOrderId());
                                        insertEntity.setOrderRemarkCode(targetOrderInfos.get(i).getOrderCode());
                                        insertEntity.setOrderRemarkType(targetOrderInfos.get(i).getOrderType());
                                        insertEntity.setRemark(innerRemarkDatum.getRemark());
                                        insertEntity.setCreateBy(user.getUserId());
                                        insertEntity.setCreateTime(new Date());
                                        insertEntity.setOrgId(user.getOrgId());
                                        insertEntity.setTenantId(user.getTenantId());
                                        insertRemarkList.add(insertEntity);
                                        BeanUtils.copyProperties(innerRemarkDatum, wmsOrderRemarkLog);
                                        wmsOrderRemarkLog.setId(IdWorker.getId());
                                        wmsOrderRemarkLog.setRemarkId(remarkId);
                                        wmsOrderRemarkLog.setOperationType(OrderRemarkOperationEnum.ADD.getValue());
                                        insertLogList.add(wmsOrderRemarkLog);
                                    }
                                }
                            }
                        } else {
                            WmsOrderRemarkLog wmsOrderRemarkLog = new WmsOrderRemarkLog();
                            BeanUtils.copyProperties(innerRemarkDatum, wmsOrderRemarkLog);
                            wmsOrderRemarkLog.setId(IdWorker.getId());
                            wmsOrderRemarkLog.setRemarkId(innerRemarkDatum.getId());
                            wmsOrderRemarkLog.setOperationType(OrderRemarkOperationEnum.ADD.getValue());
                            insertLogList.add(wmsOrderRemarkLog);
                        }
                    }
                    //修改 内部备注信息
                    updateBatchById(innerRemarkData);
                    //新增日志信息
                    wmsOrderRemarkLogService.saveBatch(insertLogList);
                    //新增一对多的备注信息
                    if (CollUtil.isNotEmpty(insertRemarkList)) {
                        this.saveBatch(insertRemarkList);
                    }
                }

            }
        }
    }

    private void backFillOrderRemarkLogs(List<WmsOrderRemark> needProcessData, Integer billType) {
        Map<Long, WmsOrderRemark> relationsDataMap = needProcessData.stream()
                .collect(Collectors.toMap(WmsOrderRemark::getId, p -> p));
        List<WmsOrderRemarkLog> remarkLogs = wmsOrderRemarkLogService.list(new LambdaQueryWrapper<WmsOrderRemarkLog>()
                .in(WmsOrderRemarkLog::getRemarkId, relationsDataMap.keySet())
                .eq(WmsOrderRemarkLog::getOrderRemarkType, billType));
        for (WmsOrderRemarkLog remarkLog : remarkLogs) {
            if (relationsDataMap.containsKey(remarkLog.getRemarkId())) {
                remarkLog.setOrderRemarkId(relationsDataMap.get(remarkLog.getRemarkId()).getOrderRemarkId());
                remarkLog.setOrderRemarkCode(relationsDataMap.get(remarkLog.getRemarkId()).getOrderRemarkCode());
            }
        }
        wmsOrderRemarkLogService.updateBatchById(remarkLogs);
    }

    private void saveFyzzyOrderRemark(Long orderId, String orderCode, List<WmsOrderRemark> fuzzyData) {
        if (CollUtil.isNotEmpty(fuzzyData)) {
            Map<Long, WmsOrderRemark> collect = fuzzyData.stream()
                    .collect(Collectors.toMap(WmsOrderRemark::getOrderId, p -> p, (v1, v2) -> v1));
            List<WmsOrderRemark> relationRemark = new ArrayList<>();
            for (Map.Entry<Long, WmsOrderRemark> longWmsOrderRemarkEntry : collect.entrySet()) {
                WmsOrderRemark wmsOrderRemark1 = new WmsOrderRemark();
                WmsOrderRemark value = longWmsOrderRemarkEntry.getValue();
                BeanUtils.copyProperties(value, wmsOrderRemark1);
                wmsOrderRemark1.setId(IdWorker.getId());
                wmsOrderRemark1.setOrderRemarkId(orderId);
                wmsOrderRemark1.setOrderRemarkCode(orderCode);
                relationRemark.add(wmsOrderRemark1);
            }
            saveBatch(relationRemark);

            //添加源头单据的备注操作记录
            orderSaveRemarkLog(relationRemark, OrderRemarkOperationEnum.ADD);
        }
    }

    private static void doProcessOrderRemark(Long orderId, String orderCode, List<WmsOrderRemark> relationsData,
                                             Set<Long> relationsTraces, List<WmsOrderRemark> needProcessData,
                                             List<WmsOrderRemark> fuzzyData) {
        for (WmsOrderRemark remark : relationsData) {
            //如果溯源信息中
            if (relationsTraces.contains(remark.getOrderId())) {
                //当前单据类型为第一个单据，则orderRemarkId为空，且orderRemarkCode为空，则，修改备注传递信息中的id和code
                if (ObjectUtil.isNull(remark.getOrderRemarkId())) {
                    remark.setOrderRemarkId(orderId);
                    remark.setOrderRemarkCode(orderCode);
                    needProcessData.add(remark);
                } else if (!remark.getOrderRemarkId().equals(orderId)) {
                    //当单据类型为拆单的情况下，则orderRemarkId不为空，且orderRemarkCode不为空，但是orderRemarkId和当前orderId不相等，则需要新增一条备注信息
                    fuzzyData.add(remark);

                } else {
                    //说明本单据已经完善了相关备注信息，无需处理
                }
            }
        }
    }

    private void saveNewWmsOrderRemark(Long orderId, String orderCode, List<WmsOrderRemark> wmsOrderRemark) {
        if (wmsOrderRemark != null && !wmsOrderRemark.isEmpty()) {
            SecurityUserInfo user = SecurityUtil.getUser();
            for (WmsOrderRemark remark : wmsOrderRemark) {
                remark.setId(IdWorker.getId());
                remark.setOrderId(orderId);
                remark.setOrderCode(orderCode);
                remark.setOrderType(remark.getOrderType());
                remark.setCreateBy(user.getUserId());
                remark.setCreateTime(new Date());
                remark.setOrgId(user.getOrgId());
                remark.setTenantId(user.getTenantId());
            }
            this.saveBatch(wmsOrderRemark);

        }
    }


    /**
     * 保存备注操作记录数据
     *
     * @param wmsOrderRemark 备注传递数据
     * @param enumData       操作枚举
     */
    private void orderSaveRemarkLog(List<WmsOrderRemark> wmsOrderRemark, OrderRemarkOperationEnum enumData) {
        List<WmsOrderRemarkLog> wmsOrderRemarkList = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (WmsOrderRemark remark : wmsOrderRemark) {
            WmsOrderRemarkLog remarkLog = new WmsOrderRemarkLog();
            BeanUtils.copyProperties(remark, remarkLog);
            remarkLog.setRemarkId(remark.getId());
            remarkLog.setOperationType(enumData.getValue());
            remarkLog.setOldRemark("");
            setBaseData(remarkLog, user);
            wmsOrderRemarkList.add(remarkLog);
        }
        wmsOrderRemarkLogService.saveBatch(wmsOrderRemarkList);
    }


    /**
     * 备注信息保存
     *
     * @param req 备注信息请求
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(WmsOrderRemarkAddReq req) {
        List<Integer> orderRemarkTypes = req.getOrderRemarkTypes();
        if (CollUtil.isNotEmpty(orderRemarkTypes)) {
            //查询本订单的前置单据
            Map<Integer, List<WmsOrderTrace>> matchingOrdersMap = new HashMap<>();
            List<WmsOrderTrace> allRelationOrders = wmsOrderTraceService.queryTraceAll(null, req.getOrderId());
            if (CollUtil.isNotEmpty(allRelationOrders)) {
                List<WmsOrderTrace> matchingOrders = allRelationOrders.stream()
                        .filter(item -> orderRemarkTypes.contains(item.getOrderType())).toList();
                Map<Integer, List<WmsOrderTrace>> orderTraceMap = matchingOrders.stream()
                        .collect(groupingBy(WmsOrderTrace::getOrderType, toList()));

                matchingOrdersMap.putAll(orderTraceMap);
            }
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            List<WmsOrderRemark> saveEntities = new ArrayList<>();
            for (Integer orderRemarkType : orderRemarkTypes) {
                if (matchingOrdersMap.containsKey(orderRemarkType)) {
                    List<WmsOrderTrace> wmsOrderTraces = matchingOrdersMap.get(orderRemarkType);
                    for (WmsOrderTrace wmsOrderTrace : wmsOrderTraces) {
                        WmsOrderRemark wmsOrderRemark = new WmsOrderRemark();
                        wmsOrderRemark.setId(IdWorker.getId());
                        wmsOrderRemark.setOrderId(req.getOrderId());
                        wmsOrderRemark.setOrderCode(req.getOrderCode());
                        wmsOrderRemark.setOrderType(req.getOrderType());
                        wmsOrderRemark.setOrderRemarkId(wmsOrderTrace.getOrderId());
                        wmsOrderRemark.setOrderRemarkCode(wmsOrderTrace.getOrderCode());
                        wmsOrderRemark.setOrderRemarkType(orderRemarkType);
                        wmsOrderRemark.setRemark(req.getRemark());
                        wmsOrderRemark.setCreateBy(user.getUserId());
                        wmsOrderRemark.setCreateTime(new Date());

                        wmsOrderRemark.setOrgId(user.getOrgId());
                        wmsOrderRemark.setTenantId(user.getTenantId());
                        saveEntities.add(wmsOrderRemark);
                    }
                } else {
                    WmsOrderRemark wmsOrderRemark = new WmsOrderRemark();
                    wmsOrderRemark.setId(IdWorker.getId());
                    wmsOrderRemark.setOrderId(req.getOrderId());
                    wmsOrderRemark.setOrderCode(req.getOrderCode());
                    wmsOrderRemark.setOrderType(req.getOrderType());

                    wmsOrderRemark.setOrderRemarkType(orderRemarkType);
                    wmsOrderRemark.setRemark(req.getRemark());

                    wmsOrderRemark.setCreateBy(user.getUserId());
                    wmsOrderRemark.setCreateTime(new Date());

                    wmsOrderRemark.setOrgId(user.getOrgId());
                    wmsOrderRemark.setTenantId(user.getTenantId());
                    saveEntities.add(wmsOrderRemark);
                }
            }
            saveBatch(saveEntities);

            //保存订单操作记录
            List<WmsOrderRemarkLog> list = new ArrayList<>(saveEntities.size());
            for (WmsOrderRemark saveEntity : saveEntities) {
                WmsOrderRemarkLog remarkLog = new WmsOrderRemarkLog();
                BeanUtils.copyProperties(saveEntity, remarkLog);
                remarkLog.setOperationType(OrderRemarkOperationEnum.ADD.getValue());
                remarkLog.setOldRemark("");
                remarkLog.setRemarkId(saveEntity.getId());
                setBaseData(remarkLog, user);
                list.add(remarkLog);
            }
            wmsOrderRemarkLogService.saveBatch(list);

            return BaseResult.ofSuccess(saveEntities.size());

        }

        //如果单据当前状态为已提交，需增加单据提交流程
//        if (SubmitEnum.SUBMIT.getKey().equals(req.getRemarkSubmit())) {
//            this.orderSubmitAddRemark(req.getOrderId());
//        }
        return BaseResult.ofSuccess(0);
    }

    /**
     * 备注信息编辑
     *
     * @param req 备注编辑对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(WmsOrderRemarkEditReq req) {
        //查询本次修改的备注对应的原有目标单据类型
        List<WmsOrderRemark> wmsOrderRemarks = baseMapper.selectList(new LambdaQueryWrapper<WmsOrderRemark>()
                .in(WmsOrderRemark::getId, req.getIds())
                .eq(WmsOrderRemark::getOrderId, req.getOrderId()));
        if (CollUtil.isEmpty(wmsOrderRemarks) || !ObjectUtil.equals(req.getIds().size(), wmsOrderRemarks.size())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_IS_INCORRECT);
        }

        List<Integer> list = wmsOrderRemarks.stream().map(WmsOrderRemark::getOrderRemarkType).distinct().toList();
        if (list.size() > 1) {
            return BaseResult.ofFail(WmsErrorCode.BATCH_OPERATION_IS_NOT_SUPPORTED_TEMPORARILY);
        }
        List<Long> createUserId = wmsOrderRemarks.stream().map(WmsOrderRemark::getCreateBy).distinct().toList();
        if (!ObjectUtil.equals(createUserId.get(0), SecurityUtil.getUser().getUserId())) {
            return BaseResult.ofFail(WmsErrorCode.CANNOT_MODIFY_OTHERS_DOCUMENT_REMARK_INFORMATION);
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        //增加备注信息编辑记录
        List<WmsOrderRemark> updateEntities = new ArrayList<>();
        List<WmsOrderRemarkLog> remarkLogs = new ArrayList<>();
        for (WmsOrderRemark wmsOrderRemark : wmsOrderRemarks) {
            String oldRemark = wmsOrderRemark.getRemark();
            String newRemark = req.getRemark();
            if (!ObjectUtil.equals(oldRemark, newRemark)) {
                wmsOrderRemark.setRemark(newRemark);
                updateEntities.add(wmsOrderRemark);
            }
            WmsOrderRemarkLog remarkLog = new WmsOrderRemarkLog();
            BeanUtils.copyProperties(wmsOrderRemark, remarkLog);
            remarkLog.setOperationType(OrderRemarkOperationEnum.UPDATE.getValue());
            remarkLog.setOldRemark(oldRemark);
            setBaseData(remarkLog, user);
            remarkLogs.add(remarkLog);
        }
        updateBatchById(updateEntities);
        wmsOrderRemarkLogService.saveBatch(remarkLogs);
        return BaseResult.ofSuccess();
    }

    /**
     * 备注信息删除
     *
     * @param ids 删除ids
     * @return 是否删除
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ids == null || ids.isEmpty()) {
            return BaseResult.ofFail(WmsErrorCode.PLEASE_SELECT_THE_REMARK_TO_BE_DELETED);
        }

        List<WmsOrderRemark> remarks = baseMapper.selectList(new LambdaQueryWrapper<WmsOrderRemark>()
                .in(WmsOrderRemark::getId, ids));

        //存储创建人和删除的创建人不相同认为权限不够
        List<String> noDeleteCodes = new ArrayList<>();
        for (WmsOrderRemark remark : remarks) {
            if (!user.getUserId().equals(remark.getCreateBy())) {
                noDeleteCodes.add(remark.getOrderCode());
            }
        }

        //删除权限只在创建人
        if (!noDeleteCodes.isEmpty()) {
            return BaseResult.ofFail(WmsErrorCode.NO_DELETION_PERMISSION);
        }
        //增加备注信息删除记录
        List<WmsOrderRemarkLog> wmsOrderRemarkList = new ArrayList<>();
        for (WmsOrderRemark remark : remarks) {
            WmsOrderRemarkLog remarkLog = new WmsOrderRemarkLog();
            BeanUtils.copyProperties(remark, remarkLog);
            remarkLog.setRemarkId(remark.getId());
            remarkLog.setOperationType(OrderRemarkOperationEnum.DELETE.getValue());
            remarkLog.setOldRemark(remark.getRemark());
            remarkLog.setRemark("");
            setBaseData(remarkLog, user);
            wmsOrderRemarkList.add(remarkLog);
        }
        wmsOrderRemarkLogService.saveBatch(wmsOrderRemarkList);
        //删除备注信息
        this.removeByIds(ids);

        return BaseResult.ofSuccess(ids.size());
    }

    /**
     * 备注信息列表查询
     *
     * @param req 列表查询参数
     * @return 备注信息数据
     */
    public BaseResult<List<WmsOrderRemarkListByGroupVo>> queryRemark(WmsOrderRemarkListReq req) {
        // 如若当前单据为合并单据，则需要展示当前单据的子单内所有备注信息
        List<Long> checkIds = new ArrayList<>();
        if (ObjectUtil.equals(req.getOrderType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            BizPurchaseOrderBase orderBase = bizPurchaseOrderService.getById(req.getOrderId());
            if (ObjectUtil.isNull(orderBase)) {
                return BaseResult.ofSuccess(Lists.newArrayList());
            }
            if (ObjectUtil.equals(orderBase.getSaleOrderType(), BizSourceBillTypeEnum.MERGE.getValue())) {
                List<BizPurchaseOrderBase> bizPurchaseOrderBases = bizPurchaseOrderService.getBaseMapper()
                        .selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                                .eq(BizPurchaseOrderBase::getMasterOrderId, orderBase.getOrderId()));
                List<Long> list = bizPurchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
                checkIds.addAll(list);
            } else {
                checkIds.add(req.getOrderId());
            }
        } else if (ObjectUtil.equals(req.getOrderType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            List<WmsInvoiceBase> wmsInvoiceBases = wmsInvoiceService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                            .eq(WmsInvoiceBase::getParentId, req.getOrderId()));
            if (CollUtil.isNotEmpty(wmsInvoiceBases)) {
                List<Long> list = wmsInvoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).toList();
                checkIds.addAll(list);
            }
            checkIds.add(req.getOrderId());

        } else {
            checkIds.add(req.getOrderId());
        }
        List<WmsOrderRemarkListVo> result = baseMapper.queryRemark(checkIds);
        if (!result.isEmpty()) {
            for (WmsOrderRemarkListVo record : result) {
                record.setOrderTypeStr(BizSourceBillTypeEnum.getDescByValue(record.getOrderType()));
                record.setOrderRemarkTypeStr(BizSourceBillTypeEnum.getDescByValue(record.getOrderRemarkType()));
            }
        }
        //对返回数据进行聚合处理
        Map<Long, List<WmsOrderRemarkListVo>> orderGroupMap = result.stream().collect(groupingBy(WmsOrderRemarkListVo::getOrderId, toList()));
        List<WmsOrderRemarkListByGroupVo> resultList = new ArrayList<>();
        for (Map.Entry<Long, List<WmsOrderRemarkListVo>> longListEntry : orderGroupMap.entrySet()) {
            List<WmsOrderRemarkListVo> remarkList = longListEntry.getValue();
            Map<Integer, List<WmsOrderRemarkListVo>> orderRemarkTypeGroupMap = remarkList.stream().collect(groupingBy(WmsOrderRemarkListVo::getOrderRemarkType, toList()));
            for (Map.Entry<Integer, List<WmsOrderRemarkListVo>> integerListEntry : orderRemarkTypeGroupMap.entrySet()) {
                WmsOrderRemarkListByGroupVo wmsOrderRemarkListByGroupVo = new WmsOrderRemarkListByGroupVo();
                BeanUtils.copyProperties(integerListEntry.getValue().get(0), wmsOrderRemarkListByGroupVo);

                List<WmsOrderRemarkListByGroupVo.RemarkOrderInfo> list = new ArrayList<>();
                for (WmsOrderRemarkListVo wmsOrderRemarkListVo : integerListEntry.getValue()) {
                    WmsOrderRemarkListByGroupVo.RemarkOrderInfo remarkOrderInfo = new WmsOrderRemarkListByGroupVo.RemarkOrderInfo();
                    remarkOrderInfo.setId(wmsOrderRemarkListVo.getId());
                    remarkOrderInfo.setOrderRemarkId(wmsOrderRemarkListVo.getOrderRemarkId());
                    remarkOrderInfo.setOrderRemarkCode(wmsOrderRemarkListVo.getOrderRemarkCode());
                    list.add(remarkOrderInfo);
                }
                wmsOrderRemarkListByGroupVo.setRemarkOrderInfos(list);
                resultList.add(wmsOrderRemarkListByGroupVo);
            }
        }

        return BaseResult.ofSuccess(resultList.stream()
                .sorted(Comparator.comparing(WmsOrderRemarkListByGroupVo::getCreateTime).reversed()).toList());
    }

    /**
     * 增加备注记录基本信息
     *
     * @param remarkLog 备注操作记录
     */
    private static void setBaseData(WmsOrderRemarkLog remarkLog, SecurityUserInfo user) {
        remarkLog.setId(IdWorker.getId());
        remarkLog.setOrderRemarkTypeName(BizSourceBillTypeEnum.getDescByValue(remarkLog.getOrderRemarkType()));
        remarkLog.setCreateBy(user.getUserId());
        remarkLog.setCreateTime(new Date());
        remarkLog.setOrgId(user.getOrgId());
        remarkLog.setTenantId(user.getTenantId());
    }


    /**
     * 存在单据一对多关系时，增加备注传递信息
     *
     * @param orderId    订单id
     * @param orderCode  订单编码
     * @param newRemarks 需新增的备注
     * @param remark     传递备注信息
     */
    private static void addNewRemarks(Long orderId, String orderCode, List<WmsOrderRemark> newRemarks, WmsOrderRemark remark) {
        WmsOrderRemark newRemark = new WmsOrderRemark();
        BeanUtils.copyProperties(remark, newRemark);
        newRemark.setId(IdWorker.getId());
        newRemark.setCreateBy(SecurityUtil.getUser().getUserId());
        newRemark.setCreateTime(new Date());
        newRemark.setOrgId(SecurityUtil.getUser().getOrgId());
        newRemark.setTenantId(SecurityUtil.getUser().getTenantId());
        newRemark.setOrderRemarkId(orderId);
        newRemark.setOrderRemarkCode(orderCode);
        newRemarks.add(newRemark);
    }

    /**
     * 关联单据修改后，备注信息的重新绑定
     *
     * @param orderId 单据id
     */
    public void updateRemarkAfterOrderUpdateRelationOrders(Long orderId, String orderCode, Integer orderType) {

        List<Long> deleteLogIds = new ArrayList<>();
        List<Long> updateLogIds = new ArrayList<>();


        //查询历史中本单据发起的内部备注，此类备注信息依然需要，只是有可能替换掉目标单据信息
        updateSelfRemarks(orderId, orderCode, orderType, updateLogIds, deleteLogIds);

        //查询历史中以自己的单据类型为目标的内部备注信息
        updateAsTargetRemarks(Collections.singletonList(orderId), orderType, updateLogIds, deleteLogIds);

        //修复内部备注操作记录
        if (CollUtil.isNotEmpty(updateLogIds)) {
            wmsOrderRemarkLogService.update(new LambdaUpdateWrapper<WmsOrderRemarkLog>()
                    .in(WmsOrderRemarkLog::getId, updateLogIds)
                    .set(WmsOrderRemarkLog::getOrderRemarkId, null)
                    .set(WmsOrderRemarkLog::getOrderRemarkCode, null));
        }
        if (CollUtil.isNotEmpty(deleteLogIds)) {
            wmsOrderRemarkLogService.removeByIds(deleteLogIds);
        }

        //重新配置关联关系
        this.orderSaveAddRemark(orderId, orderCode, null);
    }

    private void updateSelfRemarks(Long orderId, String orderCode, Integer orderType,
                                   List<Long> updateLogIds, List<Long> deleteLogIds) {
        List<WmsOrderRemark> wmsOrderRemarks =
                baseMapper.selectList(new LambdaQueryWrapper<WmsOrderRemark>()
                        .eq(WmsOrderRemark::getOrderId, orderId)
                        .eq(WmsOrderRemark::getOrderCode, orderCode)
                        .eq(WmsOrderRemark::getOrderType, orderType));
        //删除掉现有的备注信息对应的目标订单信息，如同一目标类型有多个则删除剩余一个，及初始化内部备注
        if (CollUtil.isNotEmpty(wmsOrderRemarks)) {
            List<Integer> targetOrderTypes = new ArrayList<>();
            List<Long> deleteIds = new ArrayList<>();
            List<WmsOrderRemark> updateList = new ArrayList<>();

            for (WmsOrderRemark wmsOrderRemark : wmsOrderRemarks) {
                if (targetOrderTypes.contains(wmsOrderRemark.getOrderRemarkType())) {
                    deleteIds.add(wmsOrderRemark.getId());
                } else {
                    wmsOrderRemark.setOrderRemarkId(null);
                    wmsOrderRemark.setOrderRemarkCode(null);
                    updateList.add(wmsOrderRemark);
                    targetOrderTypes.add(wmsOrderRemark.getOrderRemarkType());
                    updateLogIds.add(wmsOrderRemark.getId());
                }
            }
            if (CollUtil.isNotEmpty(updateList)) {
                updateBatchById(updateList);
            }
            if (CollUtil.isNotEmpty(deleteIds)) {
                baseMapper.deleteByIds(deleteIds);
                deleteLogIds.addAll(deleteIds);
            }
        }
    }

    private void updateAsTargetRemarks(List<Long> orderIds, Integer orderType,
                                       List<Long> updateLogIds, List<Long> deleteLogIds) {
        // 查询已当前订单为接受方的内部备注信息
        List<WmsOrderRemark> wmsOrderTargetRemarks = baseMapper
                .selectList(new LambdaQueryWrapper<WmsOrderRemark>()
                        .eq(WmsOrderRemark::getOrderRemarkType, orderType)
                        .in(WmsOrderRemark::getOrderRemarkId, orderIds));
        List<Long> list = wmsOrderTargetRemarks.stream().map(WmsOrderRemark::getOrderId).toList();
        // 查询当前单据类型为目标单据的内部备注信息
        if (CollUtil.isNotEmpty(list)) {
            List<WmsOrderRemark> allOrderTargetRemarks = baseMapper
                    .selectList(new LambdaQueryWrapper<WmsOrderRemark>()
                            .eq(WmsOrderRemark::getOrderRemarkType, orderType)
                            .in(WmsOrderRemark::getOrderId, list));
            Map<Long, List<WmsOrderRemark>> allOrderTargetRemarksMap = allOrderTargetRemarks.stream().collect(groupingBy(WmsOrderRemark::getOrderId));

            if (CollUtil.isNotEmpty(wmsOrderTargetRemarks)) {
                List<Long> deleteIds = new ArrayList<>();
                List<WmsOrderRemark> updateList = new ArrayList<>();
                for (Long orderId : orderIds) {
                    distinguishOperations(orderId, updateLogIds, wmsOrderTargetRemarks, updateList, deleteIds, allOrderTargetRemarksMap);
                }
                if (CollUtil.isNotEmpty(updateList)) {
                    updateBatchById(updateList);
                }
                if (CollUtil.isNotEmpty(deleteIds)) {
                    baseMapper.deleteByIds(deleteIds);
                    deleteLogIds.addAll(deleteIds);
                }
            }
        }
    }

    private static void distinguishOperations(Long orderId, List<Long> updateLogIds,
                                              List<WmsOrderRemark> wmsOrderTargetRemarks,
                                              List<WmsOrderRemark> updateList, List<Long> deleteIds,
                                              Map<Long, List<WmsOrderRemark>> allOrderTargetRemarksMap) {
        Map<Long, List<WmsOrderRemark>> orderTargetRemarksMap = wmsOrderTargetRemarks.stream().collect(groupingBy(WmsOrderRemark::getOrderId));
        for (Map.Entry<Long, List<WmsOrderRemark>> integerListEntry : orderTargetRemarksMap.entrySet()) {
            if (allOrderTargetRemarksMap.containsKey(integerListEntry.getKey())) {
                List<WmsOrderRemark> wmsOrderRemarks = allOrderTargetRemarksMap.get(integerListEntry.getKey());
                List<WmsOrderRemark> list = wmsOrderRemarks.stream().filter(item -> ObjectUtil.equals(orderId, item.getOrderRemarkId())).toList();
                if (wmsOrderRemarks.size() > 1 && CollUtil.isNotEmpty(list)) {
                    deleteIds.add(list.get(0).getId());
                }else {
                    WmsOrderRemark wmsOrderRemark = wmsOrderRemarks.get(0);
                    wmsOrderRemark.setOrderRemarkId(null);
                    wmsOrderRemark.setOrderRemarkCode(null);
                    updateList.add(wmsOrderRemark);
                    updateLogIds.add(wmsOrderRemark.getId());
                }
            }
//            List<WmsOrderRemark> value = integerListEntry.getValue();
//            List<WmsOrderRemark> list = value.stream()
//                    .filter(order -> ObjectUtil.equals(orderId, order.getOrderRemarkId())).toList();
//            if (CollUtil.isNotEmpty(list)) {
//                if (value.size() == 1) {
//                    WmsOrderRemark wmsOrderRemark = list.get(0);
//                    wmsOrderRemark.setOrderRemarkId(null);
//                    wmsOrderRemark.setOrderRemarkCode(null);
//                    updateList.add(wmsOrderRemark);
//                    updateLogIds.add(wmsOrderRemark.getId());
//                } else if (value.size() > 1) {
//                    //直接删除本单的备注信息
//                    deleteIds.add(list.get(0).getId());
//                }
//            }
        }
    }


    /**
     * 删除订单后，删除该订单相关的所有备注
     *
     * @param orderId 单据id
     */
    public void deleteRemarkAfterOrderRemove(Long orderId, Integer orderType) {
        //删除以自己为主题的所有备注
        baseMapper.delete(new LambdaQueryWrapper<WmsOrderRemark>().eq(WmsOrderRemark::getOrderId, orderId));

        //删除自己为接收方的所有备注
        List<Long> deleteLogIds = new ArrayList<>();
        List<Long> updateLogIds = new ArrayList<>();
        updateAsTargetRemarks(Collections.singletonList(orderId), orderType, updateLogIds, deleteLogIds);
        //修改操作记录
        //修复内部备注操作记录
        if (CollUtil.isNotEmpty(updateLogIds)) {
            wmsOrderRemarkLogService.update(new LambdaUpdateWrapper<WmsOrderRemarkLog>()
                    .in(WmsOrderRemarkLog::getId, updateLogIds)
                    .set(WmsOrderRemarkLog::getOrderRemarkId, null)
                    .set(WmsOrderRemarkLog::getOrderRemarkCode, null));
        }
        if (CollUtil.isNotEmpty(deleteLogIds)) {
            wmsOrderRemarkLogService.removeByIds(deleteLogIds);
        }

    }

    /**
     * 删除订单后，删除该订单相关的所有备注
     *
     * @param orderIds  单据id
     * @param orderType 执行当前操作的单据类型
     */
    public void batchDeleteRemarkAfterOrderRemove(List<Long> orderIds, Integer orderType) {
        //删除以自己为主题的所有备注
        baseMapper.delete(new LambdaQueryWrapper<WmsOrderRemark>().in(WmsOrderRemark::getOrderId, orderIds));

        //删除自己为接收方的所有备注
        List<Long> deleteLogIds = new ArrayList<>();
        List<Long> updateLogIds = new ArrayList<>();
        updateAsTargetRemarks(orderIds, orderType, updateLogIds, deleteLogIds);
        //修改操作记录
        //修复内部备注操作记录
        if (CollUtil.isNotEmpty(updateLogIds)) {
            wmsOrderRemarkLogService.update(new LambdaUpdateWrapper<WmsOrderRemarkLog>()
                    .in(WmsOrderRemarkLog::getId, updateLogIds)
                    .set(WmsOrderRemarkLog::getOrderRemarkId, null)
                    .set(WmsOrderRemarkLog::getOrderRemarkCode, null));
        }
        if (CollUtil.isNotEmpty(deleteLogIds)) {
            wmsOrderRemarkLogService.removeByIds(deleteLogIds);
        }

    }
}

