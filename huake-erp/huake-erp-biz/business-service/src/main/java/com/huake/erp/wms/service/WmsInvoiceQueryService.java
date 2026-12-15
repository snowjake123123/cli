package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.InvoiceShippingTypeEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.vo.req.WmsInvoiceDoneListReq;
import com.huake.erp.wms.vo.req.WmsInvoiceTodoListReq;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 出运计划单查询服务类
 *
 * @author heyangyang
 * @since 2026-03-11
 */

@Service
@Slf4j
public class WmsInvoiceQueryService extends ServiceImpl<WmsInvoiceBaseMapper, WmsInvoiceBase> {

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private WmsOrderTraceService orderTraceService;

    /**
     * 查询出运计划单
     *
     * @param sourceOrderIdList   销售订单
     * @param sourceOrderType 销售订单类型
     * @return 出运计划单列表
     */
    public List<WmsInvoiceBase> queryInvoiceList(List<Long> sourceOrderIdList, Integer sourceOrderType) {
        if (ObjectUtil.hasNull(sourceOrderIdList, sourceOrderType) && CollUtil.isEmpty(sourceOrderIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<WmsInvoiceBase> queryWrapper =
                new LambdaQueryWrapper<WmsInvoiceBase>()
                        .in(WmsInvoiceBase::getSaleId, sourceOrderIdList)
                        .eq(WmsInvoiceBase::getSaleType, sourceOrderType)
                        .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return list(queryWrapper);
    }


    /**
     * 获取出运计划单下游ID集合
     *
     * @param list 出运计划单集合
     * @return 出运计划单下游ID集合
     */
    public List<Long> getInvoiceDownstreamId(List<WmsInvoiceBase> list) {
        return list.stream()
                .filter(item -> Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), item.getBillStatus()) || PcsFlowStateEnum.agree(item.getFlowState()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
    }

    /**
     * 获取出运计划单的运输方案。
     * 优先取出运计划单自身方案，再按出库单、销售订单回溯。
     *
     * @param invoiceId 出运计划单 ID
     * @return 运输方案；单据不存在时返回 null
     */
    public BizOrderTransPlanCard getTransPlanByInvoiceId(Long invoiceId) {
        WmsInvoiceBase base = baseMapper.selectById(invoiceId);
        return base == null ? null : getTransPlan(base);
    }

    /**
     * 根据来源单据获取已生成出运计划单的运输方案。
     *
     * @param sourceOrderId   来源单据 ID
     * @param sourceOrderType 来源单据类型
     * @return 运输方案列表
     */
    public List<BizOrderTransPlanCard> getTransPlanBySourceOrderId(Long sourceOrderId, Integer sourceOrderType) {
        List<WmsInvoiceBase> invoices = getInvoiceBySourceOrderId(sourceOrderId, sourceOrderType);
        if (CollUtil.isEmpty(invoices)) {
            return Lists.newArrayList();
        }
        return bizOrderTransPlanService.getTransPlanByBillIds(invoices.stream()
                .map(WmsInvoiceBase::getInvoiceId).toList());
    }

    /**
     * 根据来源单据查询出运计划单。
     */
    public List<WmsInvoiceBase> getInvoiceBySourceOrderId(Long sourceOrderId, Integer sourceOrderType) {
        LambdaQueryWrapper<WmsInvoiceBase> wrapper = new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getSourceOrderId, sourceOrderId);
        if (sourceOrderType != null) {
            wrapper.eq(WmsInvoiceBase::getSourceOrderType, sourceOrderType);
        }
        return baseMapper.selectList(wrapper);
    }

    /**
     * 保留未完成出运单，执行中和已完成单按本销售的正计划发货量判断出运状态。
     *
     * @param saleId 销售订单 ID
     * @return 出运状态；没有参与判断的出运单时为未出运
     */
    public Integer fullShipment(Long saleId) {
        // TX-213：未完成单可能尚未填写发货量，必须保留；执行批次按本销售计划量过滤且不再无条件补母单。
        List<WmsInvoiceBase> invoices = baseMapper.querySalesShipmentInvoices(
                saleId, SecurityUtil.getSimpleUser().getOrgId());
        return CollUtil.isEmpty(invoices) ? WmsShipmentStatusEnum.NO_OUTBOUND.getStatus()
                : calculateShipmentStatus(invoices);
    }

    /**
     * 获取售后服务单对应的出运状态。
     */
    public Integer fullShipmentByAfterOrderId(Long afterOrderId, Long orgId) {
        List<WmsInvoiceBase> invoices = list(new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getSourceOrderId, afterOrderId)
                .eq(WmsInvoiceBase::getSourceOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())
                .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(WmsInvoiceBase::getOrgId, orgId));
        if (CollUtil.isNotEmpty(invoices)) {
            Integer shipmentStatus = getShipmentStatus(invoices);
            if (Objects.equals(shipmentStatus, WmsShipmentStatusEnum.PART_OUTBOUND.getStatus())) {
                return BizAfterSaleOrderOtherStatusEnum.PART.getCode();
            }
            if (Objects.equals(shipmentStatus, WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
                return BizAfterSaleOrderOtherStatusEnum.ALL.getCode();
            }
        }
        return BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode();
    }

    /**
     * 判断出运计划单是否存在由同一来源单据拆分出的、尚未完成的出运计划单。
     */
    public BaseResult<Boolean> existsSplitOrder(Long invoiceId) {
        WmsInvoiceBase invoice = getById(invoiceId);
        if (invoice == null) {
            return BaseResult.ofSuccess(false);
        }
        List<Long> sourceOrderIds = Lists.newArrayList(invoice.getSourceOrderId());
        if (Objects.equals(invoice.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            sourceOrderIds = list(new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getParentId, invoice.getInvoiceId())).stream()
                    .map(WmsInvoiceBase::getSourceOrderId).collect(Collectors.toList());
        }
        long count = count(new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getSourceOrderId, sourceOrderIds)
                .in(WmsInvoiceBase::getBillStatus, List.of(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()))
                .in(WmsInvoiceBase::getFlowState, List.of(PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.NONE_COMMIT.getCode()))
                .ne(WmsInvoiceBase::getInvoiceId, invoiceId)
                .ne(WmsInvoiceBase::getParentId, invoiceId));
        return BaseResult.ofSuccess(count > NumberConstants.LONG_ZERO);
    }

    private BizOrderTransPlanCard getTransPlan(WmsInvoiceBase base) {
        BizOrderTransPlanCard card = bizOrderTransPlanService.getTransPlanByBillId(base.getInvoiceId());
        if (card != null) {
            return card;
        }
        if (Objects.equals(base.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            List<WmsOrderTrace> traces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                    CollUtil.toList(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()), base.getInvoiceId());
            if (CollUtil.isNotEmpty(traces)) {
                BizOrderTransPlanCard outboundCard = bizOrderTransPlanService.getTransPlanByBillId(traces.get(0).getOrderId());
                if (outboundCard != null) {
                    return outboundCard;
                }
            }
        }
        return bizOrderTransPlanService.getTransPlanByBillId(base.getSaleId());
    }

    private Integer getShipmentStatus(List<WmsInvoiceBase> invoices) {
        List<Long> parentIds = invoices.stream().map(WmsInvoiceBase::getParentId)
                .filter(Objects::nonNull).filter(id -> !Objects.equals(id, NumberConstants.LONG_ZERO)).toList();
        if (CollUtil.isNotEmpty(parentIds)) {
            invoices.addAll(listByIds(parentIds));
        }
        return calculateShipmentStatus(invoices);
    }

    /**
     * 汇总已按业务范围筛选的出运单状态，不额外引入其他批次。
     */
    private Integer calculateShipmentStatus(List<WmsInvoiceBase> invoices) {
        if (invoices.stream().anyMatch(item -> Objects.equals(item.getShipmentStatus(), WmsShipmentStatusEnum.PART_OUTBOUND.getStatus()))) {
            return WmsShipmentStatusEnum.PART_OUTBOUND.getStatus();
        }
        if (invoices.stream().allMatch(item -> Objects.equals(item.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus()))) {
            return WmsShipmentStatusEnum.IS_OUTBOUND.getStatus();
        }
        if (invoices.stream().anyMatch(item -> Objects.equals(item.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus()))
                && invoices.stream().anyMatch(item -> Objects.equals(item.getShipmentStatus(), WmsShipmentStatusEnum.NO_OUTBOUND.getStatus()))) {
            return WmsShipmentStatusEnum.PART_OUTBOUND.getStatus();
        }
        return WmsShipmentStatusEnum.NO_OUTBOUND.getStatus();
    }

    /**
     * 分页查询出运计划单，并补齐子单与运输方案筛选展示数据。
     *
     * @param req 查询参数
     * @return 出运计划单分页数据
     */
    public BaseResult<Page<WmsInvoiceTodoListResp>> queryPage(WmsInvoiceTodoListReq req) {
        generalForQueryList(req);
        Page<WmsInvoiceTodoListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<WmsInvoiceTodoListResp> list = baseMapper.queryPage(req, page);
        List<WmsInvoiceTodoListResp> listRecords = list.getRecords();
        if (CollUtil.isNotEmpty(listRecords)) {
            List<Long> invoiceIds = listRecords.stream().map(WmsInvoiceTodoListResp::getInvoiceId)
                    .filter(Objects::nonNull).toList();
            setInvoiceHaveTransPlanFlag(listRecords, req);
            List<WmsInvoiceTodoListVo> children = baseMapper.getChildrenToDoList(invoiceIds);
            Map<Long, List<WmsInvoiceTodoListVo>> childrenMap = children.stream()
                    .collect(Collectors.groupingBy(WmsInvoiceTodoListVo::getParentId));
            listRecords.forEach(item -> item.setChildren(childrenMap.getOrDefault(item.getInvoiceId(), new ArrayList<>())));
        }
        fillListNames(list.getRecords());
        return BaseResult.ofSuccess(list);
    }

    /**
     * 分页查询出运计划单跟单人漏斗。
     *
     * @param req 查询参数
     * @return 跟单人分页数据
     */
    public BaseResult<Page<SysUser>> follower(WmsInvoiceTodoListReq req) {
        generalForQueryList(req);
        Page<SysUser> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<SysUser> users = baseMapper.follower(req, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(user -> {
            if (ObjectUtil.equals(user.getUserId(), NumberConstants.LONG_ZERO)) {
                user.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

    /**
     * 分页查询出运计划单制单人漏斗。
     *
     * @param req 查询参数
     * @return 制单人分页数据
     */
    public BaseResult<Page<SysUser>> creator(WmsInvoiceTodoListReq req) {
        generalForQueryList(req);
        Page<SysUser> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<SysUser> users = baseMapper.creator(req, page);
        users.getRecords().forEach(user -> {
            SysUser createUser = sysUserQueryService.getById(user.getUserId());
            if (createUser != null) {
                user.setRealName(createUser.getRealName());
            }
        });
        return BaseResult.ofSuccess(users);
    }

    private void generalForQueryList(WmsInvoiceDoneListReq req) {
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        ReqParamUtil.formatSort(req, WmsInvoiceTodoListResp.class);
        if (req.getStartTime() != null && req.getEndTime() != null) {
            req.setBillDateStart(req.getStartTime().getTime());
            req.setBillDateEnd(DateUtil.offsetDay(req.getEndTime(), 1).getTime());
        }
        if (CollUtil.isNotEmpty(req.getInvoiceShippingTypeList())) {
            req.getInvoiceShippingTypeList().forEach(type -> {
                if (Objects.equals(type, InvoiceShippingTypeEnum.MERGE.getValue())) {
                    req.addInvoiceTypeList(BizOrderRelateTypeEnum.MERGE.getValue());
                }
                if (Objects.equals(type, InvoiceShippingTypeEnum.NOT_MERGE.getValue())) {
                    req.addInvoiceTypeList(BizOrderRelateTypeEnum.NORMAL.getValue());
                }
            });
        }
        if (CollUtil.isNotEmpty(req.getTransPlanList())) {
            if (req.getTransPlanList().size() >= 2) {
                req.setTransPlan(null);
            } else if (req.getTransPlanList().stream().anyMatch(type -> Objects.equals(type, NumberConstants.ONE))) {
                req.setTransPlan(Boolean.TRUE);
                req.setInvoiceIds(baseMapper.getInvoiceIds(req.getOrgId(), req.getTransPlan()));
            } else if (req.getTransPlanList().stream().anyMatch(type -> Objects.equals(type, NumberConstants.TWO))) {
                req.setTransPlan(Boolean.FALSE);
                req.setInvoiceIds(baseMapper.getInvoiceIds(req.getOrgId(), req.getTransPlan()));
            }
        }
    }

    private void setInvoiceHaveTransPlanFlag(List<WmsInvoiceTodoListResp> records, WmsInvoiceTodoListReq req) {
        if (CollUtil.isEmpty(req.getInvoiceIds())) {
            List<Long> invoiceIds = baseMapper.getInvoiceIds(req.getOrgId(), Boolean.TRUE);
            if (CollUtil.isNotEmpty(invoiceIds)) {
                records.forEach(item -> item.setTransPlan(invoiceIds.contains(item.getInvoiceId())));
            }
            return;
        }
        records.forEach(item -> item.setTransPlan(req.getInvoiceIds().contains(item.getInvoiceId())
                && req.getTransPlan()));
    }

    private void fillListNames(List<WmsInvoiceTodoListResp> records) {
        Locale locale = UserLocaleContextHolder.getLocale();
        records.forEach(item -> {
            if (Objects.equals(item.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                item.setCreateName(StringUtils.EMPTY);
            }
            if (CollUtil.isNotEmpty(item.getChildren())) {
                item.setSaleCode(String.join(",", item.getChildren().stream().map(WmsInvoiceTodoListVo::getSaleCode).toList()));
                item.setSourceCreateName(String.join(",", item.getChildren().stream()
                        .map(WmsInvoiceTodoListVo::getSourceCreateName).collect(Collectors.toSet())));
            }
            String saleTypeName = i18nConverter.convertConstant(item.getSaleType(), locale);
            String giveSaleTypeName = i18nConverter.convertConstant(item.getGiveSaleType(), locale);
            item.setSaleTypeName(saleTypeName);
            item.setGiveSaleTypeName(giveSaleTypeName);
            item.getChildren().forEach(child -> {
                if (Objects.equals(child.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    child.setCreateName(StringUtils.EMPTY);
                }
                child.setSaleTypeName(saleTypeName);
                child.setGiveSaleTypeName(giveSaleTypeName);
            });
        });
    }

}
