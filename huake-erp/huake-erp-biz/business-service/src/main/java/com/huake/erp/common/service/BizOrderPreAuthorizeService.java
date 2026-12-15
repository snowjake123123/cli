package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.RequestHeaderWrapperUtil;
import com.huake.erp.business.util.ServiceTemplateContext;
import com.huake.erp.common.tools.util.HuakeRequestContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BillExistsDataVo;
import com.huake.erp.common.vo.BizAccessVo;
import com.huake.erp.common.vo.BizOrderOperationBatchAuthorizeVo;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.common.vo.BizOrderPreBatchAuthorizeVo;
import com.huake.erp.common.vo.OrderUserInfo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 单据详情查看权限校验
 *
 * @author xiaokang
 * @since 2024-11-14
 */
@Slf4j
@Service
public class BizOrderPreAuthorizeService {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    @Resource
    private ServiceTemplateContext serviceTemplateContext;

    /**
     * 单据详情查看权限校验(此实现适用于制单人权限，对于非制单人权限需要另僻他径)
     *
     * @param authorizeVo 邮件地址集合
     * @return true or false
     */
    public Boolean check(BizOrderPreAuthorizeVo authorizeVo) {
        String menuKey = authorizeVo.getMenuId() == null ? null : authorizeVo.getMenuId().toString();
        return check(authorizeVo, menuKey);
    }

    /**
     * 按指定菜单数据范围校验单据详情查看权限。
     *
     * @param authorizeVo 单据权限信息
     * @param menuKey     菜单 ID，请求头为空时沿用角色数据权限
     * @return true or false
     */
    public Boolean check(BizOrderPreAuthorizeVo authorizeVo, String menuKey) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> authScope = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);

        if (CollUtil.contains(authScope, NumberConstants.LONG_ZERO)) {
            return true;
        }

        // 各单据权限校验调整
        IPanoramaService superService = serviceTemplateContext.getPanoramaService(authorizeVo.getOrderType());
        if (Objects.nonNull(superService)) {
            BizOrderPermissionVo permissionVo = new BizOrderPermissionVo();
            permissionVo.setOrderId(authorizeVo.getOrderId());
            permissionVo.setOrgId(user.getOrgId());
            permissionVo.setUserIdsPermission(Lists.newArrayList(authScope));
            permissionVo.setUserId(user.getUserId());
            return superService.isPanoramaPermission(permissionVo);
        }

        return CollUtil.contains(authScope, authorizeVo.getCreateBy()) || CollUtil.contains(authScope, NumberConstants.LONG_ZERO);
    }

    /**
     * 使用当前请求的菜单数据范围校验单据详情查看权限。
     *
     * @param authorizeVo 单据权限信息
     * @return true or false
     */
    public Boolean checkCurrentMenu(BizOrderPreAuthorizeVo authorizeVo) {
        HttpServletRequest request = HuakeRequestContextHolder.getContext();
        if (request == null && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            request = attributes.getRequest();
        }
        String menuKey = request == null ? null : request.getHeader(CommonConstants.MENU_KEY);
        return check(authorizeVo, menuKey);
    }

    /**
     * 单据详情是否存在
     *
     * @param existsDataVo 单据详情
     * @return true or false
     */
    public BaseResult<Object> checkExistsOrder(BillExistsDataVo existsDataVo) {
        // 各单据权限校验调整
        IOrderQueryService orderQueryService = serviceTemplateContext.getOrderQueryService(existsDataVo.getOrderType());
        if (Objects.nonNull(orderQueryService) && !orderQueryService.isOrderExists(existsDataVo.getOrderId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * /**
     * 校验单据是否存在以及是否需要校验数据权限
     *
     * @param bizAccessVo 校验单据是否存在以及是否需要校验数据权限
     * @return true or false
     */
    public BaseResult<?> checkBizAccess(BizAccessVo bizAccessVo, HttpServletRequest request) {
        // 校验订单是否存在
        IOrderQueryService orderQueryService = serviceTemplateContext.getOrderQueryService(bizAccessVo.getBillType());
        if (Objects.nonNull(orderQueryService) && !orderQueryService.isOrderExists(bizAccessVo.getBillId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 校验期间按入参 menuId 改写 MenuKey 请求头，让下游按该菜单取数据范围；
        // 两个 holder 都挂在线程上，方法结束必须恢复，否则会残留到线程池处理的下一个请求
        HttpServletRequest previousRequest = HuakeRequestContextHolder.getContext();
        RequestAttributes previousAttributes = RequestContextHolder.getRequestAttributes();
        try {
            if (Objects.nonNull(bizAccessVo.getMenuId()) && Objects.nonNull(request)) {
                // HttpServletRequest 没有 setHeader 方法，用 RequestHeaderWrapperUtil 包装后注入
                RequestHeaderWrapperUtil wrappedRequest = new RequestHeaderWrapperUtil(request);
                wrappedRequest.setHeader(CommonConstants.MENU_KEY, bizAccessVo.getMenuId().toString());

                // 替换 ThreadLocal 中的引用，确保下游链路 getHeader(MenuKey) 统一返回 menuId
                HuakeRequestContextHolder.setContext(wrappedRequest);
                if (previousAttributes instanceof ServletRequestAttributes attributes) {
                    RequestContextHolder.setRequestAttributes(
                            new ServletRequestAttributes(wrappedRequest, attributes.getResponse()));
                }
            }

            // 校验查看单据的权限
            if (BooleanUtil.isTrue(bizAccessVo.getIsCheckPermission())) {
                // 各单据权限校验调整
                IPanoramaService superService = serviceTemplateContext.getPanoramaService(bizAccessVo.getBillType());
                if (Objects.isNull(superService)) {
                    // 纯档案类单据只注册存在性校验，这里保持放行；warn 用于暴露漏注册 IPanoramaService 的单据
                    log.warn("checkBizAccess skip permission check, panorama service not registered, billType:{}, billId:{}, menuId:{}, userId:{}",
                            bizAccessVo.getBillType(), bizAccessVo.getBillId(), bizAccessVo.getMenuId(), SecurityUtil.getUser().getUserId());
                    return BaseResult.ofSuccess();
                }
                SecurityUserInfo user = SecurityUtil.getUser();
                Set<Long> authScope = roleDataPermissionService.getCurrentUserAuthScopeUser(user, bizAccessVo.getMenuId().toString());
                BizOrderPermissionVo permissionVo = new BizOrderPermissionVo();
                permissionVo.setOrderId(bizAccessVo.getBillId());
                permissionVo.setOrgId(user.getOrgId());
                if (!authScope.contains(NumberConstants.LONG_ZERO)) {
                    permissionVo.setUserIdsPermission(Lists.newArrayList(authScope));
                }
                permissionVo.setUserId(user.getUserId());
                if (BooleanUtil.isFalse(superService.isPanoramaPermission(permissionVo))) {
                    return BaseResult.ofFail(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
                }
            }
            return BaseResult.ofSuccess();
        } finally {
            // 恢复调用前的上下文，避免包装请求跟着工作线程污染后续请求
            if (Objects.nonNull(previousRequest)) {
                HuakeRequestContextHolder.setContext(previousRequest);
            } else {
                HuakeRequestContextHolder.clearContext();
            }
            RequestContextHolder.setRequestAttributes(previousAttributes);
        }
    }


    /**
     * 单据批量数据校验(含批量删除) 前置校验报错处理
     *
     * @param batchAuthorizeVo 批量数据
     * @return 0:包含在权限范围，1:部分权限，存在无权限的数据，2:全部无权限
     */
    public Integer checkOperation(BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        Set<Long> authScope = authAsLeaderWithSubScope(false);
        if (withinScopeOfAuthority(authScope, batchAuthorizeVo.getCreateByList())) {
            return NumberConstants.INTEGER_ZERO;
        }
        if (authScope.stream().anyMatch(auth -> batchAuthorizeVo.getCreateByList().contains(auth))) {
            return NumberConstants.INTEGER_ONE;
        }
        return NumberConstants.INTEGER_TWO;
    }


    /**
     * 单据详情查看权限校验 按切换后的用户校验
     * 指定用户在当前组织下作为直属主管 + 分属主管的所有下属
     *
     * @param batchAuthorizeVo 批量数据调整
     */
    public int checkOperationWithCurrentUser(BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        Set<Long> authScope = authAsLeaderWithSubScope(true);
        if (withinScopeOfAuthority(authScope, batchAuthorizeVo.getCreateByList())) {
            return NumberConstants.INTEGER_ZERO;
        }
        if (authScope.stream().anyMatch(auth -> batchAuthorizeVo.getCreateByList().contains(auth))) {
            return NumberConstants.INTEGER_ONE;
        }
        return NumberConstants.INTEGER_TWO;
    }

    /**
     * 单据批量数据校验(含批量删除) 前置校验报错处理
     *
     * @param batchAuthorizeVo 批量数据
     * @return 0:包含在权限范围，1:部分权限，存在无权限的数据，2:全部无权限
     */
    public Integer checkDirectionLeaderOperation(BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        Set<Long> authScope = authAsDirectionLeaderWithSubScope();
        if (withinScopeOfAuthority(authScope, batchAuthorizeVo.getCreateByList())) {
            return NumberConstants.INTEGER_ZERO;
        }
        if (authScope.stream().anyMatch(auth -> batchAuthorizeVo.getCreateByList().contains(auth))) {
            return NumberConstants.INTEGER_ONE;
        }
        return NumberConstants.INTEGER_TWO;
    }

    /**
     * 单据操作权限校验(仅以下人员可以进行操作)
     * <p>
     * 制单人的是自己的以及直属上级的
     * 协作人是自己的
     * 创建人是自己以及直属上级的
     * 源单制单人是自己的以及直属上级的
     *
     * @param batchAuthorizeVo 参数信息
     * @return true or false
     */
    public BaseResult<Object> checkOperationOrder(BizOrderOperationBatchAuthorizeVo batchAuthorizeVo) {
        if (checkOperationBoolOrder(batchAuthorizeVo.getUserInfoList(), false)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_OPERATION_PERMISSION_ERROR);
    }

    /**
     * 单据操作权限校验(仅以下人员可以进行操作) 按当前用户校验 切换用户后按切换后的用户校验
     * <p>
     * 制单人的是自己的以及直属上级的
     * 协作人是自己的
     * 创建人是自己以及直属上级的
     * 源单制单人是自己的以及直属上级的
     *
     * @param batchAuthorizeVo 参数信息
     * @return true or false
     */
    public BaseResult<Object> checkOperationOrderWithCurrentUser(BizOrderOperationBatchAuthorizeVo batchAuthorizeVo) {
        if (checkOperationBoolOrder(batchAuthorizeVo.getUserInfoList(), true)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_OPERATION_PERMISSION_ERROR);
    }

    /**
     * 单据操作权限校验(仅以下人员可以进行操作)
     * <p>
     * 制单人的是自己的以及直属上级的
     * 协作人是自己的
     * 创建人是自己以及直属上级的
     * 源单制单人是自己的以及直属上级的
     *
     * @param userInfoList 校验的数据
     * @return true or false true 成功 false 失败
     */
    public boolean checkOperationBoolOrder(List<OrderUserInfo> userInfoList, boolean validateByCurrentUser) {
        SecurityUserInfo user;
        if (validateByCurrentUser) {
            // 已适配单据：采购入库单、其他出库单、售后服务单，后续若有其他单据需要适配，需在这添加
            user = SecurityUtil.getUser();
        } else {
            user = SecurityUtil.getUser().getOriginalUser();
        }
        if (CollUtil.isEmpty(userInfoList)) {
            return true;
        }

        Set<Long> userIdList = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        userIdList.add(user.getUserId());
        for (OrderUserInfo orderUserInfo : userInfoList) {
            // 协作人判断
            if (Objects.equals(orderUserInfo.getCooperationBy(), user.getUserId())) {
                continue;
            }
            // 制单人判断
            if (userIdList.contains(orderUserInfo.getPreparedBy()) || Objects.equals(orderUserInfo.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
                continue;
            }
            // 跟单员判断
            if (userIdList.contains(orderUserInfo.getFollowerId())) {
                continue;
            }
            // 创建人判断
            if (userIdList.contains(orderUserInfo.getCreateBy())) {
                continue;
            }
            // 源单制单人判断
            if (userIdList.contains(orderUserInfo.getSourcePreparedBy())) {
                continue;
            }
            return false;
        }
        return true;
    }

    /**
     * 获取本人的直属下级以及分属下架信息
     *
     * @param useCurrentUser 是否使用当前用户
     * @return 人员信息
     */
    private Set<Long> authAsLeaderWithSubScope(boolean useCurrentUser) {
        SecurityUserInfo user;
        if (useCurrentUser) {
            user = SecurityUtil.getUser();
        } else {
            user = SecurityUtil.getUser().getOriginalUser();
        }
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        authScope.add(user.getUserId());
        if (user.isOrgGeneralManager()) {
            authScope.add(NumberConstants.LONG_ZERO);
        }
        return authScope;
    }

    /**
     * 获取本人的直属下级
     *
     * @return 人员信息
     */
    private Set<Long> authAsDirectionLeaderWithSubScope() {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Set<Long> authScope = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        authScope.add(user.getUserId());
        if (user.isOrgGeneralManager()) {
            authScope.add(NumberConstants.LONG_ZERO);
        }
        return authScope;
    }

    /**
     * 是否在权限范围之内
     *
     * @param authScope    当前所有人员信息
     * @param createByList 创建人信息
     * @return 是否在权限范围之内
     */
    private boolean withinScopeOfAuthority(Set<Long> authScope, List<Long> createByList) {
        return CollUtil.containsAll(authScope, new HashSet<>(createByList))
                || CollUtil.contains(authScope, NumberConstants.LONG_ZERO);
    }

    public boolean checkAuthContainCurrent(BizOrderPreBatchAuthorizeVo authorizeVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> authScope = roleDataPermissionService.getCurrentUserAuthScopeUser(user, authorizeVo.getMenuId().toString());
        return withinScopeOfAuthority(authScope, authorizeVo.getCreateByList());
    }

}
