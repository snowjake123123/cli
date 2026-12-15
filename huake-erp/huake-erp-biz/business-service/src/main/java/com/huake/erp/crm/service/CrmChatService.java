package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.service.ArchiveChatRelationCommonService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.util.ChatArchiveUtil;
import com.huake.erp.crm.dao.CrmChatMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmChatEsService;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmChatPageRespVo;
import com.huake.erp.crm.vo.resp.CrmChatPermissionRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * chat服务查询客户档案信息服务类
 *
 * @author heyangyang
 * @since 2025-12-02
 */

@Service
public class CrmChatService extends ServiceImpl<CrmChatMapper, CrmCustomerBase> {
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private ArchiveChatRelationCommonService archiveChatRelationCommonService;
    @Resource
    private CrmOpenPoolService openPoolService;
    @Resource
    private CrmChatEsService crmChatEsService;
    @Resource
    private CrmConflictService crmConflictService;
    @Resource
    private CrmCustomerDetailAuthorityService crmCustomerDetailAuthorityService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;

    /**
     * 分页查询数据
     * 存在搜索条件 按照冲突查询去搜索
     * 没有搜索条件 按照私海 + 公海客户的范围去查询(不包含静默客户以及黑名单)
     *
     * @param reqVo 请求参数
     * @return 返回查询到的结果
     */
    public BaseResult<Page<CrmChatPageRespVo>> page(CrmChatPageReqVo reqVo) {
        // 查询联系人档案信息
        SecurityUserInfo user = SecurityUtil.getUser();
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByBillIdList(
                Collections.singletonList(reqVo.getChatContactId()), BizSourceBillTypeEnum.CUSTOMER.getValue(), user.getOrgId());

        Page<CrmChatPageRespVo> result = getPage(reqVo, archiveChatRelationList, user);

        // 处理WhatsApp标记信息
        handlerRelationStatusMarkRecord(result.getRecords(), archiveChatRelationList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 是否可以查看客户详情
     *
     * @param customerId 客户id
     * @return 是否可以查看客户详情
     */
    public BaseResult<CrmChatPermissionRespVo> getPermissionByCustomerId(Long customerId) {
        CrmCustomerBase customerBase = getById(customerId);
        if (Objects.isNull(customerBase) || customerBase.getRecycleType() != 0) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_ID_IS_NOT_EXIST);
        }

        Locale locale = UserLocaleContextHolder.getLocale();
        // 如果是静默客户以及黑名单客户则返回无权限查看
        CrmChatPermissionRespVo permissionRespVo = new CrmChatPermissionRespVo();
        if (CustomerStatusEnum.CUSTOMER_POOL.getValue().equals(customerBase.getCustomerStatus())) {
            permissionRespVo.setPermissionType(2);
            permissionRespVo.setPermissionMsg(i18nConverter.convertConstant(CustomerErrorCode.E26714.getCode(), locale));
            return BaseResult.ofSuccess(permissionRespVo);
        } else if (CustomerStatusEnum.BLACK_LIST.getValue().equals(customerBase.getCustomerStatus())) {
            permissionRespVo.setPermissionType(2);
            permissionRespVo.setPermissionMsg(i18nConverter.convertConstant(CustomerErrorCode.E26715.getCode(), locale));
            return BaseResult.ofSuccess(permissionRespVo);
        }

        ErrorCodeModel authorityErrorCodeModel = crmCustomerDetailAuthorityService.checkAuthority(customerBase);
        // 无权限查看
        if (Objects.nonNull(authorityErrorCodeModel)) {
            // 私海客户
            if (CustomerStatusEnum.NORMAL.getValue().equals(customerBase.getCustomerStatus())) {
                List<CrmChargeUserVo> crmChargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singleton(customerBase.getCustomerId()));
                String realName = crmChargeUserList.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(StrPool.COMMA));
                permissionRespVo.setPermissionType(2);
                permissionRespVo.setPermissionMsg(messageSource.getMessage(String.valueOf(CustomerErrorCode.E26717.getCode()), new Object[]{realName}, locale));
                return BaseResult.ofSuccess(permissionRespVo);
            } else if (CustomerStatusEnum.PUBLIC.getValue().equals(customerBase.getCustomerStatus())) {
                permissionRespVo.setPermissionType(2);
                permissionRespVo.setPermissionMsg(i18nConverter.convertConstant(CustomerErrorCode.E26718.getCode(), locale));
                return BaseResult.ofSuccess(permissionRespVo);
            }
        }
        // 有权限 私海可看公海不能看
        if (CustomerStatusEnum.PUBLIC.getValue().equals(customerBase.getCustomerStatus())) {
            permissionRespVo.setPermissionType(1);
            permissionRespVo.setPermissionMsg(i18nConverter.convertConstant(CustomerErrorCode.E26716.getCode(), locale));
        }
        return BaseResult.ofSuccess(permissionRespVo);
    }

    /**
     * 获取分页数据
     *
     * @param reqVo                   请求参数
     * @param archiveChatRelationList WhatsApp和档案的关联关系
     * @param user                    当前登录用户
     * @return 分页数据
     */
    private Page<CrmChatPageRespVo> getPage(CrmChatPageReqVo reqVo, List<ArchiveChatRelation> archiveChatRelationList, SecurityUserInfo user) {
        Page<CrmChatPageRespVo> result = new Page<>();
        // 如果搜索条件不为空 则查询冲突查询信息
        if (StringUtils.isNotBlank(reqVo.getKeyword())) {
            CrmCustomerConflictReqVo conflictReqVo = getConflictReqVo(reqVo);
            conflictReqVo.setCustomerIdListSort(ChatArchiveUtil.sortByPrimaryWhatsapp(archiveChatRelationList));
            BaseResult<Page<CrmCustomerConflictPageVo>> conflictPageResult = crmConflictService.conflictPage(conflictReqVo);
            if (conflictPageResult.isSuccess()) {
                Page<CrmCustomerConflictPageVo> conflictPage = conflictPageResult.getData();
                // 正确地将CrmCustomerConflictPageVo转换为CrmChatPageRespVo
                List<CrmChatPageRespVo> convertedRecords = conflictPage.getRecords().stream()
                        .map(record -> {
                            CrmChatPageRespVo chatPageRespVo = new CrmChatPageRespVo();
                            BeanUtils.copyProperties(record, chatPageRespVo);
                            return chatPageRespVo;
                        })
                        .collect(Collectors.toList());
                // 复制分页信息
                result.setRecords(convertedRecords);
                result.setCurrent(conflictPage.getCurrent());
                result.setSize(conflictPage.getSize());
                result.setTotal(conflictPage.getTotal());
            }
        } else {
            setParams(reqVo, archiveChatRelationList, user);
            // 如何true,则使用es查询
            if (dictTypeService.selectEsEnabledDictData()) {
                result = crmChatEsService.page(reqVo);
            } else {
                Page<CrmChatPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
                result = baseMapper.page(page, reqVo);
                // 设置分管人信息
                setCrmChargeUser(result.getRecords());
            }
            // 设置国家信息
            handlerCountryInfo(result.getRecords());
            // 设置部门信息
            setDeptName(result.getRecords());
        }
        return result;
    }

    /**
     * 获取冲突查询请求参数
     *
     * @param reqVo 请求参数
     * @return 冲突查询请求参数
     */
    public CrmCustomerConflictReqVo getConflictReqVo(CrmChatPageReqVo reqVo) {
        CrmCustomerConflictReqVo conflictReqVo = new CrmCustomerConflictReqVo();
        BeanUtil.copyProperties(reqVo, conflictReqVo);
        conflictReqVo.setSearchListKey(reqVo.getKeyword());
        return conflictReqVo;
    }

    /**
     * 设置参数信息
     *
     * @param reqVo                   请求参数
     * @param archiveChatRelationList 联系人和档案的关联关系
     * @param user                    当前用户
     */
    public void setParams(CrmChatPageReqVo reqVo, List<ArchiveChatRelation> archiveChatRelationList, SecurityUserInfo user) {
        // 设置组织id信息
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
        // 设置客户的排序
        reqVo.setCustomerIdSort(ChatArchiveUtil.sortByPrimaryWhatsapp(archiveChatRelationList));
        //根据权限过滤可见部门列表（包含子部门）
        reqVo.setOpenPoolAuthDeptIds(openPoolService.getAllDeptIds());
        if (CollUtil.isEmpty(reqVo.getDeptIds())) {
            reqVo.setDeptIds(reqVo.getOpenPoolAuthDeptIds());
        }
    }

    /**
     * 处理WhatsApp标记信息
     *
     * @param records                 返回数据
     * @param archiveChatRelationList 联系人和档案的关联关系
     */
    private void handlerRelationStatusMarkRecord(List<? extends CrmChatPageRespVo> records, List<ArchiveChatRelation> archiveChatRelationList) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 排序
        ChatArchiveUtil.sortArchiveByPrimaryWhatsapp(archiveChatRelationList);
        Map<Long, Boolean> primaryWhatsAppMap = archiveChatRelationList.stream().collect(Collectors.toMap(ArchiveChatRelation::getBillId, ArchiveChatRelation::getPrimaryWhatsapp, (v1, v2) -> v1));
        for (CrmChatPageRespVo r : records) {
            Boolean primaryWhatsApp = primaryWhatsAppMap.get(r.getCustomerId());
            if (Objects.isNull(primaryWhatsApp)) {
                r.setRelationStatus(2);
            } else if (BooleanUtil.isTrue(primaryWhatsApp)) {
                r.setRelationStatus(0);
            } else {
                r.setRelationStatus(1);
            }
        }

    }

    /**
     * 设置国家名称
     *
     * @param records 返回数据
     */
    private void handlerCountryInfo(List<CrmChatPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> customerIds = records.stream()
                .map(CrmChatPageRespVo::getCustomerId).toList();
        Map<Long, CrmCustomerDetail> detailMap = crmCustomerDetailService.getCountryNameByCustomerIds(customerIds);
        for (CrmChatPageRespVo r : records) {
            CrmCustomerDetail crmCustomerDetail = detailMap.get(r.getCustomerId());
            if (Objects.nonNull(crmCustomerDetail)) {
                r.setCountryName(crmCustomerDetail.getLangCountryName(UserLocaleContextHolder.getLocale().getLanguage()));
            }
        }
    }

    /**
     * 设置客户列表所属团队 当前组织的第一个团队名称
     *
     * @param records 客户分页列表数据
     */
    private void setDeptName(List<CrmChatPageRespVo> records) {
        Set<List<CrmChargeUserVo>> users = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.NORMAL.getValue(), o.getCustomerStatus()))
                .map(CrmChatPageRespVo::getChargeUsers)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(users)) {
            // 获取团队所有用户信息
            Set<Long> userIds = new HashSet<>();
            for (List<CrmChargeUserVo> userList : users) {
                if (CollUtil.isEmpty(userList)) {
                    continue;
                }
                userIds.addAll(userList.stream().map(CrmChargeUserVo::getUserId).toList());
            }

            // 获取用户对应的团队信息
            List<SysUserDeptRespVo> userDeptResps =
                    sysDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);
            Map<Long, List<SysDept>> userDeptMap =
                    userDeptResps.stream().collect(
                            Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
            dealData(records, userDeptMap);
        }

        Set<List<Long>> openSeaDeptIds = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), o.getCustomerStatus())
                        && CollUtil.isNotEmpty(o.getDeptIds()))
                .map(CrmChatPageRespVo::getDeptIds)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(openSeaDeptIds)) {
            Set<Long> deptIds = openSeaDeptIds.stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet());
            List<SysDept> deptList = sysDeptService.listByIds(deptIds);
            dealOpenSeaData(records, deptList);

        }
    }

    private static void dealData(List<CrmChatPageRespVo> records, Map<Long, List<SysDept>> userDeptMap) {
        for (CrmChatPageRespVo r : records) {
            r.setTeamName(StringUtils.EMPTY);
            // 非私海以及公海客户 无部门信息
            if (!Arrays.asList(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue())
                    .contains(r.getCustomerStatus())) {
                continue;
            }

            List<SysDept> allDeptList = Lists.newArrayList();
            if (CollUtil.isNotEmpty(r.getChargeUsers())) {
                for (CrmChargeUserVo chargeUser : r.getChargeUsers()) {
                    // 过滤已存在的部门
                    List<Long> allDeptIdList = allDeptList.stream().map(SysDept::getDeptId).toList();
                    List<SysDept> depts = userDeptMap.getOrDefault(chargeUser.getUserId(), Lists.newArrayList());
                    List<SysDept> addDeptList = depts.stream().filter(dept -> !allDeptIdList.contains(dept.getDeptId())).toList();
                    if (CollUtil.isNotEmpty(addDeptList)) {
                        allDeptList.addAll(addDeptList);
                    }
                }
            }
            r.setTeamName(allDeptList.stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA)));
        }
    }

    private void dealOpenSeaData(List<CrmChatPageRespVo> records, List<SysDept> deptList) {
        for (CrmChatPageRespVo r : records) {
            if (!Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), r.getCustomerStatus())
                    || CollUtil.isEmpty(r.getDeptIds())) {
                continue;
            }
            r.setTeamName(CollUtil.join(deptList.stream().filter(dept -> r.getDeptIds().contains(dept.getDeptId())).map(SysDept::getDeptName).toList(), ","));
        }
    }


    /**
     * 设置分管人信息
     *
     * @param records 返回的分页数据
     */
    private void setCrmChargeUser(List<CrmChatPageRespVo> records) {
        // 私海+公海 分管人获取
        List<Long> ids = records.stream()
                .filter(r -> Arrays.asList(CustomerStatusEnum.NORMAL.getValue(),
                        CustomerStatusEnum.PUBLIC.getValue()).contains(r.getCustomerStatus()))
                .map(CrmChatPageRespVo::getCustomerId)
                .toList();

        if (CollUtil.isEmpty(ids)) {
            return;
        }

        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap =
                crmChargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(ids)
                        .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        if (CollUtil.isNotEmpty(ids)) {
            records.forEach(o -> {
                        List<CrmChargeUserVo> list = crmChargeUserCustomIdMap.getOrDefault(o.getCustomerId(), new ArrayList<>())
                                .stream().filter(custom -> Objects.equals(custom.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                                .toList();
                        o.setChargeUsers(list);
                    }
            );
        }
    }


}
