package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleReturnOrderMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.entity.BizSaleReturnProductSpu;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.business.vo.req.BizSaleReturnOrderListReq;
import com.huake.erp.business.vo.req.BizSaleReturnSkuItemReq;
import com.huake.erp.business.vo.req.BizSaleReturnSpuItemReq;
import com.huake.erp.business.vo.resp.BizSaleReturnOrderAndProductVo;
import com.huake.erp.business.vo.resp.BizSaleReturnOrderVo;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSpuRespVo;
import com.huake.erp.business.vo.resp.BizSalesReturnOrderListResp;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.core.JhOAuth2AccessToken;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSaleReturnEntryService;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryUpsertVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售退货单(BizSaleReturnOrder)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Slf4j
@Service("bizSaleReturnOrderService")
@FileObjTypeData(objType = {FileObjTypeEnum.SALE_RETURN_ORDER})
public class BizSaleReturnOrderService extends ServiceImpl<BizSaleReturnOrderMapper, BizSaleReturnOrder> implements IFileObjService {

    @Resource
    private BizSaleReturnProductSpuService bizSaleReturnProductSpuService;
    @Resource
    private BizSaleReturnProductSkuService bizSaleReturnProductSkuService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private WmsSaleReturnEntryService returnEntryService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizSaleReturnBatchService saleReturnBatchService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 列表-分页查询
     *
     * @return 查询结果
     */
    public BaseResult<Page<BizSalesReturnOrderListResp>> pageAll(BizSaleReturnOrderListReq req) {
        ReqParamUtil.formatSort(req, BizSalesReturnOrderListResp.class);
        Page<BizSalesReturnOrderListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        if (Objects.nonNull(req.getStartTime()) && Objects.nonNull(req.getEndTime())) {
            req.setEndTime(DateUtil.offsetDay(req.getEndTime(), 1));
        }
        Page<BizSalesReturnOrderListResp> data = baseMapper.pageAll(req, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(resp -> {
            if (Objects.equals(resp.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                resp.setCreateName(createName);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 删除
     *
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        List<BizSaleReturnOrder> saleReturnOrders = this.list(new LambdaQueryWrapper<BizSaleReturnOrder>()
                .in(BizSaleReturnOrder::getId, idList)
                .eq(BizSaleReturnOrder::getDeleteFlag, Boolean.FALSE));
        boolean afterSalesOrderSource = saleReturnOrders.stream()
                .anyMatch(order -> Objects.nonNull(order.getSourceBillType()) &&
                        order.getSourceBillType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()));
        if (afterSalesOrderSource) {
            return BaseResult.ofFail(BusinessCenterErrorCode.GENERATED_DOCUMENTS_CANNOT_BE_DELETED);
        }
        List<String> billCodeList = this.baseMapper.getCannotBeDelete(idList);
        if (CollUtil.isNotEmpty(billCodeList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39484, CollUtil.join(billCodeList, StrPool.COMMA));
        }
        bizSaleReturnProductSpuService.deleteByBillIds(idList);
        saleReturnBatchService.deleteByBillIds(idList);
        bizSaleReturnProductSkuService.deleteByBillIds(idList);
        this.baseMapper.update(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .in(BizSaleReturnOrder::getId, idList)
                .set(BizSaleReturnOrder::getDeleteFlag, true));
        //删除溯源记录
        wmsOrderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue());
        // 删除关联附件
        sysFileService.deleteFileByObjIds(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 保存
     *
     * @param req 销售退货单保存内容
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(BizSaleReturnOrderVo req) {
        BizSaleReturnOrder base = req.getBase();
        boolean isInsert = false;
        if (Objects.isNull(base.getId())) {
            // 新增
            // 此处需要添加校验，是否同一售后服务单生成，如果是，则提示已经生成，不允许重复生成
            if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
                BizAfterSalesOrder afterSalesOrder = afterSalesOrderService.getBizAfterSalesOrderById(base.getSourceBillId());
                if (afterSalesOrder == null) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
                }
                if (afterSalesOrder.getReturnStatus() == 2 || afterSalesOrder.getReturnStatus() == 3
                        || afterSalesOrder.getReturnStatus() == 4) {
                    throw new ServiceException(BusinessCenterErrorCode.E39410);
                }
            }
            isInsert = true;
            insertSet(base);
        } else {
            // 校验订单锁状态，仅当当前单据有锁且锁是自己所有，则不进if，正常保存；
            BizOrderLockService.verifyLock(base.getId(), base.getCreateBy(), BizSourceBillTypeEnum.SALES_RETURN_ORDER);
            noChange(base);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        base.setUpdateBy(user.getUserId());
        base.setUpdateName(user.getRealName());
        base.setUpdateTime(new Date());
        OriginalCustomerIdUtil.setOriginalCustomerId(base, BizSaleReturnOrder::getOriginalCustomerId,
                BizSaleReturnOrder::getCustomerId, BizSaleReturnOrder::setOriginalCustomerId);
        this.saveOrUpdate(req.getBase());

        List<BizSaleReturnSpuItemReq> spuItemList = req.getSpuItemList();
        if (CollUtil.isNotEmpty(spuItemList)) {
            // 删除旧的SPU和SKU
            saleReturnBatchService.deleteByBillIds(List.of(base.getId()));
            bizSaleReturnProductSpuService.deleteByBillId(base.getId());
            bizSaleReturnProductSkuService.deleteByBillId(base.getId());
            // 保存新的SPU和SKU
            for (BizSaleReturnSpuItemReq spuVo : spuItemList) {
                BizSaleReturnProductSpu spu = new BizSaleReturnProductSpu();
                BeanUtil.copyProperties(spuVo, spu);
                spu.setBillId(base.getId());
                spu.setTenantId(user.getTenantId());
                spu.setOrgId(user.getOrgId());
                // 计算实发总数 = SPU下所有SKU实发数量汇总
                if (CollUtil.isNotEmpty(spuVo.getSkuItemList())) {
                    BigDecimal totalSentCount = spuVo.getSkuItemList().stream()
                            .map(BizSaleReturnSkuItemReq::getOutSendNum)
                            .filter(Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    spu.setSentCount(totalSentCount);
                }
                bizSaleReturnProductSpuService.save(spu);
                // 保存SKU
                if (CollUtil.isNotEmpty(spuVo.getSkuItemList())) {
                    for (BizSaleReturnSkuItemReq skuVo : spuVo.getSkuItemList()) {
                        BizSaleReturnProductSku sku = new BizSaleReturnProductSku();
                        BeanUtil.copyProperties(skuVo, sku);
                        sku.setBillId(base.getId());
                        sku.setBillProductSpuId(spu.getId());
                        sku.setTenantId(user.getTenantId());
                        sku.setOrgId(user.getOrgId());
                        bizSaleReturnProductSkuService.save(sku);
                        // 编辑保存时 base 已被 noChange 置空组织等字段，批次选择按单据 ID 重读落库行执行
                        BigDecimal returnsCount = saleReturnBatchService.replaceSelections(base.getId(), sku,
                                skuVo.getBatchItems());
                        sku.setReturnsCount(returnsCount);
                        bizSaleReturnProductSkuService.updateById(sku);
                    }
                }
            }
        }

        sysFileService.updateFileRelated(req.getFileReq(), base.getId());

        if (isInsert) {
            // 添加订单溯源
            addOrderTrace(base);
            //增加备注传递信息保存
            wmsOrderRemarkService.orderSaveAddRemark(base.getId(),
                    base.getBillCode(), req.getWmsOrderRemark());
            // 修改售后服务单退货状态
            if (base.getSourceBillType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
                afterSalesOrderService.updateAfterOrderRelationStatus(null, base.getSourceBillId(), null,
                        BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode(), null);
            }
        }
        return BaseResult.ofSuccess(base.getId());
    }


    /**
     * 新增时初始化的字段
     *
     * @param base 基本信息
     */
    private void insertSet(BizSaleReturnOrder base) {
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSalesOrder = afterSalesOrderService.getById(base.getSourceBillId());
            if (afterSalesOrder == null) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            base.setSaleId(afterSalesOrder.getSourceBillId());
            base.setSaleType(afterSalesOrder.getSourceBillType());
            base.setSaleCode(afterSalesOrder.getSourceBillCode());
            base.setSaleCreateBy(afterSalesOrder.getSourceCreateBy());
            base.setSaleCreateName(afterSalesOrder.getSourceCreateName());
        } else {
            base.setSaleId(base.getSourceBillId());
            base.setSaleType(base.getSourceBillType());
        }
        base.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(base.getSourceBillType()));
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setEntryStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        base.setBillDate(new Date());

        SecurityUserInfo user = SecurityUtil.getUser();

        base.setCreateBy(user.getUserId());
        base.setCreateName(user.getRealName());
        base.setCreateTime(new Date());
        base.setOrgId(user.getOrgId());
        base.setDeleteFlag(false);
        base.setId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SALE_RETURN_ORDER, BizSourceBillTypeEnum.SALES_RETURN_ORDER,
                base.getId(), base.getBillCode(), user.getOrgId(), user.getTenantId());
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
    }

    /**
     * 保存时不做变更的字段
     *
     * @param base 基本信息
     */
    private void noChange(BizSaleReturnOrder base) {
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        } else {
            base.setBillStatus(null);
            base.setFlowState(null);
        }
        base.setEntryStatus(null);
        base.setBillDate(null);
        if (Objects.equals(base.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        } else {
            base.setCreateBy(null);
            base.setCreateName(null);
        }
        base.setCreateTime(null);
        base.setOrgId(null);
    }

    /**
     * 添加订单溯源
     *
     * @param base 基本信息
     */
    private void addOrderTrace(BizSaleReturnOrder base) {
        // 前置订单 = 销售订单
        Long preOrderId = base.getSaleId();
        if (Objects.equals(base.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            // 前置订单 = 售后服务单
            preOrderId = base.getSourceBillId();
        }
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.SALES_RETURN_ORDER, base.getId(),
                base.getBillCode(), preOrderId);
    }

    /**
     * 详情查询
     *
     * @param orderId 主键
     * @return 结果
     */
    public BaseResult<BizSaleReturnOrderVo> getDetail(Long orderId) {
        BizSaleReturnOrder base = this.getById(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(base) || Boolean.TRUE.equals(base.getDeleteFlag())
                || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<BizSaleReturnProductSpuRespVo> spuItemList = bizSaleReturnProductSpuService.getSpuDetailsByBillId(orderId);
        bizSaleReturnProductSpuService.setProductImg(spuItemList);
        spuItemList.forEach(spu -> spu.setSkuItemList(
                bizSaleReturnProductSkuService.getSkuDetailsBySpuId(spu.getId())));
        // 收集整单 SKU 行引用：批次回显与草稿单数量刷新共用一次装载
        List<BizSaleReturnBatchService.SaleReturnSkuRef> skuRefs = new ArrayList<>();
        spuItemList.forEach(spu -> spu.getSkuItemList().forEach(sku ->
                skuRefs.add(new BizSaleReturnBatchService.SaleReturnSkuRef(sku.getId(), spu.getPdId(),
                        sku.getSkuPdId(), sku.getReturnsCount()))));
        // 已保存批次选择按批次明细表持久化数据回显；关闭批次仅隐藏批次号，不隐藏数量行。
        BizSaleReturnBatchService.DetailBatchView batchView =
                saleReturnBatchService.detailBatchView(base, skuRefs);
        spuItemList.forEach(spu -> spu.getSkuItemList().forEach(
                sku -> sku.setBatchItems(batchView.batchesBySkuRowId().getOrDefault(sku.getId(), List.of()))));
        // 草稿单实发/已退数量按 WMS 出库事实实时刷新（仅刷显示不落库）；已提交单保持保存时快照
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            spuItemList.forEach(spu -> {
                BigDecimal sentTotal = BigDecimal.ZERO;
                for (BizSaleReturnProductSkuRespVo sku : spu.getSkuItemList()) {
                    BizSaleReturnBatchService.OutboundQuantities quantity =
                            batchView.quantitiesBySkuRowId().get(sku.getId());
                    if (quantity != null) {
                        sku.setOutSendNum(quantity.netOutbound());
                        sku.setReturnedCount(quantity.returnedTotal());
                    }
                    sentTotal = sentTotal.add(sku.getOutSendNum() == null ? BigDecimal.ZERO : sku.getOutSendNum());
                }
                spu.setSentCount(sentTotal);
            });
        }
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderId);
        if (Objects.equals(base.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            base.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, UserLocaleContextHolder.getLocale()));
        }
        BizSaleReturnOrderVo vo = new BizSaleReturnOrderVo();
        vo.setBase(base);
        vo.setSpuProductList(spuItemList);
        vo.setFiles(files);
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 提交；无登录会话的系统重试时，先按单据登记的创建人合成操作人上下文再执行，
     * 凭证解析与 Saga 恢复任务同一套（在线凭证优先，缺失时远程调用由 Feign 拦截器降级内部服务凭证），
     * 正常登录提交行为不变。
     *
     * @param req 参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(BizSaleReturnOrderVo req) {
        BizSaleReturnOrder base = req.getBase();
        if (Boolean.TRUE.equals(base.getDeleteFlag())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 完全取不到登录用户（系统重试线程无请求上下文）时，按落库单据登记人合成操作人，
        // 覆盖 save、审批触发与下游 WMS 远程调用的用户取用；HTTP 登录提交不进入该分支
        log.info("销售退货单 {} 提交开始", base.getId());
        boolean synthesized = false;
        SecurityUserInfo previous = null;
        if (currentUserOrNull() == null) {
            previous = HuakeSecurityContextHolder.getContext();
            HuakeSecurityContextHolder.setContext(resolveBillOperator(base.getId()));
            synthesized = true;
            log.info("销售退货单 {} 无登录会话提交，已按单据登记人合成操作人上下文", base.getId());
        }
        try {
            BaseResult<Object> result = doSubmit(req);
            log.info("销售退货单 {} 提交完成，success={}", base.getId(), result.isSuccess());
            return result;
        } finally {
            if (synthesized) {
                restoreOperatorContext(previous);
            }
        }
    }

    /**
     * 读取当前登录用户，取不到（无请求上下文、凭证缺失等）时返回 null 而不抛异常。
     *
     * @return 当前登录用户，无登录会话时为 null
     */
    private SecurityUserInfo currentUserOrNull() {
        try {
            return SecurityUtil.getUser();
        } catch (RuntimeException exception) {
            // 仅探测登录态：系统重试线程无请求上下文时按无登录降级，由调用方决定是否合成操作人
            log.warn("销售退货提交探测登录用户失败，按无登录会话处理：{}", exception.getMessage());
            return null;
        }
    }

    /**
     * 提交的实际业务流程：保存、批次校验、状态流转与审批触发。
     *
     * @param req 参数
     * @return 结果
     */
    private BaseResult<Object> doSubmit(BizSaleReturnOrderVo req) {
        BizSaleReturnOrder base = req.getBase();
        BaseResult<Object> rs = save(req);
        if (!rs.isSuccess()) {
            return BaseResult.ofFail(rs.getCode(), rs.getMsg());
        }
        // 批次关闭组织提交时按最早出库时间先进先出自动补批次选择，下游生成入库单链路复用现状
        saleReturnBatchService.autoFillSelectionsWhenBatchDisabled(base.getId());
        saleReturnBatchService.validateOrder(base.getId());
        List<BizSaleReturnProductSpuRespVo> spuItemList = bizSaleReturnProductSpuService.getSpuDetailsByBillId(base.getId());
        spuItemList.forEach(spu -> {
            List<BizSaleReturnProductSkuRespVo> skuItemList = bizSaleReturnProductSkuService.getSkuDetailsBySpuId(spu.getId());
            spu.setSkuItemList(skuItemList);
        });
        for (BizSaleReturnProductSpuRespVo spu : spuItemList) {
            if (CollUtil.isNotEmpty(spu.getSkuItemList())) {
                for (BizSaleReturnProductSkuRespVo sku : spu.getSkuItemList()) {
                    if (NumberUtil.isGreater(sku.getReturnsCount(), sku.getOutSendNum())) {
                        throw new ServiceException(BusinessCenterErrorCode.E39436);
                    }
                    if (Objects.isNull(sku.getReturnsCount())) {
                        throw new ServiceException(BusinessCenterErrorCode.E39432);
                    }
                    if (NumberUtil.equals(sku.getReturnsCount(), BigDecimal.ZERO)) {
                        throw new ServiceException(BusinessCenterErrorCode.E39433);
                    }
                }
            }
        }

        // 更新状态为已提交
        this.baseMapper.update(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .eq(BizSaleReturnOrder::getId, base.getId())
                .set(BizSaleReturnOrder::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(BizSaleReturnOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode()));

        processOperation
                // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                .createProcess(getPcsSubmitParam(base))
                // 内置触发器 - 通过, 多个触发器add多次
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                // 内置触发器 - 驳回, 多个触发器add多次
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizSaleReturnOrder::getFlowState)
                // 启动流程
                .start();
        return rs;
    }

    /**
     * 解析销售退货单提交的操作人上下文：优先恢复单据登记创建人的在线凭证；
     * 创建人不在线时退回最小用户信息，租户、组织和操作人按单据登记值随请求头传递，
     * 远程调用凭证由 Feign 拦截器降级为内部服务凭证。
     *
     * @param billId 销售退货单 ID
     * @return 操作人用户信息
     */
    private SecurityUserInfo resolveBillOperator(Long billId) {
        // 无登录会话时租户拦截器取不到租户会直接抛错，按主键读取登记行需临时忽略租户过滤
        BizSaleReturnOrder order;
        TenantIgnoreContext.setIgnore(true);
        try {
            order = this.getById(billId);
        } finally {
            TenantIgnoreContext.clear();
        }
        if (order == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        SecurityUserInfo user = loadOnlineUser(order.getCreateBy());
        if (user == null) {
            log.warn("销售退货单 {} 提交凭证降级：登记创建人无在线凭证，改走内部服务凭证，createBy={}",
                    billId, order.getCreateBy());
            user = SecurityUserInfo.build(order.getTenantId(), order.getOrgId(), order.getCreateBy());
        }
        if (user.getOriginalUser() == null) {
            user.setOriginalUser(SecurityUserInfo.build(order.getTenantId(), order.getOrgId(), order.getCreateBy()));
        }
        return user;
    }

    /**
     * 按用户 ID 恢复在线用户凭证，与 Saga 恢复任务同一套凭证解析。
     *
     * @param userId 用户 ID
     * @return 在线用户信息，无在线凭证时返回 null
     */
    private SecurityUserInfo loadOnlineUser(Long userId) {
        if (!JHLongUtil.isNotNullOrZero(userId)) {
            return null;
        }
        JhOAuth2AccessToken accessToken = RedisUtil.strGet(SecCacheKey.ACCOUNT_TO_ACCESS_PC + userId);
        if (accessToken == null) {
            accessToken = RedisUtil.strGet(SecCacheKey.ACCOUNT_TO_ACCESS_APP + userId);
        }
        if (accessToken == null || CharSequenceUtil.isBlank(accessToken.getToken())) {
            return null;
        }
        SecurityUserInfo user = RedisUtil.strGet(SecCacheKey.ACCESS_USER + accessToken.getToken());
        if (user != null) {
            user.setAccessToken(accessToken.getToken());
        }
        return user;
    }

    /**
     * 提交执行完毕后恢复进入前的安全上下文，避免合成操作人泄漏到调用线程。
     *
     * @param previous 进入前的上下文，可为 null
     */
    private void restoreOperatorContext(SecurityUserInfo previous) {
        if (previous == null) {
            HuakeSecurityContextHolder.clearContext();
        } else {
            HuakeSecurityContextHolder.setContext(previous);
        }
    }

    /**
     * 审核通过
     *
     * @param formId 退货单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long formId) {
        BizSaleReturnOrder saleReturnOrder = this.getById(formId);
        saleReturnBatchService.validateOrder(formId);
        // 生成入库单
        createEntryOrder(saleReturnOrder);
        // 更新状态为已完成、审核通过
        saleReturnOrder.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        saleReturnOrder.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        this.baseMapper.updateById(saleReturnOrder);
        return PcsBizEventResult.success();
    }

    /**
     * 生成入库单
     *
     * @param saleReturnOrder 销售退货单
     */
    public void createEntryOrder(BizSaleReturnOrder saleReturnOrder) {
        // 入库单基本信息
        WmsSaleReturnEntry returnEntry = new WmsSaleReturnEntry();
        returnEntry.setEntryId(IdWorker.getId());
        returnEntry.setBillDate(new Date());
        returnEntry.setEntryType(WmsEntryTypeEnum.NORM.getEntryType());
        returnEntry.setSourceBillId(saleReturnOrder.getId());
        returnEntry.setSourceBillCode(saleReturnOrder.getBillCode());
        returnEntry.setSourceBillType(BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue());
        returnEntry.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        returnEntry.setSourceBillPreparedId(saleReturnOrder.getCreateBy());
        returnEntry.setSourceBillPreparedName(saleReturnOrder.getCreateName());
        returnEntry.setCreateBy(CommonConstants.SYSTEM_BY);
        returnEntry.setPreparedBy(CommonConstants.SYSTEM_BY);
        returnEntry.setPreparedName(null);
        returnEntry.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());

        if (returnEntryService.count(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getSourceBillType, BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())
                .eq(WmsSaleReturnEntry::getSourceBillId, saleReturnOrder.getId())) > 0) {
            return;
        }
        // 一个销售退货批次选择明细生成一个退货入库产品行
        List<BizSaleReturnProductSpuRespVo> spuItemList = bizSaleReturnProductSpuService.getSpuDetailsByBillId(saleReturnOrder.getId());
        Map<Long, BizSaleReturnProductBatch> batches = saleReturnBatchService.listByBill(saleReturnOrder.getId())
                .stream().collect(Collectors.toMap(BizSaleReturnProductBatch::getId, Function.identity()));
        Map<Long, List<BizSaleReturnProductBatch>> batchesBySku = batches.values().stream()
                .collect(Collectors.groupingBy(BizSaleReturnProductBatch::getBillProductSkuId));
        List<WmsSaleReturnEntryProduct> products = new ArrayList<>();
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        for (BizSaleReturnProductSpuRespVo spu : spuItemList) {
            List<BizSaleReturnProductSkuRespVo> skuItemList = bizSaleReturnProductSkuService.getSkuDetailsBySpuId(spu.getId());
            for (BizSaleReturnProductSkuRespVo sku : skuItemList) {
                List<BizSaleReturnProductBatch> skuBatches = batchesBySku.get(sku.getId());
                if (CollUtil.isEmpty(skuBatches)) {
                    throw new ServiceException(WmsErrorCode.WMS_BATCH_DETAIL_MISSING, saleReturnOrder.getBillCode(), sku.getSkuPdCode());
                }
                for (BizSaleReturnProductBatch batch : skuBatches) {
                    WmsSaleReturnEntryProduct sp = new WmsSaleReturnEntryProduct();
                    BeanUtil.copyProperties(spu, sp);
                    BeanUtil.copyProperties(sku, sp);
                    sp.setOrderNum(batch.getReturnQuantity());
                    sp.setUnEntryCount(batch.getReturnQuantity());
                    sp.setCurrencyName(baseCurrency);
                    sp.setArrivalCount(batch.getReturnQuantity());
                    sp.setSourceSaleReturnProductBatchId(batch.getId());
                    sp.setSourceReturnableBatchKey(batch.getReturnableBatchKey());
                    sp.setSourceSystemBatchNo(batch.getSourceSystemBatchNo());
                    sp.setSourceSystemBatchType(batch.getSourceSystemBatchType());
                    sp.setSourceExternalBatchNo(batch.getSourceExternalBatchNo());
                    sp.setSourceProductionDate(batch.getProductionDate());
                    sp.setSourceExpiryDate(batch.getExpiryDate());
                    products.add(sp);
                }
            }
        }

        WmsSaleReturnEntryUpsertVo vo = new WmsSaleReturnEntryUpsertVo();
        vo.setEntry(returnEntry);
        vo.setProducts(products);
        returnEntryService.add(vo);
    }

    /**
     * 审核驳回
     *
     * @param formId 退货单ID
     * @return 结果
     */
    public PcsBizEventResult rejected(Long formId) {
        // 更新状态为执行中、审核驳回
        this.baseMapper.update(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .eq(BizSaleReturnOrder::getId, formId)
                .set(BizSaleReturnOrder::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSaleReturnOrder::getFlowState, PcsFlowStateEnum.REJECTED.getCode()));
        return PcsBizEventResult.success();
    }

    /**
     * 取消提交
     *
     * @param formId 退货单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> canceled(Long formId) {
        processOperation.cancel(formId);
        // 更新状态为未完成、未提交
        this.baseMapper.update(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .eq(BizSaleReturnOrder::getId, formId)
                .set(BizSaleReturnOrder::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSaleReturnOrder::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode()));
        return BaseResult.ofSuccess();
    }

    /**
     * 更新入库状态
     *
     * @param formId 退货单ID
     */
    public void updateEntryStatus(Long formId, Boolean flag) {
        // 修改退货单的入库状态
        this.baseMapper.update(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .eq(BizSaleReturnOrder::getId, formId)
                .set(BizSaleReturnOrder::getEntryStatus, Boolean.TRUE.equals(flag) ? WmsEntryStatusEnum.IS_ENTRY.getEntryStatus()
                        : WmsEntryStatusEnum.PART_ENTRY.getEntryStatus()));
        // 修改售后单的退货状态
        List<BizSaleReturnOrder> saleReturnOrders = list(new LambdaUpdateWrapper<BizSaleReturnOrder>()
                .eq(BizSaleReturnOrder::getId, formId));
        if (CollUtil.isEmpty(saleReturnOrders)) {
            return;
        }
        List<Long> afterSalesOrderIds = saleReturnOrders.stream()
                .filter(returnOrder -> returnOrder.getSourceBillType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()))
                .map(BizSaleReturnOrder::getSourceBillId).toList();
        for (Long afterSalesOrderId : afterSalesOrderIds) {
            afterSalesOrderService.updateAfterOrderRelationStatus(null, afterSalesOrderId, null,
                    Boolean.TRUE.equals(flag) ? BizAfterSaleOrderOtherStatusEnum.ALL.getCode()
                            : BizAfterSaleOrderOtherStatusEnum.PART.getCode(), null);
        }
    }

    /**
     * 查询已完成的销售退货单
     *
     * @return 查询结果
     */
    public List<SourceBillVo> getCompletedSaleReturnOrders() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.getCompletedSaleReturnOrders(user.getOrgId());
    }

    /**
     * 选单
     *
     * @param reqVo 查询参数
     * @return 选单列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVo) {
        return baseMapper.choiceBill(page, reqVo);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<BizSaleReturnOrder> manages = this.list(new LambdaQueryWrapper<BizSaleReturnOrder>()
                .in(BizSaleReturnOrder::getId, ids));
        for (BizSaleReturnOrder info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 发起流程参数设置
     *
     * @param base 退货单
     * @return 流程参数
     */
    private PcsSubmitParam getPcsSubmitParam(BizSaleReturnOrder base) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(base.getInstanceId());
        param.setFormId(base.getId());
        param.setFormCode(base.getBillCode());
        param.setPreparedBy(base.getCreateBy());
        param.setPreparedName(base.getCreateName());
        param.setBillDate(base.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue());
        param.setBizFormData(base);
        return param;
    }


    public List<BizSaleReturnOrderAndProductVo> getSaleReturnOrderAndProductsByIds(Set<Long> afterSaleIds) {
        return baseMapper.getSaleReturnOrderAndProductsByIds(afterSaleIds);
    }

}
