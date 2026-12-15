package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsOrderTraceMapper;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.vo.req.WmsOrderTraceReq;
import com.huake.erp.wms.vo.resp.WmsOrderTraceLine;
import com.huake.erp.wms.vo.resp.WmsOrderTraceNode;
import com.huake.erp.wms.vo.resp.WmsOrderTraceResp;
import com.huake.erp.wms.vo.resp.WmsOrderTraceRespVo;
import com.huake.erp.wms.vo.resp.WmsOrderTraceTable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 业务-订单溯源表(WmsOrderTrace) 服务实现类
 *
 * @author wangkai
 * @since 2023-05-05
 */
@Service("wmsOrderTraceService")
public class WmsOrderTraceService extends ServiceImpl<WmsOrderTraceMapper, WmsOrderTrace> {

    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 添加订单溯源记录
     *
     * @param orderType  订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准
     * @param orderId    订单ID
     * @param orderCode  订单编号
     * @param preOrderId 前置订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(BizSourceBillTypeEnum orderType,
                       Long orderId,
                       String orderCode,
                       Long preOrderId) {
        WmsOrderTrace trace = new WmsOrderTrace();
        trace.setOrderType(orderType.getValue());
        trace.setOrderId(orderId);
        trace.setOrderCode(orderCode);
        trace.setPreOrderId(preOrderId);
        if (Objects.isNull(preOrderId)) {
            trace.setPreOrderId(0L);
        }
        trace.setTraceTime(System.currentTimeMillis());
        trace.setOrgId(SecurityUtil.getUser().getOrgId());
        baseMapper.batchInsertOrUpdate(CollUtil.toList(trace));
    }

    public void delete(BizSourceBillTypeEnum orderType,
                       Long orderId,
                       String orderCode,
                       Long preOrderId) {
        // 暂时只适用于售后服务单
        if (!BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(orderType.getValue())) {
            return;
        }
        baseMapper.delete(new LambdaQueryWrapper<WmsOrderTrace>()
                .eq(WmsOrderTrace::getOrderType, orderType.getValue())
                .eq(WmsOrderTrace::getOrderId, orderId)
                .eq(WmsOrderTrace::getOrderCode, orderCode)
                .eq(WmsOrderTrace::getPreOrderId, preOrderId));
    }

    /**
     * 添加订单溯源记录
     *
     * @param traceList 订单溯源记录
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(List<WmsOrderTrace> traceList) {
        if (CollUtil.isEmpty(traceList)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        long timeMillis = System.currentTimeMillis();
        traceList.forEach(trace -> {
            if (Objects.isNull(trace.getPreOrderId())) {
                trace.setPreOrderId(0L);
            }
            trace.setTraceTime(timeMillis);
            trace.setOrgId(user.getOrgId());
        });
        baseMapper.batchInsertOrUpdate(traceList);
    }

    /**
     * 删除订单的所有溯源记录
     *
     * @param orderId 订单ID
     */
    public void delete(Long orderId) {
        delete(Collections.singletonList(orderId));
    }

    /**
     * 批量删除订单溯源记录
     *
     * @param idList 订单ID集合
     */
    public void delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        // 删除节点信息
        this.baseMapper.delete(new LambdaQueryWrapper<WmsOrderTrace>()
                .in(WmsOrderTrace::getOrderId, idList));
    }

    /**
     * 将父节点是xxx的更改为0(顶级节点)
     *
     * @param idList 订单ID集合
     */
    public void updateChildTraceParentId(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        // 要删除的节点子节点的父节点调整为0
        LambdaUpdateWrapper<WmsOrderTrace> updateWrapper = new LambdaUpdateWrapper<WmsOrderTrace>()
                .set(WmsOrderTrace::getPreOrderId, NumberConstants.LONG_ZERO)
                .in(WmsOrderTrace::getPreOrderId, idList);
        this.update(updateWrapper);
    }

    /**
     * 将自己的节点调整为顶级节点
     *
     * @param idList 订单ID集合
     */
    public void updateTraceTopNote(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        // 要删除的节点子节点的父节点调整为0
        LambdaUpdateWrapper<WmsOrderTrace> updateWrapper = new LambdaUpdateWrapper<WmsOrderTrace>()
                .set(WmsOrderTrace::getPreOrderId, NumberConstants.LONG_ZERO)
                .in(WmsOrderTrace::getOrderId, idList);
        this.update(updateWrapper);
    }

    /**
     * 订单追溯 - 从当前订单始追溯任意环节订单
     *
     * @param direction   追溯方向 全部0/向前追溯1/向后追溯2 WmsOrderTraceDirectionEnum
     * @param targetTypes 目标订单类型 BizSourceBillTypeEnum
     * @param orderId     当前订单id
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> queryTrace(Integer direction, List<Integer> targetTypes, Long orderId) {
        List<WmsOrderTrace> list;
        if (direction == null || direction == 0) {
            list = baseMapper.queryTrace(1, targetTypes, orderId);
            Set<Long> ids = list.stream().map(WmsOrderTrace::getId).collect(Collectors.toSet());
            List<WmsOrderTrace> temp = baseMapper.queryTrace(2, targetTypes, orderId);
            for (WmsOrderTrace trace : temp) {
                if (ids.add(trace.getId())) {
                    list.add(trace);
                }
            }
        } else {
            list = baseMapper.queryTrace(direction, targetTypes, orderId);
        }
        return list;
    }

    public List<WmsOrderTrace> queryTrace(Integer direction, List<Integer> targetTypes, List<Long> orderIds) {
        return baseMapper.queryTraces(direction, targetTypes, orderIds);
    }

    public List<WmsOrderTraceRespVo> queryTracesWithOrderIds(Integer direction, List<Integer> targetTypes, List<Long> orderIds) {
        List<WmsOrderTraceRespVo> list;
        if (direction == null || direction == 0) {
            list = baseMapper.queryTracesWithOrderIds(1, targetTypes, orderIds);
            Set<Long> ids = list.stream().map(WmsOrderTrace::getId).collect(Collectors.toSet());
            List<WmsOrderTraceRespVo> temp = baseMapper.queryTracesWithOrderIds(2, targetTypes, orderIds);
            for (WmsOrderTraceRespVo trace : temp) {
                if (ids.add(trace.getId())) {
                    list.add(trace);
                }
            }
        } else {
            list = baseMapper.queryTracesWithOrderIds(direction, targetTypes, orderIds);
        }
        return list;
    }

    /**
     * 订单追溯 - 从当前订单的顶级订单开始追溯所有
     *
     * @param targetTypes 目标订单类型 BizSourceBillTypeEnum
     * @param orderId     当前订单id
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> queryTraceAll(List<Integer> targetTypes, Long orderId) {
        List<WmsOrderTrace> firstList = getFirst(orderId);
        Set<Long> firstIds = firstList.stream().map(WmsOrderTrace::getOrderId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(firstIds)) {
            // 兜底：链路中找不到顶级节点（例如上游溯源记录缺失、销售订单撤回后关联关系被清理）时，
            // 改以当前单据自身作为根节点，保证「关联单据」全景图/列表至少能展示单据本身，而不是整页空白
            firstIds = CollUtil.newHashSet(orderId);
        }
        return this.baseMapper.queryTraceAll(targetTypes, firstIds);
    }

    /**
     * 采购订单追溯 - 从当前订单的顶级订单开始追溯所有
     *
     * @param targetTypes 目标订单类型 BizSourceBillTypeEnum
     * @param orderId     采购订单id
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> queryPurchaseTraceAll(List<Integer> targetTypes, Long orderId) {
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(orderId);
        List<Long> subOrderIds = Lists.newArrayList(orderId);
        // 如果是合并单据
        Optional<BizPurchaseOrderBase> masterOrderOptional = purchaseOrderBases.stream()
                .filter(p -> PurchaseTypeEnum.MERGE.getVal().equals(p.getPurchaseType())).findFirst();
        if (masterOrderOptional.isPresent()) {
            // 子单id
            subOrderIds = purchaseOrderBases.stream().filter(BizPurchaseOrderBase::getSubBill)
                    .map(BizPurchaseOrderBase::getOrderId)
                    .collect(Collectors.toList());
        }
        List<WmsOrderTrace> firstList = getBatchFirsts(subOrderIds);
        Set<Long> firstIds = firstList.stream().map(WmsOrderTrace::getOrderId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(firstIds)) {
            return new ArrayList<>();
        }
        // 如果是单个单据直接返回
        List<WmsOrderTrace> wmsOrderTraces = this.baseMapper.queryTraceAll(targetTypes, firstIds);
        if (masterOrderOptional.isEmpty() || CollUtil.isEmpty(wmsOrderTraces)) {
            return wmsOrderTraces;
        }
        // 如果是合并单据，将子单替换为母单信息
        BizPurchaseOrderBase masterOrder = masterOrderOptional.get();
        Map<Long, Long> orderPreIdMap = new HashMap<>();
        List<WmsOrderTrace> orderTraces = new ArrayList<>();
        for (WmsOrderTrace wmsOrderTrace : wmsOrderTraces) {
            if (subOrderIds.contains(wmsOrderTrace.getPreOrderId())) {
                wmsOrderTrace.setPreOrderId(masterOrder.getOrderId());
            }
            if (subOrderIds.contains(wmsOrderTrace.getOrderId())) {
                wmsOrderTrace.setOrderId(masterOrder.getOrderId());
                wmsOrderTrace.setOrderCode(masterOrder.getOrderCode());
            }
            if (orderPreIdMap.containsKey(wmsOrderTrace.getOrderId()) &&
                    orderPreIdMap.get(wmsOrderTrace.getOrderId()).equals(wmsOrderTrace.getPreOrderId())) {
                continue;
            }
            orderTraces.add(wmsOrderTrace);
            orderPreIdMap.put(wmsOrderTrace.getOrderId(), wmsOrderTrace.getPreOrderId());
        }
        return orderTraces;
    }

    /**
     * 查询前置订单
     *
     * @param orderId 当前订单id
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> getPre(Long orderId) {
        return this.baseMapper.getPre(orderId);
    }

    /**
     * 查询顶级订单
     *
     * @param orderId 当前订单id
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> getFirst(Long orderId) {
        return this.baseMapper.getFirst(Lists.newArrayList(orderId));
    }

    /**
     * 批量查询顶级订单
     *
     * @param orderIds 当前订单ids
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> getBatchFirsts(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return new ArrayList<>();
        }
        return this.baseMapper.getFirst(orderIds);
    }

    /**
     * 获取出库单的销售订单ID
     *
     * @param billId 出库单ID
     * @return 溯源纪录
     */
    public WmsOrderTrace getSaleOrderWithValidation(Long billId) {
        // 获取销售订单
        List<WmsOrderTrace> orderTraces = this.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(),
                        BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue()),
                billId);
        if (CollUtil.isEmpty(orderTraces)) {
            throw new ServiceException(WmsErrorCode.E44359);
        }
        return orderTraces.get(0);
    }

    /**
     * 获取出库单的销售订单ID
     *
     * @param billId 出库单ID
     * @return 溯源纪录
     */
    public WmsOrderTrace getSaleOrder(Long billId) {
        // 获取销售订单
        List<WmsOrderTrace> orderTraces = this.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(),
                        BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue()),
                billId);
        if (CollUtil.isEmpty(orderTraces)) {
            return null;
        }
        return orderTraces.get(0);
    }

    public List<WmsOrderTrace> getSaleOrder(List<Long> billIds) {
        // 获取销售订单
        List<WmsOrderTrace> orderTraces = this.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(),
                        BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(),
                        BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue()),
                billIds);
        if (CollUtil.isEmpty(orderTraces)) {
            return new ArrayList<>();
        }
        return orderTraces;
    }

    /**
     * 查询关联订单-表格数据
     *
     * @return 表格数据
     */
    public List<WmsOrderTraceTable> getTable(WmsOrderTraceReq req) {
        List<WmsOrderTrace> orders;
        if (Objects.equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), req.getOrderType())) {
            orders = queryPurchaseTraceAll(null, req.getOrderId());
        } else {
            orders = queryTraceAll(null, req.getOrderId());
        }
        if (CollUtil.isEmpty(orders)) {
            return new ArrayList<>();
        }
        List<WmsOrderTraceTable> table = getTable(req, orders);
        // 根据 orderType 和 orderId 去重（用 LinkedHashMap 保持原查询顺序，避免每次打开顺序漂移）
        Map<Map.Entry<Integer, Long>, WmsOrderTraceTable> distinctTableMap = new LinkedHashMap<>();
        table.forEach(t -> distinctTableMap.putIfAbsent(Map.entry(t.getOrderType(), t.getOrderId()), t));
        return new ArrayList<>(distinctTableMap.values());
    }

    /**
     * 查询下游关联订单-表格数据
     *
     * @return 表格数据
     */
    public List<WmsOrderTraceTable> getBackwardTable(WmsOrderTraceReq req) {
        List<WmsOrderTrace> orders = queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(), CollUtil.toList(), req.getOrderId());
        if (CollUtil.isEmpty(orders)) {
            return new ArrayList<>();
        }
        return getTable(req, orders);
    }


    private List<WmsOrderTraceTable> getTable(WmsOrderTraceReq req, List<WmsOrderTrace> orders) {
        Locale locale = UserLocaleContextHolder.getLocale();
        orders.forEach(t -> t.setOrderName(i18nConverter.convertConstant(t.getOrderType(), locale)));
        List<WmsOrderTraceTable> tables = baseMapper.getTable(orders, req.getKeyword());
        tables.forEach(t -> {
            t.setBillStatusName(i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(t.getBillStatus(), t.getOrderType()), locale));
        });
        return tables;
    }

    /**
     * 获取表格数据
     *
     * @param orders 订单列表
     * @return 表格数据
     */
    public List<WmsOrderTraceTable> getTable(List<WmsOrderTrace> orders) {
        if (CollUtil.isEmpty(orders)) {
            return Lists.newArrayList();
        }
        List<WmsOrderTrace> queryOrders = getQueryOrders(orders);
        if (CollUtil.isEmpty(queryOrders)) {
            return Lists.newArrayList();
        }
        orders.forEach(t -> t.setOrderName(BizSourceBillTypeEnum.getDescByValue(t.getOrderType())));
        List<WmsOrderTraceTable> tables = baseMapper.getTable(queryOrders, StringUtils.EMPTY);
        tables.forEach(t -> t.setBillStatusName(BizOrderStatusEnum.getDescByValue(t.getBillStatus())));
        return tables;
    }


    /**
     * 查询关联订单-全景图
     *
     * @return 全景图
     */
    public WmsOrderTraceResp getPanorama(WmsOrderTraceReq req) {
        WmsOrderTraceResp resp = new WmsOrderTraceResp();
        resp.setNodeList(new ArrayList<>());
        resp.setLineList(new ArrayList<>());
        List<WmsOrderTrace> orders;
        RecordTimeUtil.task("查询关联订单-全景图");
        RecordTimeUtil.start("queryTraceAll");
        if (Objects.equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), req.getOrderType())) {
            orders = queryPurchaseTraceAll(null, req.getOrderId());
        } else {
            orders = queryTraceAll(null, req.getOrderId());
        }
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(orders)) {
            return resp;
        }
        // 同一单据可能对应多条溯源记录（如一个收款认领单关联多个销售订单），节点按「单据类型+单据ID」去重，
        // 避免全景图出现重复节点。必须用 LinkedHashMap 保持原 SQL 顺序（trace_time 升序，首个即顶级根），
        // 前端以 nodeList[0] 作为 rootId 渲染图谱，顺序错乱会导致关系图布局异常（节点被拉成一竖列）。
        // 注意：连线仍基于原始数据生成，否则多前置单据的连线会丢失。
        Map<Map.Entry<Integer, Long>, WmsOrderTrace> distinctOrderMap = new LinkedHashMap<>();
        orders.forEach(o -> distinctOrderMap.putIfAbsent(Map.entry(o.getOrderType(), o.getOrderId()), o));
        RecordTimeUtil.start("getTable");
        List<WmsOrderTraceTable> traceTables = getTable(req, orders);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("groupingBy");
        Map<Long, List<WmsOrderTraceTable>> traceTableMap = traceTables.stream().collect(Collectors.groupingBy(WmsOrderTraceTable::getOrderId));
        // 连线去重：同一（前置单据, 当前单据）只保留一条
        Set<String> lineKeys = CollUtil.newHashSet();
        orders.forEach(o -> {
            if (Objects.isNull(o.getPreOrderId()) || Objects.equals(o.getPreOrderId(), NumberConstants.LONG_ZERO)) {
                return;
            }
            if (!lineKeys.add(o.getPreOrderId() + "_" + o.getOrderId())) {
                return;
            }
            WmsOrderTraceLine line = new WmsOrderTraceLine();
            line.setFrom(o.getPreOrderId());
            line.setTo(o.getOrderId());
            resp.getLineList().add(line);
        });
        distinctOrderMap.values().forEach(o -> {
            // 临时添加，发票无需展示再全景图中
            if (o.getOrderType().equals(BizSourceBillTypeEnum.INPUT_INVOICE.getValue())
                    || o.getOrderType().equals(BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue())
                    || o.getOrderType().equals(BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue())
                    || o.getOrderType().equals(BizSourceBillTypeEnum.INVOICE_NOTIFICATION.getValue())) {
                return;
            }
            WmsOrderTraceNode node = new WmsOrderTraceNode();
            node.setOrderId(o.getOrderId());
            node.setOrderType(o.getOrderType());
            node.setOrderName(BizSourceBillTypeEnum.getDescByValue(node.getOrderType()));
            node.setOrderCode(o.getOrderCode());
            node.setIsCurrentNode(Objects.equals(node.getOrderId(), req.getOrderId()));
            List<WmsOrderTraceTable> orderTraceTableList = traceTableMap.get(o.getOrderId());
            if (CollUtil.isNotEmpty(orderTraceTableList)) {
                WmsOrderTraceTable orderTraceTable = orderTraceTableList.get(0);
                node.setBillStatus(orderTraceTable.getBillStatus());
                node.setBillStatusName(orderTraceTable.getBillStatusName());
                node.setCreateBy(orderTraceTable.getCreateBy());
                node.setCreateName(orderTraceTable.getCreateName());
                node.setIsRedBill(orderTraceTable.getIsRedBill());
            }
            resp.getNodeList().add(node);
        });
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return resp;
    }

    public WmsOrderTrace getOutsourcingId(Long billId) {
        // 获取销售订单
        List<WmsOrderTrace> orderTraces = this.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue()),
                billId);
        if (CollUtil.isEmpty(orderTraces)) {
            throw new ServiceException(WmsErrorCode.E44392);
        }
        return orderTraces.get(0);
    }

    /**
     * 获取单据信息以及单据类型数据调整
     *
     * @param orders 需要转换的数据
     * @return 转换后的数据
     */
    private List<WmsOrderTrace> getQueryOrders(List<WmsOrderTrace> orders) {
        if (CollUtil.isEmpty(orders)) {
            return Lists.newArrayList();
        }
        Map<Long, Integer> orderTypeMap = orders.stream().collect(Collectors.toMap(WmsOrderTrace::getOrderId, WmsOrderTrace::getOrderType, (key1, key2) -> key1));
        List<Long> orderList = orders.stream().map(WmsOrderTrace::getOrderId).toList();
        List<WmsOrderTrace> queryOrders = baseMapper.queryByOrderIdList(orderList);
        List<WmsOrderTrace> result = new ArrayList<>();
        for (WmsOrderTrace queryOrder : queryOrders) {
            Integer orderType = orderTypeMap.get(queryOrder.getOrderId());
            if (!Objects.equals(orderType, queryOrder.getOrderType())) {
                continue;
            }
            result.add(queryOrder);
        }
        return result;
    }

    /**
     * 批量查询顶级出口、内销、采购订单
     *
     * @param orderIds 当前订单ids
     * @return 订单追溯记录
     */
    public List<WmsOrderTrace> queryTracesForwardsAndPriority(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return new ArrayList<>();
        }
        return baseMapper.queryTracesForwardsAndPriority(orderIds);
    }
}
