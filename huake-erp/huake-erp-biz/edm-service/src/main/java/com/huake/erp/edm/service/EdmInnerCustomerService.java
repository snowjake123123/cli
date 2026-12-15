package com.huake.erp.edm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.service.es.CrmInnerCustomerEsService;
import com.huake.erp.crm.vo.req.EdmInnerAdvancedConditionVo;
import com.huake.erp.crm.vo.req.EdmInnerCustomerAdvancePageVo;
import com.huake.erp.crm.vo.resp.CrmBanCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.edm.dao.EdmCustomerGroupMapper;
import com.huake.erp.edm.dao.EdmInnerCustomerMapper;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import com.huake.erp.model.edm.entity.EdmInnerCustomer;
import com.huake.erp.model.edm.vo.EdmInnerCustomerGroupVo;
import com.huake.erp.model.edm.vo.EdmInnerCustomerPageVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.util.DictUtils;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EdmInnerCustomerService extends ServiceImpl<EdmInnerCustomerMapper, EdmInnerCustomer> {
    @Resource
    private EdmInnerCustomerMapper edmInnerCustomerMapper;
    @Resource
    private EdmCustomerGroupService edmCustomerGroupService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private EdmCustomerGroupMapper edmCustomerGroupMapper;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmInnerCustomerEsService crmInnerCustomerEsService;
    @Resource
    private SysDictTypeService dictTypeService;

    private static final String DEFAULT_CUSTOMER_GROUP_NAME = "Internal";

    /**
     * 通过群组id集合查询内部客户
     *
     * @param groupIds 群组id集合
     * @return {@link List }<{@link EdmInnerCustomer }>
     */
    public List<EdmInnerCustomer> getEdmInnerCustomersByGroupIds(List<Long> groupIds) {
        return edmInnerCustomerMapper.getEdmInnerCustomersByGroupIds(groupIds);
    }

    /**
     * 通过群组id集合查询内部客户
     *
     * @return {@link List }<{@link EdmInnerCustomer }>
     */
    public List<EdmInnerCustomer> getCustomerByCustomerIds(List<Long> customerIds, Long orgId) {
        return edmInnerCustomerMapper.getCustomerByCustomerIds(customerIds, orgId);
    }

    /**
     * 通过群组id集合查询内部客户(有价值的：不在静默客户，黑名单，回收站)
     *
     * @param groupIds 群组id集合
     * @return {@link List }<{@link EdmInnerCustomer }>
     */
    public List<EdmInnerCustomer> getAvailableCustomersByGroupIds(List<Long> groupIds, Long orgId) {
        return edmInnerCustomerMapper.getAvailableCustomersByGroupIds(groupIds, orgId);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmInnerCustomer> insert(EdmInnerCustomer edmOuterCustomer) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        edmOuterCustomer.setOrgId(orgId);
        edmInnerCustomerMapper.insert(edmOuterCustomer);
        return BaseResult.ofSuccess(edmOuterCustomer);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmInnerCustomer> updateEdmInnerCustomerById(EdmInnerCustomer edmOuterCustomerVo) {
        EdmInnerCustomer edmOuterCustomer = getById(edmOuterCustomerVo.getId());
        if (Objects.isNull(edmOuterCustomer)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        baseMapper.updateEdmInnerCustomerById(edmOuterCustomerVo);
        return BaseResult.ofSuccess(edmOuterCustomerVo);
    }

    public BaseResult<EdmInnerCustomer> getEdmInnerCustomerById(Long id) {
        EdmInnerCustomer edmOuterCustomer = baseMapper.selectById(id);
        // 客户属于其它组织时按无数据处理
        if (Objects.isNull(edmOuterCustomer) || !Objects.equals(edmOuterCustomer.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmOuterCustomer);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaQueryWrapper<EdmInnerCustomer> lambdaUpdateWrapper = new LambdaQueryWrapper<EdmInnerCustomer>()
                .in(EdmInnerCustomer::getId, ids)
                .select(EdmInnerCustomer::getGroupId, EdmInnerCustomer::getEmail, EdmInnerCustomer::getCreateBy);
        List<EdmInnerCustomer> innerCustomers = list(lambdaUpdateWrapper);
        if (CollUtil.isEmpty(innerCustomers)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        if (innerCustomers.stream().anyMatch(customer -> !userId.equals(customer.getCreateBy()))) {
            throw new ServiceException(EdmErrorCode.E69819);
        }
        // 删除
        LambdaUpdateWrapper<EdmInnerCustomer> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmInnerCustomer::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(EdmInnerCustomer::getId, ids);
        int delete = baseMapper.update(lqw);
        // 被删除客户所在的客群
        Map<Long, Long> groupCustomersNum = innerCustomers.stream().filter(edmInnerCustomer -> StrUtil.isNotEmpty(edmInnerCustomer.getEmail()))
                .collect(Collectors.groupingBy(EdmInnerCustomer::getGroupId, Collectors.counting()));
        // 更新内部客群邮箱数量
        for (Map.Entry<Long, Long> groupEntry : groupCustomersNum.entrySet()) {
            EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
            edmCustomerGroup.setId(groupEntry.getKey());
            edmCustomerGroup.setEmailNum(groupEntry.getValue().intValue());
            edmCustomerGroupService.updateEdmGroupEmailNum(edmCustomerGroup);
        }
        return BaseResult.ofSuccess(delete);
    }


    /**
     * 查询内部客户
     *
     * @param reqVo 请求参数
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    public Page<CrmCustomerListVo> innerCustomerPage(EdmInnerCustomerAdvancePageVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        handlePageParams(reqVo, user);
        Page<CrmCustomerListVo> crmCustomerListVoPage;
        if (dictTypeService.selectEsEnabledDictData()) {
            crmCustomerListVoPage = crmInnerCustomerEsService.pageCustomerFromEs(reqVo);
        } else {
            // 否则查询所有客户
            crmCustomerListVoPage = baseMapper.selectPageAllCustomers(page, reqVo);
        }
        handlerPageResult(crmCustomerListVoPage.getRecords());
        return crmCustomerListVoPage;
    }

    public Page<CrmCustomerListVo> updatePage(EdmInnerCustomerAdvancePageVo reqVo) {
        Long groupId = reqVo.getGroupId();
        if (Objects.isNull(groupId)) {
            throw new ServiceException(EdmErrorCode.E69826);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        handlePageParams(reqVo, user);
        Page<CrmCustomerListVo> crmCustomerListVoPage;
        // 否则查询所有客户
        if (dictTypeService.selectEsEnabledDictData()) {
            // 查询内部客群
            handleInnerCustomerIdsSort(reqVo);
            crmCustomerListVoPage = crmInnerCustomerEsService.pageCustomerFromEs(reqVo);
        } else {
            crmCustomerListVoPage = baseMapper.updatePage(page, reqVo);
        }
        handlerPageResult(crmCustomerListVoPage.getRecords());
        // 设置是否被选中
        setChecked(crmCustomerListVoPage.getRecords(), groupId);
        return crmCustomerListVoPage;
    }

    /**
     * 设置该内部客群中的客户id
     *
     * @param reqVo
     */
    private void handleInnerCustomerIdsSort(EdmInnerCustomerAdvancePageVo reqVo) {
        List<EdmInnerCustomer> edmInnerCustomers = getEdmInnerCustomersByGroupIds(Lists.newArrayList(reqVo.getGroupId()));
        if (CollUtil.isNotEmpty(edmInnerCustomers)) {
            List<Long> customerIds = edmInnerCustomers.stream().map(EdmInnerCustomer::getCustomerId).toList();
            reqVo.setInnerCustomerIds(customerIds);
        }
    }

    public Page<EdmInnerCustomer> pageByGroupId(EdmInnerCustomerPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        Page<EdmInnerCustomer> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.pageByGroupId(page, reqVo);
    }

    /**
     * 设置页面返回值数据
     *
     * @param records 页面数据
     */
    public void handlerPageResult(List<CrmCustomerListVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 设置分管人信息
        setCrmChargeUser(records);
        // 设置成交状态名称
        setDealStatusName(records);
        // 设置客户详情（国家、备注、关注产品）
        setDetail(records);
    }

    /**
     * 处理高级查询参数
     *
     * @param reqVo 请求参数
     */
    public void handleAdvancedParam(EdmInnerCustomerAdvancePageVo reqVo) {
        List<EdmInnerAdvancedConditionVo> advancedList = reqVo.getAdvancedList();
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        List<EdmInnerAdvancedConditionVo> advancedDetail = Lists.newArrayList();
        List<EdmInnerAdvancedConditionVo> advancedBase = Lists.newArrayList();
        for (EdmInnerAdvancedConditionVo innerAdvancedConditionVo : advancedList) {
            /** customerCode-客户编码，dealStatus-成交状态，traceStatus-跟进状态，customerSource-客户来源，" +
             "customerLevel-客户等级，customerTypeName-客户类型，businessTypeName-业务类型，chargeUser-分管人，regionName-地理区域，" +
             "countryName-国家，cityName-城市，createName-创建人，focusProduct-关注产品，mainIndustrys-关注行业，contactTime-联系时间"+
             "hasEmail-是否有邮箱，banCustomer-屏蔽客户
             **/
            String key = innerAdvancedConditionVo.getKey();
            // 条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于
            Integer condition = innerAdvancedConditionVo.getCondition();
            List<Object> value = innerAdvancedConditionVo.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            switch (key) {
                case "customerCode", "dealStatus", "traceStatus", "customerSource", "customerLevel",
                        "customerTypeName", "businessTypeName", "createName", "banCustomer" ->
                        advancedBase.add(innerAdvancedConditionVo);
                case "chargeUser" -> reqVo.setAdvancedChargeUser(innerAdvancedConditionVo);
                case "regionName", "countryName", "cityName", "focusProduct" ->
                        advancedDetail.add(innerAdvancedConditionVo);
                case "mainIndustrys" -> reqVo.setAdvancedIndustry(innerAdvancedConditionVo);
                case "contactTime" -> {
                    if (value.size() == 1 && Objects.nonNull(value.get(0)) && 5 == condition) {
                        value.set(0, DateUtil.format(DateUtils.addDays(DateUtil.parseDate(value.get(0).toString()), NumberConstants.INTEGER_ONE), DatePattern.NORM_DATE_FORMAT));
                    } else if (value.size() == 2 && Objects.nonNull(value.get(0)) && Objects.nonNull(value.get(1)) && 2 == condition) {
                        value.set(1, DateUtil.format(DateUtils.addDays(DateUtil.parseDate(value.get(1).toString()), NumberConstants.INTEGER_ONE), DatePattern.NORM_DATE_FORMAT));
                    }
                    innerAdvancedConditionVo.setValue(value);
                    advancedBase.add(innerAdvancedConditionVo);
                }
                case "hasEmail" -> reqVo.setAdvancedContact(innerAdvancedConditionVo);
                default -> log.error("高级搜索字段异常：{}", innerAdvancedConditionVo);
            }
        }
        reqVo.setAdvancedDetail(advancedDetail);
        reqVo.setAdvancedBase(advancedBase);
    }

    public void handleOtherParam(EdmInnerCustomerAdvancePageVo reqVo, SimpleUserInfo user) {
        // 设置分管人
        reqVo.setCurrentUserId(user.getUserId());
        // 私海的分管人
        reqVo.setChargeUserIds(getPrivateChargeUserIds());
        // 公海权限
        reqVo.setDeptIds(getOpenDeptIds());
    }

    /**
     * 检查用户是否是客户分管人
     *
     * @param user 用户信息
     * @return boolean
     */
    public boolean checkCustomerIsChargeUser(SimpleUserInfo user) {
        List<CrmChargeUserVo> crmChargeUserVoList = crmChargeUserService
                .getCrmChargeUserByCustomIds(null, user.getTenantId(), user.getOrgId(), Lists.newArrayList(user.getUserId()));
        return CollUtil.isNotEmpty(crmChargeUserVoList);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult insertInnerCustomerGroup(EdmInnerCustomerGroupVo edmInnerCustomerGroupVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        // 是否全选
        Boolean allChecked = edmInnerCustomerGroupVo.getAllChecked();
        if (allChecked) {
            // 全选通过查询条件查询客户
            handleInsertAllCheckedCustomers(edmInnerCustomerGroupVo, user);
        } else {
            if (CollUtil.isEmpty(edmInnerCustomerGroupVo.getInnerCustomerIds())) {
                throw new ServiceException(EdmErrorCode.E69827);
            }
            List<Long> innerCustomerIds = edmInnerCustomerGroupVo.getInnerCustomerIds();
            List<EdmInnerCustomer> innerCustomers = getCustomerByCustomerIds(innerCustomerIds, orgId);
            if (CollUtil.isEmpty(innerCustomers)) {
                throw new ServiceException(EdmErrorCode.E69827);
            }
            doInsertGroupByCustomers(edmInnerCustomerGroupVo, innerCustomers, user);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult updateInnerCustomerGroup(EdmInnerCustomerGroupVo edmInnerCustomerGroupVo) {
        if (Objects.isNull(edmInnerCustomerGroupVo.getId())) {
            throw new ServiceException(EdmErrorCode.E69826);
        }
        EdmCustomerGroup existEdmCustomerGroup = edmCustomerGroupService.getById(edmInnerCustomerGroupVo.getId());
        if (Objects.isNull(existEdmCustomerGroup)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long userId = user.getUserId();
        Long orgId = user.getOrgId();
        if (!userId.equals(existEdmCustomerGroup.getCreateBy())) {
            // 判断是否有权限修改(后续接入数据权限后可以去掉)
            throw new ServiceException(EdmErrorCode.E69828);
        }
        EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
        BeanUtil.copyProperties(edmInnerCustomerGroupVo, edmCustomerGroup);
        edmCustomerGroup.setType(existEdmCustomerGroup.getType());
        // 是否全选
        Boolean allChecked = edmInnerCustomerGroupVo.getAllChecked();
        if (allChecked) {
            // 删除旧客群
            baseMapper.deleteByGroupIds(Lists.newArrayList(edmInnerCustomerGroupVo.getId()));
            // 处理查询条件
            edmCustomerGroup.setFilter(handleFilter(edmInnerCustomerGroupVo.getAdvancedConditionList()));
            handleUpdateAllCheckedCustomers(edmInnerCustomerGroupVo, existEdmCustomerGroup, user);
        } else {
            // 校验名称重复
            if (edmCustomerGroupService.checkGroupName(edmCustomerGroup)) {
                throw new ServiceException(EdmErrorCode.E69818);
            }
            if (CollUtil.isEmpty(edmInnerCustomerGroupVo.getInnerCustomerIds())) {
                throw new ServiceException(EdmErrorCode.E69827);
            }
            List<Long> innerCustomerIds = edmInnerCustomerGroupVo.getInnerCustomerIds();
            List<EdmInnerCustomer> innerCustomers = getCustomerByCustomerIds(innerCustomerIds, orgId);
            if (CollUtil.isEmpty(innerCustomers)) {
                throw new ServiceException(EdmErrorCode.E69827);
            }
            // 删除旧客群
            baseMapper.deleteByGroupIds(Lists.newArrayList(edmInnerCustomerGroupVo.getId()));
            // 处理查询条件
            edmCustomerGroup.setFilter(handleFilter(edmInnerCustomerGroupVo.getAdvancedConditionList()));
            doUpdateCustomerGroup(edmCustomerGroup, innerCustomers, user);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 批量保存内部客群
     *
     * @param innerCustomers 内部客户
     * @param groupId        客群id
     * @param user           用户
     */
    public void buildAndBatchInsert(List<EdmInnerCustomer> innerCustomers, Long groupId, SimpleUserInfo user, Map<Long, SysContactSimpleVo> customerEmailMap) {
        if (CollUtil.isEmpty(innerCustomers)) {
            return;
        }
        List<Long> customerIds = innerCustomers.stream().map(EdmInnerCustomer::getCustomerId).toList();
        // 查询客户邮箱
        if (CollUtil.isEmpty(customerEmailMap)) {
            customerEmailMap = getCustomerEmail(customerIds);
        }
        List<EdmInnerCustomer> edmInnerCustomerList = new ArrayList<>();
        for (EdmInnerCustomer edmInnerCustomer : innerCustomers) {
            if (customerEmailMap.containsKey(edmInnerCustomer.getCustomerId())) {
                SysContactSimpleVo sysContactSimpleVo = customerEmailMap.get(edmInnerCustomer.getCustomerId());
                edmInnerCustomer.setContactName(sysContactSimpleVo.getContactName());
                edmInnerCustomer.setEmail(StrUtil.isEmpty(sysContactSimpleVo.getCommonMail()) ?
                        sysContactSimpleVo.getAlternativeMail() : sysContactSimpleVo.getCommonMail());
                edmInnerCustomer.setId(IdWorker.getId());
                edmInnerCustomer.setGroupId(groupId);
                edmInnerCustomer.setOrgId(user.getOrgId());
                edmInnerCustomer.setTenantId(user.getTenantId());
                edmInnerCustomer.setCreateBy(user.getUserId());
                edmInnerCustomer.setCreateTime(new Date());
                edmInnerCustomer.setUpdateBy(user.getUserId());
                edmInnerCustomer.setUpdateTime(new Date());
                edmInnerCustomer.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                edmInnerCustomerList.add(edmInnerCustomer);
            }
        }
        if (CollUtil.isNotEmpty(edmInnerCustomerList)) {
            batchInsert(edmInnerCustomerList);
        }
    }

    /**
     * 不分页查询内部客户
     *
     * @param reqVo
     * @return {@link List }<{@link EdmInnerCustomer }>
     */
    public int countByAdvancePage(EdmInnerCustomerAdvancePageVo reqVo) {
        return baseMapper.countByAdvancePage(reqVo);
    }

    /**
     * 不分页查询内部客户
     *
     * @param reqVo
     * @return {@link List }<{@link EdmInnerCustomer }>
     */
    public List<EdmInnerCustomer> listByAdvancePage(EdmInnerCustomerAdvancePageVo reqVo) {
        List<EdmInnerCustomer> edmInnerCustomers = new ArrayList<>();
        Map<Long, CrmCustomerDetail> detailMap = new HashMap<>();
        List<CrmCustomerListVo> customerListVos;
        if (dictTypeService.selectEsEnabledDictData()) {
            Page<CrmCustomerListVo> crmCustomerListVoPage = crmInnerCustomerEsService.pageCustomerFromEs(reqVo);
            customerListVos = crmCustomerListVoPage.getRecords();
        } else {
            customerListVos = baseMapper.listByAdvancePage(reqVo,
                    (reqVo.getPageNum() - NumberConstants.LONG_ONE) * reqVo.getPageSize(), (long) reqVo.getPageSize());
            List<Long> customerIds = customerListVos.stream().map(CrmCustomerListVo::getCustomerId).toList();
            List<CrmCustomerDetail> details = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
            if (CollUtil.isNotEmpty(details)) {
                detailMap.putAll(details.stream()
                        .collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, Function.identity())));
            }
        }
        for (CrmCustomerListVo customerListVo : customerListVos) {
            EdmInnerCustomer edmInnerCustomer = new EdmInnerCustomer();
            edmInnerCustomer.setCustomerId(customerListVo.getCustomerId());
            OriginalCustomerIdUtil.setOriginalCustomerId(edmInnerCustomer, EdmInnerCustomer::getOriginalCustomerId,
                    EdmInnerCustomer::getCustomerId, EdmInnerCustomer::setOriginalCustomerId);
            edmInnerCustomer.setCustomerCode(customerListVo.getCustomerCode());
            edmInnerCustomer.setCustomerName(customerListVo.getCustomerName());
            edmInnerCustomer.setTraceStatusName(customerListVo.getTraceStatusName());
            edmInnerCustomer.setCustomerLevel(customerListVo.getCustomerLevel());
            edmInnerCustomer.setCountryId(customerListVo.getCountryId());
            edmInnerCustomer.setCountryName(customerListVo.getCountryName());
            if (detailMap.containsKey(customerListVo.getCustomerId())) {
                CrmCustomerDetail crmCustomerDetail = detailMap.get(customerListVo.getCustomerId());
                edmInnerCustomer.setCountryId(crmCustomerDetail.getCountryId());
                edmInnerCustomer.setCountryName(crmCustomerDetail.getCountryName());
            }
            edmInnerCustomers.add(edmInnerCustomer);
        }
        return edmInnerCustomers;
    }

    /**
     * 批量新增内部客户
     *
     * @param innerCustomers 内部客户
     * @return int
     */
    public int batchInsert(List<EdmInnerCustomer> innerCustomers) {
        return baseMapper.batchInsert(innerCustomers);
    }

    public Page<CrmBanCustomerListVo> getBanCustomers(EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Page<CrmCustomerListVo> page = new Page<>(edmInnerCustomerAdvancePageVo.getPageNum(), edmInnerCustomerAdvancePageVo.getPageSize());
        // 检查用户是否是客户分管人，如果是，只查询该用户的客户
        if (checkCustomerIsChargeUser(user)) {
            // 处理查询参数
            handleOtherParam(edmInnerCustomerAdvancePageVo, user);
        }
        Page<CrmBanCustomerListVo> crmBanCustomerListVoPage = baseMapper.selectPageCustomerEmail(page, edmInnerCustomerAdvancePageVo);
        List<CrmBanCustomerListVo> records = crmBanCustomerListVoPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> customerIds = records.stream().map(CrmBanCustomerListVo::getCustomerId).toList();
            Map<Long, SysContactSimpleVo> customerEmail = getCustomerEmail(customerIds);
            records.forEach(
                    crmBanCustomerListVo -> {
                        if (customerEmail.containsKey(crmBanCustomerListVo.getCustomerId())) {
                            crmBanCustomerListVo.setEmail(customerEmail.get(crmBanCustomerListVo.getCustomerId()).getCommonMail());
                        }
                    }
            );
        }
        return crmBanCustomerListVoPage;
    }

    /**
     * 通过客群集合删除内部客户信息
     *
     * @param groupIds 客群id集合
     * @return int
     */
    public void deleteByGroupIds(List<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            throw new ServiceException(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<EdmInnerCustomer> lambdaUpdateWrapper = new LambdaUpdateWrapper<EdmInnerCustomer>()
                .set(EdmInnerCustomer::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(EdmInnerCustomer::getGroupId, groupIds);
        update(lambdaUpdateWrapper);
    }

    /**
     * 设置分配人信息
     *
     * @param crmCustomerListVoPage 客户分页列表数据
     */
    public void setCrmChargeUser(List<? extends CrmCustomerListVo> crmCustomerListVoPage) {
        List<Long> ids = crmCustomerListVoPage.stream().map(CrmCustomerListVo::getCustomerId).toList();
        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap = crmChargeUserService
                .getCrmChargeUserByCustomIds(ids)
                .stream()
                .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        crmCustomerListVoPage.forEach(o ->
                o.setChargeUsers(crmChargeUserCustomIdMap.getOrDefault(o.getCustomerId(), new ArrayList<>())));
    }

    /**
     * 设置成交状态名称
     *
     * @param crmCustomerListVoPage 客户列表页数据
     */
    public void setDealStatusName(List<? extends CrmCustomerListVo> crmCustomerListVoPage) {
        Map<String, String> resultMap = DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        crmCustomerListVoPage.forEach(o ->
                o.setDealStatusName(resultMap.getOrDefault(o.getDealStatus(), StringUtil.EMPTY_STRING)));
    }

    /**
     * 设置客户详情（国家、备注、关注产品）
     *
     * @param crmCustomerListVoPage 客户分页列表数据
     */
    private void setDetail(List<CrmCustomerListVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerListVo::getCustomerId).toList();
        List<CrmCustomerDetail> details = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        if (CollUtil.isEmpty(details)) {
            return;
        }
        Map<Long, CrmCustomerDetail> detailMap = details.stream()
                .collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, Function.identity()));
        for (CrmCustomerListVo crmCustomerListVo : crmCustomerListVoPage) {
            if (Objects.nonNull(detailMap.get(crmCustomerListVo.getCustomerId()))) {
                crmCustomerListVo.setFocusProduct(detailMap.get(crmCustomerListVo.getCustomerId()).getFocusProduct());
                crmCustomerListVo.setCountryName(detailMap.get(crmCustomerListVo.getCustomerId()).getCountryName());
                crmCustomerListVo.setRemarks(detailMap.get(crmCustomerListVo.getCustomerId()).getRemarks());
            }
        }
    }

    /**
     * 如果有默认联系人，就取默认联系人中的联系邮箱，如果没有联系邮箱再取备用邮箱，
     * 如果默认联系人没有联系邮箱和备用邮箱，优先取最近时间添加的联系人联系邮箱，如果最近时间添加的联系人没有联系邮箱再取备用邮箱
     * 如果没有默认联系人且有多个联系人的情况下，则按照添加时间，从最近添加的客户开始取邮箱，直到取到联系人联系邮箱，
     * 如果最近时间添加的联系人没有联系邮箱再取备用邮箱，按照时间
     *
     * @param customerIds
     * @return {@link Map }<{@link Long }, {@link String }>
     */
    public Map<Long, SysContactSimpleVo> getCustomerEmail(List<Long> customerIds) {
        Map<Long, SysContactSimpleVo> customerEmailMap = new HashMap<>();
        if (CollUtil.isNotEmpty(customerIds)) {
            Map<Long, List<SysContactSimpleVo>> simpleContactByModuleIds = sysContactService.getSimpleContactByModuleIds(customerIds);
            for (Map.Entry<Long, List<SysContactSimpleVo>> contactEntry : simpleContactByModuleIds.entrySet()) {
                Long customerId = contactEntry.getKey();
                // 筛选默认联系人
                List<SysContactSimpleVo> sysContactVos = contactEntry.getValue();
                if (CollUtil.isEmpty(sysContactVos)) {
                    continue;
                }
                Optional<SysContactSimpleVo> defaultContactOptional = sysContactVos.stream()
                        .peek(contact -> {
                            if (Objects.isNull(contact.getUpdateTime())) {
                                contact.setUpdateTime(new Date());
                            }
                        })
                        .filter(contact -> Objects.equals(contact.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey()))
                        .findFirst();
                if (defaultContactOptional.isPresent()) {
                    SysContactSimpleVo defaultContact = defaultContactOptional.get();
                    if (StrUtil.isNotEmpty(defaultContact.getCommonMail())) {
                        customerEmailMap.put(customerId, defaultContact);
                    } else if (StrUtil.isNotEmpty(defaultContact.getAlternativeMail())) {
                        customerEmailMap.put(customerId, defaultContact);
                    } else {
                        // 如果默认联系人没有邮箱，找到最近修改的联系人并使用其邮箱
                        sysContactVos.sort(Comparator.comparing(SysContactSimpleVo::getUpdateTime, Comparator.nullsLast(Comparator.reverseOrder())));
                        for (SysContactSimpleVo sysContactVo : sysContactVos) {
                            if (StrUtil.isNotEmpty(sysContactVo.getCommonMail())) {
                                customerEmailMap.put(customerId, sysContactVo);
                            } else if (StrUtil.isNotEmpty(sysContactVo.getAlternativeMail())) {
                                customerEmailMap.put(customerId, sysContactVo);
                            }
                        }
                    }
                } else {
                    // 没有默认联系人，找到最近修改的联系人并使用其邮箱
                    sysContactVos.sort(Comparator.comparing(SysContactSimpleVo::getUpdateTime).reversed());
                    for (SysContactSimpleVo sysContactVo : sysContactVos) {
                        if (StrUtil.isNotEmpty(sysContactVo.getCommonMail())) {
                            customerEmailMap.put(customerId, sysContactVo);
                        } else if (StrUtil.isNotEmpty(sysContactVo.getAlternativeMail())) {
                            customerEmailMap.put(customerId, sysContactVo);
                        }
                    }
                }
            }
        }
        return customerEmailMap;
    }

    /**
     * 处理过滤条件
     *
     * @param advancedConditionVoList 过滤条件对象
     * @return {@link String }
     */
    public String handleFilter(List<EdmInnerAdvancedConditionVo> advancedConditionVoList) {
        if (CollUtil.isNotEmpty(advancedConditionVoList)) {
            return JSONObject.toJSONString(advancedConditionVoList);
        }
        return null;
    }

    private void setChecked(List<CrmCustomerListVo> records, Long groupId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> customerIds = records.stream().map(CrmCustomerListVo::getCustomerId).toList();
        LambdaQueryWrapper<EdmInnerCustomer> lambdaUpdateWrapper = new LambdaQueryWrapper<EdmInnerCustomer>()
                .eq(EdmInnerCustomer::getGroupId, groupId)
                .in(EdmInnerCustomer::getCustomerId, customerIds)
                .select(EdmInnerCustomer::getCustomerId);
        List<EdmInnerCustomer> innerCustomers = list(lambdaUpdateWrapper);
        List<Long> innerCustomerIds = innerCustomers.stream().map(EdmInnerCustomer::getCustomerId).toList();
        records.forEach(record -> record.setChecked(innerCustomerIds.contains(record.getCustomerId())));
    }

    /**
     * 获取公海权限的部门id
     *
     * @return {@link List }<{@link Long }>
     */
    public List<Long> getOpenDeptIds() {
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, SecurityUtil.getUser().getOrgId());
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Boolean.TRUE.equals(booleanValue) && Boolean.FALSE.equals(user.isOrgGeneralManager())) {
            return sysDeptService.getAffiliationDeptIdsByUserId(user.getUserId());
        }
        return Lists.newArrayList();
    }

    /**
     * 获取私海权限的分管人id
     *
     * @return boolean
     */
    public List<Long> getPrivateChargeUserIds() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return sysDeptService.getDeptAndSubDeptUserIds(user.getUserId());
    }

    /**
     * 保存内部客户群
     *
     * @param edmInnerCustomerGroupVo 客群信息
     * @param user                    用户信息
     */
    public void handleInsertAllCheckedCustomers(EdmInnerCustomerGroupVo edmInnerCustomerGroupVo, SimpleUserInfo user) {
        EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo = new EdmInnerCustomerAdvancePageVo();
        edmInnerCustomerAdvancePageVo.setAdvancedList(edmInnerCustomerGroupVo.getAdvancedConditionList());
        edmInnerCustomerAdvancePageVo.setKeyword(edmInnerCustomerGroupVo.getKeyword());
        edmInnerCustomerAdvancePageVo.setDealStatusList(edmInnerCustomerGroupVo.getDealStatusList());
        edmInnerCustomerAdvancePageVo.setPageNum(1);
        edmInnerCustomerAdvancePageVo.setPageSize(5000);
        handlePageParams(edmInnerCustomerAdvancePageVo, user);
        int total = countByAdvancePage(edmInnerCustomerAdvancePageVo);
        if (total == 0) {
            throw new ServiceException(EdmErrorCode.E69827);
        }
        if (total <= 5000) {
            List<EdmInnerCustomer> innerCustomers = listByAdvancePage(edmInnerCustomerAdvancePageVo);
            edmInnerCustomerGroupVo.setName(DEFAULT_CUSTOMER_GROUP_NAME + "1-" +
                    DateUtil.format(DateUtil.date(), DatePattern.PURE_DATETIME_FORMAT));
            doInsertGroupByCustomers(edmInnerCustomerGroupVo, innerCustomers, user);
        } else {
            EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
            BeanUtil.copyProperties(edmInnerCustomerGroupVo, edmCustomerGroup);
            // 处理查询条件
            Function<Integer, String> groupNameGenerator = index -> DEFAULT_CUSTOMER_GROUP_NAME + (index) + "-" +
                    DateUtil.format(DateUtil.date(), DatePattern.PURE_DATETIME_FORMAT);
            splitAndReplaceCustomerGroup(edmInnerCustomerGroupVo.getAdvancedConditionList(), edmInnerCustomerAdvancePageVo, total, user, groupNameGenerator);
        }
    }

    /**
     * 保存内部客户群
     *
     * @param edmInnerCustomerGroupVo 客群vo
     * @param edmCustomerGroup        客群信息
     * @param user                    用户信息
     */
    public void handleUpdateAllCheckedCustomers(EdmInnerCustomerGroupVo edmInnerCustomerGroupVo, EdmCustomerGroup edmCustomerGroup,
                                                SimpleUserInfo user) {
        // 全选通过查询条件查询客户
        EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo = new EdmInnerCustomerAdvancePageVo();
        edmInnerCustomerAdvancePageVo.setAdvancedList(edmInnerCustomerGroupVo.getAdvancedConditionList());
        edmInnerCustomerAdvancePageVo.setKeyword(edmInnerCustomerGroupVo.getKeyword());
        edmInnerCustomerAdvancePageVo.setDealStatusList(edmInnerCustomerGroupVo.getDealStatusList());
        edmInnerCustomerAdvancePageVo.setPageNum(1);
        edmInnerCustomerAdvancePageVo.setPageSize(5000);
        handlePageParams(edmInnerCustomerAdvancePageVo, user);
        int total = countByAdvancePage(edmInnerCustomerAdvancePageVo);
        if (total <= 5000) {
            List<EdmInnerCustomer> innerCustomers = listByAdvancePage(edmInnerCustomerAdvancePageVo);
            // 先更新原来的客群信息
            doUpdateCustomerGroup(edmCustomerGroup, innerCustomers, user);
        } else {
            if (edmCustomerGroup.getSplit()) {
                throw new ServiceException(EdmErrorCode.E69829);
            }
            edmCustomerGroup.setSplit(true);
            // 先更新原来的客群信息
            List<EdmInnerCustomer> innerCustomers = listByAdvancePage(edmInnerCustomerAdvancePageVo);
            doUpdateCustomerGroup(edmCustomerGroup, innerCustomers, user);
            // 再保存拆分的其他客群
            Function<Integer, String> groupNameGenerator = index -> edmCustomerGroup.getName() + "-" + (index - 1);
            edmInnerCustomerAdvancePageVo.setPageNum(2);
            splitAndReplaceCustomerGroup(edmInnerCustomerGroupVo.getAdvancedConditionList(), edmInnerCustomerAdvancePageVo, total, user, groupNameGenerator);
        }
    }


    /**
     * 保存内部客户群
     *
     * @param edmInnerCustomerGroupVo 客群信息
     * @param innerCustomers          内部客户
     * @param user                    用户信息
     */
    public void doInsertGroupByCustomers(EdmInnerCustomerGroupVo edmInnerCustomerGroupVo,
                                         List<EdmInnerCustomer> innerCustomers, SimpleUserInfo user) {
        EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
        BeanUtil.copyProperties(edmInnerCustomerGroupVo, edmCustomerGroup);
        // 处理查询条件
        edmCustomerGroup.setFilter(handleFilter(edmInnerCustomerGroupVo.getAdvancedConditionList()));
        edmCustomerGroup.setType(0);
        edmCustomerGroup.setOrgId(user.getOrgId());
        doInsertSingleCustomerGroup(edmCustomerGroup, innerCustomers, user);
    }


    /**
     * 保存单个内部客户群
     *
     * @param edmCustomerGroup 客群信息
     * @param innerCustomers   内部客户
     * @param user             用户信息
     */
    public void doInsertSingleCustomerGroup(EdmCustomerGroup edmCustomerGroup, List<EdmInnerCustomer> innerCustomers,
                                            SimpleUserInfo user) {
        // 获取所有内部客户的邮箱
        List<Long> customerIds = innerCustomers.stream().map(EdmInnerCustomer::getCustomerId).toList();
        Map<Long, SysContactSimpleVo> customerEmail = getCustomerEmail(customerIds);
        // 设置邮箱数量
        edmCustomerGroup.setEmailNum(customerEmail.keySet().size());
        edmCustomerGroupService.insert(edmCustomerGroup);
        // 批量保存内部客群
        buildAndBatchInsert(innerCustomers, edmCustomerGroup.getId(), user, customerEmail);
    }

    /**
     * 保存内部客户群
     *
     * @param advancedConditionList         高级查询条件
     * @param edmInnerCustomerAdvancePageVo 客群查询条件
     * @param total                         客群数量
     * @param user                          用户信息
     * @param groupNameGenerator            群组名称生成器
     */
    public void splitAndReplaceCustomerGroup(List<EdmInnerAdvancedConditionVo> advancedConditionList,
                                             EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo,
                                             int total, SimpleUserInfo user,
                                             Function<Integer, String> groupNameGenerator) {
        // 分割客群
        int pageNum = total / 5000 + (total % 5000 == 0 ? 0 : 1);
        for (int i = edmInnerCustomerAdvancePageVo.getPageNum(); i <= pageNum; i++) {
            edmInnerCustomerAdvancePageVo.setPageNum(i);
            // 分页查询内部客群
            List<EdmInnerCustomer> subList = listByAdvancePage(edmInnerCustomerAdvancePageVo);
            EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
            edmCustomerGroup.setFilter(handleFilter(advancedConditionList));
            edmCustomerGroup.setType(0);
            edmCustomerGroup.setOrgId(user.getOrgId());
            // 群组名称
            edmCustomerGroup.setName(groupNameGenerator.apply(i));
            // 保存内部客户群
            doInsertSingleCustomerGroup(edmCustomerGroup, subList, user);
        }
    }

    /**
     * 修改内部客户群
     *
     * @param edmCustomerGroup 客群信息
     * @param innerCustomers   内部客户
     * @param user             用户信息
     */
    public void doUpdateCustomerGroup(EdmCustomerGroup edmCustomerGroup, List<EdmInnerCustomer> innerCustomers, SimpleUserInfo user) {
        List<Long> customerIds = innerCustomers.stream().map(EdmInnerCustomer::getCustomerId).toList();
        Map<Long, SysContactSimpleVo> customerEmail = getCustomerEmail(customerIds);
        edmCustomerGroup.setEmailNum(customerEmail.keySet().size());
        // 批量保存内部客群
        buildAndBatchInsert(innerCustomers, edmCustomerGroup.getId(), user, customerEmail);
        edmCustomerGroupMapper.updateById(edmCustomerGroup);
    }

    /**
     * 处理分页的参数
     *
     * @param reqVo
     * @param user
     */
    public void handlePageParams(EdmInnerCustomerAdvancePageVo reqVo, SimpleUserInfo user) {
        // 处理高级查询参数
        handleAdvancedParam(reqVo);
        // 检查用户是否是客户分管人，如果是，只查询该用户的客户
        if (checkCustomerIsChargeUser(user)) {
            handleOtherParam(reqVo, user);
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
    }
}
