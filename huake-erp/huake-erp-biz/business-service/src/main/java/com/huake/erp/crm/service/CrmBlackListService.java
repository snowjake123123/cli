package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmBlackListMapper;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmBlackList;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmBlackListEsService;
import com.huake.erp.crm.util.CrmAdvancedConditionUtil;
import com.huake.erp.crm.vo.req.CrmBlackListMoveReqVo;
import com.huake.erp.crm.vo.req.CrmBlackListShieldingReqVo;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;
import com.huake.erp.crm.vo.resp.CrmBlackListPageVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Slf4j
@Service
public class CrmBlackListService extends ServiceImpl<CrmBlackListMapper, CrmBlackList> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmBlackListEsService crmBlackListEsService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;

    /**
     * 黑名单列表查询
     *
     * @param crmBlackListReqVo 黑名单查询列表入参实体类
     * @return 按分页返回黑名单列表
     */
    public BaseResult<Page<CrmBlackListPageVo>> getBlackList(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        Integer pageNum = crmBlackListReqVo.getPageNum();
        Integer pageSize = crmBlackListReqVo.getPageSize();
        Page<CrmBlackListPageVo> page = new Page<>(pageNum, pageSize);
        setParam(crmBlackListReqVo);
        Page<CrmBlackListPageVo> result;
        if (dictTypeService.selectEsEnabledDictData()) {
            result = crmBlackListEsService.page(crmBlackListReqVo, page);
        } else {
            result = baseMapper.selectBlackListOfPage(crmBlackListReqVo, page);
        }
        if (CollUtil.isNotEmpty(result.getRecords())) {
            // 设置客户标签
            setCustomerTags(result.getRecords());
            // 设置当前操作人收藏信息
            setFavouriteStatus(result.getRecords());
            // 设置国家名称
            setCrmDetail(result.getRecords());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 拉黑客户操作
     *
     * @param crmBlackListShieldingReqVo 客户拉黑操作入参
     * @return 拉黑客户
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> shielding(CrmBlackListShieldingReqVo crmBlackListShieldingReqVo) {
        //拉黑有前置条件预留，产品未给回复,此方法预留
        BaseResult<Integer> checkResult = shieldingCheck(crmBlackListShieldingReqVo);
        if (checkResult != null) {
            return checkResult;
        }

        CrmBlackList crmBlackList = new CrmBlackList();
        BeanUtil.copyProperties(crmBlackListShieldingReqVo, crmBlackList);
        int insert = baseMapper.insert(crmBlackList);

        // 修改客户基本信息中的客户状态
        crmCustomerBaseService.update(new UpdateWrapper<CrmCustomerBase>()
                .eq("customer_id", crmBlackListShieldingReqVo.getCustomerId())
                .set("customer_status", CustomerStatusEnum.BLACK_LIST.getValue()));
        // 获取客户所有分管人
        List<CrmChargeUserVo> data = crmChargeUserService.getCrmChargeUserByCustomIds(crmBlackListShieldingReqVo.getCustomerId(), false).getData();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 释放分管人
        crmChargeUserService.releaseCustomer(Collections.singletonList(crmBlackListShieldingReqVo.getCustomerId()),
                crmBlackListShieldingReqVo.getReason(), null, user.getTenantId(), user.getOrgId());

        // 标记最后分管人
        if (CollUtil.isNotEmpty(data)) {
            Map<Long, Long> customerLastUserIdMap = new HashMap<>();
            Long id = data.get(NumberConstants.ZERO).getId();
            CrmChargeUser chargeUser = new CrmChargeUser();
            chargeUser.setLastPersonCharge(Boolean.TRUE);
            customerLastUserIdMap.put(crmBlackListShieldingReqVo.getCustomerId(), data.get(NumberConstants.ZERO).getUserId());
            crmChargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, Collections.singletonList(id));
            crmOpenPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, SecurityUtil.getUser().getOrgId());
        }
        return BaseResult.ofSuccess(insert);
    }

    /**
     * 拉黑操作参数校验
     *
     * @param crmBlackListShieldingReqVo 拉黑实体类
     * @return 校验结果
     */
    private BaseResult<Integer> shieldingCheck(CrmBlackListShieldingReqVo crmBlackListShieldingReqVo) {
        //判断该客户不在黑名单
        CrmCustomerBase one = crmCustomerBaseService.getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, crmBlackListShieldingReqVo.getCustomerId())
                .eq(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.BLACK_LIST.getValue()));
        if (one != null) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_BLACKLISTED);
        }
        return null;
    }

    /**
     * 迁移客户至公海、客户池操作
     *
     * @param crmBlackListMoveReqVo 客户移动操作入参
     * @return 迁移数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "ids", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> move(CrmBlackListMoveReqVo crmBlackListMoveReqVo) {
        List<CrmBlackList> blackLists = baseMapper.selectList(new LambdaQueryWrapper<CrmBlackList>()
                .select(CrmBlackList::getCustomerId)
                .in(CrmBlackList::getCustomerId, crmBlackListMoveReqVo.getIds()));
        List<Long> customerList = blackLists.stream().map(CrmBlackList::getCustomerId).toList();

        return doMove(customerList, crmBlackListMoveReqVo.getTarget(), crmBlackListMoveReqVo.getReason(),
                CustomerStatusEnum.BLACK_LIST.getValue());
    }

    /**
     * 执行迁移操作
     *
     * @param customerIds      迁移对象客户id列表
     * @param target           迁移目标
     * @param reason           迁移原因
     * @param currentOperation 当前操作
     * @return 操作成功客户数 or 异常
     */
    public BaseResult<Integer> doMove(List<Long> customerIds, Integer target, String reason, Integer currentOperation) {
        //校验参数
        BaseResult<Integer> ofFail = moveParameterCheck(customerIds, target, currentOperation);
        if (ofFail != null) {
            return ofFail;
        }
        //更新客户信息
        crmCustomerBaseService.update(new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .set(CrmCustomerBase::getCustomerStatus, target));
        log.info("remove account {} from blackList to {}", customerIds, target);
        // 刪除公海/黑名单数据
        deleteHighSeasByCustomerIds(customerIds, currentOperation);
        //根据不同操作执行细节
        if (Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), currentOperation)) {
            doPublicOperation(customerIds, target, reason);
        }
        if (Objects.equals(CustomerStatusEnum.CUSTOMER_POOL.getValue(), currentOperation)) {
            doCustomerPoolOperation(customerIds, target, reason);
        }
        if (Objects.equals(CustomerStatusEnum.BLACK_LIST.getValue(), currentOperation)) {
            doBlackListOperation(customerIds, target, reason);
        }
        return BaseResult.ofSuccess(customerIds.size());
    }

    /**
     * 迁移功能参数校验
     *
     * @param customerIds      迁移客户id列表
     * @param target           迁移目标
     * @param currentOperation 当前所在操作
     * @return 异常 or null
     */
    public BaseResult<Integer> moveParameterCheck(List<Long> customerIds, Integer target, Integer currentOperation) {
        List<Integer> permitCustomerStatus = Arrays.stream(CustomerStatusEnum.values())
                .map(CustomerStatusEnum::getValue)
                .filter(value -> !Objects.equals(value, currentOperation)).toList();
        if (!Objects.equals(CustomerStatusEnum.NORMAL.getValue(), target) && !permitCustomerStatus.contains(target)) {
            return BaseResult.ofFail(CustomerErrorCode.THERE_ARE_OPERATION_TYPES_THAT_ARE_NOT_SUPPORTED_YET);
        }
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        CrmCustomerBaseMapper customerBaseMapper = crmCustomerBaseService.getBaseMapper();
        Long crmCustomerBaseSize = customerBaseMapper.selectCount(new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .eq(CrmCustomerBase::getCustomerStatus, currentOperation));
        if (crmCustomerBaseSize != Sets.newHashSet(customerIds).size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_ABNORMAL);
        }
        return null;
    }

    /**
     * 黑名单细节操作
     *
     * @param customerIds 迁移客户id列表
     * @param target      迁移目标
     * @param reason      迁移原因
     */
    public void doBlackListOperation(List<Long> customerIds, Integer target, String reason) {
        //删除黑名单信息
        baseMapper.delete(new LambdaQueryWrapper<CrmBlackList>()
                .in(CrmBlackList::getCustomerId, customerIds));

        if (!Objects.equals(CustomerStatusEnum.BLACK_LIST.getValue(), target)) {
            //公海池插入数据
            for (Long customerId : customerIds) {
                crmOpenPoolService.insert(customerId, reason);
            }
        }
    }

    /**
     * 客户池细节操作
     *
     * @param customerIds 迁移客户id列表
     * @param target      迁移目标
     * @param reason      迁移原因
     */
    public void doCustomerPoolOperation(List<Long> customerIds, Integer target, String reason) {
        for (Long customerId : customerIds) {
            if (target.equals(CustomerStatusEnum.PUBLIC.getValue())) {
                crmOpenPoolService.insert(customerId, reason);
            } else if (target.equals(CustomerStatusEnum.BLACK_LIST.getValue())) {
                CrmBlackList crmBlackList = new CrmBlackList();
                crmBlackList.setCustomerId(customerId);
                crmBlackList.setReason(reason);
                baseMapper.insert(crmBlackList);
            }
        }
    }

    /**
     * 结束时间特殊处理
     *
     * @param crmBlackListReqVo 查询条件
     */
    public void setParam(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 高级搜索联系时间筛选 rangeType 换算（列表与漏斗共用本入口，幂等仅首次生效）
        CustomerFilterRangeTypeEnum.resolvePeriod(crmBlackListReqVo.getContactTimeFilter());
        crmBlackListReqVo.setOrgId(user.getOrgId());
        crmBlackListReqVo.setTenantId(user.getTenantId());
        // 高级搜索设置条件
        setAdvancedValue(crmBlackListReqVo);
        if (Objects.nonNull(crmBlackListReqVo.getEndDate())) {
            crmBlackListReqVo.setEndDate(DateUtils.addDays(crmBlackListReqVo.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        // 设置语言版本
        crmBlackListReqVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 公海池细节操作
     *
     * @param customerIds 迁移客户id列表
     * @param target      迁移目标
     * @param reason      迁移原因
     */
    public void doPublicOperation(List<Long> customerIds, Integer target, String reason) {
        for (Long customerId : customerIds) {
            if (target.equals(CustomerStatusEnum.CUSTOMER_POOL.getValue())) {
                crmOpenPoolService.insert(customerId, reason);
            } else if (target.equals(CustomerStatusEnum.BLACK_LIST.getValue())) {
                CrmBlackList crmBlackList = new CrmBlackList();
                crmBlackList.setCustomerId(customerId);
                crmBlackList.setReason(reason);
                baseMapper.insert(crmBlackList);
            }
        }
    }

    /**
     * 删除公海/客户/黑名单数据
     *
     * @param customerIds      客户id集合
     * @param currentOperation 当前操作状态
     */
    private void deleteHighSeasByCustomerIds(List<Long> customerIds, Integer currentOperation) {
        if (Objects.equals(CustomerStatusEnum.BLACK_LIST.getValue(), currentOperation)) {
            // 删除黑名单数据
            baseMapper.deleteByCustomerIds(customerIds);
            return;
        }
        // 删除公海/客户池 数据
        crmOpenPoolService.getBaseMapper().deleteByCustomerIds(customerIds);
    }

    /**
     * 高级搜索默认值设置
     *
     * @param crmBlackListReqVo 高级搜索条件
     */
    private void setAdvancedValue(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        List<CrmPageAdvancedConditionVo> advancedList = crmBlackListReqVo.getAdvancedList();
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        CrmAdvancedConditionUtil.normalizeKeywordValues(advancedList);
        List<CrmPageAdvancedConditionVo> advancedDetail = Lists.newArrayList();
        List<CrmPageAdvancedConditionVo> advancedBase = Lists.newArrayList();
        for (CrmPageAdvancedConditionVo crmPageAdvancedConditionVo : advancedList) {
            Integer key = crmPageAdvancedConditionVo.getKey();
            if (CollUtil.isEmpty(crmPageAdvancedConditionVo.getValue())) {
                continue;
            }
            // 字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，
            // 8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业，14-联系时间
            switch (key) {
                case 0, 1, 2, 3, 4, 5, 6, 11 -> advancedBase.add(crmPageAdvancedConditionVo);
                case 8, 9, 10, 12 -> advancedDetail.add(crmPageAdvancedConditionVo);
                case 13 -> crmBlackListReqVo.setAdvancedIndustry(crmPageAdvancedConditionVo);
                case 14 -> advancedBase.add(crmPageAdvancedConditionVo);
                default -> log.error("高级搜索字段异常：{}", crmPageAdvancedConditionVo);
            }
        }
        crmBlackListReqVo.setAdvancedDetail(advancedDetail);
        crmBlackListReqVo.setAdvancedBase(advancedBase);
    }

    /**
     * 设置客户标签
     *
     * @param crmCustomerListVoPage 客户列表
     */
    private void setCustomerTags(List<CrmBlackListPageVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmBlackListPageVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmBlackListPageVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    /**
     * 设置当前操作人收藏信息
     *
     * @param records 客户列表
     */
    private void setFavouriteStatus(List<CrmBlackListPageVo> records) {
        List<Long> crmIds = records.stream().map(CrmBlackListPageVo::getCustomerId).toList();
        if (CollUtil.isNotEmpty(crmIds)) {
            List<Long> favouriteCrmIds = crmCustomerFavouriteService.listCrmIdsByPageCrm(crmIds);
            records.forEach(i -> {
                if (favouriteCrmIds.contains(i.getCustomerId())) {
                    i.setHasFavourite(true);
                }
            });
        }
    }

    /**
     * 设置客户详情
     *
     * @param crmCustomerListVoPage 客户列表
     */
    public void setCrmDetail(List<CrmBlackListPageVo> crmCustomerListVoPage) {
        if (!LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
            for (CrmBlackListPageVo crmBlackListPageVo : crmCustomerListVoPage) {
                crmBlackListPageVo.setCountryName(crmBlackListPageVo.getCountryNameEn());
            }
        }
    }
}
