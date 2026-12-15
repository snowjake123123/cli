package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmUserCustomerThresholdService;
import com.huake.erp.crm.vo.req.CrmStorageCapacityCountVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerUpdateAppVo;
import com.huake.erp.crm.vo.resp.CrmStorageCapacityCountRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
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
public class CrmStorageCapacityAppService {

    @Resource
    private CrmUserCustomerThresholdService crmUserCustomerThresholdService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private SysUserService sysUserService;

    /**
     * 新增时用户库容校验数据
     *
     * @param upsertVo 新增的客户数据
     * @return 是否征程
     */
    public BaseResult<Object> checkStorageCapacity(CrmCustomerUpdateAppVo upsertVo) {
        // 分管人的库容校验
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = upsertVo.getCrmCustomerBase().getChargeUsers().stream().map(CrmChargeUser::getUserId).toList();

        // 获取用户的库容信息
        List<CrmUserCustomerThreshold> userThresholdList = getUserThresholdList(userIds);
        CrmStorageCapacityCountVo crmStorageCapacityCountVo = new CrmStorageCapacityCountVo();
        crmStorageCapacityCountVo.setOrgId(user.getOrgId());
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
        String msg = String.format(customerScClosedMessage.getMessage(), userNames);
        return BaseResult.ofFail(customerScClosedMessage.getCode(), msg);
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

}
