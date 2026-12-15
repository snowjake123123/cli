package com.huake.erp.workbenches.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.service.CoConferenceMgtService;
import com.huake.erp.co.service.CoPlanManageService;
import com.huake.erp.co.service.CoTaskManageService;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.dto.MailNumDto;
import com.huake.erp.mail.api.dto.MyMailsDto;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.service.SysMenuService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysTenantExpansionService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.workbenches.ToDoMenuConstants;
import com.huake.erp.workbenches.dao.WorkBenchesMapper;
import com.huake.erp.workbenches.vo.MyToDoVo;
import com.huake.erp.workbenches.vo.MyToDoVo2;
import com.huake.erp.workbenches.vo.resp.HelpPopupVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作台
 *
 * @author xiaokang
 * @since 2023-06-27
 */
@Slf4j
@Service
public class WorkBenchesService extends ServiceImpl<WorkBenchesMapper, MyToDoVo> {
    @Resource
    private CoTaskManageService coTaskManageService;
    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;
    @Resource
    private SysTenantExpansionService tenantExpansionService;
    @Resource
    private CoPlanManageService coPlanManageService;
    @Resource
    private CoConferenceMgtService conferenceMgtService;
    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;

    public BaseResult<MyToDoVo2> getAppToDo(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        String todoPermissionList = sysMenuService.getUserPermissionStr(userId, tenantId, orgId, "work:todo:");
        if (CharSequenceUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        MyToDoVo2 myToDoVos = new MyToDoVo2();
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //邮件
        if (user.getMenuList().stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), "mail:account:overview"))) {
            MyMailsDto myMailsDto = new MyMailsDto();
            myMailsDto.setUserId(userId);
            myMailsDto.setTodoPermissionList(todoPermissionList);
            Integer mailCount = remoteMailAccountInfoService.getMyMails(myMailsDto).getData();
            MyToDoVo2.MyPendingVo myMails = new MyToDoVo2.MyPendingVo();
            myMails.setMail(mailCount != null ? mailCount : 0);
            myToDoVos.setPendingVo(myMails);
        }
        //銷售find_in_set('crm:private:follow',crmPermissionList)
        if (user.getMenuList().stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), "crm:private:follow"))) {
            MyToDoVo2.MySaleVo myMails = baseMapper.getMyCrms(userId, orgId, tenantId, todoPermissionList);
            myToDoVos.setSaleVo(myMails);
        }
        //质检
        String bizPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, Lists.newArrayList(7L, 71L, 72L, 73L, 74L));
        //仓储&物流
        String wmsPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, CollUtil.newArrayList(8L, 9L));
        Set<Long> storageUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.ONE)) {
            storageUserIds = sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:wms"));
        }
        MyToDoVo2.MyStorageVo storageVo = baseMapper.getMyStorageVos(userId, CollUtil.join(storageUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, wmsPermissionList);
        myToDoVos.setStorageVo(storageVo);
        //待处理
        Set<Long> pendingUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.ONE)) {
            pendingUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:pending")));
        }
        MyToDoVo2.MyPendingVo myPendingVo = baseMapper.getMyPendingVos(userId, CollUtil.join(pendingUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, bizPermissionList);
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        //查询普通任务
        pageReqVo.setCategory(1);
        pageReqVo.setStates(Collections.singletonList(5));
        BaseResult<Page<CoTaskManagePageRespVo>> coTaskManagePageRespVo = coTaskManageService.page(pageReqVo);
        myPendingVo.setTask((int) coTaskManagePageRespVo.getData().getTotal());
        CoPlanManagePageReqVo coPlanManagePageReqVo = new CoPlanManagePageReqVo();
        //查询公司计划
        coPlanManagePageReqVo.setPlanLevels(Lists.newArrayList(1, 2, 3));
        coPlanManagePageReqVo.setStates(Collections.singletonList(1));
        BaseResult<Page<CoPlanManagePageRespVo>> coPlanManagePageRespVo = coPlanManageService.page(coPlanManagePageReqVo);
        myPendingVo.setPlan((int) coPlanManagePageRespVo.getData().getTotal());
        CoConferenceReqVo reqVo = new CoConferenceReqVo();
        //查询预约未开始会议
        reqVo.setTab(type);
        reqVo.setCategory(4);
        Page<CoConferencePageVo> coConferencePageRespVo = conferenceMgtService.pageList(reqVo);
        myPendingVo.setMeeting((int) coConferencePageRespVo.getTotal());
        myToDoVos.setPendingVo(myPendingVo);
        return BaseResult.ofSuccess(myToDoVos);
    }

    public BaseResult<MyToDoVo2> getToDo(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        String todoPermissionList = sysMenuService.getUserPermissionStr(userId, tenantId, orgId, "work:todo:");
        if (CharSequenceUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        MyToDoVo2 myToDoVos = new MyToDoVo2();
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //待处理
        Set<Long> pendingUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.ONE)) {
            pendingUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:pending")));
        }
        String bizPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, Arrays.asList(7L, 71L, 72L, 73L, 74L, 1L));
        MyToDoVo2.MyPendingVo myPendingVo = baseMapper.getMyPendingVos(userId, CollUtil.join(pendingUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, bizPermissionList);
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        //查询普通任务
        pageReqVo.setCategory(1);
        pageReqVo.setStates(Collections.singletonList(5));
        BaseResult<Page<CoTaskManagePageRespVo>> coTaskManagePageRespVo = coTaskManageService.page(pageReqVo);
        myPendingVo.setTask((int) coTaskManagePageRespVo.getData().getTotal());
        CoPlanManagePageReqVo coPlanManagePageReqVo = new CoPlanManagePageReqVo();
        //查询公司计划
        coPlanManagePageReqVo.setPlanLevels(Lists.newArrayList(1, 2, 3));
        coPlanManagePageReqVo.setStates(Collections.singletonList(1));
        BaseResult<Page<CoPlanManagePageRespVo>> coPlanManagePageRespVo = coPlanManageService.page(coPlanManagePageReqVo);
        myPendingVo.setPlan((int) coPlanManagePageRespVo.getData().getTotal());
        CoConferenceReqVo reqVo = new CoConferenceReqVo();
        //查询预约未开始会议
        reqVo.setTab(type);
        reqVo.setCategory(4);
        Page<CoConferencePageVo> coConferencePageRespVo = conferenceMgtService.pageList(reqVo);
        myPendingVo.setMeeting((int) coConferencePageRespVo.getTotal());
        myToDoVos.setPendingVo(myPendingVo);
        //销售
        Set<Long> saleUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.ONE)) {
            saleUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:sale")));
            // 查询当前用户及团队下属
            Set<Long> authScopeUserIds = sysRoleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
            saleUserIds.addAll(authScopeUserIds);
        }
        // 客户
        String crmPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, Collections.singletonList(5L));
        MyToDoVo2.MySaleVo saleVo = baseMapper.getMySaleVos(userId, CollUtil.join(saleUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, bizPermissionList, crmPermissionList, type);
        myToDoVos.setSaleVo(saleVo);
        //供应链
        Set<Long> supplyUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            supplyUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:supply_chain")));
        }
        MyToDoVo2.MySupplyVo supplyVo = baseMapper.getMySupplyVos(userId, CollUtil.join(supplyUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, bizPermissionList);
        myToDoVos.setSupplyVo(supplyVo);
        //物流&仓储
        String wmsPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, CollUtil.newArrayList(8L, 9L));
        Set<Long> logisticsUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            logisticsUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:logistics")));
        }
        MyToDoVo2.MyLogisticsVo logisticsVo = baseMapper.getMyLogisticsVos(userId, CollUtil.join(logisticsUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, wmsPermissionList);
        myToDoVos.setLogisticsVo(logisticsVo);
        //仓储
        Set<Long> storageUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            storageUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:wms")));
        }
        MyToDoVo2.MyStorageVo storageVo = baseMapper.getMyStorageVos(userId, CollUtil.join(storageUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, wmsPermissionList);
        myToDoVos.setStorageVo(storageVo);
        // 财务
        String fmsPermissionList = sysMenuService.getUserPermissionStrByParentId(userId, tenantId, orgId, Collections.singletonList(10L));
        Set<Long> financeUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            financeUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get("work:todo:fms")));
        }
        MyToDoVo2.MyFinanceVo financeVo = baseMapper.getMyFinanceVos(userId, CollUtil.join(financeUserIds, StrPool.COMMA),
                orgId, tenantId, todoPermissionList, fmsPermissionList);
        myToDoVos.setFinanceVo(financeVo);
        return BaseResult.ofSuccess(myToDoVos);
    }

    /**
     * 获取帮助弹窗数据
     *
     * @return 弹窗数据
     */
    public BaseResult<HelpPopupVo> helpPopup() {
        return BaseResult.ofSuccess(tenantExpansionService.checkLoginCount(SecurityUtil.getUser(), false));
    }

    /**
     * 获取待办数据-仓储中心
     *
     * @param type 0:个人数据 1：全部数据
     * @return 待办数据-仓储中心
     */
    public BaseResult<MyToDoVo2.MyStorageVo> getToDoStorage(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        MyToDoVo2.MyStorageVo myStorageVo = new MyToDoVo2.MyStorageVo();
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //仓储
        List<String> wmsPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.STORAGE);
        // 用户数据权限
        Set<Long> storageUserIds = CollUtil.newHashSet(userId);
        storageUserIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            storageUserIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user,
                    menuIdMap.get(ToDoMenuConstants.TO_DO_WMS_PERMISSION)));
        }
        // 待入库
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_ENTRY_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.ENTRY_PERMISSION)) {
            myStorageVo.setWaitEntryNum(baseMapper.getWaitEntryNum(userId, storageUserIds, orgId));
        }
        // 待出库
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_OUTBOUND_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.OUTBOUND_PERMISSION)) {
            myStorageVo.setWaitOutboundNum(baseMapper.getWaitOutboundNum(userId, storageUserIds, orgId));
        }
        // 待拣配
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_PACKING_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.PACKING_PERMISSION)) {
            myStorageVo.setPackingNum(baseMapper.getPackingNum(userId, storageUserIds, orgId));
        }
        return BaseResult.ofSuccess(myStorageVo);
    }

    /**
     * 获取待办数据-供应链
     *
     * @param type 0:个人数据 1：全部数据
     * @return 待办数据-仓储中心
     */
    public BaseResult<MyToDoVo2.MySupplyVo> getToDoSupply(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        MyToDoVo2.MySupplyVo mySupplyVo = new MyToDoVo2.MySupplyVo();
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //仓储
        List<String> wmsPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.SUPPLY);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user,
                    menuIdMap.get(ToDoMenuConstants.TO_DO_SUPPLY_CHAIN_PERMISSION)));
        }
        // 待供货
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_SUPPLY_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.SUPPLY_PERMISSION)) {
            try {
                mySupplyVo.setSupplyNum(baseMapper.getSupplyNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待供货订单失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        // 待采购
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_PURCHASE_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.PURCHASE_PERMISSION)) {
            try {
                mySupplyVo.setPurchaseNum(baseMapper.getPurchaseNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待采购订单失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        // 待生产
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_PRODUCTION_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.PRODUCTION_PERMISSION)) {
            try {
                mySupplyVo.setProductionNum(baseMapper.getProductionNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待生产订单失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        // 待报价订单
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_PURCHASE_INQUIRY_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.PURCHASE_INQUIRY_PERMISSION)) {
            if (Objects.equals(type, NumberConstants.INTEGER_ONE) && user.isOrgGeneralManager()) {
                userIds.add(CommonConstants.ZERO_LONG);
            }
            try {
                mySupplyVo.setPurInquiryNum(baseMapper.getPurInquiryNum(type, userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待报价订单失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        return BaseResult.ofSuccess(mySupplyVo);
    }

    public BaseResult<MyToDoVo2.MyQualityVo> getToDoQuality(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //质检
        List<String> bizPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.QUALITY);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get(ToDoMenuConstants.TO_DO_WMS_PERMISSION)));
        }

        MyToDoVo2.MyQualityVo qualityVo = new MyToDoVo2.MyQualityVo();
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_WMS_IN_INSPECTION_PAGE)
                && CollUtil.contains(bizPermissionList, ToDoMenuConstants.WMS_IN_INSPECTION_PAGE)) {
            try {
                qualityVo.setInQualityNum(baseMapper.getInQualityNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待入库质检失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_WMS_OUT_INSPECTION_PAGE)
                && CollUtil.contains(bizPermissionList, ToDoMenuConstants.WMS_OUT_INSPECTION_PAGE)) {
            try {
                qualityVo.setOutQualityNum(baseMapper.getOutQualityNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待出库质检失败 userId = {} , orgId = {}", userId, orgId, e);
            }
        }
        return BaseResult.ofSuccess(qualityVo);
    }

    public BaseResult<MyToDoVo2.MyLogisticsVo> getToDoLogistics(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        MyToDoVo2.MyLogisticsVo myLogisticsVo = new MyToDoVo2.MyLogisticsVo();
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        //物流
        List<String> wmsPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.LOGISTICS);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user,
                    menuIdMap.get(ToDoMenuConstants.TO_DO_LOGISTICS_PERMISSION)));
        }
        // 待出运
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_INVOICE_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.INVOICE_PERMISSION)) {
            try {
                myLogisticsVo.setInvoiceNum(baseMapper.getInvoiceNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取物流-待出运数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        // 待结算
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_SETTLEMENT_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.SETTLEMENT_PERMISSION)) {
            try {
                myLogisticsVo.setSettlementNum(baseMapper.getSettlementNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取物流-待结算数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        // 待制单
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_DECLARATION_PERMISSION)
                && CollUtil.contains(wmsPermissionList, ToDoMenuConstants.DECLARATION_PERMISSION)) {
            try {
                myLogisticsVo.setPrepare(baseMapper.getPrepareNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取物流-待制单数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }

        return BaseResult.ofSuccess(myLogisticsVo);
    }

    public BaseResult<MyToDoVo2.MyPendingVo> getToDoCollaborativeOffice(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        // 协同办公
        List<String> coPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.COLLABORATIVE_OFFICE);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get(ToDoMenuConstants.TO_DO_COLLABORATIVE_OFFICE_PERMISSION)));
        }
        MyToDoVo2.MyPendingVo myPendingVo = new MyToDoVo2.MyPendingVo();
        // 待处理任务
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_TASK_PERMISSION)
                && CollUtil.contains(coPermissionList, ToDoMenuConstants.TASK_ALL_PERMISSION)) {
            try {
                myPendingVo.setTask(baseMapper.getTaskNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取协同办公-待处理任务数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        // 待参加会议
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_MEETING_PERMISSION)
                && CollUtil.contains(coPermissionList, ToDoMenuConstants.CONFERENCE_ALL_PERMISSION)) {
            try {
                myPendingVo.setMeeting(baseMapper.getConferenceNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取协同办公-待参加会议数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        // 待处理计划
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_PLAN_PERMISSION)
                && CollUtil.contains(coPermissionList, ToDoMenuConstants.PLAN_ALL_PERMISSION)) {
            try {
                myPendingVo.setPlan(baseMapper.getPlanNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取协同办公-待处理计划数失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        return BaseResult.ofSuccess(myPendingVo);
    }

    /**
     * 待处理待办
     * <p>
     * -- 待处理邮件
     * -- 待跟进询价
     * -- 待处理售后
     * -- 待审批单据
     *
     * @param type 待办类型
     * @return 待处理数据
     */
    public BaseResult<MyToDoVo2.MyPendingVo> getTodoPendingProcess(Integer type) {
        MyToDoVo2.MyPendingVo pendingVo = new MyToDoVo2.MyPendingVo();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 获取权限内的用户信息
        List<Long> userIds = getUserIds(user, type, ToDoMenuConstants.TODO_PENDING);
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess(pendingVo);
        }
        // 待处理邮件
        if (existsPermission(ToDoMenuConstants.TODO_MAIL_PERMISSION, ToDoMenuConstants.MAIL_PERMISSION, user)) {
            MailNumDto mailNumDto = new MailNumDto();
            mailNumDto.setUserId(user.getUserId());
            mailNumDto.setOrgId(user.getOrgId());
            try {
                BaseResult<Integer> baseResult = remoteMailAccountInfoService.getMailNum(mailNumDto);
                if (baseResult != null && baseResult.isSuccess()) {
                    Integer mailCount = baseResult.getData();
                    pendingVo.setMail(mailCount);
                }
            } catch (Exception e) {
                log.error("获取待处理邮件失败，userId：{}，orgId：{}，异常信息：{}", user.getUserId(), user.getOrgId(), e.getMessage());
            }
        } else {
            log.warn("用户{}未授权待处理邮件权限", user.getUserId());
        }
        // 待跟进询价
        return getMyPendingVoBaseResult(user, pendingVo, userIds, type);
    }

    /**
     * 待处理待办
     * <p>
     * -- 待处理邮件
     * -- 待跟进询价
     * -- 待处理售后
     * -- 待审批单据
     *
     * @param type 待办类型
     * @return 待处理数据
     */
    public BaseResult<MyToDoVo2.MyPendingVo> getAppTodoPendingProcess(Integer type) {
        MyToDoVo2.MyPendingVo pendingVo = new MyToDoVo2.MyPendingVo();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 获取权限内的用户信息
        List<Long> userIds = getUserIds(user, type, ToDoMenuConstants.TODO_PENDING);
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess(pendingVo);
        }
        // 待处理邮件
        if (existsPermission(ToDoMenuConstants.TODO_MAIL_PERMISSION, ToDoMenuConstants.MAIL_PERMISSION, user)) {
            MailNumDto mailNumDto = new MailNumDto();
            mailNumDto.setUserId(user.getUserId());
            mailNumDto.setOrgId(user.getOrgId());
            try {
                BaseResult<Integer> result = remoteMailAccountInfoService.getMailNum(mailNumDto);
                if (result != null && result.isSuccess()) {
                    Integer mailCount = result.getData();
                    pendingVo.setMail(mailCount);
                }
            } catch (Exception e) {
                log.error("获取待处理邮件失败，userId：{}，orgId：{}，异常信息：{}", user.getUserId(), user.getOrgId(), e.getMessage());
            }
        }
        return getMyPendingVoBaseResult(user, pendingVo, userIds, type);
    }

    /**
     * 公共方法抽取
     *
     * @param user      当前用户
     * @param pendingVo 待处理数据
     * @param userIds   用户id
     * @return 待处理数据
     */
    private BaseResult<MyToDoVo2.MyPendingVo> getMyPendingVoBaseResult(SecurityUserInfo user,
                                                                       MyToDoVo2.MyPendingVo pendingVo,
                                                                       List<Long> userIds,
                                                                       Integer type) {
        // 待处理询价
        if (existsPermission(ToDoMenuConstants.TODO_QUALITY_INQUIRY_PERMISSION, ToDoMenuConstants.QUALITY_INQUIRY_PERMISSION, user)) {
            if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
                PermissionParamVo permissionParamVo = new PermissionParamVo();
                permissionParamVo.setUserId(user.getUserId());
                pendingVo.setFollowInquiry(baseMapper.getAllFollowInquiryNum(user.getOrgId(), permissionParamVo));
            } else {
                pendingVo.setFollowInquiry(baseMapper.getFollowInquiryNum(user.getUserId(), user.getOrgId()));
            }
        }
        // 待处理售后
        if (existsPermission(ToDoMenuConstants.TODO_AFTER_SALES_LIST, ToDoMenuConstants.AFTER_SALES_LIST, user)) {
            pendingVo.setAfterSale(baseMapper.getAfterSalesNum(userIds, user.getOrgId()));
        }
        // 待审批单据
        if (existsPermission(ToDoMenuConstants.TODO_APPROVAL, ToDoMenuConstants.TODO_APPROVAL, user)) {
            pendingVo.setApproval(baseMapper.getApprovalNum(user.getUserId()));
        }
        return BaseResult.ofSuccess(pendingVo);
    }

    /**
     * 待处理-人力资源
     *
     * @param type 0 我的 1 全部
     * @return 返回数据
     */
    public BaseResult<MyToDoVo2.HrTodoVo> getTodoHr(Integer type) {
        MyToDoVo2.HrTodoVo hrVo = new MyToDoVo2.HrTodoVo();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 获取权限内的用户信息
        List<Long> userIds = getUserIds(user, type, ToDoMenuConstants.TODO_PENDING);
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess(hrVo);
        }
        // 待评分绩效
        if (existsPermission(ToDoMenuConstants.TODO_EVALUATION, ToDoMenuConstants.EVALUATION, user)) {
            if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
                hrVo.setEvaluationNum(baseMapper.getEvaluationTeamNum(user.getOrgId(), userIds));
            } else {
                hrVo.setEvaluationNum(baseMapper.getEvaluationNum(user.getOrgId(), userIds));
            }
        }

        // 待复审绩效
        if (existsPermission(ToDoMenuConstants.TODO_REVIEW, ToDoMenuConstants.REVIEW, user)) {
            if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
                hrVo.setReviewNum(baseMapper.getPendingReviewTeamNum(user.getOrgId(), userIds));
            } else {
                hrVo.setReviewNum(baseMapper.getPendingReviewNum(user.getOrgId(), userIds));
            }
        }

        // 待面试招聘
        if (existsPermission(ToDoMenuConstants.TODO_INTERVIEW, ToDoMenuConstants.INTERVIEW, user)) {
            if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
                hrVo.setInterviewNum(baseMapper.getInterviewTeamNum(user.getOrgId(), userIds));
            } else {
                hrVo.setInterviewNum(baseMapper.getInterviewNum(user.getOrgId(), userIds));
            }
        }
        return BaseResult.ofSuccess(hrVo);
    }

    /**
     * 待处理待办
     *
     * @param type       待办类型 1 团队 0 个人数据
     * @param user       当前操作用户
     * @param permission 菜单权限
     * @return 待处理待办
     */
    private List<Long> getUserIds(SecurityUserInfo user, Integer type, String permission) {
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return Lists.newArrayList();
        }
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get(permission)));
        }
        return userIds.stream().toList();
    }

    /**
     * 是否包含权限
     *
     * @param todoPermission 工作台权限
     * @param permission     菜单权限
     * @param user           当前用户
     * @return true 包含 false 不包含
     */
    private boolean existsPermission(String todoPermission, String permission, SecurityUserInfo user) {
        List<String> dbPermissionList = user.getMenuList().stream().map(CurrUserMenuRespVo::getPermission).toList();
        List<String> permissionList = Arrays.asList(todoPermission, permission);
        return CollUtil.containsAll(dbPermissionList, permissionList);
    }

    public BaseResult<MyToDoVo2.MyFinanceVo> getToDoFinance(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        // 财务
        List<String> fmsPermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.FINANCE);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get(ToDoMenuConstants.TO_DO_FINANCE_PERMISSION)));
        }
        MyToDoVo2.MyFinanceVo myFinanceVo = new MyToDoVo2.MyFinanceVo();
        // 发票类待办（待开票/待收票）用户范围：我的=制单人为当前用户；团队=数据权限范围内；
        // 两类均包含制单人为空的数据（历史迁移/采购订单自动生成的进项发票制单人无值）
        Set<Long> invoiceUserIds = CollUtil.newHashSet(userId);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            Set<Long> scopeUserIds = sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(
                    user, menuIdMap.get(ToDoMenuConstants.TO_DO_FINANCE_PERMISSION));
            invoiceUserIds = CollUtil.isEmpty(scopeUserIds) ? CollUtil.newHashSet(userId) : scopeUserIds;
        }
        // 待收款
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_RECEIVED_PERMISSION)
                && CollUtil.contains(fmsPermissionList, ToDoMenuConstants.RECEIVED_ALL_PERMISSION)) {
            myFinanceVo.setCollectionNum(baseMapper.getCollectionNum(userId, userIds, orgId));
        }
        // 待开票
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_OUTPUT_INVOICE_PERMISSION)
                && CollUtil.contains(fmsPermissionList, ToDoMenuConstants.OUTPUT_INVOICE_ALL_PERMISSION)) {
            myFinanceVo.setOutputInvoiceNum(baseMapper.getOutputInvoiceNum(userId, invoiceUserIds, orgId));
        }
        // 待付款
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_PAYMENT_PERMISSION)
                && CollUtil.contains(fmsPermissionList, ToDoMenuConstants.PAYMENT_ALL_PERMISSION)) {
            myFinanceVo.setPaymentNum(baseMapper.getPaymentNum(userId, userIds, orgId));
        }
        // 待收票
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TO_DO_INVOICING_INCOME_PERMISSION)
                && CollUtil.contains(fmsPermissionList, ToDoMenuConstants.INVOICING_INCOME_ALL_PERMISSION)) {
            myFinanceVo.setInputInvoiceNum(baseMapper.getInputInvoiceNum(userId, invoiceUserIds, orgId));
        }
        return BaseResult.ofSuccess(myFinanceVo);
    }

    public BaseResult<MyToDoVo2.MySaleVo> getToSale(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<String> todoPermissionList = sysMenuService.getUserPermissionList(userId, tenantId, orgId, ToDoMenuConstants.TO_DO_PERMISSION_PREFIX);
        if (CollUtil.isEmpty(todoPermissionList)) {
            return BaseResult.ofSuccess();
        }
        List<SysMenu> toDoMenuList = sysMenuService.selectToDoList();
        Map<String, Long> menuIdMap = toDoMenuList.stream().collect(Collectors.toMap(SysMenu::getPermission, SysMenu::getMenuId));
        // 销售权限
        List<String> salePermissionList = sysMenuService.getUserPermissionListByParentId(userId, tenantId, orgId, ToDoMenuConstants.SALE);
        // 用户数据权限
        Set<Long> userIds = CollUtil.newHashSet(userId);
        userIds.add(CommonConstants.SYSTEM_BY);
        if (Objects.equals(type, NumberConstants.INTEGER_ONE)) {
            userIds.addAll(sysRoleDataPermissionService.getCurrentUserAuthScopeByMenu(user, menuIdMap.get(ToDoMenuConstants.TODO_SALE)));
        }
        MyToDoVo2.MySaleVo mySaleVo = new MyToDoVo2.MySaleVo();
        // 待跟进客户
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_CRM_FOLLOW_PERMISSION)
                && CollUtil.contains(salePermissionList, ToDoMenuConstants.CRM_FOLLOW_PAGE)) {
            mySaleVo.setFollowCustomer(baseMapper.getFollowCustomerNum(userId, userIds, orgId));
        }
        // 待询价客户
//        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_SALE_INQUIRY_PERMISSION)
//                && CollUtil.contains(salePermissionList, ToDoMenuConstants.BIZ_INQUIRY_PAGE)) {
//            mySaleVo.setInquiryCustomer(baseMapper.getInquiryCustomerNum(userId, userIds, orgId));
//        }
        // 待询价订单
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_SALE_INQUIRY_PERMISSION)
                && CollUtil.contains(salePermissionList, ToDoMenuConstants.INQ_SALE_INQUIRY_PAGE)) {
            try {
                mySaleVo.setInqSaleInquiryNum(baseMapper.getInqSaleInquiryNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待询价订单失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        // 待跟进报价 指销售报价单
        if (CollUtil.contains(todoPermissionList, ToDoMenuConstants.TODO_SALE_QUOTATION_PERMISSION)
                && CollUtil.contains(salePermissionList, ToDoMenuConstants.BIZ_QUOTATION_PAGE)) {
            try {
                mySaleVo.setQuoteCustomer(baseMapper.getQuoteCustomerNum(userId, userIds, orgId));
            } catch (Exception e) {
                log.error("获取待跟进报价失败 userId = {} , orgId = {} ", userId, orgId, e);
            }
        }
        return BaseResult.ofSuccess(mySaleVo);
    }
}
