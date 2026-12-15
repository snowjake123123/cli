package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizEcommerceOutboundTransport;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizSalePermissionScopeEnum;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageAdvancedReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderSkuListReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCoordinatorTargetVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCorrelationVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCostRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderFinancialInfoRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderLogisticsInfoRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderSkuRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderTodoUserVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundTransportRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryBalanceRespDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 电商订单查询服务
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderQueryService extends ServiceImpl<BizEcommerceOrderBaseMapper, BizEcommerceOrderBase> {

    @Resource
    private BizEcommerceOrderProductService bizEcommerceOrderProductService;
    @Resource
    private BizEcommerceOrderProductSkuService bizEcommerceOrderProductSkuService;
    @Resource
    private BizEcommerceOrderAmountService bizEcommerceOrderAmountService;
    @Resource
    private BizEcommerceOutboundBaseMapper bizEcommerceOutboundBaseMapper;
    @Resource
    private BizEcommerceOutboundTransportService bizEcommerceOutboundTransportService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;


    /**
     * 电商订单详情
     *
     * @param id 订单id
     * @return 详情
     */
    public BaseResult<BizEcommerceOrderDetailVo> detail(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOrderBase base = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(base)
                || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        BizEcommerceOrderCostRespVo costResp = bizEcommerceOrderAmountService.buildCostResp(id, base.getCurrencyName());
        BizEcommerceOrderDetailVo respVo = new BizEcommerceOrderDetailVo();
        respVo.setOrderBase(buildDetailBase(base, costResp));
        respVo.setOrderProducts(buildProductRespList(bizEcommerceOrderProductService
                .listWithSnapshotByOrderId(id, bizEcommerceOrderProductService.needQueryLiveProductInfo(base)), base.getCurrencyName()));
        respVo.setOrderCosts(costResp.getCostList());
        respVo.setLogisticsInfo(buildLogisticsInfo(base));
        respVo.setTransportList(buildTransportList(base));
        respVo.setFinancialInfo(buildFinancialInfo(base));
        return BaseResult.ofSuccess(respVo);
    }


    /**
     * 电商订单产品列表
     *
     * @param reqVo 查询条件
     * @return 产品分页数据
     */
    public BaseResult<Page<BizEcommerceOrderProductRespVo>> findProducts(BizEcommerceOrderProductPageReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getOrderId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long orderId = reqVo.getOrderId();
        BizEcommerceOrderBase base = getLiveProductQueryBase(orderId);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        Page<BizEcommerceOrderProduct> productPage = bizEcommerceOrderProductService
                .pageWithSnapshotByOrderId(orderId,
                        new Page<>(reqVo.getPageNum(), reqVo.getPageSize()),
                        bizEcommerceOrderProductService.needQueryLiveProductInfo(base));
        Page<BizEcommerceOrderProductRespVo> respPage = new Page<>();
        BeanUtil.copyProperties(productPage, respPage, "records");
        // 仅补齐当前页产品图片和SKU，避免退化成全量加载。
        respPage.setRecords(buildProductRespList(productPage.getRecords(), base.getCurrencyName()));
        return BaseResult.ofSuccess(respPage);
    }


    /**
     * 电商订单分页列表
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<BizEcommerceOrderPageRespVo>> page(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = initPageReqVo(reqVo);
        Page<BizEcommerceOrderPageRespVo> page = baseMapper.page(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        fillPageOrderProductCountAndTodoUser(page.getRecords());
        fillPageUserNames(page.getRecords());
        return BaseResult.ofSuccess(page);
    }


    /**
     * 电商订单列表相关数量
     *
     * @param reqVo 查询条件
     * @return 相关数量统计
     */
    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(BizEcommerceOrderPageReqVo reqVo) {
        BizSaleOrderProductCountResp resp = new BizSaleOrderProductCountResp();
        BizEcommerceOrderPageReqVo pageReqVo = initPageReqVo(reqVo);
        BizEcommerceOrderPageAdvancedReqVo advanced = pageReqVo.getAdvanced();
        if (CharSequenceUtil.isBlank(pageReqVo.getKeyword()) && !hasProductQueryCondition(advanced)) {
            return BaseResult.ofSuccess(resp);
        }
        List<BizEcommerceOrderCorrelationVo> orderList = listCorrelationOrders(pageReqVo);
        if (CollUtil.isEmpty(orderList)) {
            return BaseResult.ofSuccess(resp);
        }

        resp.setOrderCurrencyAmount(orderList.stream()
                .map(BizEcommerceOrderCorrelationVo::getBaseCurrencyTotalOrderAmount)
                .map(this::defaultBigDecimal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        Map<Long, BizEcommerceOrderCorrelationVo> orderMap = orderList.stream()
                .filter(order -> JHLongUtil.isNotNullOrZero(order.getOrderId()))
                .collect(Collectors.toMap(BizEcommerceOrderCorrelationVo::getOrderId, Function.identity(), (v1, v2) -> v1, LinkedHashMap::new));
        List<Long> orderIds = orderMap.keySet().stream().toList();
        if (CollUtil.isEmpty(orderIds)) {
            return BaseResult.ofSuccess(resp);
        }

        List<BizSaleOrderProductCountVo> productNumsByOrderIds = bizEcommerceOrderProductService.findProductNumsByOrderIds(orderIds);
        resp.setOrderAllProductCount(productNumsByOrderIds.stream()
                .map(BizSaleOrderProductCountVo::getProductCount)
                .map(this::defaultBigDecimal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        if (!hasProductQueryCondition(advanced)) {
            return BaseResult.ofSuccess(resp);
        }

        List<BizSaleOrderProductCountVo> hitProductList = bizEcommerceOrderProductService.findHitProductNum(orderIds, advanced);
        if (CollUtil.isEmpty(hitProductList)) {
            return BaseResult.ofSuccess(resp);
        }

        List<BizSaleOrderProductCountResp.HitProductInfo> hitProductInfos = new ArrayList<>();
        for (BizSaleOrderProductCountVo vo : hitProductList) {
            BizSaleOrderProductCountResp.HitProductInfo hitProductInfo = new BizSaleOrderProductCountResp.HitProductInfo();
            hitProductInfo.setOrderId(vo.getOrderId());
            hitProductInfo.setHitProductCount(defaultBigDecimal(vo.getProductCount()));
            BizEcommerceOrderCorrelationVo orderVo = orderMap.get(vo.getOrderId());
            BigDecimal hitProductCurrencyAmount = Objects.isNull(orderVo)
                    ? BigDecimal.ZERO
                    : bizEcommerceOrderAmountService.convertBaseCurrencyAmount(orderVo.getCurrencyName(), vo.getOrderCurrencyAmount(),
                            orderVo.getSubmitDateRate());
            hitProductInfo.setHitProductCurrencyAmount(hitProductCurrencyAmount);
            hitProductInfos.add(hitProductInfo);
        }
        resp.setHitProduct(hitProductInfos);
        return BaseResult.ofSuccess(resp);
    }


    /**
     * 电商订单部门漏斗
     *
     * @param reqVo 查询条件
     * @return 部门分页
     */
    public BaseResult<Page<DeptIdName>> funnelDept(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = initFunnelPageReqVo(reqVo);
        Page<DeptIdName> deptPage = baseMapper.listDept(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        List<DeptIdName> deptList = deptPage.getRecords();
        if (CollUtil.isNotEmpty(deptList)) {
            deptList.forEach(dept -> {
                if (Objects.equals(dept.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    dept.setDeptId(NullDefaultConstants.NULL_LONG);
                    dept.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(deptPage);
    }


    /**
     * 电商订单创建人列表
     *
     * @param reqVo 查询条件
     * @return 创建人分页
     */
    public BaseResult<Page<UserIdName>> creators(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = initFunnelPageReqVo(reqVo);
        Page<UserIdName> page = baseMapper.creators(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        return BaseResult.ofSuccess(page);
    }


    /**
     * 电商订单制单人列表
     *
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    public BaseResult<Page<UserIdName>> prepared(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = initFunnelPageReqVo(reqVo);
        Page<UserIdName> page = baseMapper.prepared(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        return BaseResult.ofSuccess(page);
    }


    /**
     * 批量查询产品对应SKU
     *
     * @param reqVo 查询入参
     * @return 产品SKU映射
     */
    public BaseResult<Map<Long, List<BizEcommerceOrderSkuRespVo>>> skuList(BizEcommerceOrderSkuListReqVo reqVo) {
        if (Objects.isNull(reqVo) || CollUtil.isEmpty(reqVo.getPdIds())) {
            return BaseResult.ofSuccess(Collections.emptyMap());
        }
        List<Long> pdIds = reqVo.getPdIds().stream()
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofSuccess(Collections.emptyMap());
        }

        List<PdSkuPageVo> skuInfoList = fillAvailableStock(pdInfoSkuService.listEcommerceSkuList(pdIds));
        Map<Long, List<PdSkuPageVo>> pdSkuMap = skuInfoList.stream()
                .collect(Collectors.groupingBy(PdSkuPageVo::getPdId, LinkedHashMap::new, Collectors.toList()));

        Map<Long, List<BizEcommerceOrderSkuRespVo>> result = new LinkedHashMap<>(pdIds.size());
        for (Long pdId : pdIds) {
            List<PdSkuPageVo> skuList = pdSkuMap.getOrDefault(pdId, Collections.emptyList());
            if (CollUtil.isEmpty(skuList)) {
                result.put(pdId, Collections.emptyList());
                continue;
            }
            List<BizEcommerceOrderSkuRespVo> respVos = skuList.stream()
                    .map(this::buildSkuResp)
                    .collect(Collectors.toList());
            result.put(pdId, respVos);
        }
        return BaseResult.ofSuccess(result);
    }

    private List<PdSkuPageVo> fillAvailableStock(List<PdSkuPageVo> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptyList();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<InventoryBalanceRespDto> balances = wmsInvRemoteQueryService.balanceBatchQuery(user.getOrgId(),
                skuList.stream().map(this::toBalanceQueryItem).toList());
        Map<String, BigDecimal> availableQuantityMap = balances.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(InventoryBalanceRespDto::getRequestKey,
                        response -> response.getAvailableQty() == null ? BigDecimal.ZERO : response.getAvailableQty()));
        return skuList.stream()
                .peek(sku -> sku.setAvailableStock(availableQuantityMap.getOrDefault(sku.getSkuPdId().toString(), BigDecimal.ZERO)))
                .filter(sku -> sku.getAvailableStock().signum() > 0)
                .sorted(Comparator.comparing(PdSkuPageVo::getPdId)
                        .thenComparing(PdSkuPageVo::getAvailableStock, Comparator.reverseOrder())
                        .thenComparing(PdSkuPageVo::getSkuPdCode, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    private InventoryBalanceQueryItemDto toBalanceQueryItem(PdSkuPageVo sku) {
        if (!JHLongUtil.isNotNullOrZero(sku.getPdId()) || !JHLongUtil.isNotNullOrZero(sku.getSkuPdId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
        item.setRequestKey(String.valueOf(sku.getSkuPdId()));
        item.setPdId(sku.getPdId());
        item.setSkuPdId(sku.getSkuPdId());
        item.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        return item;
    }


    /**
     * 根据查询条件筛选统计所需订单字段
     *
     * @param reqVo 查询条件
     * @return 统计订单列表
     */
    private List<BizEcommerceOrderCorrelationVo> listCorrelationOrders(BizEcommerceOrderPageReqVo reqVo) {
        return baseMapper.listCorrelationOrders(initPageReqVo(reqVo));
    }


    /**
     * 根据查询条件筛选协作人批量调整目标
     *
     * @param reqVo 查询条件
     * @return 批量调整目标列表
     */
    public List<BizEcommerceOrderCoordinatorTargetVo> listCoordinatorTargets(BizEcommerceOrderPageReqVo reqVo) {
        return baseMapper.listCoordinatorTargets(initPageReqVo(reqVo));
    }


    /**
     * 查询产品列表判断实时产品状态所需字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getLiveProductQueryBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getCurrencyName,
                        BizEcommerceOrderBase::getOutboundBillId,
                        BizEcommerceOrderBase::getOrderStatus)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    /**
     * 是否包含产品筛选条件
     *
     * @param advanced 高级查询条件
     * @return 是否包含
     */
    private boolean hasProductQueryCondition(BizEcommerceOrderPageAdvancedReqVo advanced) {
        if (Objects.isNull(advanced)) {
            return false;
        }
        return CharSequenceUtil.isNotBlank(advanced.getPdCode())
                || CharSequenceUtil.isNotBlank(advanced.getPdCnName())
                || CharSequenceUtil.isNotBlank(advanced.getPdCnModel());
    }


    /**
     * 初始化分页查询参数
     *
     * @param reqVo 查询条件
     * @return 标准化后的查询参数
     */
    private BizEcommerceOrderPageReqVo initPageReqVo(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = Objects.nonNull(reqVo) ? reqVo : new BizEcommerceOrderPageReqVo();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        pageReqVo.setUserId(simpleUser.getUserId());
        pageReqVo.setOrgId(simpleUser.getOrgId());
        if (Objects.isNull(pageReqVo.getPermissionScope())) {
            pageReqVo.setPermissionScope(BizSalePermissionScopeEnum.ONLY_CREATE_BY.getValue());
        }
        if (Objects.nonNull(pageReqVo.getCreateTimeStart())) {
            pageReqVo.setCreateTimeStart(DateUtil.beginOfDay(pageReqVo.getCreateTimeStart()));
        }
        if (Objects.nonNull(pageReqVo.getCreateTimeEnd())) {
            pageReqVo.setCreateTimeEnd(DateUtil.endOfDay(pageReqVo.getCreateTimeEnd()));
        }
        return pageReqVo;
    }


    /**
     * 初始化漏斗查询参数
     *
     * @param reqVo 查询条件
     * @return 标准化后的漏斗查询参数
     */
    private BizEcommerceOrderPageReqVo initFunnelPageReqVo(BizEcommerceOrderPageReqVo reqVo) {
        BizEcommerceOrderPageReqVo pageReqVo = Objects.nonNull(reqVo)
                ? BeanUtil.copyProperties(reqVo, BizEcommerceOrderPageReqVo.class)
                : new BizEcommerceOrderPageReqVo();
        clearFunnelConditions(pageReqVo);
        return initPageReqVo(pageReqVo);
    }


    /**
     * 清空已选漏斗条件，避免候选值被联动缩窄
     *
     * @param reqVo 查询条件
     */
    private void clearFunnelConditions(BizEcommerceOrderPageReqVo reqVo) {
        reqVo.setPreparedByList(null);
        reqVo.setCreateByList(null);
        reqVo.setCooperationByList(null);
        reqVo.setDeptIds(null);
    }


    /**
     * 按当前页订单补齐产品数量和待审核人，避免分页主查询全表聚合。
     *
     * @param respList 页面数据
     */
    private void fillPageOrderProductCountAndTodoUser(List<BizEcommerceOrderPageRespVo> respList) {
        if (CollUtil.isEmpty(respList)) {
            return;
        }
        List<Long> orderIds = respList.stream()
                .map(BizEcommerceOrderPageRespVo::getOrderId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        fillPageOrderProductCount(respList, orderIds);
        fillPageTodoUser(respList, orderIds);
    }


    /**
     * 按当前页订单补齐产品数量
     *
     * @param respList 页面数据
     * @param orderIds 当前页订单id集合
     */
    private void fillPageOrderProductCount(List<BizEcommerceOrderPageRespVo> respList, List<Long> orderIds) {
        List<BizSaleOrderProductCountVo> productCountList = bizEcommerceOrderProductService.findProductNumsByOrderIds(orderIds);
        if (CollUtil.isEmpty(productCountList)) {
            return;
        }
        Map<Long, BigDecimal> orderProductCountMap = productCountList.stream()
                .filter(vo -> JHLongUtil.isNotNullOrZero(vo.getOrderId()))
                .collect(Collectors.toMap(
                        BizSaleOrderProductCountVo::getOrderId,
                        vo -> defaultBigDecimal(vo.getProductCount()),
                        BigDecimal::add
                ));
        for (BizEcommerceOrderPageRespVo respVo : respList) {
            respVo.setOrderProductCount(orderProductCountMap.getOrDefault(respVo.getOrderId(), BigDecimal.ZERO));
        }
    }


    /**
     * 按当前页订单补齐待审核人
     *
     * @param respList 页面数据
     * @param orderIds 当前页订单id集合
     */
    private void fillPageTodoUser(List<BizEcommerceOrderPageRespVo> respList, List<Long> orderIds) {
        List<BizEcommerceOrderTodoUserVo> todoUserList = baseMapper.listTodoUsersByOrderIds(orderIds);
        if (CollUtil.isEmpty(todoUserList)) {
            return;
        }
        Map<Long, String> todoUserMap = todoUserList.stream()
                .filter(vo -> JHLongUtil.isNotNullOrZero(vo.getOrderId()))
                .filter(vo -> CharSequenceUtil.isNotBlank(vo.getTodoUser()))
                .collect(Collectors.toMap(
                        BizEcommerceOrderTodoUserVo::getOrderId,
                        BizEcommerceOrderTodoUserVo::getTodoUser,
                        (v1, v2) -> v1
                ));
        for (BizEcommerceOrderPageRespVo respVo : respList) {
            respVo.setTodoUser(todoUserMap.get(respVo.getOrderId()));
        }
    }


    /**
     * 实时补齐页面上的用户名称
     *
     * @param respList 页面数据
     */
    private void fillPageUserNames(List<BizEcommerceOrderPageRespVo> respList) {
        if (CollUtil.isEmpty(respList)) {
            return;
        }
        Set<Long> userIds = respList.stream()
                .flatMap(order -> java.util.stream.Stream.of(order.getCreateBy(), order.getCooperationBy()))
                .filter(JHLongUtil::isNotNullOrZero)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        Map<Long, String> userNameMap = sysUserQueryService.getUserIdNameMapByUserIds(userIds);
        for (BizEcommerceOrderPageRespVo respVo : respList) {
            if (JHLongUtil.isNotNullOrZero(respVo.getCreateBy())) {
                respVo.setCreateName(userNameMap.getOrDefault(respVo.getCreateBy(), respVo.getCreateName()));
            }
            if (JHLongUtil.isNotNullOrZero(respVo.getCooperationBy())) {
                respVo.setCooperationName(userNameMap.getOrDefault(respVo.getCooperationBy(), respVo.getCooperationName()));
            }
        }
    }


    /**
     * 组装详情基础信息
     *
     * @param base     主表
     * @param costResp 费用信息
     * @return 详情基础信息
     */
    private BizEcommerceOrderBaseDetailRespVo buildDetailBase(BizEcommerceOrderBase base, BizEcommerceOrderCostRespVo costResp) {
        BizEcommerceOrderBaseDetailRespVo detailBase = new BizEcommerceOrderBaseDetailRespVo();
        BeanUtil.copyProperties(base, detailBase);
        detailBase.setCurrencyName(base.getCurrencyName());
        Set<Long> userIds = new LinkedHashSet<>();
        if (JHLongUtil.isNotNullOrZero(base.getCreateBy())) {
            userIds.add(base.getCreateBy());
        }
        if (JHLongUtil.isNotNullOrZero(base.getCooperationBy())) {
            userIds.add(base.getCooperationBy());
        }
        if (CollUtil.isNotEmpty(userIds)) {
            Map<Long, String> userNameMap = sysUserQueryService.getUserIdNameMapByUserIds(userIds);
            if (JHLongUtil.isNotNullOrZero(base.getCreateBy())) {
                detailBase.setCreateName(userNameMap.getOrDefault(base.getCreateBy(), detailBase.getCreateName()));
            }
            if (JHLongUtil.isNotNullOrZero(base.getCooperationBy())) {
                detailBase.setCooperationName(userNameMap.get(base.getCooperationBy()));
            }
        }
        detailBase.setTotalProductAmount(settingAmountFormat(defaultBigDecimal(base.getTotalProductAmount())));
        BigDecimal totalCostAmount = Objects.nonNull(costResp) ? defaultBigDecimal(costResp.getTotalCostAmount()) : BigDecimal.ZERO;
        detailBase.setTotalCostAmount(settingAmountFormat(totalCostAmount));
        detailBase.setTotalOrderAmount(settingAmountFormat(defaultBigDecimal(base.getTotalOrderAmount())));
        return detailBase;
    }


    /**
     * 组装详情物流信息
     *
     * @param base 主表
     * @return 物流信息
     */
    private BizEcommerceOrderLogisticsInfoRespVo buildLogisticsInfo(BizEcommerceOrderBase base) {
        BizEcommerceOrderLogisticsInfoRespVo logisticsInfo = new BizEcommerceOrderLogisticsInfoRespVo();
        BeanUtil.copyProperties(base, logisticsInfo);
        return logisticsInfo;
    }


    /**
     * 组装详情运输信息
     *
     * @param base 主表
     * @return 运输信息
     */
    private List<BizEcommerceOutboundTransportRespVo> buildTransportList(BizEcommerceOrderBase base) {
        Long outboundId = Objects.nonNull(base) ? base.getOutboundBillId() : null;
        if (!JHLongUtil.isNotNullOrZero(outboundId)) {
            return Collections.emptyList();
        }
        BizEcommerceOutboundBase outboundBase = getTransportVisibleOutboundBase(outboundId);
        if (!isOutboundTransportVisible(outboundBase)) {
            return Collections.emptyList();
        }
        return buildTransportRespList(listTransportRespFields(outboundId));
    }


    /**
     * 查询运输展示判断所需出库单字段
     *
     * @param outboundId 出库单id
     * @return 出库单状态字段
     */
    private BizEcommerceOutboundBase getTransportVisibleOutboundBase(Long outboundId) {
        return bizEcommerceOutboundBaseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOutboundBase>()
                .select(BizEcommerceOutboundBase::getFlowStatus,
                        BizEcommerceOutboundBase::getBillStatus)
                .eq(BizEcommerceOutboundBase::getBillId, outboundId));
    }


    /**
     * 判断订单详情是否允许展示出库单运输信息
     *
     * @param outboundBase 电商出库单主表
     * @return 是否允许展示
     */
    private boolean isOutboundTransportVisible(BizEcommerceOutboundBase outboundBase) {
        return Objects.nonNull(outboundBase)
                && (Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                    || Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode()))
                && Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue());
    }


    /**
     * 查询详情返回所需运输字段
     *
     * @param outboundId 出库单id
     * @return 出库单运输信息
     */
    private List<BizEcommerceOutboundTransport> listTransportRespFields(Long outboundId) {
        if (!JHLongUtil.isNotNullOrZero(outboundId)) {
            return Collections.emptyList();
        }
        return bizEcommerceOutboundTransportService.list(new LambdaQueryWrapper<BizEcommerceOutboundTransport>()
                .select(BizEcommerceOutboundTransport::getId,
                        BizEcommerceOutboundTransport::getTrackingNumber,
                        BizEcommerceOutboundTransport::getCarrierName,
                        BizEcommerceOutboundTransport::getCarrierId,
                        BizEcommerceOutboundTransport::getParcelCount,
                        BizEcommerceOutboundTransport::getCurrencyId,
                        BizEcommerceOutboundTransport::getCurrencyName,
                        BizEcommerceOutboundTransport::getFreight,
                        BizEcommerceOutboundTransport::getRemark,
                        BizEcommerceOutboundTransport::getSort)
                .eq(BizEcommerceOutboundTransport::getOutboundId, outboundId)
                .orderByAsc(BizEcommerceOutboundTransport::getSort, BizEcommerceOutboundTransport::getId));
    }


    /**
     * 转换电商出库单运输信息
     *
     * @param transportList 出库单运输信息
     * @return 运输信息返回对象
     */
    private List<BizEcommerceOutboundTransportRespVo> buildTransportRespList(List<BizEcommerceOutboundTransport> transportList) {
        if (CollUtil.isEmpty(transportList)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOutboundTransportRespVo> respList = new ArrayList<>(transportList.size());
        for (BizEcommerceOutboundTransport transport : transportList) {
            BizEcommerceOutboundTransportRespVo respVo = new BizEcommerceOutboundTransportRespVo();
            BeanUtil.copyProperties(transport, respVo);
            respList.add(respVo);
        }
        return respList;
    }


    /**
     * 组装详情财务信息
     *
     * @param base 主表
     * @return 财务信息
     */
    private BizEcommerceOrderFinancialInfoRespVo buildFinancialInfo(BizEcommerceOrderBase base) {
        BizEcommerceOrderFinancialInfoRespVo financialInfo = new BizEcommerceOrderFinancialInfoRespVo();
        BeanUtil.copyProperties(base, financialInfo);
        return financialInfo;
    }


    /**
     * 组装详情/产品列表的产品信息
     *
     * @param products     产品列表
     * @param currencyName 币别名称
     * @return 产品返回列表
     */
    private List<BizEcommerceOrderProductRespVo> buildProductRespList(List<BizEcommerceOrderProduct> products,
                                                                      String currencyName) {
        if (CollUtil.isEmpty(products)) {
            return Collections.emptyList();
        }
        bizEcommerceOrderProductService.fillProductMainImgPath(products);

        List<Long> spuSnapshotIds = products.stream()
                .map(BizEcommerceOrderProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
        List<BizEcommerceOrderProductSku> skuList = bizEcommerceOrderProductSkuService.listBySpuSnapshotIds(spuSnapshotIds);
        bizEcommerceOrderProductService.fillSkuAvailableStock(skuList);

        Map<Long, List<BizEcommerceOrderProductSku>> skuMap = skuList.stream()
                .collect(Collectors.groupingBy(BizEcommerceOrderProductSku::getSpuSnapshotId, LinkedHashMap::new, Collectors.toList()));
        List<BizEcommerceOrderProductRespVo> result = new ArrayList<>(products.size());
        for (BizEcommerceOrderProduct product : products) {
            result.add(buildProductResp(product, currencyName,
                    skuMap.getOrDefault(product.getSpuSnapshotId(), Collections.emptyList())));
        }
        return result;
    }


    /**
     * 组装单条产品返回信息
     *
     * @param product      产品实体
     * @param currencyName 币别名称
     * @param skuList      SKU列表
     * @return 产品返回信息
     */
    private BizEcommerceOrderProductRespVo buildProductResp(BizEcommerceOrderProduct product,
                                                            String currencyName,
                                                            List<BizEcommerceOrderProductSku> skuList) {
        BizEcommerceOrderProductRespVo respVo = new BizEcommerceOrderProductRespVo();
        BeanUtil.copyProperties(product, respVo);
        respVo.setCurrencyName(currencyName);
        respVo.setOffShelfFlag(product.getOffShelfFlagSnapshot());
        respVo.setSkuList(buildProductSkuRespList(skuList));
        return respVo;
    }


    /**
     * 组装SKU返回信息
     *
     * @param skuList SKU列表
     * @return SKU返回列表
     */
    private List<BizEcommerceOrderProductSkuRespVo> buildProductSkuRespList(List<BizEcommerceOrderProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProductSkuRespVo> result = new ArrayList<>(skuList.size());
        for (BizEcommerceOrderProductSku sku : skuList) {
            BizEcommerceOrderProductSkuRespVo respVo = new BizEcommerceOrderProductSkuRespVo();
            BeanUtil.copyProperties(sku, respVo);
            result.add(respVo);
        }
        return result;
    }


    private BizEcommerceOrderSkuRespVo buildSkuResp(PdSkuPageVo skuInfo) {
        BizEcommerceOrderSkuRespVo respVo = new BizEcommerceOrderSkuRespVo();
        respVo.setSkuPdId(skuInfo.getSkuPdId());
        respVo.setSkuPdCode(skuInfo.getSkuPdCode());
        // 电商订单SKU备货方式当前固定按库存返回。
        respVo.setStockType(BizPdStockUpEnum.REPERTORY.getStockUp());
        respVo.setAvailableStock(Objects.nonNull(skuInfo.getAvailableStock()) ? skuInfo.getAvailableStock() : BigDecimal.ZERO);
        return respVo;
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }
}
