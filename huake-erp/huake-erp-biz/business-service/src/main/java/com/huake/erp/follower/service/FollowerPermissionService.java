package com.huake.erp.follower.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.dao.FollowerConfigMapper;
import com.huake.erp.follower.entity.FollowerConfig;
import com.huake.erp.follower.vo.req.FollowerConfigSaveReqVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysMenuMapper;
import com.huake.erp.user.dao.SysUserMenuMapper;
import com.huake.erp.user.entity.SysUserMenu;
import com.huake.erp.user.service.SysUserMenuService;
import com.huake.erp.user.util.UserMessagePushUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 跟单员权限服务
 * 处理跟单员的向上穿透权限和档案查看权限
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerPermissionService {

    /**
     * 客户档案菜单权限标识前缀
     */
    private static final String CRM_CUSTOMER_ARCHIVE_PERMISSION = "crm:private:";

    /**
     * 供货商档案菜单权限标识前缀
     */
    private static final String BP_SUPPLIER_ARCHIVE_PERMISSION = "bp:supplier:";

    /**
     * 客户档案自动授权需要排除的权限标识
     */
    private static final List<String> CRM_EXCLUDED_PERMISSIONS = Arrays.asList(
            "crm:private:all:clue",
            "crm:private:all:sale:inquiryRecords",
            "crm:private:all:consultationRecords",
            "crm:private:all:quotationRecords",
            "crm:private:all:salesRecords",
            "crm:private:all:shippingRecords",
            "crm:private:all:edit",
            "crm:private:all:del",
            "crm:private:all:release",
            "crm:private:all:operate",
            "crm:private:all:blacklist",
            "crm:private:all:addDocument",
            "crm:private:all:addInquiry",
            "crm:private:all:addQuotation",
            "crm:private:all:addOutside",
            "crm:private:all:addInside",
            "crm:private:all:add",
            "crm:private:deal",
            "crm:private:deal:add",
            "crm:private:deal:edit",
            "crm:private:deal:del",
            "crm:private:deal:release",
            "crm:private:deal:operate",
            "crm:private:deal:editField",
            "crm:private:deal:connect",
            "crm:private:deal:blacklist",
            "crm:private:deal:tool",
            "crm:private:deal:editRecords",
            "crm:private:deal:handoverRecords",
            "crm:private:deal:operateRecords",
            "crm:private:deal:capacity",
            "crm:private:deal:seeFiles",
            "crm:private:all:serviceRecords"
    );

    /**
     * 供货商档案自动授权需要排除的权限标识
     */
    private static final List<String> BP_EXCLUDED_PERMISSIONS = Arrays.asList(
            "bp:supplier:list:transactionRecords",
            "bp:supplier:archives:list:recycle_bin",
            "bp:supplier:category",
            "bp:suppliercate:list",
            "bp:supplier:archives:list:empty",
            "bp:supplier:list:edit",
            "bp:supplier:list:add",
            "bp:supplier:list:del",
            "bp:supplier:list:addReceipt",
            "bp:supplier:list:buyOrder",
            "bp:supplier:archives:list:reset"
    );

    /**
     * 判断当前用户是否为跟单员且拥有查看客户/供应商档案的权限（兼容旧调用）
     * <p>
     * 需求4.3：当跟单配置开启查看档案权限时，跟单员可以查看客户/供应商档案
     *
     * @return true-当前用户是跟单员且拥有档案查看权限，false-不拥有
     */
    public boolean isFollowerWithArchivePermission() {
        return isFollowerWithArchivePermission(null, null);
    }

    /**
     * 判断当前用户是否为跟单员且拥有查看客户/供应商档案的权限
     * <p>
     * 增强逻辑：
     * 1. 跟单配置开关是否开启
     * 2. 如果传入单据类型，判断是否属于内销/出口/采购
     * 3. 如果传入单据ID，判断该订单的跟单员是否是当前登录用户
     *
     * @param billType 单据类型（可选，如12=内销订单，13=出口订单，3=采购订单）
     * @param billId   单据ID（可选，订单主键）
     * @return true-当前用户是跟单员且拥有档案查看权限，false-不拥有
     */
    public boolean isFollowerWithArchivePermission(Integer billType, Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.isOrgGeneralManager()) {
            return false;
        }

        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();

        // 1. 检查跟单配置是否开启
        FollowerConfigService configService = SpringUtil.getBean(FollowerConfigService.class);

        // 2. 根据单据类型确定配置订单类型
        Integer configOrderType = determineConfigOrderType(billType, billId);
        if (configOrderType == null) {
            // 单据类型不属于内销/出口/采购，不走跟单员权限
            return false;
        }

        // 3. 检查跟单配置开关是否开启
        if (!configService.isConfigEnabled(orgId, tenantId, configOrderType)) {
            return false;
        }

        // 4. 检查查看档案权限开关
        if (!configService.isViewArchiveEnabled(orgId, tenantId, configOrderType)) {
            return false;
        }

        // 5. 检查当前用户是否在该配置的跟单人员清单中
        FollowerConfigMapper configMapper = SpringUtil.getBean(FollowerConfigMapper.class);
        FollowerConfig config = configMapper.selectByOrgIdAndOrderType(orgId, tenantId, configOrderType);
        if (config == null || !isUserInConfigFollowerList(userId, config)) {
            return false;
        }

        // 6. 如果传入了单据ID，校验该订单的跟单员是否是当前用户
        if (billId != null && billType != null) {
            List<Long> orderFollowerId = getOrderFollowerId(billType, billId);
            if (orderFollowerId != null && !orderFollowerId.contains(userId)) {
                // 订单有跟单员和制单人 但都不是当前用户，不允许查看
                return false;
            }
        }

        return true;
    }

    /**
     * 根据单据类型确定跟单配置的订单类型
     * <p>
     * 采购订单需查询采购订单类型（purchaseType）：
     * - 出口采购 → 2（出口）
     * - 内销采购 → 1（内销）
     * - 库存采购、其他采购 → null（不走跟单员权限）
     *
     * @param billType 单据类型（BizSourceBillTypeEnum的值）
     * @param billId   单据ID（采购订单时需要查询采购类型）
     * @return 配置订单类型：1-内销，2-出口；null表示不属于内销/出口/采购或库存/其他采购
     */
    private Integer determineConfigOrderType(Integer billType, Long billId) {
        if (billType == null) {
            // 未传单据类型时，默认检查内销和出口两种配置
            return null;
        }
        if (Objects.equals(billType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            // 内销订单 → 1
            return 1;
        }
        if (Objects.equals(billType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 出口订单 → 2
            return 2;
        }
        if (Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 采购订单 → 根据采购类型确定
            return determineConfigOrderTypeByPurchaseType(billId);
        }
        // 其他单据类型不走跟单员权限
        return null;
    }

    /**
     * 根据采购订单的采购类型确定跟单配置的订单类型
     * <p>
     * PurchaseTypeEnum: EXPORT(0)=出口采购, DOMESTIC(1)=内销采购, INVENTORY(2)=库存采购, RESTS(3)=其他采购
     *
     * @param billId 采购订单ID
     * @return 配置订单类型：1-内销，2-出口；库存采购/其他采购返回null
     */
    private Integer determineConfigOrderTypeByPurchaseType(Long billId) {
        if (billId == null) {
            return null;
        }
        try {
            BizPurchaseOrderService purchaseService = SpringUtil.getBean(BizPurchaseOrderService.class);
            BizPurchaseOrderBase order = purchaseService.getById(billId);
            if (order == null || order.getPurchaseType() == null) {
                return null;
            }
            Integer purchaseType = order.getPurchaseType();
            // 出口采购 → 2（出口）
            if (Objects.equals(purchaseType, PurchaseTypeEnum.EXPORT.getVal())) {
                return 2;
            }
            // 内销采购 → 1（内销）
            if (Objects.equals(purchaseType, PurchaseTypeEnum.DOMESTIC.getVal())) {
                return 1;
            }
            // 库存采购、其他采购 → null（不走跟单员权限）
            return null;
        } catch (Exception e) {
            log.warn("查询采购订单类型失败, billId={}", billId, e);
            return null;
        }
    }

    /**
     * 获取订单的跟单员和制单人ID
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @return 跟单员ID，如果订单不存在则返回null
     */
    private List<Long> getOrderFollowerId(Integer billType, Long billId) {
        List<Long> result = new ArrayList<>();
        try {
            if (Objects.equals(billType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                BizDomesticOrderBaseService domesticService = SpringUtil.getBean(BizDomesticOrderBaseService.class);
                BizDomesticOrderBase order = domesticService.getById(billId);
                if (order != null) {
                    if (order.getFollowerId() != null) {
                        result.add(order.getFollowerId());
                    }
                    if (order.getCooperationBy() != null) {
                        result.add(order.getPreparedBy());
                    }
                }
            } else if (Objects.equals(billType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                BizExportOrderBaseService exportService = SpringUtil.getBean(BizExportOrderBaseService.class);
                BizExportOrderBase order = exportService.getById(billId);
                if (order != null) {
                    if (order.getFollowerId() != null) {
                        result.add(order.getFollowerId());
                    }
                    if (order.getPreparedBy() != null) {
                        result.add(order.getPreparedBy());
                    }
                }
            } else if (Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
                BizPurchaseOrderService purchaseService = SpringUtil.getBean(BizPurchaseOrderService.class);
                BizPurchaseOrderBase order = purchaseService.getById(billId);
                if (order != null) {
                    if (order.getFollowerId() != null) {
                        result.add(order.getFollowerId());
                    }
                    if (order.getPreparedBy() != null) {
                        result.add(order.getPreparedBy());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("获取订单跟单员和制单人ID失败, billType={}, billId={}", billType, billId, e);
        }
        return result.isEmpty() ? null : result;
    }

    /**
     * 判断指定用户是否在跟单人员清单中
     *
     * @param userId   用户ID
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return true-在跟单人员清单中，false-不在
     */
    public boolean isUserInFollowerList(Long userId, Long orgId, Long tenantId) {
        if (userId == null || orgId == null || tenantId == null) {
            return false;
        }

        // 查询内销和出口两种配置
        FollowerConfigMapper configMapper = SpringUtil.getBean(FollowerConfigMapper.class);

        FollowerConfig domesticConfig = configMapper.selectByOrgIdAndOrderType(orgId, tenantId, 1);
        if (domesticConfig != null && isUserInConfigFollowerList(userId, domesticConfig)) {
            return true;
        }

        FollowerConfig exportConfig = configMapper.selectByOrgIdAndOrderType(orgId, tenantId, 2);
        if (exportConfig != null && isUserInConfigFollowerList(userId, exportConfig)) {
            return true;
        }

        return false;
    }

    /**
     * 为跟单相关人员自动添加客户档案、供货商档案的菜单权限
     * <p>
     * 在保存跟单配置后调用，确保 followerUserIds、managerUserId 和 directRules 下的 followerIds
     * 的人员都拥有客户档案和供货商档案的菜单权限
     *
     * @param reqVo    保存请求参数
     * @param orgId    组织ID
     * @param tenantId 租户ID
     */
    public void autoGrantArchivePermission(FollowerConfigSaveReqVo reqVo, Long orgId, Long tenantId) {
        try {
            // 1. 收集所有需要授权的人员ID（去重）
            Set<Long> allUserIds = new HashSet<>();

            // 跟单人员清单
            if (CollUtil.isNotEmpty(reqVo.getFollowerUserIds())) {
                allUserIds.addAll(reqVo.getFollowerUserIds());
            }

            // 管理人员
            if (reqVo.getManagerUserId() != null) {
                allUserIds.add(reqVo.getManagerUserId());
            }

            // 定向规则中的跟单员
            if (CollUtil.isNotEmpty(reqVo.getDirectRules())) {
                for (FollowerConfigSaveReqVo.FollowerDirectRuleReqVo rule : reqVo.getDirectRules()) {
                    if (CollUtil.isNotEmpty(rule.getFollowerIds())) {
                        allUserIds.addAll(rule.getFollowerIds());
                    }
                }
            }

            if (CollUtil.isEmpty(allUserIds)) {
                return;
            }

            // 2. 查询客户档案和供货商档案对应的菜单ID（排除不需要自动授权的权限）
            SysMenuMapper menuMapper = SpringUtil.getBean(SysMenuMapper.class);
            List<String> permissionPrefixes = new ArrayList<>();
            permissionPrefixes.add(CRM_CUSTOMER_ARCHIVE_PERMISSION);
            permissionPrefixes.add(BP_SUPPLIER_ARCHIVE_PERMISSION);

            // 合并所有需要排除的权限标识
            List<String> excludedPermissions = new ArrayList<>();
            excludedPermissions.addAll(CRM_EXCLUDED_PERMISSIONS);
            excludedPermissions.addAll(BP_EXCLUDED_PERMISSIONS);

            List<Long> menuIds = menuMapper.getAppointMenuListExcluded(permissionPrefixes, excludedPermissions);

            if (CollUtil.isEmpty(menuIds)) {
                log.warn("未找到客户档案/供货商档案对应的菜单权限标识");
                return;
            }

            // 添加权限菜单 硬编码父级菜单
            menuIds.add(5L);
            menuIds.add(3L);
            menuIds.add(1643081987682816001L);
            menuIds.add(1737667372875595776L);
            // 3. 给每个用户添加菜单权限（增量添加，不删除已有的用户菜单）
            SysUserMenuMapper userMenuMapper = SpringUtil.getBean(SysUserMenuMapper.class);
            List<SysUserMenu> toInsert = new ArrayList<>();

            for (Long userId : allUserIds) {
                // 查询用户已有的菜单
                SysUserMenuService userMenuService = SpringUtil.getBean(SysUserMenuService.class);
                List<Long> existingMenuIds = userMenuService.getMenuByUserId(userId);
                Set<Long> existingSet = new HashSet<>(existingMenuIds);

                for (Long menuId : menuIds) {
                    if (!existingSet.contains(menuId)) {
                        SysUserMenu userMenu = new SysUserMenu();
                        userMenu.setUserId(userId);
                        userMenu.setMenuId(menuId);
                        userMenu.setOrgId(orgId);
                        userMenu.setTenantId(tenantId);
                        toInsert.add(userMenu);
                    }
                }
            }

            if (CollUtil.isNotEmpty(toInsert)) {
                userMenuMapper.batchInsert(toInsert);
                log.info("自动授权客户档案/供货商档案菜单权限，共{}条记录", toInsert.size());

                // 4. 通知用户刷新权限
                UserMessagePushUtil.userRefreshPushMessage(
                        new ArrayList<>(allUserIds), orgId, tenantId);
            }
        } catch (Exception e) {
            // 自动授权失败不影响保存配置的主流程
            log.error("自动授权客户档案/供货商档案菜单权限失败", e);
        }
    }

    /**
     * 检查用户是否在某配置的跟单人员清单中
     */
    private boolean isUserInConfigFollowerList(Long userId, FollowerConfig config) {
        if (userId == null || config == null) {
            return false;
        }

        // 1. 检查是否是指定管理人员
        if (Objects.equals(userId, config.getManagerUserId())) {
            return true;
        }

        // 2. 检查是否在跟单人员清单中
        FollowerConfigUserService configUserService = SpringUtil.getBean(FollowerConfigUserService.class);
        return configUserService.getUsersByConfigId(config.getId())
                .stream()
                .anyMatch(u -> Objects.equals(u.getUserId(), userId));
    }

    /**
     * 判断当前用户是否为跟单员且开启了"新增订单时选择全部档案"开关
     * <p>
     * 开启时：
     * - 内销/出口订单的新增/编辑页面，客户档案可选择全部客户（不包含黑名单、回收站）
     * - 采购订单的新增/编辑页面，供货商档案可选择全部供货商（不包含回收站）
     * <p>
     * 判断条件：
     * 1. 跟单配置开关已开启
     * 2. selectAllArchive 开关已开启
     * 3. 当前用户在跟单人员清单中
     *
     * @param orderType 订单类型：1-内销，2-出口（用于确定查哪个跟单配置）
     * @return true-允许选择全部档案，false-不允许
     */
    public boolean isFollowerWithSelectAllArchivePermission(Integer orderType) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.isOrgGeneralManager()) {
            // 总经理本身就能看全部，无需此开关
            return false;
        }

        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();

        // 1. 查询跟单配置
        FollowerConfigMapper configMapper = SpringUtil.getBean(FollowerConfigMapper.class);
        FollowerConfig config = configMapper.selectByOrgIdAndOrderType(orgId, tenantId, orderType);
        if (config == null) {
            return false;
        }

        // 2. 跟单配置开关是否开启
        if (config.getConfigSwitch() == null || config.getConfigSwitch() != 1) {
            return false;
        }

        // 3. selectAllArchive 开关是否开启
        if (config.getSelectAllArchive() == null || config.getSelectAllArchive() != 1) {
            return false;
        }

        // 4. 当前用户是否在跟单人员清单中
        return isUserInConfigFollowerList(userId, config);
    }
}
