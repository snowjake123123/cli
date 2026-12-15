package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.req.CrmStorageCapacityCountVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerUpdateAppVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmStorageCapacityCountRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 库容查询服务类
 *
 * @author heyangyang
 * @since 2023-10-30
 */
@Service
@Slf4j
public class CrmStorageCapacityService {

    @Resource
    private CrmUserCustomerThresholdService crmUserCustomerThresholdService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private MessageSource messageSource;

    /**
     * 新增时用户库容校验数据
     *
     * @param upsertVo 新增的客户数据
     * @return 是否征程
     */
    public BaseResult<Object> checkStorageCapacity(CrmCustomerUpsertVo upsertVo) {
        // 分管人的库容校验

        List<Long> userIds = upsertVo.getCrmCustomerBase().getChargeUsers().stream().map(CrmChargeUser::getUserId).toList();

        // 获取用户的库容信息
        List<CrmUserCustomerThreshold> userThresholdList = getUserThresholdList(userIds);
        CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo();
        crmStorageCapacityCountVo.setOrgId(SecurityUtil.getCurrentOrgId());
        crmStorageCapacityCountVo.setUserIdList(userIds);

        // 分管客户校验
        BaseResult<Object> result = baseStorageCapacity(crmStorageCapacityCountVo, userThresholdList);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 未成交/已成交客户判断
        crmStorageCapacityCountVo.setDealStatus(upsertVo.getCrmCustomerBase().getDealStatus());
        return baseStorageCapacity(crmStorageCapacityCountVo, userThresholdList);
    }

    /**
     * 客户修改
     *
     * @param upsertVo 新增/修改的客户信息
     * @return 分管人是否满足
     */
    public BaseResult<Object> checkPersonChargeApp(CrmCustomerUpdateAppVo upsertVo) {
        Long customerId = upsertVo.getCrmCustomerBase().getCustomerId();
        List<Long> customerIdList = Objects.isNull(customerId) ? null : Collections.singletonList(customerId);
        List<Long> chargeUserIds = upsertVo.getCrmCustomerBase().getChargeUsers()
                .stream().map(CrmChargeUser::getUserId).toList();
        return checkBasicUser(customerIdList, chargeUserIds, upsertVo.getCrmCustomerBase().getDealStatus());
    }

    /**
     * 客户修改
     *
     * @param upsertVo 新增/修改的客户信息
     * @return 分管人是否满足
     */
    public BaseResult<Object> checkPersonCharge(CrmCustomerUpsertVo upsertVo) {
        Long customerId = upsertVo.getCrmCustomerBase().getCustomerId();
        List<Long> customerIdList = Objects.isNull(customerId) ? null : Collections.singletonList(customerId);
        List<Long> chargeUserIds = upsertVo.getCrmCustomerBase()
                .getChargeUsers().stream().map(CrmChargeUser::getUserId).toList();
        return checkBasicUser(customerIdList, chargeUserIds, upsertVo.getCrmCustomerBase().getDealStatus());
    }

    private BaseResult<Object> checkBasicUser(List<Long> customerIdList, List<Long> chargeUserIds, String dealStatus) {
        if (CollUtil.isEmpty(chargeUserIds)) {
            return null;
        }
        List<CrmUserCustomerThreshold> crmUserCustomerThresholds = getUserThresholdList(chargeUserIds);

        // 全部客户判断
        Map<Long, Integer> userUnCompletedMap = getCrmUserCustomerThreshold(crmUserCustomerThresholds, null);
        if (CollUtil.isNotEmpty(userUnCompletedMap)) {
            // 需要判断的客户信息
            CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo(
                    SecurityUtil.getUser().getOrgId(), Lists.newArrayList(userUnCompletedMap.keySet()),
                    null, customerIdList);
            BaseResult<Object> result = basePersonCharge(crmStorageCapacityCountVo, userUnCompletedMap);
            if (Objects.nonNull(result)) {
                return result;
            }
        }

        // 成交客户/未成交客户判断
        userUnCompletedMap = getCrmUserCustomerThreshold(crmUserCustomerThresholds, dealStatus);
        if (CollUtil.isEmpty(userUnCompletedMap)) {
            return null;
        }

        // 需要判断的客户信息
        CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo(
                SecurityUtil.getUser().getOrgId(), Lists.newArrayList(userUnCompletedMap.keySet()),
                dealStatus, customerIdList);
        return basePersonCharge(crmStorageCapacityCountVo, userUnCompletedMap);
    }

    /**
     * 客户批量处理 (客户恢复、客户交接、客户领取、分配客户)
     *
     * @param customerIdList 客户id集合
     * @param userIdList     用户id集合
     * @return 批量处理是否正常
     */
    public BaseResult<Object> checkBatchCustomer(List<Long> customerIdList, List<Long> userIdList) {
        List<CrmUserCustomerThreshold> userThresholdList = getUserThresholdList(userIdList);
        List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.listByIds(customerIdList);

        // 全部客户数校验
        BaseResult<Object> result = baseCheckBatchCustomer(customerBaseList, userThresholdList, null);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 未成交客户校验
        if (customerBaseList.stream().anyMatch(crm -> CustomerDealStatusEnum.isUnsettled(crm.getDealStatus()))) {
            // 未成交客户及用户处理
            List<CrmCustomerBase> unsettledCustomerList = customerBaseList.stream()
                    .filter(crm -> CustomerDealStatusEnum.isUnsettled(crm.getDealStatus()))
                    .toList();
            result = baseCheckBatchCustomer(unsettledCustomerList, userThresholdList,
                    CustomerDealStatusEnum.UNSETTLED.getDealStatus());
            if (Objects.nonNull(result)) {
                return result;
            }
        }

        // 已成交客户校验
        if (customerBaseList.stream().anyMatch(crm -> CustomerDealStatusEnum.isClosed(crm.getDealStatus()))) {
            // 成交客户及用户处理
            List<CrmCustomerBase> closedCustomerList = customerBaseList.stream()
                    .filter(crm -> CustomerDealStatusEnum.isClosed(crm.getDealStatus()))
                    .toList();
            return baseCheckBatchCustomer(closedCustomerList, userThresholdList,
                    CustomerDealStatusEnum.CLOSED.getDealStatus());
        }
        return null;
    }

    /**
     * 客户批量处理 (客户恢复、客户交接、客户领取、分配客户)
     *
     * @param customerIdList 客户id集合
     * @param userIdList     用户id集合
     * @return 批量处理是否正常
     */
    public List<String> checkBatchCustomerMessage(List<Long> customerIdList, List<Long> userIdList) {
        List<CrmUserCustomerThreshold> userThresholdList = getUserThresholdList(userIdList);
        List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.listByIds(customerIdList);

        List<String> messageList = new ArrayList<>();
        // 全部客户数校验
        BaseResult<Object> result = baseCheckBatchCustomer(customerBaseList, userThresholdList, null);
        addMsg(messageList, result);

        // 未成交客户校验
        if (customerBaseList.stream().anyMatch(crm -> CustomerDealStatusEnum.isUnsettled(crm.getDealStatus()))) {
            // 未成交客户及用户处理
            List<CrmCustomerBase> unsettledCustomerList = customerBaseList.stream()
                    .filter(crm -> CustomerDealStatusEnum.isUnsettled(crm.getDealStatus()))
                    .toList();
            result = baseCheckBatchCustomer(unsettledCustomerList, userThresholdList,
                    CustomerDealStatusEnum.UNSETTLED.getDealStatus());
            addMsg(messageList, result);
        }

        // 已成交客户校验
        if (customerBaseList.stream().anyMatch(crm -> CustomerDealStatusEnum.isClosed(crm.getDealStatus()))) {
            // 成交客户及用户处理
            List<CrmCustomerBase> closedCustomerList = customerBaseList.stream()
                    .filter(crm -> CustomerDealStatusEnum.isClosed(crm.getDealStatus()))
                    .toList();
            result = baseCheckBatchCustomer(closedCustomerList, userThresholdList,
                    CustomerDealStatusEnum.CLOSED.getDealStatus());
            addMsg(messageList, result);

        }
        return messageList;
    }

    /**
     * 成交客户处理 是否需要给分管人发送消息
     *
     * @param customerBase      客户信息
     * @param crmChargeUserList 分管人信息
     */
    public void handleDealCustomer(CrmCustomerBase customerBase, List<CrmChargeUserVo> crmChargeUserList) {
        if (CollUtil.isEmpty(crmChargeUserList)) {
            return;
        }
        List<Long> userIds = crmChargeUserList.stream().map(CrmChargeUserVo::getUserId).toList();
        List<CrmUserCustomerThreshold> crmUserCustomerThresholds = getUserThresholdList(userIds);

        // 查询分管人对应成交客户数据的数据
        CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo();
        crmStorageCapacityCountVo.setOrgId(customerBase.getOrgId());
        crmStorageCapacityCountVo.setUserIdList(userIds);
        crmStorageCapacityCountVo.setDealStatus(CustomerDealStatusEnum.CLOSED.getDealStatus());
        List<CrmStorageCapacityCountRespVo> countRespVos = getCrmStorageCapacity(crmStorageCapacityCountVo);

        Map<Long, Integer> userCustomerCountMap = countRespVos.stream()
                .collect(Collectors.toMap(CrmStorageCapacityCountRespVo::getUserId,
                        CrmStorageCapacityCountRespVo::getCount));

        for (CrmUserCustomerThreshold threshold : crmUserCustomerThresholds) {
            // 判断成交客户上线未开启 || 没有此用户的客户数量
            if (Objects.isNull(threshold.getTransactionCustomerThreshold())
                    || !userCustomerCountMap.containsKey(threshold.getUserId())) {
                continue;
            }
            int number = userCustomerCountMap.get(threshold.getUserId()) - threshold.getTransactionCustomerThreshold();
            // 发送消息
            if (number > NumberConstants.ZERO) {
                // 发送指导建议消息
                Object[] contentParams = {number};
                MessagePushParam pushParam = new MessagePushParam(Collections.singleton(threshold.getUserId()));
                pushParam.setBodyParam(new MessageBodyParam(contentParams));
                MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_TRANSACTION_THRESHOLD_MSG, pushParam);
            }
        }
    }

    /**
     * 基础数据处理
     *
     * @param customerBaseList       当前业务操作的客户信息
     * @param unsettledThresholdList 用户的库容信息
     * @param dealStatus             类型 ： 未成交 已成交
     * @return 基础数据校验
     */
    private BaseResult<Object> baseCheckBatchCustomer(List<CrmCustomerBase> customerBaseList,
                                                      List<CrmUserCustomerThreshold> unsettledThresholdList,
                                                      String dealStatus) {
        Map<Long, Integer> userThresholdMap = getCrmUserCustomerThreshold(unsettledThresholdList, dealStatus);

        Long orgId = SecurityUtil.getUser().getOrgId();
        List<Long> customerIdList = customerBaseList.stream().map(CrmCustomerBase::getCustomerId).toList();

        CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo(orgId,
                Lists.newArrayList(userThresholdMap.keySet()), dealStatus, customerIdList);

        return basePersonCharge(crmStorageCapacityCountVo, userThresholdMap);
    }

    /**
     * 数据封装判断是否可以执行后续操作
     *
     * @param crmStorageCapacityCountVo 查询条件
     * @param userThresholdMap          用户可用库存
     * @return 是否可执行后续操作
     */
    private BaseResult<Object> basePersonCharge(CrmStorageCapacityCountVo crmStorageCapacityCountVo,
                                                Map<Long, Integer> userThresholdMap) {
        List<CrmStorageCapacityCountRespVo> crmStorageCapacityCountRespList =
                getCrmStorageCapacity(crmStorageCapacityCountVo);

        ErrorCodeModel customerErrorMessage = getCustomerErrorMessage(crmStorageCapacityCountVo.getDealStatus());

        // 需要和原来客户数据加在一块的数据
        List<Long> noCustomerIdList = crmStorageCapacityCountVo.getNoCustomerIdList();
        int customerSize = 0;
        if (CollUtil.isNotEmpty(noCustomerIdList)) {

            List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.listByIds(noCustomerIdList);
            customerSize = customerBaseList.size();
            if (CustomerDealStatusEnum.isClosed(crmStorageCapacityCountVo.getDealStatus())) {
                customerSize = customerBaseList.stream()
                        .filter(crm -> CustomerDealStatusEnum.isClosed(crm.getDealStatus()))
                        .toList().size();
            } else if (CustomerDealStatusEnum.isUnsettled(crmStorageCapacityCountVo.getDealStatus())) {
                customerSize = customerBaseList.stream()
                        .filter(crm -> CustomerDealStatusEnum.isUnsettled(crm.getDealStatus()))
                        .toList().size();
            }
        }

        // 超出的用户id
        int finalCustomerSize = customerSize;
        List<Long> superStorageCapacityUserIds = crmStorageCapacityCountRespList.stream()
                .filter(vo -> userThresholdMap.containsKey(vo.getUserId()))
                .filter(vo -> (vo.getCount() + finalCustomerSize) > userThresholdMap.get(vo.getUserId()))
                .map(CrmStorageCapacityCountRespVo::getUserId).collect(Collectors.toSet()).stream().toList();
        if (CollUtil.isEmpty(superStorageCapacityUserIds)) {
            return null;
        }
        return errorCheckResult(superStorageCapacityUserIds, customerErrorMessage);
    }

    /**
     * 新增判断用户库容是否超标方法
     *
     * @param crmStorageCapacityCountVo 查询条件
     * @param userThresholdList         用户对应库容信息
     * @return 是否有误
     */
    private BaseResult<Object> baseStorageCapacity(CrmStorageCapacityCountVo crmStorageCapacityCountVo,
                                                   List<CrmUserCustomerThreshold> userThresholdList) {
        // 获取用户库容
        Map<Long, Integer> userCustomerMap = getUserStorageCapacity(crmStorageCapacityCountVo);

        // 分管客户判断
        List<Long> superStorageCapacityUserIds = userThresholdList.stream()
                .filter(threshold -> Objects.nonNull(threshold.getCustomerFilingThreshold()))
                .filter(threshold -> threshold.getCustomerFilingThreshold() <
                        userCustomerMap.getOrDefault(threshold.getUserId(), NumberConstants.ZERO) +
                                NumberConstants.ONE)
                .map(CrmUserCustomerThreshold::getUserId).toList();
        // 未成交客户库容判断
        if (CustomerDealStatusEnum.isUnsettled(crmStorageCapacityCountVo.getDealStatus())) {
            superStorageCapacityUserIds = userThresholdList.stream()
                    .filter(threshold -> Objects.nonNull(threshold.getUncompletedCustomerThreshold()))
                    .filter(threshold -> threshold.getUncompletedCustomerThreshold() <
                            userCustomerMap.getOrDefault(threshold.getUserId(), NumberConstants.ZERO) +
                                    NumberConstants.ONE)
                    .map(CrmUserCustomerThreshold::getUserId).toList();
        } else if (CustomerDealStatusEnum.isClosed(crmStorageCapacityCountVo.getDealStatus())) {
            // 已成交客户库容判断
            superStorageCapacityUserIds = userThresholdList.stream()
                    .filter(threshold -> Objects.nonNull(threshold.getTransactionCustomerThreshold()))
                    .filter(threshold -> threshold.getTransactionCustomerThreshold() <
                            userCustomerMap.getOrDefault(threshold.getUserId(), NumberConstants.ZERO) +
                                    NumberConstants.ONE)
                    .map(CrmUserCustomerThreshold::getUserId).toList();
        }

        ErrorCodeModel customerScClosedMessage = getCustomerErrorMessage(crmStorageCapacityCountVo.getDealStatus());
        return errorCheckResult(superStorageCapacityUserIds, customerScClosedMessage);
    }

    /**
     * 根据客户状态获取用户对应的库容信息
     *
     * @param unsettledThresholdList 用户库容
     * @param dealStatus             客户成交状态
     * @return key 用户 value  用户对应的库容信息
     */
    public Map<Long, Integer> getCrmUserCustomerThreshold(List<CrmUserCustomerThreshold> unsettledThresholdList,
                                                          String dealStatus) {
        if (CollUtil.isEmpty(unsettledThresholdList)) {
            return Maps.newHashMap();
        }

        // 获取客户分管库容
        if (Objects.isNull(dealStatus)) {
            return unsettledThresholdList.stream()
                    .filter(threshold -> Objects.nonNull(threshold.getCustomerFilingThreshold()))
                    .collect(Collectors.toMap(CrmUserCustomerThreshold::getUserId,
                            CrmUserCustomerThreshold::getCustomerFilingThreshold));
        }

        // 未成交客户库容
        if (CustomerDealStatusEnum.isUnsettled(dealStatus)) {
            return unsettledThresholdList.stream()
                    .filter(threshold -> Objects.nonNull(threshold.getUncompletedCustomerThreshold()))
                    .collect(Collectors.toMap(CrmUserCustomerThreshold::getUserId,
                            CrmUserCustomerThreshold::getUncompletedCustomerThreshold));
        }

        // 成交客户库容
        return unsettledThresholdList.stream()
                .filter(threshold -> Objects.nonNull(threshold.getTransactionCustomerThreshold()))
                .collect(Collectors.toMap(CrmUserCustomerThreshold::getUserId,
                        CrmUserCustomerThreshold::getTransactionCustomerThreshold));
    }

    /**
     * 基础数据返回
     *
     * @param userIds                 返回的用户信息
     * @param customerScClosedMessage 错误信息
     * @return 错误
     */
    private BaseResult<Object> errorCheckResult(List<Long> userIds, ErrorCodeModel customerScClosedMessage) {
        if (CollUtil.isEmpty(userIds)) {
            return null;

        }
        List<SysUser> sysUserList = sysUserService.getUserByIds(userIds);
        if (CollUtil.isEmpty(sysUserList)) {
            return null;
        }
        String userNames = sysUserList.stream().map(SysUser::getRealName).collect(Collectors.joining(StrPool.COMMA));
        String message = messageSource.getMessage(String.valueOf(customerScClosedMessage.getCode()), new Object[]{userNames}, UserLocaleContextHolder.getLocale());
        return BaseResult.ofFail(CommonConstants.NOT_TRANSLATE_CODE, message);
    }

    /**
     * 获取客户库容返回错误信息
     *
     * @param dealStatus 客户状态
     * @return 客户错误信息
     */
    public ErrorCodeModel getCustomerErrorMessage(String dealStatus) {
        ErrorCodeModel customerScClosedMessage = CustomerErrorCode.CUSTOMER_SC_ALL_MESSAGE;
        if (CustomerDealStatusEnum.isUnsettled(dealStatus)) {
            customerScClosedMessage = CustomerErrorCode.CUSTOMER_SC_UNCOMPLETED_MESSAGE;
        } else if (CustomerDealStatusEnum.isClosed(dealStatus)) {
            customerScClosedMessage = CustomerErrorCode.CUSTOMER_SC_CLOSED_MESSAGE;
        }
        return customerScClosedMessage;
    }

    /**
     * 获取用户对应的库容信息
     *
     * @param crmStorageCapacityCountVo 查询条件
     * @return 用户对应的分管人信息
     */
    private Map<Long, Integer> getUserStorageCapacity(CrmStorageCapacityCountVo crmStorageCapacityCountVo) {
        List<CrmStorageCapacityCountRespVo> crmStorageCapacityCountRespVos =
                crmCustomerBaseService.getBaseMapper().countChargeUser(crmStorageCapacityCountVo);
        return crmStorageCapacityCountRespVos.stream()
                .collect(Collectors.toMap(CrmStorageCapacityCountRespVo::getUserId,
                        CrmStorageCapacityCountRespVo::getCount));
    }

    /**
     * 根据条件获取用户的库容信息
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @param userIds  用户id集合
     * @return 用户的库容信息
     */
    public List<CrmUserCustomerThreshold> getUserThresholdList(Long orgId, Long tenantId, List<Long> userIds) {
        CrmThresholdSelVo capacityReqVo = new CrmThresholdSelVo();
        capacityReqVo.setOrgId(orgId);
        capacityReqVo.setUserIds(userIds);
        capacityReqVo.setTenantId(tenantId);
        return crmUserCustomerThresholdService.selectThresholdList(capacityReqVo);
    }

    /**
     * 根据条件获取用户的库容信息
     *
     * @param userIds 用户id集合
     * @return 用户的库容信息
     */
    public List<CrmUserCustomerThreshold> getUserThresholdList(List<Long> userIds) {
        CrmThresholdSelVo capacityReqVo = new CrmThresholdSelVo();
        capacityReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        capacityReqVo.setUserIds(userIds);
        capacityReqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        return crmUserCustomerThresholdService.selectThresholdList(capacityReqVo);
    }

    /**
     * 获取用户对应库容数量
     *
     * @param selVo 查询条件
     * @return 用户对应的库容数量
     */
    public List<CrmStorageCapacityCountRespVo> getCrmStorageCapacity(CrmStorageCapacityCountVo selVo) {
        List<CrmStorageCapacityCountRespVo> crmStorageCapacityCountRespList =
                crmCustomerBaseService.getBaseMapper().countChargeUser(selVo);

        // 防止无数据给默认值
        for (Long userId : selVo.getUserIdList()) {
            if (crmStorageCapacityCountRespList.stream().anyMatch(crm -> crm.getUserId().equals(userId))) {
                continue;
            }
            CrmStorageCapacityCountRespVo vo = new CrmStorageCapacityCountRespVo();
            vo.setUserId(userId);
            vo.setCount(NumberConstants.ZERO);
            crmStorageCapacityCountRespList.add(vo);
        }
        return crmStorageCapacityCountRespList;
    }

    /**
     * 添加错误信息
     *
     * @param msgList 错误信息集合
     * @param result  错误信息
     */
    private void addMsg(List<String> msgList, BaseResult<Object> result) {
        if (Objects.nonNull(result)) {
            msgList.add(result.getMsg());
        }
    }

}
