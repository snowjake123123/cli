package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.dao.BizInventoryReminderOrderMapper;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.business.entity.BizInventoryReminderRecipient;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizInventoryReminderOrderBatchEditReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderDetailVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderSaveVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.vo.resp.trace.WmsEntryProductSourceOrderVo;
import org.apache.commons.collections4.MapUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 入库提醒单服务层
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Service
public class BizInventoryReminderOrderService extends ServiceImpl<BizInventoryReminderOrderMapper, BizInventoryReminderOrder> {
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizInventoryReminderProductService inventoryReminderProductService;
    @Resource
    private WmsEntryProductService wmsEntryProductService;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizInventoryReminderRecipientService reminderRecipientService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserService userService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private SysUserQueryService userQueryService;
    private static void setData(BizInventoryReminderOrderPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
    }

    /**
     * 分页查询入库提醒单列表
     *
     * @param reqVo 查询参数包装类
     * @return 入库提醒单列表
     */
    public BaseResult<Page<BizInventoryReminderOrderPageRespVo>> findList(BizInventoryReminderOrderPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        reqVo.setNullChargeUser(CollUtil.isNotEmpty(reqVo.getChargeUserIdList()) && reqVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
        Page<BizInventoryReminderOrderPageRespVo> list = baseMapper.findList(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        if (CollectionUtils.isNotEmpty(list.getRecords())) {
            //获取接收人
            List<Long> noticeIdList = list.getRecords().stream().map(BizInventoryReminderOrderPageRespVo::getNoticeId).toList();
            List<Long> supplierIds = list.getRecords().stream().map(BizInventoryReminderOrderPageRespVo::getSupplierId).toList();
            Map<Long, List<BpChargeUserRespVo>> chargeUserMap = supplierArchivesService.querySupplierChargeUser(supplierIds);
            Map<Long, BizInventoryReminderOrderPageRespVo> map = reminderRecipientService.getRecipientMap(noticeIdList);
            Locale locale = UserLocaleContextHolder.getLocale();
            list.getRecords().forEach(r -> {
                boolean isRecipient = MapUtils.isNotEmpty(map) && map.containsKey(r.getNoticeId());
                r.setRecipientId(isRecipient ? map.get(r.getNoticeId()).getRecipientId() : null);
                r.setRecipientName(isRecipient ? map.get(r.getNoticeId()).getRecipientName() : null);
                List<BpChargeUserRespVo> userRespVos = chargeUserMap.get(r.getSupplierId());
                if (CollectionUtils.isNotEmpty(userRespVos)) {
                    r.setChargeUserNames(userRespVos.stream()
                            .map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StringPool.COMMA)));
                }
                if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    r.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
                r.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum.getI18nKeyByValue(r.getPurchaseType()), locale));
            });
        }
        return BaseResult.ofSuccess(list);
    }

    public BaseResult<List<SysUser>> supplierChargeUser(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> supplierChargeUsers = baseMapper.supplierChargeUser(reqVo);
        if (CollUtil.isNotEmpty(supplierChargeUsers)) {
            // 找到realName为空的元素并交换到首位
            for (int i = 0; i < supplierChargeUsers.size(); i++) {
                SysUser sysUser = supplierChargeUsers.get(i);
                if (ObjectUtil.equals(sysUser.getUserId(), NullDefaultConstants.NULL_LONG)) {
                    sysUser.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
                    Collections.swap(supplierChargeUsers, 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(supplierChargeUsers);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    public BaseResult<List<SysUser>> creators(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectCreators(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> prepare(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectPrepare(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> cooperation(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectCooperation(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NullDefaultConstants.NULL_LONG)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> follower(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> data = baseMapper.follower(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NullDefaultConstants.NULL_LONG)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 接收人列表
     *
     * @return 接收人列表
     */
    public BaseResult<List<SysUser>> recipients(BizInventoryReminderOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectRecipients(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_MINUS_TWO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 获取入库提醒单详情
     *
     * @param noticeId 入库提醒单id
     * @return 获取入库提醒单对象
     */
    public BaseResult<BizInventoryReminderOrderDetailVo> detail(Long noticeId) {
        BizInventoryReminderOrderDetailVo detailVo = new BizInventoryReminderOrderDetailVo();
        BizInventoryReminderOrder noticeOrder = baseMapper.selectById(noticeId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(noticeOrder)
                || !Objects.equals(noticeOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizInventoryReminderOrderPageRespVo respVo = new BizInventoryReminderOrderPageRespVo();
        BeanUtil.copyProperties(noticeOrder, respVo);
        //获取接收人
        Map<Long, BizInventoryReminderOrderPageRespVo> map = reminderRecipientService.getRecipientMap(List.of(noticeId));
        boolean isRecipient = MapUtils.isNotEmpty(map) && map.containsKey(noticeId);
        respVo.setRecipientId(isRecipient ? map.get(noticeId).getRecipientId() : null);
        respVo.setRecipientName(isRecipient ? map.get(noticeId).getRecipientName() : null);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (Objects.nonNull(respVo.getCreateBy()) && !Objects.equals(respVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            SysUser user = userService.getById(respVo.getCreateBy());
            respVo.setCreateName(user.getRealName());
        } else if (Objects.equals(respVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            respVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        }
        if (Objects.nonNull(respVo.getCooperationBy()) && !Objects.equals(respVo.getCooperationBy(), CommonConstants.ZERO_LONG)) {
            SysUser user = userService.getById(respVo.getCooperationBy());
            respVo.setCooperationName(user.getRealName());
        }
        if (Objects.nonNull(respVo.getFollowerId())) {
            SysUser user = userService.getById(respVo.getFollowerId());
            respVo.setFollowerName(user.getRealName());
        }
        respVo.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum.getI18nKeyByValue(respVo.getPurchaseType()), locale));

        detailVo.setNoticeOrder(respVo);
        // 根据入库提醒单获取相关产品
        detailVo.setOrderProducts(inventoryReminderProductService.getProductsByNoticeId(noticeId));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 保存入库提醒单
     *
     * @param saveVo 实例对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizInventoryReminderOrder.class, ids = "#saveVo.noticeId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizInventoryReminderOrder.class, ids = "#saveVo.noticeId")
    public BaseResult<Boolean> upsert(BizInventoryReminderOrderSaveVo saveVo) {
        BaseResult<BizInventoryReminderOrder> result = checkParam(saveVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        BizInventoryReminderOrder noticeOrder = buildEntity(saveVo);
        baseMapper.batchInsertOrUpdate(List.of(noticeOrder));
        submitOrderTraceProducts(saveVo, noticeOrder);
        reminderRecipientService.saveRecipient(noticeOrder);
        return BaseResult.ofSuccess();
    }

    private BaseResult<BizInventoryReminderOrder> checkParam(BizInventoryReminderOrderSaveVo saveVo) {
        BaseResult<BizPurchaseOrderRespVo> purchaseOrder = purchaseQueryService.findById(saveVo.getSourceOrderId());
        if (purchaseOrder.getCode() != ResultCode.SUCCESS.getCode() || ObjectUtil.isNull(purchaseOrder.getData())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ASSOCIATED_PURCHASE_ORDER_NOT_FOUND);
        }
        saveVo.setPurchaseType(purchaseOrder.getData().getOrderBase().getPurchaseType());
        if (Objects.nonNull(saveVo.getFollowerId())) {
            SysUser user = userService.getById(saveVo.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        return BaseResult.ofSuccess();
    }

    private BizInventoryReminderOrder buildEntity(BizInventoryReminderOrderSaveVo saveVo) {

        BizInventoryReminderOrder noticeOrder;
        if (NumberUtil.equals(saveVo.getSaveFlag(), NumberConstants.INTEGER_ZERO)) {
            noticeOrder = new BizInventoryReminderOrder();
            BeanUtil.copyProperties(saveVo, noticeOrder);
        } else {
            //修改
            noticeOrder = baseMapper.selectById(saveVo.getNoticeId());
            if (Objects.isNull(noticeOrder)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
        }
        Long noticeId = noticeOrder.getNoticeId();
        SecurityUserInfo user = SecurityUtil.getUser();
        noticeOrder.setOrgId(user.getOrgId());
        noticeOrder.setTenantId(user.getTenantId());
        boolean isNewOrder = BizCommonCheckUtils.isNewOrder(noticeId);
        if (isNewOrder) {
            noticeOrder.setNoticeId(IdWorker.getId());
        }

        // 新订单或编码为空时都需要生成编码
        if (isNewOrder || noticeOrder.getOrderCode() == null) {
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.INVENTORY_REMINDER,
                    BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET,
                    noticeOrder.getNoticeId(),
                    noticeOrder.getOrderCode(),
                    noticeOrder.getOrgId(),
                    noticeOrder.getTenantId()
            );
            noticeOrder.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        }

        noticeOrder.setOrderStatus((ObjectUtil.isNull(noticeOrder.getOrderStatus()) ? BizOrderStatusEnum.UN_COMPLETED.getValue()
                : noticeOrder.getOrderStatus()));

        noticeOrder.setExpectArrivalTime(saveVo.getExpectArrivalTime());
        noticeOrder.setCarrierName(StringUtils.isNotBlank(saveVo.getCarrierName()) ? saveVo.getCarrierName() : null);
        noticeOrder.setCarrierId(StringUtils.isNotBlank(noticeOrder.getCarrierName()) ? saveVo.getCarrierId() : null);
        noticeOrder.setTransportMode(saveVo.getTransportMode());
        noticeOrder.setLogisticsNum(saveVo.getLogisticsNum());
        Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(saveVo.getRecipientMessageId());
        noticeOrder.setRecipientId(CollUtil.join(userIdNameMap.keySet(), ","));
        noticeOrder.setRecipientName(CollUtil.join(userIdNameMap.values(), ","));
        noticeOrder.setPreparedBy(saveVo.getPreparedBy());
        noticeOrder.setPreparedName(saveVo.getPreparedName());
        if (Objects.nonNull(saveVo.getCooperationBy())) {
            noticeOrder.setCooperationBy(saveVo.getCooperationBy());
        } else {
            noticeOrder.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        noticeOrder.setFollowerId(saveVo.getFollowerId());
        noticeOrder.setRemark(saveVo.getRemark());
        return noticeOrder;
    }

    /**
     * 提交入库提醒单(只能单个提交)
     *
     * @param orderSaveVo 提交入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizInventoryReminderOrder.class, ids = "#orderSaveVo.noticeId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizInventoryReminderOrder.class, ids = "#orderSaveVo.noticeId")
    public BaseResult<Object> submit(BizInventoryReminderOrderSaveVo orderSaveVo) {
        BaseResult<BizInventoryReminderOrder> result = checkParam(orderSaveVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        BizInventoryReminderOrder noticeOrder = buildEntity(orderSaveVo);
        noticeOrder.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        noticeOrder.setOrgId(SecurityUtil.getUser().getOrgId());
        submitOrderTraceProducts(orderSaveVo, noticeOrder);
        //通知接收人
        baseMapper.batchInsertOrUpdate(List.of(noticeOrder));
        if (StringUtils.isNotBlank(orderSaveVo.getRecipientId())) {
            MessageBodyParam messageBodyParam = new MessageBodyParam();
            messageBodyParam.setContentParams(new Object[]{noticeOrder.getOrderCode()});
            MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(orderSaveVo.getRecipientMessageId()));
            pushParam.setBodyParam(messageBodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(noticeOrder.getNoticeId(), BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET, noticeOrder.getOrderCode(),
                    noticeOrder.getPreparedBy()));
            MessagePushUtil.syncPushMessage(MessageKeyEnum.RECEIPT_NOTICE_ORDER_MSG, pushParam);
        }
        //处理接收人
        reminderRecipientService.saveRecipient(noticeOrder);
        return BaseResult.ofSuccess();
    }

    public void submitOrderTraceProducts(BizInventoryReminderOrderSaveVo orderSaveVo, BizInventoryReminderOrder noticeOrder) {
        List<WmsOrderTrace> invoiceOrders = wmsOrderTraceService.getPre(noticeOrder.getNoticeId());
        if (CollectionUtils.isEmpty(invoiceOrders)) {
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET,
                    noticeOrder.getNoticeId(),
                    noticeOrder.getOrderCode(),
                    noticeOrder.getSourceOrderId());
        }
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(noticeOrder.getNoticeId(),
                noticeOrder.getOrderCode(), orderSaveVo.getWmsOrderRemark());
        List<BizInventoryReminderProduct> products = orderSaveVo.getProducts();
        products.forEach(product -> {
            product.setNoticeId(noticeOrder.getNoticeId());
            product.setTenantId(noticeOrder.getTenantId());
        });
        // 根据 长 × 宽 × 高 自动重算体积（cm³）
        recalculateVolume(products);
        //更新产品信息
        inventoryReminderProductService.saveOrUpdateBatch(products);
    }

    /**
     * 根据 长 × 宽 × 高 自动重算体积（cm³，6 位小数 HALF_UP）。
     * 任一为空时体积置 null，避免与前端计算结果出现舍入偏差。
     *
     * @param products 入库提醒单产品列表
     */
    private void recalculateVolume(List<BizInventoryReminderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(p -> {
            BigDecimal length = p.getLengthCm();
            BigDecimal width = p.getWidthCm();
            BigDecimal height = p.getHeightCm();
            // 三者任一为空：保留体积为空（老数据兼容 / 未填写场景）
            if (Objects.isNull(length) || Objects.isNull(width) || Objects.isNull(height)) {
                p.setVolumeCm3(null);
                return;
            }
            // 长 × 宽 × 高，保留 6 位小数（四舍五入），与列精度 decimal(18,6) 及前端计算口径一致
            BigDecimal volume = NumberUtil.mul(NumberUtil.mul(length, width), height)
                    .setScale(6, RoundingMode.HALF_UP);
            p.setVolumeCm3(volume);
        });
    }

    /**
     * 删除入库提醒单
     *
     * @param ids 入库提醒单ids
     * @return #{@link BaseResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizInventoryReminderOrder.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizInventoryReminderOrder.class, ids = "#ids")
    public BaseResult<Boolean> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_NUMBER_ERROR);
        }
        List<BizInventoryReminderOrder> noticeOrders = listByIds(ids);
        if (CollUtil.isEmpty(noticeOrders)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        if (noticeOrders.stream().anyMatch(item -> Objects.equals(item.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_COMPLETED_DELETE_ERROR);
        }
        LambdaQueryWrapper<BizInventoryReminderProduct> pdWrapper = new LambdaQueryWrapper<BizInventoryReminderProduct>()
                .in(BizInventoryReminderProduct::getNoticeId, ids);
        inventoryReminderProductService.remove(pdWrapper);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET.getValue());
        wmsOrderTraceService.delete(ids);
        reminderRecipientService.delRecipient(ids);
        return BaseResult.ofSuccess(removeByIds(ids));
    }

    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#purchaseId")
    public BaseResult<BizInventoryReminderOrderDetailVo> generateNotice(Long purchaseId) {
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(purchaseId);
        BizInventoryReminderOrderDetailVo inventoryReminderOrder = new BizInventoryReminderOrderDetailVo();
        BizInventoryReminderOrderPageRespVo reminderOrder = new BizInventoryReminderOrderPageRespVo();
        reminderOrder.setNoticeId(IdWorker.getId());
        reminderOrder.setOrderTime(new Date());
        SecurityUserInfo user = SecurityUtil.getUser();
        reminderOrder.setCreateBy(user.getUserId());
        reminderOrder.setPreparedBy(user.getUserId());
        reminderOrder.setPreparedName(user.getRealName());
        reminderOrder.setCreateTime(new Date());
        reminderOrder.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        reminderOrder.setSourceOrderId(purchaseOrderBase.getOrderId());
        reminderOrder.setSourceOrderCode(purchaseOrderBase.getOrderCode());
        reminderOrder.setPurchaseType(purchaseOrderBase.getPurchaseType());
        reminderOrder.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum
                .getI18nKeyByValue(purchaseOrderBase.getPurchaseType()), UserLocaleContextHolder.getLocale()));
        reminderOrder.setSourcePreparedBy(purchaseOrderBase.getPreparedBy());
        reminderOrder.setSourcePreparedName(purchaseOrderBase.getPreparedName());
        reminderOrder.setSupplierId(purchaseOrderBase.getSupplierId());
        reminderOrder.setSupplierName(purchaseOrderBase.getSupplierName());
        reminderOrder.setPreparedBy(user.getUserId());
        reminderOrder.setPreparedName(user.getRealName());
        reminderOrder.setCooperationBy(NumberConstants.LONG_ZERO);
        if (Objects.nonNull(purchaseOrderBase.getSaleOrderId())) {
            Long saleFollowerId = followerOrderService
                    .getSaleFollowerId(purchaseOrderBase.getSaleOrderId(),
                            purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET.getValue());
            reminderOrder.setFollowerId(saleFollowerId);
            reminderOrder.setFollowerName(userQueryService.getUserName(saleFollowerId));

        }
        inventoryReminderOrder.setNoticeOrder(reminderOrder);
        //获取入库产品list
        Map<Long, WmsEntryProductSourceOrderVo> purchaseOrderProductMap = getWmsEntryProduct(purchaseOrderBase);
        // 产品信息
        List<BizPurchaseOrderProduct> purchaseProducts = purchaseOrderProductService.findProductByOrderIds(Lists.newArrayList(reminderOrder.getSourceOrderId()));
        inventoryReminderOrder.setOrderProducts(CollUtil.trans(purchaseProducts, purchaseProduct -> {
            BizInventoryReminderProduct bizInventoryReminderProduct = new BizInventoryReminderProduct();
            BeanUtil.copyProperties(purchaseProduct, bizInventoryReminderProduct);
            bizInventoryReminderProduct.setNoticeId(reminderOrder.getNoticeId());
            bizInventoryReminderProduct.setReceiptProductId(IdWorker.getId());
            bizInventoryReminderProduct.setSaleId(purchaseOrderBase.getSaleOrderId());
            bizInventoryReminderProduct.setSaleCode(purchaseOrderBase.getSaleOrderCode());
            bizInventoryReminderProduct.setSaleType(purchaseOrderBase.getSaleOrderType());
            bizInventoryReminderProduct.setSaleCreateName(purchaseOrderBase.getSaleOrderBy());
            if (Objects.isNull(purchaseProduct.getPurchaseNum())) {
                purchaseProduct.setPurchaseNum(BigDecimal.ZERO);
            }
            if (Objects.isNull(purchaseProduct.getGiveawayNum())) {
                purchaseProduct.setGiveawayNum(BigDecimal.ZERO);
            }
            bizInventoryReminderProduct.setPurchaseNum(purchaseProduct.getPurchaseNum().add(purchaseProduct.getGiveawayNum()));
            bizInventoryReminderProduct.setExpectNum(MapUtil.isNotEmpty(purchaseOrderProductMap)
                    && purchaseOrderProductMap.containsKey(bizInventoryReminderProduct.getPdId()) ?
                    purchaseOrderProductMap.get(bizInventoryReminderProduct.getPdId()).getUnEntryCount() :
                    BigDecimal.ZERO);
            return bizInventoryReminderProduct;
        }).stream().toList());
        return BaseResult.ofSuccess(inventoryReminderOrder);
    }

    //获取入库产品list
    public Map<Long, WmsEntryProductSourceOrderVo> getWmsEntryProduct(BizPurchaseOrderBase base) {
        //如果是合并单据
        List<Long> purchaseIdList = new ArrayList<>();
        if (Objects.equals(base.getPurchaseType(), PurchaseTypeEnum.MERGE.getVal())) {
            purchaseIdList.addAll(checkPurchaseOrderIsMerge(base.getOrderId()).stream().map(BizPurchaseOrderBase::getOrderId).toList());
        } else {
            purchaseIdList.add(base.getOrderId());
        }
        Map<Long, WmsEntryProductSourceOrderVo> purchaseOrderProductMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(purchaseIdList)) {
            List<WmsEntryBase> entryBases = wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                    .in(WmsEntryBase::getSourceBillId, purchaseIdList)
                    .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                    .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType()));
            if (CollectionUtils.isNotEmpty(entryBases)) {
                // 查询采购订单对应的入库单产品信息
                List<WmsEntryProductSourceOrderVo> entryProductVos = wmsEntryProductService.getProductListByOrderIds(entryBases.stream().map(WmsEntryBase::getEntryId).toList());
                // 根据pdId分组并 合计unEntryCount
                purchaseOrderProductMap = entryProductVos.stream()
                        .collect(Collectors.toMap(
                                WmsEntryProductSourceOrderVo::getPdId,
                                Function.identity(),
                                (existing, replacement) -> {
                                    BigDecimal unEntryCount = ObjectUtil.isNull(replacement.getUnEntryCount()) ? BigDecimal.ZERO : replacement.getUnEntryCount();
                                    existing.setUnEntryCount(ObjectUtil.isNull(existing.getUnEntryCount()) ? BigDecimal.ZERO : existing.getUnEntryCount().add(unEntryCount));
                                    return existing;
                                }
                        ));
            }
        }
        return purchaseOrderProductMap;
    }

    /**
     * 合并采购订单list
     *
     * @param orderId 采购订单id
     * @return 是否有合并的采购订单
     */
    public List<BizPurchaseOrderBase> checkPurchaseOrderIsMerge(Long orderId) {
        // 如果有采购订单 获取合并子单list
        return purchaseQueryService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getMasterOrderId, orderId)
                .eq(BizPurchaseOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    /**
     * 采购订单生成入库提醒的校验
     *
     * @param id 采购订单ID
     * @return 结果
     */
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Boolean> checkNotice(Long id) {
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(id);
        //未完成、已关闭、已作废、作废中
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(purchaseOrderBase.getOrderStatus()) ||
                BizOrderStatusEnum.CLOSED.getValue().equals(purchaseOrderBase.getOrderStatus()) ||
                BizOrderStatusEnum.CANCELLED.getValue().equals(purchaseOrderBase.getOrderStatus()) ||
                BizOrderStatusEnum.TO_CANCEL.getValue().equals(purchaseOrderBase.getOrderStatus()) ||
                BizOrderStatusEnum.TO_CLOSE.getValue().equals(purchaseOrderBase.getOrderStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39425);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    //下次发布版本就能删除了，只是为了处理老数据 使用
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> dataSyn() {
        List<BizInventoryReminderOrder> list = baseMapper.receiptNoticeOrderList();
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        //产品list
        List<BizInventoryReminderProduct> orderProducts = new ArrayList<>();
        //仓库接收人list
        List<BizInventoryReminderRecipient> reminderRecipients = new ArrayList<>();
        // 根据采购订单id获取相关产品
        List<BizPurchaseOrderProduct> purchaseOrderProducts = baseMapper
                .purchaseOrderProductsList(list.stream().map(BizInventoryReminderOrder::getSourceOrderId).toList());
        // 3. 按purchaseId预先分组
        Map<Long, List<BizPurchaseOrderProduct>> productsByPurchaseId = purchaseOrderProducts.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        // 4. 按pdId建立映射
        Map<Long, BizPurchaseOrderProduct> productByPdId = purchaseOrderProducts.stream()
                .collect(Collectors.toMap(
                        BizPurchaseOrderProduct::getPdId,
                        Function.identity(),
                        (existing, replacement) -> existing));
        list.forEach(inventoryReminderOrder -> {
            List<BizPurchaseOrderProduct> productsForOrder = productsByPurchaseId.getOrDefault(
                    inventoryReminderOrder.getSourceOrderId(), Collections.emptyList());
            productsForOrder.forEach(p -> {
                BizInventoryReminderProduct product = new BizInventoryReminderProduct();
                BeanUtil.copyProperties(p, product);
                product.setReceiptProductId(IdWorker.getId());
                product.setNoticeId(inventoryReminderOrder.getNoticeId());
                product.setExpectNum(p.getPurchaseNum());

                BizPurchaseOrderProduct purchaseOrderProduct = productByPdId.get(p.getPdId());
                if (purchaseOrderProduct != null) {
                    BigDecimal actualInStorage = ObjectUtil.defaultIfNull(
                            purchaseOrderProduct.getActualInStorage(), BigDecimal.ZERO);
                    product.setUnEntryNum(purchaseOrderProduct.getPurchaseNum().subtract(actualInStorage));
                }
                orderProducts.add(product);
            });
            //仓库接收人list
            reminderRecipients.addAll(reminderRecipientService.constructRecipient(inventoryReminderOrder));
        });
        //入库提醒单同步
        baseMapper.batchInsertOrUpdate(list);
        //入库提醒单产品
        inventoryReminderProductService.getBaseMapper().insertBatch(orderProducts);
        //处理接收人
        reminderRecipientService.getBaseMapper().batchInsertOrUpdate(reminderRecipients);
        //更新6到10
        baseMapper.synOrderTrace(list.stream().map(BizInventoryReminderOrder::getNoticeId).toList());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 批量修改生产任务单协作人
     *
     * @param reqVo 批量修改生产任务单协作人
     */
    public BaseResult<Boolean> batchEditCoop(BizInventoryReminderOrderBatchEditReqVo reqVo) {
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<BizInventoryReminderOrder> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
            }
            wrapper.in(BizInventoryReminderOrder::getNoticeId, orderIds);
        } else {
            BizInventoryReminderOrderPageReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<BizInventoryReminderOrderPageRespVo> pageBaseResult = findList(pageReqVo).getData();
            List<BizInventoryReminderOrderPageRespVo> records = pageBaseResult.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(CommonErrorCode.CORRESPONDING_WAREHOUSING_REMINDER_FORM_WAS_NOT_FOUND);
            }
            wrapper.in(BizInventoryReminderOrder::getNoticeId,
                    records.stream().map(BizInventoryReminderOrderPageRespVo::getNoticeId).toList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.set(BizInventoryReminderOrder::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(BizInventoryReminderOrder::getUpdateTime, new Date());
        wrapper.eq(BizInventoryReminderOrder::getOrgId, user.getOrgId());
        wrapper.set(BizInventoryReminderOrder::getUpdateBy, user.getUserId());
        return BaseResult.ofSuccess(update(wrapper));
    }

}
