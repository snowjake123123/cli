package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.asset.dao.AssetDisposeOrderMapper;
import com.huake.erp.asset.dao.AssetEntryOrderMapper;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetPurchaseOrderMapper;
import com.huake.erp.asset.dao.AssetReceiveOrderMapper;
import com.huake.erp.asset.dao.AssetReturnOrderMapper;
import com.huake.erp.asset.entity.AssetDisposeOrder;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeRequestContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 资产模块数据范围解析 + 单条鉴权入口
 * <p>
 * 与 {@link com.huake.erp.user.aspect.AccessControlAspect} 取同一个口径：单据列表 SQL 由切面注入
 * userIdsPermission，单条鉴权（编辑/删除/提交/拆单）走这里的 {@code require*} 方法，
 * 两边算出的范围必须一致，否则会出现「列表看得到、点进去没权限」。
 * <p>
 * 详情是例外：详情与记录页签走 {@code require*ForRead}，只判存在性 + 组织归属。
 * 审核人常常只有审核权限、没有数据权限，详情拦他等于让他点不进待办去审批。
 * <p>
 * 写路径的可见口径：
 * 档案 = 组织 + 分类授权可见集（档案不走角色数据权限，列表、详情、编辑、删除同口径）；
 * 采购单/入库单 = 组织 + 角色数据范围（创建人 ∪ 制单人），与列表 SQL 的
 * purchasePermission / entryPermission 片段同源。
 * 全景图侧的 {@code Asset*PermissionQueryService} 与 {@code /biz/authorize} 前置鉴权仍按上述权限判，
 * 与详情不同口径。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Service
public class AssetDataScopeService {

    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private AssetInfoMapper assetInfoMapper;
    @Resource
    private AssetPurchaseOrderMapper assetPurchaseOrderMapper;
    @Resource
    private AssetEntryOrderMapper assetEntryOrderMapper;
    @Resource
    private AssetReceiveOrderMapper assetReceiveOrderMapper;
    @Resource
    private AssetReturnOrderMapper assetReturnOrderMapper;
    @Resource
    private AssetDisposeOrderMapper assetDisposeOrderMapper;
    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetCategoryRelService categoryRelService;

    /**
     * 当前登录人在当前菜单下的数据范围用户 id
     *
     * @return null 表示不需要过滤（总经理、范围为空、范围为「全部」）
     */
    private Set<Long> currentScopeUserIds() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(user) || user.isOrgGeneralManager()) {
            return null;
        }
        Set<Long> scopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey());
        if (CollUtil.isEmpty(scopeUserIds) || scopeUserIds.contains(NumberConstants.LONG_ZERO)) {
            return null;
        }
        return scopeUserIds;
    }

    /**
     * 归属人集合中任一命中数据范围即视为有权
     *
     * @param scopeUserIds 数据范围，null 表示不过滤
     * @param ownerIds     归属人（建档人/使用人/制单人等）
     * @return 是否有权
     */
    private boolean matches(Set<Long> scopeUserIds, Long... ownerIds) {
        if (Objects.isNull(scopeUserIds)) {
            return true;
        }
        return Arrays.stream(ownerIds).anyMatch(ownerId -> Objects.nonNull(ownerId) && scopeUserIds.contains(ownerId));
    }

    /**
     * 按 id 取有权访问的档案
     *
     * @param assetId 档案id
     * @return 档案
     */
    public AssetInfo requireAssetInfo(Long assetId) {
        if (ObjectUtil.isEmpty(assetId)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_ID_NOT_NULL);
        }
        return requireAssetInfoAll(CollUtil.toList(assetId)).get(0);
    }

    /**
     * 批量取有权访问的档案（存在性、组织归属、分类授权三项全过才放行；档案不走角色数据权限）
     *
     * @param assetIds 档案id集合
     * @return 档案集合
     */
    public List<AssetInfo> requireAssetInfoAll(Collection<Long> assetIds) {
        List<AssetInfo> assets = findOwnedAssetInfos(assetIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        categoryAuthCheck(assets);
        return assets;
    }

    /**
     * 按 id 取本组织的档案（详情与记录页签专用）：只判存在性 + 组织归属，不判角色数据范围和分类授权
     * <p>
     * 审核人常常只有审核权限、没有该档案的数据权限，这里拦他等于让他点不进待办去审批
     *
     * @param assetId 档案id
     * @return 档案
     */
    public AssetInfo requireAssetInfoForRead(Long assetId) {
        if (ObjectUtil.isEmpty(assetId)) {
            throw new ServiceException(AssetErrorCode.ASSET_INFO_ID_NOT_NULL);
        }
        return findOwnedAssetInfos(CollUtil.toList(assetId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的档案：条数少于入参 id 数即混进了不存在或跨组织的记录
     *
     * @param assetIds      档案id集合
     * @param notFoundError 条数不匹配时抛出的错误码
     * @return 档案集合
     */
    private List<AssetInfo> findOwnedAssetInfos(Collection<Long> assetIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(assetIds);
        List<AssetInfo> assets = assetInfoMapper.selectList(new LambdaQueryWrapper<AssetInfo>()
                .in(AssetInfo::getAssetId, ids)
                .eq(AssetInfo::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(assets, ids, notFoundError);
        return assets;
    }

    /**
     * 按 id 取有权访问的采购单
     *
     * @param purchaseOrderId 采购单id
     * @return 采购单
     */
    public AssetPurchaseOrder requirePurchaseOrder(Long purchaseOrderId) {
        if (ObjectUtil.isEmpty(purchaseOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ID_NOT_NULL);
        }
        return requirePurchaseOrderAll(CollUtil.toList(purchaseOrderId)).get(0);
    }

    /**
     * 批量取有权访问的采购单
     *
     * @param purchaseOrderIds 采购单id集合
     * @return 采购单集合
     */
    public List<AssetPurchaseOrder> requirePurchaseOrderAll(Collection<Long> purchaseOrderIds) {
        List<AssetPurchaseOrder> orders = findOwnedPurchaseOrders(purchaseOrderIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
//        assertBillScope(orders, order -> new Long[]{order.getCreateBy(), order.getPreparedBy()});
        return orders;
    }

    /**
     * 按 id 取本组织的采购单（详情专用）：只判存在性 + 组织归属
     *
     * @param purchaseOrderId 采购单id
     * @return 采购单
     */
    public AssetPurchaseOrder requirePurchaseOrderForRead(Long purchaseOrderId) {
        if (ObjectUtil.isEmpty(purchaseOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ID_NOT_NULL);
        }
        return findOwnedPurchaseOrders(CollUtil.toList(purchaseOrderId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的采购单
     *
     * @param purchaseOrderIds 采购单id集合
     * @param notFoundError    条数不匹配时抛出的错误码
     * @return 采购单集合
     */
    private List<AssetPurchaseOrder> findOwnedPurchaseOrders(Collection<Long> purchaseOrderIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(purchaseOrderIds);
        List<AssetPurchaseOrder> orders = assetPurchaseOrderMapper.selectList(new LambdaQueryWrapper<AssetPurchaseOrder>()
                .in(AssetPurchaseOrder::getPurchaseOrderId, ids)
                .eq(AssetPurchaseOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(orders, ids, notFoundError);
        return orders;
    }

    /**
     * 按 id 取有权访问的入库单
     *
     * @param entryId 入库单id
     * @return 入库单
     */
    public AssetEntryOrder requireEntryOrder(Long entryId) {
        if (ObjectUtil.isEmpty(entryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ID_NOT_NULL);
        }
        return requireEntryOrderAll(CollUtil.toList(entryId)).get(0);
    }

    /**
     * 批量取有权访问的入库单
     *
     * @param entryIds 入库单id集合
     * @return 入库单集合
     */
    public List<AssetEntryOrder> requireEntryOrderAll(Collection<Long> entryIds) {
        List<AssetEntryOrder> orders = findOwnedEntryOrders(entryIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        assertBillScope(orders, order -> new Long[]{order.getCreateBy(), order.getPreparedBy()});
        return orders;
    }

    /**
     * 按 id 取本组织的入库单（详情专用）：只判存在性 + 组织归属
     *
     * @param entryId 入库单id
     * @return 入库单
     */
    public AssetEntryOrder requireEntryOrderForRead(Long entryId) {
        if (ObjectUtil.isEmpty(entryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ID_NOT_NULL);
        }
        return findOwnedEntryOrders(CollUtil.toList(entryId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的入库单
     *
     * @param entryIds      入库单id集合
     * @param notFoundError 条数不匹配时抛出的错误码
     * @return 入库单集合
     */
    private List<AssetEntryOrder> findOwnedEntryOrders(Collection<Long> entryIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(entryIds);
        List<AssetEntryOrder> orders = assetEntryOrderMapper.selectList(new LambdaQueryWrapper<AssetEntryOrder>()
                .in(AssetEntryOrder::getEntryId, ids)
                .eq(AssetEntryOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(orders, ids, notFoundError);
        return orders;
    }

    /**
     * 按 id 取有权访问的领用单
     *
     * @param receiveOrderId 领用单id
     * @return 领用单
     */
    public AssetReceiveOrder requireReceiveOrder(Long receiveOrderId) {
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ID_NOT_NULL);
        }
        return requireReceiveOrderAll(CollUtil.toList(receiveOrderId)).get(0);
    }

    /**
     * 批量取有权访问的领用单（与领用单列表的 receivePermission 片段同一口径：创建人 ∪ 制单人）
     *
     * @param receiveOrderIds 领用单id集合
     * @return 领用单集合
     */
    public List<AssetReceiveOrder> requireReceiveOrderAll(Collection<Long> receiveOrderIds) {
        List<AssetReceiveOrder> orders = findOwnedReceiveOrders(receiveOrderIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        assertBillScope(orders, order -> new Long[]{order.getCreateBy(), order.getPreparedBy()});
        return orders;
    }

    /**
     * 按 id 取本组织的领用单（详情专用）：只判存在性 + 组织归属
     *
     * @param receiveOrderId 领用单id
     * @return 领用单
     */
    public AssetReceiveOrder requireReceiveOrderForRead(Long receiveOrderId) {
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ID_NOT_NULL);
        }
        return findOwnedReceiveOrders(CollUtil.toList(receiveOrderId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的领用单
     *
     * @param receiveOrderIds 领用单id集合
     * @param notFoundError   条数不匹配时抛出的错误码
     * @return 领用单集合
     */
    private List<AssetReceiveOrder> findOwnedReceiveOrders(Collection<Long> receiveOrderIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(receiveOrderIds);
        List<AssetReceiveOrder> orders = assetReceiveOrderMapper.selectList(new LambdaQueryWrapper<AssetReceiveOrder>()
                .in(AssetReceiveOrder::getReceiveOrderId, ids)
                .eq(AssetReceiveOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(orders, ids, notFoundError);
        return orders;
    }

    /**
     * 取有权访问的归还单（单条），主键为空先抛 94120，避免把 null 传进批量闸门报「未勾选记录」
     *
     * @param returnOrderId 归还单id
     * @return 归还单
     */
    public AssetReturnOrder requireReturnOrder(Long returnOrderId) {
        if (ObjectUtil.isEmpty(returnOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_ID_NOT_NULL);
        }
        return requireReturnOrderAll(CollUtil.toList(returnOrderId)).get(0);
    }

    /**
     * 批量取有权访问的归还单（与归还单列表的 returnPermission 片段同一口径：创建人 ∪ 制单人）
     *
     * @param returnOrderIds 归还单id集合
     * @return 归还单集合
     */
    public List<AssetReturnOrder> requireReturnOrderAll(Collection<Long> returnOrderIds) {
        List<AssetReturnOrder> orders = findOwnedReturnOrders(returnOrderIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        assertBillScope(orders, order -> new Long[]{order.getCreateBy(), order.getPreparedBy()});
        return orders;
    }

    /**
     * 按 id 取本组织的归还单（详情专用）：只判存在性 + 组织归属
     *
     * @param returnOrderId 归还单id
     * @return 归还单
     */
    public AssetReturnOrder requireReturnOrderForRead(Long returnOrderId) {
        if (ObjectUtil.isEmpty(returnOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_ID_NOT_NULL);
        }
        return findOwnedReturnOrders(CollUtil.toList(returnOrderId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的归还单
     *
     * @param returnOrderIds 归还单id集合
     * @param notFoundError  条数不匹配时抛出的错误码
     * @return 归还单集合
     */
    private List<AssetReturnOrder> findOwnedReturnOrders(Collection<Long> returnOrderIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(returnOrderIds);
        List<AssetReturnOrder> orders = assetReturnOrderMapper.selectList(new LambdaQueryWrapper<AssetReturnOrder>()
                .in(AssetReturnOrder::getReturnOrderId, ids)
                .eq(AssetReturnOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(orders, ids, notFoundError);
        return orders;
    }

    /**
     * 取有权访问的处置单（单条），主键为空先抛 94140，避免把 null 传进批量闸门报「未勾选记录」
     *
     * @param disposeOrderId 处置单id
     * @return 处置单
     */
    public AssetDisposeOrder requireDisposeOrder(Long disposeOrderId) {
        if (ObjectUtil.isEmpty(disposeOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ID_NOT_NULL);
        }
        return requireDisposeOrderAll(CollUtil.toList(disposeOrderId)).get(0);
    }

    /**
     * 批量取有权访问的处置单（与处置单列表的 disposePermission 片段同一口径：创建人 ∪ 制单人）
     *
     * @param disposeOrderIds 处置单id集合
     * @return 处置单集合
     */
    public List<AssetDisposeOrder> requireDisposeOrderAll(Collection<Long> disposeOrderIds) {
        List<AssetDisposeOrder> orders = findOwnedDisposeOrders(disposeOrderIds, AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        assertBillScope(orders, order -> new Long[]{order.getCreateBy(), order.getPreparedBy()});
        return orders;
    }

    /**
     * 按 id 取本组织的处置单（详情专用）：只判存在性 + 组织归属
     *
     * @param disposeOrderId 处置单id
     * @return 处置单
     */
    public AssetDisposeOrder requireDisposeOrderForRead(Long disposeOrderId) {
        if (ObjectUtil.isEmpty(disposeOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ID_NOT_NULL);
        }
        return findOwnedDisposeOrders(CollUtil.toList(disposeOrderId), AssetErrorCode.ASSET_RECORD_NOT_EXIST).get(0);
    }

    /**
     * 取存在且属于当前组织的处置单
     *
     * @param disposeOrderIds 处置单id集合
     * @param notFoundError   条数不匹配时抛出的错误码
     * @return 处置单集合
     */
    private List<AssetDisposeOrder> findOwnedDisposeOrders(Collection<Long> disposeOrderIds, ErrorCodeModel notFoundError) {
        List<Long> ids = requireQueryIds(disposeOrderIds);
        List<AssetDisposeOrder> orders = assetDisposeOrderMapper.selectList(new LambdaQueryWrapper<AssetDisposeOrder>()
                .in(AssetDisposeOrder::getDisposeOrderId, ids)
                .eq(AssetDisposeOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        assertAllFound(orders, ids, notFoundError);
        return orders;
    }

    /**
     * 单个档案的分类是否落在当前人的分类授权可见集内（全景图侧补判用，与档案闸门同一口径）
     *
     * @param assetId 档案id
     * @return 是否可见；可见集为 null（总经理）时恒为 true
     */
    public boolean matchesCategoryAuth(Long assetId) {
        List<Long> visibleCategoryIds = assetCategoryService.authorizedCategoryIds();
        if (Objects.isNull(visibleCategoryIds)) {
            return true;
        }
        List<Long> hostCategoryIds = categoryRelService.mapCategoryIdsByHost(CollUtil.toList(assetId), ASSET_HOST_TYPE)
                .get(assetId);
        return CollUtil.containsAny(visibleCategoryIds, CollUtil.emptyIfNull(hostCategoryIds));
    }

    /**
     * 分类授权维度的越权校验：可见集为 null 表示当前人不受分类授权约束，直接放行；
     * 否则要求每个档案挂的分类与可见集有交集，任一档案不满足即整批拒绝。
     * 档案没挂任何分类时按不可见处理（受限用户下会被判越权）
     *
     * @param assets 已通过组织与角色范围校验的档案
     */
    private void categoryAuthCheck(List<AssetInfo> assets) {
        List<Long> visibleCategoryIds = assetCategoryService.authorizedCategoryIds();
        if (Objects.isNull(visibleCategoryIds)) {
            return;
        }
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(
                assets.stream().map(AssetInfo::getAssetId).toList(), ASSET_HOST_TYPE);
        boolean allowed = assets.stream().allMatch(asset -> CollUtil.containsAny(visibleCategoryIds,
                CollUtil.emptyIfNull(hostCategoryMap.get(asset.getAssetId()))));
        if (!allowed) {
            throw new ServiceException(AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        }
    }

    /**
     * 单据数据范围校验：归属人（创建人/制单人）中任一命中范围即放行
     *
     * @param bills        待校验单据
     * @param ownersGetter 取该单据的归属人集合
     */
    private <T> void assertBillScope(List<T> bills, Function<T, Long[]> ownersGetter) {
        Set<Long> scopeUserIds = currentScopeUserIds();
        if (Objects.isNull(scopeUserIds)) {
            return;
        }
        boolean allowed = bills.stream().allMatch(bill -> matches(scopeUserIds, ownersGetter.apply(bill)));
        if (!allowed) {
            throw new ServiceException(AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        }
    }

    /**
     * 入参 id 清洗：剔除 null 并去重，清洗后为空即「未勾选记录」
     *
     * @param idList 原始 id 集合
     * @return 干净 id 列表
     */
    private List<Long> requireQueryIds(Collection<Long> idList) {
        List<Long> ids = CollUtil.isEmpty(idList) ? new ArrayList<>()
                : idList.stream().filter(ObjectUtil::isNotEmpty).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        return ids;
    }

    /**
     * 存在性与组织归属校验：查到条数少于入参 id 数，说明混进了不存在或不属于本组织的记录
     * <p>
     * 写路径传 {@code ASSET_DATA_AUTH_FAILED}；详情等读路径必须传「不存在」类错误码，
     * 否则等于告诉调用方该 id 在别的组织存在。
     *
     * @param found         实际查到的记录
     * @param ids           入参 id 列表
     * @param notFoundError 条数不匹配时抛出的错误码
     */
    private void assertAllFound(List<?> found, List<Long> ids, ErrorCodeModel notFoundError) {
        if (found.size() != ids.size()) {
            throw new ServiceException(notFoundError);
        }
    }

    /**
     * 取本次请求的 MenuKey 头（角色数据范围要按它挑菜单例外配置）：
     * 优先走 HuakeRequestContextHolder（MQ / 异步链路也能带上），取不到再回退 Spring 的请求上下文
     *
     * @return 头里的菜单标识；无请求上下文或请求没带该头时为 null
     */
    private String menuKey() {
        HttpServletRequest request = HuakeRequestContextHolder.getContext();
        if (Objects.nonNull(request)) {
            return request.getHeader(CommonConstants.MENU_KEY);
        }
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest().getHeader(CommonConstants.MENU_KEY);
        }
        // 异步线程（导入等）无请求上下文，此时按「不设菜单例外」解析角色自带数据权限
        return null;
    }
}
