package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmGuidingSuggestionMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.req.CrmGuidingSuggestionRedFlagReqVo;
import com.huake.erp.crm.vo.req.CrmGuidingSuggestionReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmGuidingSuggestionDetailVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.business.CrmI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupSourceAccessService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 客户指导建议表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Service
public class CrmGuidingSuggestionService extends ServiceImpl<CrmGuidingSuggestionMapper, CrmGuidingSuggestion> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmGuidingSuggestionChargeUserService crmGuidingSuggestionChargeUserService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmFollowupSourceAccessService sourceAccessService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;


    /**
     * 客户指导建议记录新增
     *
     * @param suggestion 参数
     * @return 返回结果
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CrmGuidingSuggestionReqVo suggestion) {
        // 校验基础数据
        BaseResult<Object> result = checkBaseData(suggestion.getCustomerId());
        if (Objects.nonNull(result)) {
            return result;
        }
        suggestion.setThemeI18n(CrmI18nParamUtil.getGuidingSuggestion(SecurityUtil.getUser().getRealName()));
        // 添加指导建议
        save(suggestion);
        // 新增指导建议分管人信息
        crmGuidingSuggestionChargeUserService.upsert(suggestion.getSuggestionId(), suggestion.getUserIdList());
        // 记录可分页的指导建议来源事项，来源主键保证重复事件幂等。
        crmFollowedUpCommonService.recordGuideSuggestion(suggestion);
        // 发送消息
        handleMessage(suggestion);
        return BaseResult.ofSuccess();
    }

    /**
     * 当前用户是否可以给客户增加指导建议
     *
     * @param customerId 客户id
     * @return 可以指导的分管人集合
     */
    public BaseResult<Object> canGuide(Long customerId) {
        // 校验基础数据
        BaseResult<Object> result = checkBaseData(customerId);
        if (Objects.nonNull(result)) {
            return result;
        }
        List<Long> crmChargeUserIds = getChargeUserIdByCustomer(customerId);
        // 获取用户信息
        return BaseResult.ofSuccess(sysUserService.getUserByIds(crmChargeUserIds));
    }

    /**
     * 根据指导建议id获取记录信息
     *
     * @param suggestionId 指导建议id
     * @return 返回结果
     */
    public BaseResult<CrmGuidingSuggestionDetailVo> detail(Long suggestionId) {
        CrmGuidingSuggestion crmGuidingSuggestion = getById(suggestionId);
        if (Objects.isNull(crmGuidingSuggestion)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_GUIDING_SUGGESTION_NOT_EXISTS);
        }

        sourceAccessService.requireReadable(suggestionId, 3);
        CrmGuidingSuggestionDetailVo result = new CrmGuidingSuggestionDetailVo();
        BeanUtil.copyProperties(crmGuidingSuggestion, result);
        i18nConverter.convertData(Collections.singletonList(result), CrmGuidingSuggestionDetailVo::getThemeI18n,
                CrmGuidingSuggestionDetailVo::setTheme, UserLocaleContextHolder.getLocale().getLanguage());

        result.setChargeUserList(crmGuidingSuggestionChargeUserService.getChargeUserBySuggestionId(suggestionId));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户指导建议-编辑
     *
     * @param suggestion 指导建议
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(CrmGuidingSuggestionReqVo suggestion) {
        CrmGuidingSuggestion guidingSuggestion = getById(suggestion.getSuggestionId());
        if (Objects.isNull(guidingSuggestion)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_GUIDING_SUGGESTION_NOT_EXISTS);
        }
        // 校验指导建议是否属于当前客户
        validationGuiding(guidingSuggestion, suggestion);

        suggestion.setThemeI18n(CrmI18nParamUtil.getGuidingSuggestion(SecurityUtil.getUser().getRealName()));

        // 直接使用 updateById
        CrmGuidingSuggestion update = new CrmGuidingSuggestion();
        update.setContent(suggestion.getContent());
        update.setThemeI18n(suggestion.getThemeI18n());
        update.setSuggestionId(suggestion.getSuggestionId());
        update.setRedFlag(suggestion.getRedFlag());
        updateById(update);
        // 新增指导建议分管人信息
        crmGuidingSuggestionChargeUserService.upsert(suggestion.getSuggestionId(), suggestion.getUserIdList());
        // 同步新增、编辑后的接收人员和活跃原因摘要；已处理建议不会被重新打开。
        crmFollowedUpCommonService.recordGuideSuggestion(suggestion);
        // 发送消息
        handleMessage(suggestion);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> redFlag(CrmGuidingSuggestionRedFlagReqVo flagUpsertVo) {
        baseMapper.update(new LambdaUpdateWrapper<CrmGuidingSuggestion>()
                .set(CrmGuidingSuggestion::getRedFlag, flagUpsertVo.getRedFlag())
                .eq(CrmGuidingSuggestion::getSuggestionId, flagUpsertVo.getSuggestionId()));
        return BaseResult.ofSuccess();
    }

    private void validationGuiding(CrmGuidingSuggestion guidingSuggestion, CrmGuidingSuggestionReqVo suggestionReqVo) {
        if (!Objects.equals(guidingSuggestion.getCustomerId(), suggestionReqVo.getCurrentCustomerId())) {
            throw new ServiceException(CustomerErrorCode.E26303);
        }
    }

    /**
     * 获取客户指导建议中的接收人信息
     *
     * @param customerId 客户id
     * @return 接收人集合
     */
    public BaseResult<List<SysUser>> getRecipient(Long customerId) {
        List<Long> crmChargeUserIds = baseMapper.getRecipientByCustomerId(customerId);
        if (CollUtil.isEmpty(crmChargeUserIds)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        return BaseResult.ofSuccess(sysUserService.getUserByIds(crmChargeUserIds));
    }

    /**
     * 基础数据校验
     *
     * @param customerId 客户id
     */
    private BaseResult<Object> checkBaseData(Long customerId) {
        // 判断客户是否存在
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        // 判断客户是否属于私海
        if (!Objects.equals(customerBase.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_GUIDING_SUGGESTION_STATUS_ERROR);
        }
        return null;
    }

    /**
     * 校验可删除数据的有效性
     *
     * @param customerId 客户id
     * @param removeIds  要删除的数据主键集合
     * @return 是否成功
     */
    public BaseResult<Object> checkData(Long customerId, List<Long> removeIds) {
        if (CollUtil.isEmpty(removeIds) || Objects.isNull(customerId)) {
            return null;
        }
        LambdaQueryWrapper<CrmGuidingSuggestion> lambdaQueryWrapper = new LambdaQueryWrapper<CrmGuidingSuggestion>()
                .select(CrmGuidingSuggestion::getCreateBy)
                .eq(CrmGuidingSuggestion::getCustomerId, customerId)
                .in(CrmGuidingSuggestion::getSuggestionId, removeIds);

        List<CrmGuidingSuggestion> list = list(lambdaQueryWrapper);
        // 判断指导建议是否属于当前客户
        if (!Objects.equals(list.size(), removeIds.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_GUIDING_SUGGESTION_NOT_ONESELF);
        }
        return null;
    }

    /**
     * 根据客户id获取分管人信息
     *
     * @param customerId 客户id
     * @return 返回所需的分管人
     */
    private List<Long> getChargeUserIdByCustomer(Long customerId) {
        List<CrmChargeUserVo> crmChargeUsers =
                crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId));
        return crmChargeUsers.stream().map(CrmChargeUserVo::getUserId).toList();
    }

    /**
     * 删除指导建议
     *
     * @param suggestionIds 指导建议主键集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> suggestionIds) {
        if (CollUtil.isEmpty(suggestionIds)) {
            return;
        }
        // 删除前查出归属客户，删除后刷新客户ES（已删除的指导建议不应再被高级搜索筛选命中）
        List<Long> customerIdList = listByIds(suggestionIds).stream()
                .map(CrmGuidingSuggestion::getCustomerId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        crmFollowedUpCommonService.invalidateGuideSuggestions(suggestionIds);
        removeByIds(suggestionIds);
        crmCustomerEsService.updateCustomerToEs(customerIdList);
    }

    /**
     * 发送指导建议消息
     *
     * @param suggestion 指导建议
     */
    private void handleMessage(CrmGuidingSuggestionReqVo suggestion) {
        // 发送指导建议消息
        SecurityUserInfo user = SecurityUtil.getUser();
        Long customerId = suggestion.getCustomerId();
        Collection<Long> userIds = suggestion.getUserIdList().stream()
                .filter(userId -> !Objects.equals(userId, user.getUserId()))
                .toList();
        if (CollUtil.isEmpty(userIds)) {
            return;
        }

        CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
        String customerCode = customerBase.getCustomerCode();

        Object[] contentParams = {customerCode};
        MessagePushParam pushParam = new MessagePushParam(userIds);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(customerId, BizSourceBillTypeEnum.CUSTOMER, customerCode, customerBase.getCreateBy()));
        MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_GUIDING_SUGGESTIONS_MSG, pushParam);
    }

    /**
     * 通过客户id获取指导意见
     *
     * @param customerIds 客户id集合
     * @return {@link List }<{@link CrmGuidingSuggestion }>
     */
    public List<CrmGuidingSuggestion> getByCustomerIds(List<Long> customerIds) {
        return baseMapper.getByCustomerIds(customerIds);
    }

    /**
     * 根据客户id 删除指导建议
     *
     * @param customerIds 客户id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }

        LambdaQueryWrapper<CrmGuidingSuggestion> queryWrapper = new LambdaQueryWrapper<CrmGuidingSuggestion>()
                .select(CrmGuidingSuggestion::getSuggestionId)
                .in(CrmGuidingSuggestion::getCustomerId, customerIds);
        List<CrmGuidingSuggestion> records = list(queryWrapper);
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> suggestionIds = records.stream().map(CrmGuidingSuggestion::getSuggestionId).toList();
        // 删除指导建议
        crmFollowedUpCommonService.invalidateGuideSuggestions(suggestionIds);
        removeByIds(suggestionIds);

        // 删除指导建议接收人信息
        crmGuidingSuggestionChargeUserService.deleteBySuggestionIds(suggestionIds);
    }

    /**
     * 客户指导建议-校验是否属于当前客户
     *
     * @param suggestionId 指导建议ID
     * @param customerId   客户ID
     * @return
     */
    public BaseResult<Boolean> validationGuidingSuggestion(Long suggestionId, Long customerId) {
        CrmGuidingSuggestion guidingSuggestion = getById(suggestionId);
        if (Objects.isNull(guidingSuggestion)) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_GUIDING_SUGGESTION_NOT_EXISTS);
        }
        if (!customerId.equals(guidingSuggestion.getCustomerId())) {
            return BaseResult.ofSuccess(false);
        }
        return BaseResult.ofSuccess(true);
    }

}
