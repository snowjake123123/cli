package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveBatchRecoverUpsertVo;
import com.huake.erp.common.vo.ArchiveDelVo;
import com.huake.erp.common.vo.ArchiveOperateContext;
import com.huake.erp.common.vo.ArchiveUpsertVo;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.dao.CrmMonitorMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.entity.CrmStatOperationRecord;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.service.es.CrmPrivateEsService;
import com.huake.erp.crm.service.es.CrmPrivateOpenEsService;
import com.huake.erp.crm.service.es.CrmRecycleEsService;
import com.huake.erp.crm.vo.req.CrmAvailableChargeUserVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBasePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseRecyclePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.req.CrmDelVo;
import com.huake.erp.crm.vo.req.CrmReleaseReqVo;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeOrderAddressVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInfoForEnquiryVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerRespBaseVo;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRespVo;
import com.huake.erp.crm.vo.resp.CrmPaymentAccountVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.follower.service.FollowerPermissionService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysEditRecordService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.req.SysUsersOwnerPermissionDataVo;
import com.huake.erp.user.vo.resp.CurrUserOrgRespVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户服务
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonCustomer")
@FileObjTypeData(objType = {FileObjTypeEnum.CRM_CUSTOMER_ATTACHMENT, FileObjTypeEnum.CRM_CONTACT_RECORD_MAIN_BODY})
public class CrmCustomerBaseService extends ServiceImpl<CrmCustomerBaseMapper, CrmCustomerBase> implements ICommonPrintService, IFileObjService {
    /**
     * 线索聚合导入进入公海池原因。
     */
    private static final String OPEN_POOL_REASON_CLUE_AGGREGATION_IMPORT = "线索聚合导入";

    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysBankAccountService crmBankAccountService;
    @Resource
    private CrmConsigneeAddressService crmConsigneeAddressService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmCommentService crmCommentService;
    @Resource
    private CrmBillingInfoService crmBillingInfoService;
    @Resource
    private CrmAttachmentService crmAttachmentService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private CrmCustomerCacheService crmCustomerCacheService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmStatOperationRecordService crmStatOperationRecordService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private CrmCustomerDetailAuthorityService crmCustomerDetailAuthorityService;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmFollowupOrderService crmFollowupOrderService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private CrmContactRecordService crmContactRecordService;
    @Resource
    private BizSaleOrderService bizSaleOrderService;
    @Resource
    private CrmPrivateEsService crmPrivateEsService;
    @Resource
    private CrmFollowupQueryService crmFollowupQueryService;
    @Resource
    private CrmPrivateOpenEsService crmPrivateOpenEsService;
    @Resource
    private CrmMonitorMapper crmMonitorMapper;
    @Resource
    private CrmRecycleEsService crmRecycleEsService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private CrmGuidingSuggestionService crmGuidingSuggestionService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;
    @Resource
    private CrmOperationRecordService crmOperationRecordService;
    @Resource
    private CrmOperationRecordLogService crmOperationRecordLogService;
    @Resource
    private CrmOpenPoolDeptRelationService crmOpenPoolDeptRelationService;
    @Resource
    private SysEditRecordService sysEditRecordService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private CrmCustomerBaseTransactionService crmCustomerBaseTransactionService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private CrmCustomerConflictConfigService customerConflictConfigService;

    private static void pushReleaseMessage(CrmReleaseReqVo crmReleaseReqVo, CrmCustomerBase crmCustomerBase, SecurityUserInfo user, Collection<Long> intersectionUserIds, Long customerId) {
        // 发送手动释放消息
        Object[] contentParams = {crmCustomerBase.getCustomerCode(), crmReleaseReqVo.getReason(), user.getRealName()};
        MessagePushParam pushParam = new MessagePushParam(intersectionUserIds);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(customerId, BizSourceBillTypeEnum.CUSTOMER, crmCustomerBase.getCustomerCode(), crmCustomerBase.getCreateBy()));
        MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_MANUAL_RELEASE_MSG, pushParam);
    }

    private static LambdaUpdateWrapper<CrmChargeUser> buildLambdaWrapper(CrmReleaseReqVo crmReleaseReqVo, Long customerId, SecurityUserInfo user) {
        //构建修改wrapper对象
        LambdaUpdateWrapper<CrmChargeUser> chargeUserUpdateWrapper = new LambdaUpdateWrapper<>();
        chargeUserUpdateWrapper.eq(CrmChargeUser::getCustomerId, customerId);
        chargeUserUpdateWrapper.set(CrmChargeUser::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
        chargeUserUpdateWrapper.set(CrmChargeUser::getFollowedUp, Boolean.FALSE);
        chargeUserUpdateWrapper.set(CrmChargeUser::getFollowedUpReason, StringUtils.EMPTY);
        chargeUserUpdateWrapper.set(CrmChargeUser::getReleaseDate, new Date());
        chargeUserUpdateWrapper.set(CrmChargeUser::getFreeReason, crmReleaseReqVo.getReason());
        chargeUserUpdateWrapper.set(CrmChargeUser::getUpdateTime, new Date());
        chargeUserUpdateWrapper.set(CrmChargeUser::getUpdateBy, user.getUserId());
        return chargeUserUpdateWrapper;
    }

    /**
     * 客户模板打印
     *
     * @param model 参数
     * @return 需要打印的数据
     */
    @Override
    public Object getPrintData(PrintModel model) {
        if (Objects.isNull(model.getPrintCustomerId()) || model.getPrintCustomerId() == -1L) {
            return null;
        }
        Map<String, Object> rs = new HashMap<>();
        BaseResult<CrmCustomerVo> customerVoBaseResult = getDetailById(model.getPrintCustomerId());
        if (!customerVoBaseResult.isSuccess()) {
            return null;
        }
        CrmCustomerVo detail = customerVoBaseResult.getData();
        List<CrmConsigneeOrderAddressVo> data = crmConsigneeAddressService
                .getConsigneeOrderAddressByCustomerId(model.getPrintCustomerId()).getData();
        CrmConsigneeOrderAddressVo address = CollUtil.isEmpty(data) ? new CrmConsigneeOrderAddressVo() : data.get(0);
        rs.put("detail", detail);
        rs.put("address", address);
        if (Objects.nonNull(model.getPrintCustomerContactId()) && model.getPrintCustomerContactId() != -1) {
            SysContactVo c = sysContactService.getContactOne(model.getPrintCustomerContactId()).getData();
            rs.put("contact", c);
        }
        return rs;
    }

    /**
     * 增加客户
     *
     * @param upsertVo 客户信息
     * @return 新增客户返回的条数
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.ADD)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CrmCustomerUpsertVo upsertVo) {
        RecordTimeUtil.task("新增客户任务");
        RecordTimeUtil.start("客户编码生成并校验");
        SecurityUserInfo user = SecurityUtil.getUser();
        // 切换用户场景下，创建人应使用原始用户
        SecurityUserInfo originalUser = Objects.nonNull(user.getOriginalUser()) ? user.getOriginalUser() : user;
        CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
        BeanUtil.copyProperties(upsertVo.getCrmCustomerBase(), crmCustomerBase);
        crmCustomerBase.setCustomerId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CUSTOMER_PROFILES, BizSourceBillTypeEnum.CUSTOMER,
                crmCustomerBase.getCustomerId(), crmCustomerBase.getCustomerCode(), user.getOrgId(), user.getTenantId());
        crmCustomerBase.setCustomerCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户基础数据校验");
        // 数据校验
        BaseResult<Object> objectBaseResult = checkBasic(upsertVo, user);
        if (Objects.nonNull(objectBaseResult)) {
            return objectBaseResult;
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户库容校验");
        // 库容校验
        objectBaseResult = crmStorageCapacityService.checkStorageCapacity(upsertVo);
        if (Objects.nonNull(objectBaseResult)) {
            return BaseResult.ofFail(CommonConstants.NOT_TRANSLATE_CODE, objectBaseResult.getMsg());
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户基础信息新增");
        Date date = new Date();
        crmCustomerBase.setOrgId(user.getOrgId());
        crmCustomerBase.setCreateTime(date);
        crmCustomerBase.setCreateName(originalUser.getRealName());
        // 后期需要调整成调用接口来访问
        baseMapper.insert(crmCustomerBase);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户明细新增");
        // 新增客户明细
        Long customerId = crmCustomerBase.getCustomerId();
        upsertVo.getCrmCustomerDetail().setCustomerId(customerId);
        crmCustomerDetailService.insert(upsertVo.getCrmCustomerDetail(), user);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户分管人新增");
        // 新增分管人信息
        crmChargeUserService.insert(customerId, upsertVo.getCrmCustomerBase().getChargeUsers(), date);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户其他单据处理");
        // 其他单据处理
        handlerOtherInfo(customerId, upsertVo, false);
        // 保存客户标签
        crmCustomerTagService.buildAndSaveAll(customerId, upsertVo.getCrmCustomerBase().getCustomerTags(), user);
        CrmCustomerInsertRespVo result = new CrmCustomerInsertRespVo();
        result.setCustomerId(customerId);
        result.setCustomerCode(upsertVo.getCrmCustomerBase().getCustomerCode());
        result.setCustomerName(upsertVo.getCrmCustomerBase().getCustomerName());
        result.setCreateName(originalUser.getRealName());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("更新档案完善率");
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                Collections.singletonList(customerId), CrmCompletionRateEnum.CUSTOMER_INSERT);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户附件处理");
        //客户附件处理
        sysFileService.updateFileRelated(upsertVo.getFileReq(), null);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(result);
    }

    /**
     * 线索聚合导入新增客户前判重。
     *
     * @param upsertVo 客户信息
     * @param user     执行人
     * @return 判重结果
     */
    public BaseResult<Object> checkAggregationCustomerDuplicate(CrmCustomerUpsertVo upsertVo, SecurityUserInfo user) {
        BaseResult<Object> result = checkCustomerUniquenessData(upsertVo, user);
        if (Objects.nonNull(result)) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 线索聚合导入新增客户
     *
     * @param upsertVo         客户信息
     * @param user             执行人
     * @param customerStatus   客户状态
     * @param publicDeptIds    公海部门
     * @param customerSourceId 客户来源ID
     * @param operationReason  操作记录原因
     * @return 新增结果
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.ADD)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CrmCustomerInsertRespVo> insertAggregationCustomer(CrmCustomerUpsertVo upsertVo,
                                                                         SecurityUserInfo user,
                                                                         Integer customerStatus,
                                                                         List<Long> publicDeptIds,
                                                                         Long customerSourceId,
                                                                         String operationReason) {
        SecurityUserInfo originalUser = Objects.nonNull(user.getOriginalUser()) ? user.getOriginalUser() : user;
        CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
        BeanUtil.copyProperties(upsertVo.getCrmCustomerBase(), crmCustomerBase);
        crmCustomerBase.setCustomerId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CUSTOMER_PROFILES, BizSourceBillTypeEnum.CUSTOMER,
                crmCustomerBase.getCustomerId(), crmCustomerBase.getCustomerCode(), user.getOrgId(), user.getTenantId());
        crmCustomerBase.setCustomerCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        crmCustomerBase.setCustomerStatus(customerStatus);
        crmCustomerBase.setCustomerSource(customerSourceId);

        BaseResult<Object> result = checkCustomerUniquenessData(upsertVo, user);
        if (Objects.nonNull(result)) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }

        if (!Objects.equals(customerStatus, CustomerStatusEnum.PUBLIC.getValue())) {
            boolean userResult = crmCustomerBaseTwoService.checkUser(upsertVo.getCrmCustomerBase().getChargeUsers()
                    .stream().map(CrmChargeUser::getUserId).toList());
            if (!userResult) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS);
            }
            result = checkBasicUser(upsertVo.getCrmCustomerBase());
            if (Objects.nonNull(result)) {
                return BaseResult.ofFail(result.getCode(), result.getMsg());
            }
            result = crmStorageCapacityService.checkStorageCapacity(upsertVo);
            if (Objects.nonNull(result)) {
                return BaseResult.ofFail(CommonConstants.NOT_TRANSLATE_CODE, result.getMsg());
            }
        }

        Date now = new Date();
        crmCustomerBase.setOrgId(user.getOrgId());
        crmCustomerBase.setCreateTime(now);
        crmCustomerBase.setCreateBy(originalUser.getUserId());
        crmCustomerBase.setCreateName(originalUser.getRealName());
        baseMapper.insert(crmCustomerBase);

        Long customerId = crmCustomerBase.getCustomerId();
        upsertVo.getCrmCustomerDetail().setCustomerId(customerId);
        crmCustomerDetailService.insert(upsertVo.getCrmCustomerDetail(), user);
        if (Objects.equals(customerStatus, CustomerStatusEnum.PUBLIC.getValue())) {
            crmOpenPoolService.insert(customerId, OPEN_POOL_REASON_CLUE_AGGREGATION_IMPORT, now);
            if (CollUtil.isNotEmpty(publicDeptIds)) {
                crmOpenPoolService.batchModifyDept(Collections.singletonList(customerId), publicDeptIds);
            }
        } else {
            crmChargeUserService.insert(customerId, upsertVo.getCrmCustomerBase().getChargeUsers(), now);
        }
        handlerOtherInfo(customerId, upsertVo, false);
        crmCustomerTagService.buildAndSaveAll(customerId, upsertVo.getCrmCustomerBase().getCustomerTags(), user);
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                Collections.singletonList(customerId), CrmCompletionRateEnum.CUSTOMER_INSERT);
        sysFileService.updateFileRelated(upsertVo.getFileReq(), null);
        saveAggregationCustomerOperationRecord(crmCustomerBase, originalUser, user, now, operationReason);

        CrmCustomerInsertRespVo insertRespVo = new CrmCustomerInsertRespVo();
        insertRespVo.setCustomerId(customerId);
        insertRespVo.setCustomerCode(crmCustomerBase.getCustomerCode());
        insertRespVo.setCustomerName(crmCustomerBase.getCustomerName());
        insertRespVo.setCreateName(originalUser.getRealName());
        return BaseResult.ofSuccess(insertRespVo);
    }

    /**
     * 保存聚合导入客户操作记录。
     */
    private void saveAggregationCustomerOperationRecord(CrmCustomerBase crmCustomerBase,
                                                        SecurityUserInfo originalUser,
                                                        SecurityUserInfo user,
                                                        Date now,
                                                        String operationReason) {
        if (Objects.isNull(crmCustomerBase) || StrUtil.isBlank(operationReason)) {
            return;
        }
        CrmOperationRecord operationRecord = new CrmOperationRecord();
        operationRecord.setId(IdWorker.getId(operationRecord));
        operationRecord.setCustomerId(crmCustomerBase.getCustomerId());
        operationRecord.setCustomerCode(crmCustomerBase.getCustomerCode());
        operationRecord.setUserId(originalUser.getUserId());
        operationRecord.setUserName(originalUser.getRealName());
        operationRecord.setTypeValue(OperateTypeEnum.ADD.getValue());
        operationRecord.setType(OperateTypeEnum.ADD.getOperateType());
        operationRecord.setReason(operationReason);
        operationRecord.setOperationTime(now);
        operationRecord.setOrgId(user.getOrgId());
        operationRecord.setTenantId(user.getTenantId());
        crmOperationRecordService.getBaseMapper().saveOne(operationRecord);
    }

    /**
     * 根据客户id获取客户信息
     *
     * @param customerId 客户主键id
     * @return 客户信息
     */
    public BaseResult<CrmCustomerVo> getDetailById(Long customerId) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        if (null == crmCustomerBase || !Objects.equals(crmCustomerBase.getOrgId(), SecurityUtil.getCurrentOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        CrmCustomerVo result = getBaseInfo(crmCustomerBase);
        // 获取客户明细信息
        result.setCrmCustomerDetail(crmCustomerDetailService.getCustomerDetailByCustomerId(customerId));
        // 获取客户分管人信息
        result.setCrmChargeUsers(crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId)));
        // 获取客户标签
        result.setCustomerTags(crmCustomerTagService.getCustomerTagsByCustomerIds(Collections.singletonList(customerId)));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取客户基础信息
     *
     * @param customerId 客户id
     * @return 客户基础信息
     */
    public BaseResult<CrmCustomerVo> getBaseById(Long customerId) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        // 客户属于其它组织时按无数据处理，避免用其它组织的客户id查看数据
        if (null == crmCustomerBase || !Objects.equals(crmCustomerBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        // 设置客户基本信息
        CrmCustomerVo result = getBaseInfo(crmCustomerBase);
        // 获取客户分管人信息
        result.setCrmChargeUsers(crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId)));
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<CrmPaymentAccountVo> getPaymentInfoById(Long customerId) {
        CrmPaymentAccountVo result = new CrmPaymentAccountVo();
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        // 客户属于其它组织时按无数据处理，避免用其它组织的客户id查看数据
        if (Objects.isNull(crmCustomerBase) || !Objects.equals(crmCustomerBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        CrmCustomerDetailRespVo detailRespVo = crmCustomerDetailService.getCustomerDetailByCustomerId(customerId);
        if (Objects.isNull(detailRespVo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        result.setPaymentName(crmCustomerBase.getCustomerName());
        result.setPaymentCountry(Long.valueOf(detailRespVo.getCountryId()));
        result.setPaymentCountryName(detailRespVo.getCountryName());
        // 付款账户
        List<SysBankAccount> accountList = crmBankAccountService.getBankAccountsByCustomerIds(CollUtil.toList(customerId));
        if (CollUtil.isNotEmpty(accountList)) {
            SysBankAccount data = new SysBankAccount();
            if (accountList.size() == 1) {
                data = accountList.get(0);
            } else {
                for (SysBankAccount account : accountList) {
                    if (Objects.equals(account.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
                        data = account;
                        break;
                    }
                }
            }
            result.setPaymentAccountId(data.getAccountId());
            result.setPaymentAccount(data.getBankAccount());
            result.setPaymentBank(data.getBankName());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据客户id获取客户名称
     * <p>
     * 注意：仅按主键查询（delete_flag = 0），<b>不做客户状态过滤</b>。
     * 客户掉入公海/客户池/黑名单只改 customer_status，客户行与名称依然有效，
     * 因此本方法可用于单据冗余名称（如付款名称、客户名称快照）的兜底回填，
     * 避免因客户掉公海导致名称取不到而展示为空或雪花ID。
     *
     * @param customerId 客户主键id
     * @return 客户名称，入参为空或客户不存在时返回 null
     */
    public String getCustomerNameById(Long customerId) {
        if (Objects.isNull(customerId)) {
            return null;
        }
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        return Objects.isNull(crmCustomerBase) ? null : crmCustomerBase.getCustomerName();
    }

    /**
     * 获取客户列表分页数据
     *
     * @param crmCustomerBasePageSel 分页查询条件
     * @param filterAuth             是否过滤权限
     * @return 分页返回的客户数据
     */
    @Cacheable(cacheNames = "customer:pageCrmCustomerBase", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public BaseResult<Page<CrmCustomerListVo>> pageCrmCustomerBase(CrmCustomerBasePageSelVo crmCustomerBasePageSel,
                                                                   Boolean filterAuth) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Boolean.TRUE.equals(filterAuth)) {
            List<Long> authCustomerIds = this.getAuthCustomerIds(user, crmCustomerBasePageSel);
            if (CollUtil.isEmpty(authCustomerIds)) {
                return BaseResult.ofSuccess(new Page<>());
            }
            crmCustomerBasePageSel.setCustomerIds(authCustomerIds);
        }
        crmCustomerBaseTwoService.setPageParam(crmCustomerBasePageSel);
        Page<CrmCustomerListVo> page = new Page<>(crmCustomerBasePageSel.getPageNum(),
                crmCustomerBasePageSel.getPageSize());
        Page<CrmCustomerListVo> crmCustomerListVoPage = baseMapper.pageCustomer(page, crmCustomerBasePageSel);
        handlerPageResult(crmCustomerListVoPage.getRecords());
        // 全部客户获取客户部门信息
        setDeptNam(crmCustomerBasePageSel, filterAuth, crmCustomerListVoPage.getRecords());
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }

    /**
     * 获取客户列表分页数据
     *
     * @param pageSelVo 分页查询条件
     * @return 分页返回的客户数据
     */
    public BaseResult<Page<CrmCustomerListVo>> dynamicDataPage(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        // 设置查询数据范围信息（含高级搜索周期筛选的 rangeType 换算，见 setPageParam）
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(pageSelVo);
        if (followupQuery) {
            // 待跟进分页按服务端数据范围查询，不接受请求体中的权限绕过开关。
            pageSelVo.setIgnorePermission(false);
        }
        Page<CrmCustomerListVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        if (setParamUserIds(pageSelVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<CrmCustomerListVo> crmCustomerListVoPage;
        List<CrmCustomerListVo> records;
        if (dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(pageSelVo)) {
            crmCustomerListVoPage = crmPrivateEsService.pageCustomerFromEs(pageSelVo);
            records = crmCustomerListVoPage.getRecords();
            handlerPageForEsResult(records);
            if (followupQuery) {
                crmFollowupQueryService.fillPageReleaseDates(pageSelVo, records);
            }
        } else {
            crmCustomerListVoPage = baseMapper.dynamicDataPage(page, pageSelVo);
            records = crmCustomerListVoPage.getRecords();
            handlerPageResult(records);
        }

        // 公用任务补充数据
        if (CollUtil.isNotEmpty(records)) {
            // 全部客户获取客户部门信息
            setDeptNam(pageSelVo, Boolean.FALSE, crmCustomerListVoPage.getRecords());
            CrmCommonParamService.handlerReleaseData(pageSelVo.getReleaseHighSea(), crmCustomerListVoPage.getRecords());
            if (followupQuery) {
                Map<Long, CrmFollowupSummaryRespVo> summaries =
                        crmFollowupQueryService.summaryByCustomer(pageSelVo,
                                records.stream().map(CrmCustomerListVo::getCustomerId).toList());
                records.forEach(record -> record.setFollowupSummary(summaries.getOrDefault(
                        record.getCustomerId(), new CrmFollowupSummaryRespVo())));
            }
            // 设置当前操作人收藏信息
            setFavourite(records);
            i18nConverter.convertData(records, CrmCustomerListVo::getFollowedUpReasonI18n,
                    CrmCustomerListVo::setFollowedUpReason, UserLocaleContextHolder.getLocale().getLanguage());
        }
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }

    /**
     * 查询私海团队客户与当前用户可见的公海客户。
     *
     * @param pageSelVo 查询条件
     * @return 合并后的客户分页数据
     */
    public BaseResult<Page<CrmCustomerListVo>> privateAndOpenPage(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        // 私海固定查询团队范围，公海范围由当前用户的数据权限和公海部门权限共同决定。
        pageSelVo.setType(2);
        pageSelVo.setPrivateOpenPageQuery(Boolean.TRUE);
        pageSelVo.setExcludeSuperviseFilter(Boolean.TRUE);
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        // 客户列表前端使用 searchKey，ES 通用查询使用 keyword，这里统一两种查询实现的输入口径。
        if (StrUtil.isBlank(pageSelVo.getKeyword()) && StrUtil.isNotBlank(pageSelVo.getSearchKey())) {
            pageSelVo.setKeyword(pageSelVo.getSearchKey());
        }
        // 公海可见范围需要区分“未限制团队”和“限制团队但用户没有部门”两种空集合语义。
        // 后者必须返回空结果，不能把空集合当成查看全部公海。
        SecurityUserInfo simpleUser = SecurityUtil.getUser();
        Boolean visibleOnlyTeam = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, simpleUser.getOrgId());
        List<Long> visibleOpenDeptIds = Boolean.TRUE.equals(visibleOnlyTeam)
                && !simpleUser.isOrgGeneralManager()
                ? sysDeptService.getAffiliationDeptIdsByUserId(simpleUser.getUserId())
                : Collections.emptyList();
        if (Boolean.TRUE.equals(visibleOnlyTeam) && !simpleUser.isOrgGeneralManager()) {
            if (CollUtil.isNotEmpty(pageSelVo.getDeptIds())) {
                List<Long> selectedOpenDeptIds = pageSelVo.getDeptIds().stream()
                        .filter(visibleOpenDeptIds::contains).distinct().toList();
                // 交集为空时使用不可能的部门 id，不能使用 -99（它在既有 SQL 中代表无部门客户）。
                pageSelVo.setOpenPoolAuthDeptIds(CollUtil.isEmpty(selectedOpenDeptIds)
                        ? List.of(Long.MIN_VALUE) : selectedOpenDeptIds);
            } else {
                pageSelVo.setOpenPoolAuthDeptIds(CollUtil.isEmpty(visibleOpenDeptIds)
                        ? List.of(Long.MIN_VALUE) : visibleOpenDeptIds);
            }
        } else {
            // 未开启团队可见限制时，保留前端部门筛选；为空表示可见全部公海。
            pageSelVo.setOpenPoolAuthDeptIds(pageSelVo.getDeptIds());
        }

        // 将部门/人员筛选转换为私海分管人条件。无匹配人员时只排除私海，仍保留可见公海分支。
        if (setParamUserIds(pageSelVo)) {
            pageSelVo.setChargeUserIds(List.of(NullDefaultConstants.NULL_LONG));
        }

        Page<CrmCustomerListVo> page;
        if (dictTypeService.selectEsEnabledDictData()) {
            page = crmPrivateOpenEsService.pageCustomerFromEs(pageSelVo);
            handlerPageForEsResult(page.getRecords());
        } else {
            page = crmMonitorMapper.privateAndOpenPage(
                    new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize()), pageSelVo);
            handlerPageResult(page.getRecords());
        }
        if (CollUtil.isNotEmpty(page.getRecords())) {
            setDeptNam(pageSelVo, Boolean.FALSE, page.getRecords());
            CrmCommonParamService.handlerReleaseData(pageSelVo.getReleaseHighSea(), page.getRecords());
            setFavourite(page.getRecords());
            i18nConverter.convertData(page.getRecords(), CrmCustomerListVo::getFollowedUpReasonI18n,
                    CrmCustomerListVo::setFollowedUpReason, UserLocaleContextHolder.getLocale().getLanguage());
        }
        return BaseResult.ofSuccess(page);
    }

    public void setFavourite(List<CrmCustomerListVo> records) {
        List<Long> crmIds = records.stream().map(CrmCustomerListVo::getCustomerId).toList();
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
     * 设置部门名称 只有全部客户需要,其他的列表无需此数据
     *
     * @param crmCustomerBasePageSel 查询条件
     * @param filterAuth             是否是过滤权限
     * @param records                返回的客户列表
     */
    public void setDeptNam(CrmCustomerBasePageSelVo crmCustomerBasePageSel, Boolean filterAuth,
                           List<CrmCustomerListVo> records) {
        if (BooleanUtil.isTrue(filterAuth) || CollUtil.isEmpty(records)) {
            return;
        }
        Set<Long> userIds = Sets.newHashSet();
        for (CrmCustomerListVo crmCustomerListVo : records) {
            List<CrmChargeUserVo> chargeUsers = crmCustomerListVo.getChargeUsers();
            if (CollUtil.isEmpty(chargeUsers)) {
                continue;
            }
            userIds.addAll(chargeUsers.stream().map(CrmChargeUserVo::getUserId).toList());
        }
        List<SysUserDeptRespVo> userDeptList = sysDeptService
                .getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);
        Map<Long, List<SysUserDeptRespVo>> userDeptMap = userDeptList.stream()
                .collect(Collectors.groupingBy(SysUserDeptRespVo::getUserId));

        for (CrmCustomerListVo crmCustomerListVo : records) {
            crmCustomerListVo.setDeptList(Lists.newArrayList());
            if (CollUtil.isEmpty(crmCustomerListVo.getChargeUsers())) {
                continue;
            }
            for (CrmChargeUserVo chargeUser : crmCustomerListVo.getChargeUsers()) {
                List<SysUserDeptRespVo> sysUserDeptRespVos = userDeptMap.getOrDefault(chargeUser.getUserId(),
                        Lists.newArrayList());
                for (SysUserDeptRespVo sysUserDeptRespVo : sysUserDeptRespVos) {
                    crmCustomerListVo.setDeptList((List<SysDept>) CollUtil.union(crmCustomerListVo.getDeptList(),
                            sysUserDeptRespVo.getDepts()));
                }
            }
            List<SysDept> sysDepts = crmCustomerListVo.getDeptList().parallelStream()
                    .filter(SysDeptService.distinctByDeptId(SysDept::getDeptId))
                    .toList();
            crmCustomerListVo.setDeptList(sysDepts);
        }
    }

    /**
     * 释放客户 当前用户为分管人时，释放自己，当前用户为非分管人时释放下属作为分管人的客户
     *
     * @param customerIds     客户id集合
     * @param crmReleaseReqVo 客户释放数据
     * @return 释放客户的数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> release(List<Long> customerIds, CrmReleaseReqVo crmReleaseReqVo) {
        List<CrmCustomerBase> crmCustomerBases = baseMapper.selectList(new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .eq(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(crmCustomerBases)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        } else if (crmCustomerBases.stream().anyMatch(crmCustomerBase ->
                !Objects.equals(CustomerStatusEnum.NORMAL.getValue(), crmCustomerBase.getCustomerStatus()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_RELEASE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Integer releaseNum = 0;
        List<Long> customerIdList = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId).toList();
        Map<Long, List<CrmChargeUserVo>> chargeUserMap = crmChargeUserService
                .getCrmChargeUserByCustomIds(customerIdList)
                .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        // 需要更新分管人为最后分管人
        List<Long> chargeUserIdList = Lists.newArrayList();
        // 邮件线索需要删除的分管人
        Map<Long, Set<Long>> removeCustomerUserIdMap = new HashMap<>();
        List<CrmStatOperationRecord> insertBatch = Lists.newArrayList();
        Map<Long, Long> customerLastUserIdMap = new HashMap<>();
        Map<Long, String> reasonMap = splicingReason(crmReleaseReqVo.getReason(), customerIdList);
        // 获取当前用户的所有下属用户
        Set<Long> subUserIds = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            Long customerId = crmCustomerBase.getCustomerId();
            List<CrmChargeUserVo> crmChargeUserByCustomId = chargeUserMap.get(customerId);
            if (CollUtil.isEmpty(crmChargeUserByCustomId)) {
                log.error("该客户信息已经没有分管人, 客户id：{}", customerId.toString());
                continue;
            }
            List<Long> chargeUserIds = crmChargeUserByCustomId.stream().map(CrmChargeUser::getUserId).toList();
            //查询该客户其余分管人的释放原因并合并
            String reason = reasonMap.get(customerId);
            LambdaUpdateWrapper<CrmChargeUser> chargeUserUpdateWrapper = buildLambdaWrapper(crmReleaseReqVo, customerId, user);
            //分管人拉黑
            if (chargeUserIds.contains(user.getUserId())) {
                //分管人只有登录用户一人，修改客户状态为公海
                if (chargeUserIds.size() == 1) {
                    // 更新客户为公海客户
                    handlerCustomerOpenPoll(crmCustomerBase, reason, user);
                    chargeUserIdList.add(crmChargeUserByCustomId.get(NumberConstants.ZERO).getId());
                    customerLastUserIdMap.put(customerId, user.getUserId());
                }
                // 邮件线索需要删除的分管人id
                removeCustomerUserIdMap.put(customerId, Sets.newHashSet(user.getUserId()));
                chargeUserUpdateWrapper.eq(CrmChargeUser::getUserId, user.getUserId());
                insertBatch.addAll(getCrmStatOperationRecord(Collections.singletonList(user.getUserId()), crmCustomerBase.getCustomerId(),
                        CustomerStatOperationRecordEnum.RELEASE_CUSTOMER, user));
            } else {
                // 获取当前操作人的直属下级 如果存在可以释放 否则不能释放
                Collection<Long> intersectionUserIds = CollUtil.intersectionDistinct(chargeUserIds, subUserIds);
                if (CollUtil.isEmpty(intersectionUserIds)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_RELEASE_NOT_DIRECT_SUBORDINATE);
                }
                chargeUserUpdateWrapper.in(CrmChargeUser::getUserId, intersectionUserIds);
                insertBatch.addAll(getCrmStatOperationRecord(intersectionUserIds, crmCustomerBase.getCustomerId(),
                        CustomerStatOperationRecordEnum.RELEASE_CUSTOMER, user));

                if (CollUtil.containsAll(intersectionUserIds, chargeUserIds)) {
                    // 更新客户为公海客户
                    handlerCustomerOpenPoll(crmCustomerBase, reason, user);
                    chargeUserIdList.add(crmChargeUserByCustomId.get(NumberConstants.ZERO).getId());
                    customerLastUserIdMap.put(customerId, crmChargeUserByCustomId.get(NumberConstants.ZERO).getUserId());
                }
                // 邮件线索需要删除的分管人id
                removeCustomerUserIdMap.put(customerId, Sets.newHashSet(intersectionUserIds));
                pushReleaseMessage(crmReleaseReqVo, crmCustomerBase, user, intersectionUserIds, customerId);
            }
            crmChargeUserService.update(chargeUserUpdateWrapper);
            releaseNum++;
        }

        // 设置最后的分管人信息
        if (CollUtil.isNotEmpty(chargeUserIdList)) {
            CrmChargeUser chargeUser = new CrmChargeUser();
            chargeUser.setLastPersonCharge(Boolean.TRUE);
            crmChargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, chargeUserIdList);
            // 此处会获取到最后一个分管人的信息，根据分管人信息获取部门信息并与客户绑定关系
            crmOpenPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, user.getOrgId());
        }

        // 客户分管人被剔除后 删除该客户分管人的线索邮件
        crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);
        // 新增客户操作记录
        crmStatOperationRecordService.insertBatch(insertBatch);
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                customerIds, CrmCompletionRateEnum.CUSTOMER_RELEASE);
        return BaseResult.ofSuccess(releaseNum);
    }

    /**
     * 批量删除客户
     *
     * @param crmDel 删除客户信息
     * @return 删除客户的数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> delete(CrmDelVo crmDel, boolean isCheckQuote) {
        CrmCustomerBaseSelVo crmCustomerBaseSelVo = new CrmCustomerBaseSelVo();
        crmCustomerBaseSelVo.setCustomerIds(crmDel.getCustomerIds());
        List<CrmCustomerBase> crmCustomerBases = baseMapper.selectByCrmCustomerBaseDTO(crmCustomerBaseSelVo);
        if (!Objects.equals(crmDel.getCustomerIds().size(), crmCustomerBases.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        // 客户列表删除的时候校验公海客户不能删除 合并的公海客户可以被删除
        if (Objects.nonNull(crmDel.getDeleteType()) && Objects.equals(crmDel.getDeleteType(), NumberConstants.ZERO)) {
            if (crmCustomerBases.stream().anyMatch(o -> !Objects.equals(o.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue()))) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_EXISTS_NORMAL_STATUS_NO_DEL);
            }
        }
        // 判断客户的状态是否已经在回收站了
        if (crmCustomerBases.stream().anyMatch(crm -> Objects.equals(crm.getRecycleType(), RecycleTypeEnum.RECYCLE.getType()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_RECYCLE_STATUS_ERROR);
        }
        if (isCheckQuote) {
            // 校验客户是否被引用
            ErrorCodeModel result = checkQuoteCount(crmDel.getCustomerIds());
            if (Objects.nonNull(result)) {
                return BaseResult.ofFail(result);
            }
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.equals(Boolean.TRUE, crmDel.getAuthority()) && !user.isOrgGeneralManager()) {
            // 只有操作人是删除客户的分管人才能删除客户信息
            List<CrmChargeUserVo> crmChargeUsers =
                    crmChargeUserService.getCrmChargeUserByCustomIds(crmDel.getCustomerIds());
            Map<Long, List<Long>> customerUserMap = crmChargeUsers.stream()
                    .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                            Collectors.mapping(CrmChargeUserVo::getUserId, Collectors.toList())));
            if (customerUserMap.entrySet().stream()
                    .anyMatch(entry -> !entry.getValue().contains(SecurityUtil.getUser().getUserId()))) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_NON_PERSONAL_CLIENTS);
            }
        }
        // 客户放入回收站信息
        CrmCustomerBase crmCustomerBase = new CrmCustomerBaseSelVo();
        crmCustomerBase.setRecycleType(crmDel.getRecycleType());
        if (Objects.equals(crmDel.getRecycleType(), RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType())) {
            crmCustomerDetailService.updateRemarkByCustomerId(crmDel.getCustomerIds());
        }
        crmCustomerBase.setDeleteDate(new Date());
        crmCustomerBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        baseMapper.updateByPrimaryKeySelective(crmCustomerBase, crmDel.getCustomerIds());
        // 删除档案详细信息
        applicationEventPublisher.publishEvent(new ArchiveDelVo(crmDel.getCustomerIds(), BizSourceBillTypeEnum.CUSTOMER));
        return BaseResult.ofSuccess();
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
     * 更新客户明细信息
     *
     * @param upsertVo      客户明细信息
     * @param crmEditDataVo 需要缓存更新的数据
     * @param updatePart    是否部分修改
     * @return 更新客户明细的数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldClass = CrmCustomerBaseVo.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = CrmEditDataVo.class,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public BaseResult<Object> update(CrmCustomerUpsertVo upsertVo, CrmEditDataVo crmEditDataVo, boolean updatePart) {
        RecordTimeUtil.task("修改客户任务");
        // ========== 第一步：所有非事务操作（查询、校验、数据处理）移到事务外 ==========
        RecordTimeUtil.start("查询客户信息");
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(upsertVo.getCrmCustomerBase().getCustomerId());
        ErrorCodeModel errorCode = checkUpdateCustomer(crmCustomerBase);
        if (Objects.nonNull(errorCode)) {
            return BaseResult.ofFail(errorCode);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        RecordTimeUtil.stop();

        RecordTimeUtil.start("处理客户信息");
        log.info("客户信息更新中：{}", crmCustomerBase.getCustomerCode());
        handlerDealStatus(crmCustomerBase, upsertVo.getCrmCustomerBase(), crmEditDataVo);
        upsertVo.getCrmCustomerBase().setCustomerCode(null);
        Long detailId = crmCustomerDetailService.countBasicInfo(crmCustomerBase.getCustomerId());
        if (Objects.isNull(detailId)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_ERROR);
        }
        upsertVo.getCrmCustomerDetail().setDetailId(detailId);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("校验客户信息");
        BaseResult<Object> objectBaseResult = checkBasic(upsertVo, user);
        if (Objects.nonNull(objectBaseResult)) {
            return objectBaseResult;
        }
        // 库容校验
        List<Long> dbChargeUserIds = crmChargeUserService.getAllChargeUserByCustomerId(crmCustomerBase.getCustomerId())
                .stream().map(CrmChargeUser::getUserId).toList();
        List<CrmChargeUser> chargeUsers = upsertVo.getCrmCustomerBase().getChargeUsers();
        List<Long> currentChargeUserIds = chargeUsers.stream().map(CrmChargeUser::getUserId).toList();
        if (!new HashSet<>(dbChargeUserIds).containsAll(currentChargeUserIds)) {
            objectBaseResult = crmStorageCapacityService.checkPersonCharge(upsertVo);
            if (Objects.nonNull(objectBaseResult)) {
                return objectBaseResult;
            }
        }
        RecordTimeUtil.stop();

        // ========== 第二步：封装需要更新的数据库数据（事务外准备） ==========
        RecordTimeUtil.start("封装更新数据");
        CrmCustomerBase crmCustomerBaseUpd = new CrmCustomerBase();
        BeanUtil.copyProperties(upsertVo.getCrmCustomerBase(), crmCustomerBaseUpd);
        crmCustomerBaseUpd.setUpdateBy(user.getUserId());
        Long customerId = crmCustomerBase.getCustomerId();
        List<Long> customerIdList = Collections.singletonList(customerId);
        // 预查询旧分管人（事务外查询，避免事务内耗时）
        List<CrmChargeUserVo> oldCustomerChargeuserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIdList);
        RecordTimeUtil.stop();

        // ========== 第三步：核心数据库更新操作（单独加小事务，原子性保证） ==========
        RecordTimeUtil.start("核心数据更新（事务内）");
        crmCustomerBaseTransactionService.doUpdateInTransaction(crmCustomerBaseUpd, upsertVo, customerId, chargeUsers, updatePart, user, customerIdList, oldCustomerChargeuserList);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(crmEditDataVo);
    }


    /**
     * 校验修改客户信息是否可以修改
     *
     * @param crmCustomerBase 客户基本信息
     * @return 是否可以修改
     */
    private ErrorCodeModel checkUpdateCustomer(CrmCustomerBase crmCustomerBase) {
        if (null == crmCustomerBase) {
            log.info("客户信息更新中：客户信息不存在");
            return CustomerErrorCode.CUSTOMER_NOT_EXIST;
        }
        if (!Objects.equals(crmCustomerBase.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
            log.info("客户信息更新中：客户信息已删除");
            return CustomerErrorCode.CUSTOMER_EXISTS_NORMAL_STATUS_NO_EDIT;
        }
        return null;
    }

    /**
     * 分管人数据校验
     *
     * @param crmCustomerBase 客户基本信息
     * @return 是否有错
     */
    public BaseResult<Object> checkBasicUser(CrmCustomerBaseVo crmCustomerBase) {
        // 判断用户数量是否满足
        Boolean checkUserNumber = crmCustomerBaseTwoService.whetherTheNumberOfPersonsInChargeIsSatisfied(crmCustomerBase.getChargeUsers());
        if (Boolean.FALSE.equals(checkUserNumber)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE);
        }
        return null;
    }

    /**
     * 判断是否可以交接客户
     *
     * @param customerIds 客户id集合
     * @return 是否可以交接自己的客户
     */
    public BaseResult<Object> handedOver(List<Long> customerIds) {
        // 用户对应的库容判断
        List<CrmChargeUserVo> crmChargeUserByCustomId = crmChargeUserService
                .getCrmChargeUserByCustomIds(customerIds);
        // 判断是否可以交接自己自己的客户
        // 交接客户时，是否允许交接自己的客户 0 否 1 是
        // 原分管人存在当前操作人 就属于不能交接自己的客户
        BaseResult<Object> customerHandOverPersonally = crmCustomerBaseTwoService.getHandOverPersonallyResult(crmChargeUserByCustomId);
        if (customerHandOverPersonally != null) {
            return customerHandOverPersonally;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 批量交接时判断是否可以交接客户
     *
     * @param crmCustomerBasePageSelVo 客户查询参数
     * @return 是否可以交接自己的客户
     */
    public BaseResult<Object> batchHandedOver(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        // 判断是否可以交接自己自己的客户
        // 交接客户时，是否允许交接自己的客户 0 否 1 是
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(
                SysParamKeyEnum.CRM_HAND_OVER_PERSONALLY.getParamKey(), SecurityUtil.getUser().getOrgId());
        boolean onePersonInChargeOfTheCustomerJudge = Objects.nonNull(paramSetting)
                ? Boolean.valueOf(paramSetting.getParamValue()) : Boolean.FALSE;
        // 不允许交接自己的客户
        if (!onePersonInChargeOfTheCustomerJudge) {
            // 原分管人存在当前操作人 就属于不能交接自己的客户
            // 设置私海客户可查询范围信息
            crmCustomerBaseTwoService.setPageParam(crmCustomerBasePageSelVo);
            // 全部修改为我的客户
            crmCustomerBasePageSelVo.setType(1);
            Long customerCount = baseMapper.selectCustomerCount(crmCustomerBasePageSelVo);
            if (customerCount > NumberConstants.LONG_ZERO) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_ALLOWED_OWN_CUSTOMERS);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 批量交接客户
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchChangePersonCharge(CrmCustomerHandoverVo crmCustomerHandoverVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        ImportProcess importProcess = importProgressService.start();
        List<Long> userIdList = getUserIds(user);
        Locale locale = UserLocaleContextHolder.getLocale();
        // 执行异步批量修改
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
            HuakeSecurityContextHolder.setContext(user);
            // 从缓存中取出要修改的数据
            String key = RedisDataKeyEnum.CRM_BATCH_CHANGE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), crmCustomerHandoverVo.getEditId());
            try {
                List<Long> customerIds = checkCustomerAndGetCustomerIds(crmCustomerHandoverVo, key, importProcess, userIdList);
                if (CollUtil.isEmpty(customerIds)) {
                    return;
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                // 执行异步批量修改
                Date start = new Date();
                crmCustomerBaseTwoService.customerPrivateHandover(customerIds, crmCustomerHandoverVo, start);
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                log.info("异步批量交接私海信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("crm batch change exception：{}", e.getMessage());
                transactionManager.rollback(status);
            } finally {
                // 删除数据
                RedisUtil.delete(key);
                // 释放锁
                RedisUtil.unlock(lockKey, 1);
                HuakeSecurityContextHolder.clearContext();
                UserLocaleContextHolder.clear();
                // 结束任务
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }


    /**
     * 校验客户信息并且返回需要更新的es数据
     *
     * @param crmCustomerHandoverVo 更新参数
     * @param key                   es存储的customer信息
     * @param importProcess         进度
     * @param userIdList            用户id
     * @return
     */
    private List<Long> checkCustomerAndGetCustomerIds(CrmCustomerHandoverVo crmCustomerHandoverVo, String key, ImportProcess importProcess, List<Long> userIdList) {
        if (!RedisUtil.hasKey(key)) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
        }
        List<Long> customerIds = new ArrayList<>();
        List<Long> element;
        while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
            customerIds.addAll(element);
            // 查询私海客户可查询范围信息
            if (crmCustomerBaseTwoService.checkCustomerCount(element, userIdList)) {
                importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
                importProgressService.setProgress(importProcess);
                return Lists.newArrayList();
            }
        }
        crmCustomerHandoverVo.setCustomerIds(customerIds);
        importProcess.setProgress(10.0);
        importProgressService.setProgress(importProcess);
        // 是否有异常
        boolean hasError = false;
        // 客户校验
        List<String> result = crmCustomerBaseTwoService.checkCustomerInfo(crmCustomerHandoverVo);
        List<ImportValidatorResult> importResultList = importProcess.getImportResultList();
        for (String s : result) {
            importResultList.add(ImportValidatorResult.error(s));
            hasError = true;
        }

        // 客户分管人校验
        // 人员信息挨个校验
        for (CrmChargeUser crmCustomerHandoverVoUser : crmCustomerHandoverVo.getUsers()) {
            CrmCustomerHandoverVo userCheck = new CrmCustomerHandoverVo();
            userCheck.setUsers(Lists.newArrayList(crmCustomerHandoverVoUser));
            userCheck.setCustomerIds(crmCustomerHandoverVo.getCustomerIds());
            result = crmCustomerBaseTwoService.checkUser(userCheck);
            for (String s : result) {
                importResultList.add(ImportValidatorResult.error(s));
                hasError = true;
            }
        }

        if (hasError) {
            importProcess.setIsEnd(true);
            importProcess.setProgress(100.0);
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }

        // 无客户数据停止操作
        if (CollUtil.isEmpty(customerIds)) {
            importProcess.setImportStatus(Boolean.TRUE);
            importProcess.setProgress(100.0);
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }
        return customerIds;
    }

    /**
     * 批量数据更新
     *
     * @param crmCustomerBaseUpd 更新的数据
     * @param ids                主键id
     * @return 返回更新的数量
     */
    public BaseResult<Object> updateByPrimaryKeySelective(CrmCustomerBase crmCustomerBaseUpd, List<Long> ids) {
        return BaseResult.ofSuccess(baseMapper.updateByPrimaryKeySelective(crmCustomerBaseUpd, ids));
    }

    /**
     * 清空回收站
     *
     * @param customerIds 客户主键集合
     * @return 清空回收站数据
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.DEL, fieldName = "customerIds", fieldType = List.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recycleEmpty(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_CHOOSE_TO_CLEAR_CUSTOMERS);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CrmCustomerBaseSelVo crmCustomerBaseSelVo = new CrmCustomerBaseSelVo();
        crmCustomerBaseSelVo.setCustomerIds(customerIds);
        List<CrmCustomerBase> crmCustomerBases = baseMapper.selectByCrmCustomerBaseDTO(crmCustomerBaseSelVo);
        if (!Objects.equals(customerIds.size(), crmCustomerBases.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        // 判断客户的状态是否已经在回收站了
        if (crmCustomerBases.stream()
                .anyMatch(crm -> Objects.equals(crm.getRecycleType(), RecycleTypeEnum.NORMAL.getType()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_RECYCLE_STATUS_NORMAL);
        }

        List<CrmOperationRecord> lastDelRecords = crmOperationRecordService
                .getLastRecordByCustomerIds(customerIds, OperateTypeEnum.DEL.getValue());
        Map<Long, CrmOperationRecord> lastDelRecordMap = CollUtil.isEmpty(lastDelRecords)
                ? new HashMap<>()
                : lastDelRecords.stream().collect(Collectors.toMap(CrmOperationRecord::getCustomerId, Function.identity(), (r1, r2) -> r1));
        List<CrmOperationRecord> permanentDelRecords = new ArrayList<>();
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            CrmOperationRecord operationRecord = new CrmOperationRecord();
            operationRecord.setId(IdWorker.getId(operationRecord));
            operationRecord.setCustomerId(crmCustomerBase.getCustomerId());
            operationRecord.setCustomerCode(crmCustomerBase.getCustomerCode());
            operationRecord.setUserId(user.getUserId());
            operationRecord.setUserName(user.getRealName());
            operationRecord.setTypeValue(OperateTypeEnum.PERMANENT_DEL.getValue());
            operationRecord.setType(OperateTypeEnum.PERMANENT_DEL.getOperateType());
            operationRecord.setReason(lastDelRecordMap.containsKey(crmCustomerBase.getCustomerId())
                    ? lastDelRecordMap.get(crmCustomerBase.getCustomerId()).getReason() : null);
            operationRecord.setOperationTime(new Date());
            operationRecord.setOrgId(user.getOrgId());
            operationRecord.setTenantId(user.getTenantId());
            permanentDelRecords.add(operationRecord);
        }
        crmOperationRecordLogService.insertBatch(permanentDelRecords);

        // 客户编码调整 目前客户的编码以及组织id做了唯一索引 防止后续导入重复编码问题
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            String newCustomerCode = crmCustomerBase.getCustomerCode()
                    .concat(StrPool.DASHED).concat(String.valueOf(System.currentTimeMillis()));
            LambdaUpdateWrapper<CrmCustomerBase> updateWrapper = new LambdaUpdateWrapper<CrmCustomerBase>()
                    .eq(CrmCustomerBase::getCustomerId, crmCustomerBase.getCustomerId())
                    .set(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                    .set(CrmCustomerBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                    .set(CrmCustomerBase::getUpdateTime, new Date())
                    .set(CrmCustomerBase::getCustomerCode, newCustomerCode);
            update(updateWrapper);
        }

        // 执行删除操作
        threadPoolTaskExecutor.execute(() -> {
            // 删除客户明细信息
            crmCustomerDetailService.deleteByCustomerIds(customerIds);
            // 客户分管人信息
            crmChargeUserService.deleteByCustomerIds(customerIds);
            // 删除客户银行账号
            crmBankAccountService.deleteByModuleIdList(customerIds);
            // 删除联系记录
            crmContactRecordService.deleteByCustomerIds(customerIds);
            // 删除指导建议
            crmGuidingSuggestionService.deleteByCustomerIds(customerIds);
            // 删除客户收件地址表
            crmConsigneeAddressService.deleteByCustomerId(customerIds);
            // 删除客户联系人信息表
            sysContactService.deleteByModuleIdList(customerIds);
            // 删除点评
            crmCommentService.deleteByCustomerId(customerIds);
            // 删除客户开票信息
            crmBillingInfoService.deleteByCustomerId(customerIds);
            // 删除客户附件
            crmAttachmentService.deleteFilesByCustomerIds(customerIds);
            // 删除缓存数据
            crmCustomerCacheService.cacheDeleteCustomerByCustomerIds(customerIds);
        });
        return BaseResult.ofSuccess();
    }

    /**
     * 回收站数据还原
     *
     * @param customerIds 客户主键集合
     * @return 还原数据
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> recycleRecovery(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_SELECT_DATA_TO_RECOVER);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        ArrayList<Integer> recycleTypeList = Lists.newArrayList(RecycleTypeEnum.RECYCLE.getType(),
                RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType());
        LambdaQueryWrapper<CrmCustomerBase> lambdaQueryWrapper = new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .eq(CrmCustomerBase::getOrgId, user.getOrgId())
                .in(CrmCustomerBase::getRecycleType, recycleTypeList);
        List<CrmCustomerBase> crmCustomerBases = list(lambdaQueryWrapper);
        if (!Objects.equals(crmCustomerBases.size(), customerIds.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_INCORRECT_STATUS);
        }
        // 判断是否是否存在不能被恢复的客户信息
        if (crmCustomerBases.stream().anyMatch(crm ->
                Objects.equals(crm.getRecycleType(), RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_MERGED_NOT_RECOVERY);
        }
        // 获取客户冲突字段配置
        CrmCustomerConflictConfig conflictConfig = customerConflictConfigService.getConflictConfig(user.getOrgId(), user.getTenantId());
        List<String> conflictFieldsList = conflictConfig.getConflictFieldsList();
        // 校验客户信息
        // 客户基础数据校验
        BaseResult<Object> result = checkCustomerBaseList(crmCustomerBases, conflictFieldsList, user);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 客户详细信息校验
        List<CrmCustomerDetail> detailByCustomerIds = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        for (CrmCustomerDetail detailVo : detailByCustomerIds) {
            if (StrUtil.isNotBlank(detailVo.getCertificatesNo()) || StrUtil.isNotBlank(detailVo.getWebsite())
                    || StrUtil.isNotBlank(detailVo.getTelephone())) {
                CrmCustomerDetailReqVo crmCustomerDetail = new CrmCustomerDetailReqVo();
                crmCustomerDetail.setCustomerId(detailVo.getCustomerId());
                crmCustomerDetail.setWebsite(detailVo.getWebsite());
                crmCustomerDetail.setCertificatesNo(detailVo.getCertificatesNo());
                crmCustomerDetail.setTelephone(detailVo.getTelephone());
                // 客户详细信息校验
                BaseResult<Object> detailResult = crmCustomerDetailService.checkCustomerUniquenessData(crmCustomerDetail, conflictFieldsList, user);
                if (Objects.nonNull(detailResult)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS);
                }
            }
        }
        // 判断库容信息 创建人的创建库容  分管人的分管库容
        result = checkChargeUser(crmCustomerBases);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 校验联系人
        try {
            BaseResult<Object> checkResult = checkContacts(crmCustomerBases, conflictFieldsList, user);
            if (Objects.nonNull(checkResult)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS);
            }
        } catch (Exception e) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS);
        }
        CrmCustomerBase crmCustomerBase = new CrmCustomerBaseSelVo();
        crmCustomerBase.setRecycleType(RecycleTypeEnum.NORMAL.getType());
        crmCustomerBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        baseMapper.updateByPrimaryKeySelective(crmCustomerBase, customerIds);

        // 恢复档案和whatsapp的关联关系
        applicationEventPublisher.publishEvent(new ArchiveBatchRecoverUpsertVo(customerIds, BizSourceBillTypeEnum.CUSTOMER));
        return BaseResult.ofSuccess();
    }

    /**
     * 校验联系人
     *
     * @param crmCustomerBases
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkContacts(List<CrmCustomerBase> crmCustomerBases, List<String> conflictFieldsList, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(crmCustomerBases)) {
            List<Long> customerIds = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId).toList();
            List<SysContactVo> contactVos = sysContactService.getContactAndFieldValueByModuleIds(customerIds);
            if (CollUtil.isNotEmpty(contactVos)) {
                // 再校验所选客户与其他正常客户的联系人联系方式是否重复
                BaseResult<Object> checkResult = sysContactService.customerBatchCheck(contactVos, conflictFieldsList, user);
                if (!checkResult.isSuccess()) {
                    return checkResult;
                }
            }
        }
        return null;
    }

    /**
     * 切面操作记录获取客户数据
     *
     * @param customerIds 客户id集合
     * @return 客户信息
     */
    public List<CrmCustomerBase> getCustomerByCustomerIds(Collection<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<CrmCustomerBase> queryWrapper = new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds);
        // 按是否被回收排序
        return list(queryWrapper).stream().sorted(Comparator.comparing(CrmCustomerBase::getRecycleType)).collect(Collectors.toList());
    }

    /**
     * 查询客户 不包含被合并而进入回收站的客户
     *
     * @param customerIds 客户id集合
     * @return 客户信息
     */
    public List<CrmCustomerBase> getNotContainMergerCustomerByCustomerIds(Collection<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<CrmCustomerBase> queryWrapper = new LambdaQueryWrapper<CrmCustomerBase>()
                .ne(CrmCustomerBase::getRecycleType, RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType())
                .in(CrmCustomerBase::getCustomerId, customerIds);
        // 按是否被回收排序
        return list(queryWrapper).stream().sorted(Comparator.comparing(CrmCustomerBase::getRecycleType)).collect(Collectors.toList());
    }

    /**
     * 切面操作记录获取客户数据
     *
     * @param customerIds 客户id集合
     * @return 客户信息
     */
    public List<CrmCustomerBase> getNormalCustomerByCustomerIds(Collection<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<CrmCustomerBase> queryWrapper = new LambdaQueryWrapper<CrmCustomerBase>()
                .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerCode, CrmCustomerBase::getCustomerStatus)
                .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType())
                .in(CrmCustomerBase::getCustomerId, customerIds);
        return list(queryWrapper);
    }

    /**
     * 回收站列表数据获取
     *
     * @param pageSelVo 查询条件
     * @return 回收站数据
     */
    public BaseResult<Page<CrmCustomerListVo>> recyclePage(CrmCustomerBaseRecyclePageSelVo pageSelVo) {
        setParam(pageSelVo);
        Page<CrmCustomerListVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        Page<CrmCustomerListVo> result;
        if (dictTypeService.selectEsEnabledDictData()) {
            result = crmRecycleEsService.pageCustomerFromEs(pageSelVo, page);
            handlerPageForEsResult(result.getRecords());
        } else {
            result = baseMapper.recyclePage(page, pageSelVo);
            handlerPageResult(result.getRecords());
        }
        // 设置删除原因
        crmCustomerBaseTwoService.handleRecycleDelReason(result.getRecords());
        // 设置当前操作人收藏信息
        if (CollUtil.isNotEmpty(result.getRecords())) {
            setFavouriteStatus(result.getRecords());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 出口订单更新客户成交状态
     *
     * @param customerId 客户id
     * @param orderId 原出口订单主键
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public void updateExportOrderTransactionStatus(Long customerId, Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        log.info("出口订单更新客户成交状态：{}", customerId);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        crmFollowupOrderService.submitted(customerId, orderId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), user.getUserId());
        updateTransactionStatus(customerId);
    }

    /**
     * 内销订单更新客户成交状态
     *
     * @param customerId 客户id
     * @param orderId 原内销订单主键
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public void updateDomesticSalesOrdersTransactionStatus(Long customerId, Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        log.info("内销订单更新客户成交状态：{}", customerId);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        crmFollowupOrderService.submitted(customerId, orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), user.getUserId());
        updateTransactionStatus(customerId);
    }

    /**
     * 跨境订单更新客户成交状态
     *
     * @param customerId 客户id
     * @param orderId 原电商订单主键
     * @param orderType 跨境或在线订单类型
     * @param submitterId 原实际提交人
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public void updateEcommerceOrderTransactionStatus(Long customerId, Long orderId, Integer orderType, Long submitterId) {
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        log.info("跨境订单更新客户成交状态：{}", customerId);
        crmFollowupOrderService.submitted(customerId, orderId, orderType, submitterId);
        updateTransactionStatus(customerId);
    }

    /**
     * 更新客户成交状态为未成交并重算当前期限。
     *
     * @param customerId 客户id
     * @return 是否切换状态并重算期限
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    public boolean updateCustomerNotClosedStatus(Long customerId) {
        // 更新客户为未成交并且新客户
        LambdaUpdateWrapper<CrmCustomerBase> updateWrapper = new LambdaUpdateWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, customerId)
                .eq(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .set(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.UNSETTLED.getDealStatus());
        boolean changed = update(updateWrapper.and(wrapper -> wrapper
                .ne(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.UNSETTLED.getDealStatus())
                .or().isNull(CrmCustomerBase::getDealStatus)));
        if (changed) {
            handlerCrmReleasedDate(customerId);
        }
        return changed;
    }

    /**
     * 判断分管人是否可用
     *
     * @param crmAvailableChargeUserVo 客户以及用户信息
     * @return 分管人是否可用
     */
    public BaseResult<Object> availableChargeUser(CrmAvailableChargeUserVo crmAvailableChargeUserVo) {
        // 按照新用户来判断
        if (CollUtil.isEmpty(crmAvailableChargeUserVo.getUsers())) {
            return BaseResult.ofSuccess();
        }
        CrmCustomerUpsertVo upsertVo = new CrmCustomerUpsertVo();
        CrmCustomerBaseVo crmCustomerBase = new CrmCustomerBaseVo();
        crmCustomerBase.setChargeUsers(crmAvailableChargeUserVo.getUsers());
        crmCustomerBase.setCustomerId(crmAvailableChargeUserVo.getCustomerId());
        crmCustomerBase.setDealStatus(CustomerDealStatusEnum.UNSETTLED.getDealStatus());
        upsertVo.setCrmCustomerBase(crmCustomerBase);
        BaseResult<Object> result;
        if (Objects.isNull(crmAvailableChargeUserVo.getCustomerId())) {
            result = crmStorageCapacityService.checkStorageCapacity(upsertVo);
        } else {
            CrmCustomerBase base = getById(crmAvailableChargeUserVo.getCustomerId());
            if (Objects.isNull(base)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
            }
            crmCustomerBase.setDealStatus(base.getDealStatus());
            // 按照修改用户来判断
            result = crmStorageCapacityService.checkPersonCharge(upsertVo);
        }
        if (Objects.nonNull(result)) {
            return result;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 判断分管人是否可用
     *
     * @param customerId 客户id
     * @return 分管人是否可用
     */
    public List<SysUserListVo> chargeUsers(Long customerId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        List<CrmChargeUserVo> crmChargeUserVoList = crmChargeUserService.getCrmChargeUserByCustomIds(
                Lists.newArrayList(customerId), tenantId, user.getOrgId(), null);
        List<Long> userIds = crmChargeUserVoList.stream().map(CrmChargeUserVo::getUserId).toList();
        // 私海客户获取客户数据
        List<SysUserListVo> sysUserListVoList;
        if (CollUtil.isNotEmpty(userIds)) {
            sysUserListVoList = userQueryService.selectUserListByIds(userIds, user.getOrgId());
        } else {
            // 公海客户按照当前操作人的数据权限进行数据处理
            SysUsersOwnerPermissionDataVo permissionDataVo = new SysUsersOwnerPermissionDataVo();
            permissionDataVo.setOrgId(user.getOrgId());
            sysUserListVoList = userQueryService.selectPermissionUserData(permissionDataVo);
        }
        return sysUserListVoList;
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
     * 获取所有部门信息
     *
     * @param crmCustomerBasePageSel 查询条件
     * @return 返回符合条件的客户部门信息
     */

    public BaseResult<List<SysDept>> getDeptList(CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        crmCustomerBaseTwoService.setPageParam(crmCustomerBasePageSel);
        List<Long> userIds = baseMapper.getDeptLit(crmCustomerBasePageSel);
        return BaseResult.ofSuccess(sysDeptService.getDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds));
    }

    /**
     * 客户其他信息处理
     *
     * @param customerId 客户id
     * @param upsertVo   客户新增/修改数据
     * @param updatePart 是否部分更新
     */
    public void handlerOtherInfo(Long customerId, CrmCustomerUpsertVo upsertVo, boolean updatePart) {
        // 联系人信息处理
        sysContactService.updateCrmContact(customerId, upsertVo.getContactList());
        if (!updatePart) {
            // 收货地址处理
            crmConsigneeAddressService.updateBatch(customerId, upsertVo.getConsigneeAddressList());
            if (CollUtil.isNotEmpty(upsertVo.getBankAccountList())) {
                // 银行账户处理
                crmBankAccountService.updateBatch(customerId, upsertVo.getBankAccountList());
            }
            if (CollUtil.isNotEmpty(upsertVo.getBillingInfoList())) {
                // 开票信息处理
                crmBillingInfoService.upsertBatch(customerId, upsertVo.getBillingInfoList());
            }
        }
        // 存储档案和whatsapp的关联关系
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        ArchiveUpsertVo archiveUpsertVo = new ArchiveUpsertVo(customerId, BizSourceBillTypeEnum.CUSTOMER,
                OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName()));
        log.info("发布档案更新事件: {}", JSON.toJSONString(archiveUpsertVo));
        applicationEventPublisher.publishEvent(archiveUpsertVo);
    }

    public void crmDealStatusRevoke(Long customerId) {
        long count = baseMapper.queryCrmDealOrder(customerId);
        LambdaUpdateWrapper<CrmCustomerBase> updateWrapper = new LambdaUpdateWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, customerId)
                .eq(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (count > 0) {
            // 更新客户为已成交状态并且老客户
            updateWrapper.set(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.CLOSED.getDealStatus());
        } else {
            updateWrapper.set(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.UNSETTLED.getDealStatus());
        }
        update(updateWrapper);
    }

    /**
     * 销售订单提交更新客户成交记录
     *
     * @param customerId 客户id
     */
    private void updateTransactionStatus(Long customerId) {
        CrmCustomerBase customerBase = getById(customerId);
        // 更新客户为已成交状态并且老客户
        LambdaUpdateWrapper<CrmCustomerBase> updateWrapper = new LambdaUpdateWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, customerId)
                .eq(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .set(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.CLOSED.getDealStatus())
                .set(CrmCustomerBase::getUpdateTime, new Date());
        boolean dealStatusChanged = update(updateWrapper.and(wrapper -> wrapper
                .ne(CrmCustomerBase::getDealStatus, CustomerDealStatusEnum.CLOSED.getDealStatus())
                .or().isNull(CrmCustomerBase::getDealStatus)));
        // 个人下单时间由真实提交事实重算，异步回调不能算给执行线程用户。

        // 判断更新成交客户数是否大于已有的分管人可成交的客户数量 如果是给对应的分管人发送消息
        List<CrmChargeUserVo> crmChargeUserList =
                crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId));
        crmStorageCapacityService.handleDealCustomer(customerBase, crmChargeUserList);
        // 成交状态变化才切换全部分管人的适用规则。
        if (dealStatusChanged) {
            handlerCrmReleasedDate(customerId);
        }
    }


    /**
     * 更新客户释放时间
     *
     * @param customerId 客户id
     */
    public void handlerCrmReleasedDate(Long customerId) {
        List<CrmChargeUserVo> crmChargeUserList =
                crmChargeUserService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId));
        List<Long> userIds = crmChargeUserList.stream().map(CrmChargeUserVo::getUserId).toList();
        crmFollowedUpCommonService.updateCalculatedTime(Collections.singletonList(customerId), userIds);
    }

    /**
     * 基础数据校验
     *
     * @param crmCustomerInsert 客户数据新增/修改基础信息校验
     * @return 是否有误
     */
    private BaseResult<Object> checkBasic(CrmCustomerUpsertVo crmCustomerInsert, SecurityUserInfo user) {
        // 客户数据校验
        BaseResult<Object> result = checkCustomerUniquenessData(crmCustomerInsert, user);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 用户数据校验
        boolean userResult = crmCustomerBaseTwoService.checkUser(crmCustomerInsert.getCrmCustomerBase().getChargeUsers()
                .stream().map(CrmChargeUser::getUserId).toList());
        if (!userResult) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS);
        }
        // 用户数据校验
        result = checkBasicUser(crmCustomerInsert.getCrmCustomerBase());
        if (Objects.nonNull(result)) {
            return result;
        }
        return null;
    }

    /**
     * 客户数据唯一性校验
     *
     * @param crmCustomerInsert 客户新增数据
     * @return 是否有错
     */
    private BaseResult<Object> checkCustomerUniquenessData(CrmCustomerUpsertVo crmCustomerInsert, SecurityUserInfo user) {
        CrmCustomerBaseVo customerBase = crmCustomerInsert.getCrmCustomerBase();
        // 获取客户冲突字段配置
        CrmCustomerConflictConfig conflictConfig = customerConflictConfigService.getConflictConfig(user.getOrgId(), user.getTenantId());
        List<String> conflictFieldsList = conflictConfig.getConflictFieldsList();
        // 客户基础数据校验
        BaseResult<Object> result = checkCustomerBase(crmCustomerInsert.getCrmCustomerBase(), conflictFieldsList, user);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 客户详细信息校验
        result = crmCustomerDetailService.checkCustomerUniquenessData(crmCustomerInsert.getCrmCustomerDetail(), conflictFieldsList, user);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 联系人校验
        result = sysContactService.customerBatchCheck(crmCustomerInsert.getContactList(), conflictFieldsList, user);
        if (!result.isSuccess()) {
            return result;
        }
        // 客户收件地址校验
        result = crmConsigneeAddressService.checkUpsertBatch(crmCustomerInsert.getConsigneeAddressList());
        if (Objects.nonNull(result)) {
            return result;
        }
        // 客户开票信息校验
        result = crmBillingInfoService.checkUpsertBatch(customerBase.getCustomerId(),
                crmCustomerInsert.getBillingInfoList());
        if (Objects.nonNull(result)) {
            return result;
        }
        // 客户银行账户校验
        return crmBankAccountService.checkUpsertBatch(crmCustomerInsert.getBankAccountList());
    }

    /**
     * 查询该客户其余分管人的释放原因并合并
     *
     * @param reason      客户释放操作入参
     * @param customerIds 客户信息
     * @return 释放原因
     */
    public Map<Long, String> splicingReason(String reason, List<Long> customerIds) {
        List<CrmChargeUser> crmDeletedChargeUsers = crmChargeUserService.selectReleasedByCustomerIds(customerIds);
        Map<Long, List<CrmChargeUser>> cutomerChargerMap = crmDeletedChargeUsers.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
        Map<Long, String> reasonMap = new HashMap<>();
        for (Long customerId : customerIds) {
            String tempReason = reason;
            List<CrmChargeUser> chargeUsers = cutomerChargerMap.getOrDefault(customerId, new ArrayList<>());
            if (CollUtil.isNotEmpty(chargeUsers)) {
                String oleReason = chargeUsers
                        .stream().map(CrmChargeUser::getFreeReason)
                        .filter(StringUtils::isNotBlank)
                        .collect(Collectors.joining(";"));
                if (CharSequenceUtil.isNotBlank(oleReason)) {
                    tempReason = String.join(";", oleReason, tempReason);
                }
            }
            reasonMap.put(customerId, tempReason);
        }
        return reasonMap;
    }

    /**
     * 设置客户列表所属组织
     *
     * @param crmCustomerListVoPage 客户分页列表数据
     */
    private void setOrgName(List<CrmCustomerListVo> crmCustomerListVoPage) {
        if (CollUtil.isEmpty(crmCustomerListVoPage)) {
            return;
        }
        // 获取组织信息
        String orgName = SecurityUtil.getUser().getOrgList().stream()
                .filter(org -> Objects.equals(org.getOrgId(), SecurityUtil.getUser().getOrgId()))
                .map(CurrUserOrgRespVo::getOrgName).findFirst().orElse(StringUtil.EMPTY_STRING);
        crmCustomerListVoPage.forEach(o -> o.setOrgName(orgName));
    }

    /**
     * 查询当前登录用户 授权范围内用户所分管的客户ids
     *
     * @param user    当前用户
     * @param request 查询条件
     * @return customerIds
     */
    public List<Long> getAuthCustomerIds(SecurityUserInfo user, StatisticCommonReqVo request) {
        // 1、查询当前用户的数据权限范围
        List<Long> userIds = userAuthScopeService.getAuthScopeUserIdsByCondition(user, request);
        // 2、查询查询权限内用户分管的所有客户
        return crmChargeUserService.getCustomerIdsByUserIds(userIds, user.getOrgId());
    }

    /**
     * 更新客户为公海池
     *
     * @param releaseCustomerIds 释放客户ids
     */
    public void updateCustomerOpenPool(List<Long> releaseCustomerIds) {
        if (CollUtil.isEmpty(releaseCustomerIds)) {
            return;
        }
        baseMapper.updateCustomerOpenPool(releaseCustomerIds);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void physicsDeleteBatchIds(List<Long> batchIds) {
        if (CollUtil.isEmpty(batchIds)) {
            return;
        }
        List<CrmCustomerBase> baseList = list(new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, batchIds));
        List<Long> removeCustomerIds = baseList.stream().map(CrmCustomerBase::getCustomerId).toList();
        if (CollUtil.isEmpty(removeCustomerIds)) {
            return;
        }
        // 客戶被业务单据引用了不能被删除
        ErrorCodeModel quoteResult = checkQuoteCount(removeCustomerIds);
        if (Objects.nonNull(quoteResult)) {
            throw new ServiceException(quoteResult);
        }

        // 在删除前先获取orgId用于ES同步
        Long orgId = null;
        if (CollUtil.isNotEmpty(baseList)) {
            orgId = baseList.get(0).getOrgId();
        }

        // 执行物理删除
        baseMapper.physicsDeleteBatchIds(removeCustomerIds);
        crmCustomerDetailService.physicsDeleteByCustomerIds(removeCustomerIds);
        crmChargeUserService.deleteChargeUserByCustomerIds(removeCustomerIds, orgId);
        sysContactService.physicsDeleteByModuleIds(removeCustomerIds);
        crmOpenPoolService.physicsDeleteByCustomerIds(removeCustomerIds);
        crmOpenPoolDeptRelationService.physicsDeleteByCustomerIds(removeCustomerIds);
        sysEditRecordService.deleteByIds(removeCustomerIds, TablePreFixEnum.CRM);
        // 同步ES
        crmCustomerEsService.deleteIdForEsByOrgId(removeCustomerIds, orgId);
    }

    /**
     * 按当前租户和指定组织的客户编码查询客户 ID。
     *
     * @param orgId 组织 ID
     * @param customerCode 客户编码
     * @return 客户 ID，编码不存在时返回 null
     */
    public Long getCustomerIdByCode(Long orgId, String customerCode) {
        CrmCustomerBase customer = getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                .select(CrmCustomerBase::getCustomerId)
                .eq(CrmCustomerBase::getOrgId, orgId)
                .eq(CrmCustomerBase::getCustomerCode, customerCode.trim()));
        return customer == null ? null : customer.getCustomerId();
    }

    /**
     * 详情权限校验
     *
     * @param id       客户档案id
     * @param billType 单据类型（可选，如12=内销订单，13=出口订单，3=采购订单）
     * @param billId   单据ID（可选，订单主键）
     * @return 是否成功
     */
    public BaseResult<CrmCustomerVo> detailPermissionCheck(Long id, Integer billType, Long billId) {
        if (ObjectUtil.isNull(id)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_ID_IS_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(id);
        if (ObjectUtil.isNull(crmCustomerBase) || !Objects.equals(crmCustomerBase.getOrgId(), user.getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess();
        }
        // 权限校验
        ErrorCodeModel authorityErrorCodeModel = crmCustomerDetailAuthorityService.checkAuthority(crmCustomerBase);
        if (Objects.nonNull(authorityErrorCodeModel)) {
            // 原有权限校验不通过时，再检查跟单员权限
            BaseResult<CrmCustomerVo> followerResult = checkFollowerArchivePermission(billType, billId);
            if (followerResult.isSuccess()) {
                return followerResult;
            }
            return BaseResult.ofFail(authorityErrorCodeModel);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 检查跟单员档案查看权限
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @return 权限校验结果
     */
    private BaseResult<CrmCustomerVo> checkFollowerArchivePermission(Integer billType, Long billId) {
        FollowerPermissionService followerPermissionService = SpringUtil.getBean(FollowerPermissionService.class);
        if (!followerPermissionService.isFollowerWithArchivePermission(billType, billId)) {
            return BaseResult.ofFail(CustomerErrorCode.YOU_DO_NOT_HAVE_PERMISSION_TO_VIEW_THE_CURRENT_CUSTOMER);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkSaleOrderCrmAuth(Long customerId) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        if (ObjectUtil.isNull(crmCustomerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (crmCustomerBase.getCustomerStatus() != 0) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_IS_NOT_A_PRIVATE_SEA_CUSTOMER);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!user.isOrgGeneralManager() && !crmCustomerDetailAuthorityService.dynamicPermission(crmCustomerBase, user.getMenuList())) {
            return BaseResult.ofFail(CustomerErrorCode.YOU_DO_NOT_HAVE_PERMISSION_TO_VIEW_THE_CURRENT_CUSTOMER);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 设置用户查询条件
     *
     * @param pageSelVo 查询条件
     * @return 是否成功
     */
    public boolean setParamUserIds(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        List<Long> userIds = CollUtil.isNotEmpty(pageSelVo.getUserIds()) ? (List<Long>) pageSelVo.getUserIds() : pageSelVo.getChargeUserIds();
        if (CollUtil.isNotEmpty(pageSelVo.getDeptIds())) {
            // 根据部门获取人员信息
            userIds = sysDeptService.getUserIdsByDeptIds(pageSelVo.getDeptIds());
            // 无用户数据
            if (pageSelVo.getDeptIds().contains(NullDefaultConstants.NULL_LONG)) {
                userIds.addAll(userQueryService.queryNoDeptUserIds());
            }
            if (CollUtil.isEmpty(userIds)) {
                return true;
            }
        }
        // 分管人为空 部门人员不为空
        if (CollUtil.isEmpty(pageSelVo.getChargeUserIds()) && CollUtil.isNotEmpty(userIds)) {
            pageSelVo.setChargeUserIds(userIds);
        } else if (CollUtil.isNotEmpty(pageSelVo.getChargeUserIds()) && CollUtil.isNotEmpty(userIds)) {
            // 分管人不为空 部门人员不为空 取交集
            Set<Long> intersectionUserId = CollUtil.intersectionDistinct(pageSelVo.getChargeUserIds(), userIds);
            if (CollUtil.isEmpty(intersectionUserId)) {
                return true;
            }
            pageSelVo.setChargeUserIds(Lists.newArrayList(intersectionUserId));
        }
        return false;
    }

    /**
     * 设置页面返回值数据
     *
     * @param records 页面数据
     */
    public void handlerPageForEsResult(List<CrmCustomerListVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        setCustomerTags(records);
        // 设置分管人信息
        setCrmChargeUser(records);
        // 设置成交状态名称
        setDealStatusName(records);
        // 设置所属组织
        setOrgName(records);
        // 未联系天数处理
        for (CrmCustomerListVo r : records) {
            if (Objects.nonNull(r.getContactTime())) {
                r.setDaysNotContacted(DateUtil.between(new Date(), r.getContactTime(), DateUnit.DAY));
            }
        }
        // 设置所属位置
        records.forEach(r -> r.setPosition(CustomerStatusEnum.getLocation(r.getCustomerStatus())));
        // 设置客户详情
        setCrmDetail(records);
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
        setCustomerTags(records);
        // 设置分管人信息
        setCrmChargeUser(records);
        // 设置成交状态名称
        setDealStatusName(records);
        // 设置所属组织
        setOrgName(records);
        // 设置客户详情（国家、备注、关注产品）
        setDetail(records);
        // 未联系天数处理
        for (CrmCustomerListVo r : records) {
            if (Objects.nonNull(r.getContactTime())) {
                r.setDaysNotContacted(DateUtil.between(new Date(), r.getContactTime(), DateUnit.DAY));
            }
        }
        // 设置所属位置
        records.forEach(r -> r.setPosition(CustomerStatusEnum.getLocation(r.getCustomerStatus())));
    }

    private void setFavouriteStatus(List<CrmCustomerListVo> records) {
        List<Long> crmIds = records.stream().map(CrmCustomerListVo::getCustomerId).toList();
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
     * 设置客户详情（国家、备注、关注产品）
     *
     * @param crmCustomerListVoPage 客户分页列表数据
     */
    public void setDetail(List<CrmCustomerListVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerListVo::getCustomerId).toList();
        List<CrmCustomerDetail> details = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        if (CollUtil.isEmpty(details)) {
            return;
        }
        Map<Long, CrmCustomerDetail> detailMap = details.stream()
                .collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, Function.identity()));
        for (CrmCustomerListVo crmCustomerListVo : crmCustomerListVoPage) {
            if (detailMap.containsKey(crmCustomerListVo.getCustomerId())) {
                CrmCustomerDetail detail = detailMap.get(crmCustomerListVo.getCustomerId());
                crmCustomerListVo.setFocusProduct(detail.getFocusProduct());
                crmCustomerListVo.setCountryName(detail.getLangCountryName(UserLocaleContextHolder.getLocale().getLanguage()));
                crmCustomerListVo.setRemarks(detail.getRemarks());
            }
        }
    }

    private void setCustomerTags(List<CrmCustomerListVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerListVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmCustomerListVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    /**
     * 校验客户是否被单据引用
     *
     * @param customerIds 客户id集合
     * @return 是否有错误
     */
    private ErrorCodeModel checkQuoteCount(List<Long> customerIds) {
        // 销售询价单校验
        Integer inquiryCount = bizCommonService.countInquiryCustomer(customerIds);
        if (inquiryCount.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return CustomerErrorCode.CUSTOMER_INQUIRY_QUOTE_ERROR;
        }
        // 销售报价单校验
        Integer purchaseOrderCount = bizCommonService.countQuotationCustomer(customerIds);
        if (purchaseOrderCount.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return CustomerErrorCode.CUSTOMER_INQUIRY_QUOTE_ERROR;
        }
        // 出口订单校验
        Integer exportOrderCount = bizCommonService.countExportOrderCustomer(customerIds);
        if (exportOrderCount.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return CustomerErrorCode.CUSTOMER_INQUIRY_QUOTE_ERROR;
        }
        // 内销订单校验
        Integer domesticOrderCount = bizCommonService.countDomesticOrderCustomer(customerIds);
        if (domesticOrderCount.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return CustomerErrorCode.CUSTOMER_INQUIRY_QUOTE_ERROR;
        }
        return null;
    }

    /**
     * 获取客户明细返回数据
     *
     * @param crmCustomerBase 客户基础信息
     * @return 客户基础信息返回信息
     */
    public CrmCustomerVo getBaseInfo(CrmCustomerBase crmCustomerBase) {
        CrmCustomerVo result = new CrmCustomerVo();
        // 设置客户基本信息
        CrmCustomerRespBaseVo crmCustomerRespBaseVo = new CrmCustomerRespBaseVo();
        BeanUtil.copyProperties(crmCustomerBase, crmCustomerRespBaseVo);
        // 获取客户收藏信息
        SecurityUserInfo user = SecurityUtil.getUser();
        crmCustomerRespBaseVo.setHasFavourite(crmCustomerFavouriteService.hasFavourite(crmCustomerBase.getCustomerId(), user.getUserId()));
        result.setCrmCustomerBase(crmCustomerRespBaseVo);
        return result;
    }

    /**
     * 释放客户
     *
     * @param crmCustomerBase 释放客户请求参数
     * @param reason          释放原因
     * @param user            当前用户信息
     */
    private void handlerCustomerOpenPoll(CrmCustomerBase crmCustomerBase, String reason, SecurityUserInfo user) {
        crmCustomerBase.setCustomerStatus(CustomerStatusEnum.PUBLIC.getValue());
        crmCustomerBase.setUpdateTime(new Date());
        crmCustomerBase.setUpdateBy(user.getUserId());
        baseMapper.updateById(crmCustomerBase);
        //在公海池表中新增数据
        crmOpenPoolService.insert(crmCustomerBase.getCustomerId(), reason);
    }

    /**
     * 客户恢复数据校验
     *
     * @param crmCustomerBases 恢复的客户信息
     * @return 客户库容设置
     */
    private BaseResult<Object> checkChargeUser(List<CrmCustomerBase> crmCustomerBases) {
        // 判断未成交/已成交未成交的客户信息
        List<Long> customerIds = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId).toList();
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        Map<Long, List<CrmChargeUserVo>> chargeUserMap = chargeUserList.stream()
                .collect(Collectors.groupingBy(CrmChargeUserVo::getUserId));
        for (Map.Entry<Long, List<CrmChargeUserVo>> entry : chargeUserMap.entrySet()) {
            List<Long> customerIdList = entry.getValue().stream().map(CrmChargeUserVo::getCustomerId).toList();
            BaseResult<Object> result = crmStorageCapacityService.checkBatchCustomer(
                    customerIdList, Collections.singletonList(entry.getKey()));
            if (Objects.nonNull(result)) {
                return result;
            }
        }
        return null;
    }

    /**
     * 标记监督客户
     *
     * @param customerId 客户ID，用于标识需要进行监督的客户
     * @return 返回一个BaseResult<Object>对象
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> markSupervise(Long customerId, Boolean status) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        if (ObjectUtil.isNull(crmCustomerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (crmCustomerBase.getHasSupervise().equals(status)) {
            if (status) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_MONITOR);
            } else {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_NOT_MONITOR);
            }
        }
        this.update(new LambdaUpdateWrapper<CrmCustomerBase>().eq(CrmCustomerBase::getCustomerId, customerId)
                .set(CrmCustomerBase::getHasSupervise, status));
        return BaseResult.ofSuccess();
    }

    /**
     * 标记红旗客户
     *
     * @param customerId 客户ID，用于标识红旗客户
     * @return 返回一个BaseResult<Object>对象
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> markRed(Long customerId, Boolean status) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(customerId);
        if (ObjectUtil.isNull(crmCustomerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (crmCustomerBase.getHasRed().equals(status)) {
            if (status) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_RED);
            } else {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_NOT_RED);
            }
        }
        this.update(new LambdaUpdateWrapper<CrmCustomerBase>().eq(CrmCustomerBase::getCustomerId, customerId)
                .set(CrmCustomerBase::getHasRed, status));
        return BaseResult.ofSuccess();
    }

    /**
     * 设置参数
     *
     * @param pageSelVo 查询条件
     */
    private void setParam(CrmCustomerBaseRecyclePageSelVo pageSelVo) {
        pageSelVo.setRecycleTypeList(Lists.newArrayList(RecycleTypeEnum.RECYCLE.getType(),
                RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType()));
        pageSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(pageSelVo.getEndDate())) {
            pageSelVo.setEndDate(DateUtils.addDays(pageSelVo.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        // 设置语言版本
        pageSelVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 成交状态处理
     * <p>
     * 总经理可以将未成交客户设置为已成交
     * 总经理
     * 在客户未提交销售订单的情况下 可以将已成交调整为未成交
     * 在客户已提交销售订单的情况下 不可以将已成交调整为未成交
     * 普通业务员 无权调整客户成交状态
     *
     * @param crmCustomerBaseDb 数据库中的客户信息
     * @param crmCustomerBase   传参过来的客户信息
     * @param crmEditDataVo     需要调整的数据
     */
    private void handlerDealStatus(CrmCustomerBase crmCustomerBaseDb, CrmCustomerBaseVo crmCustomerBase,
                                   CrmEditDataVo crmEditDataVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 非管理员 去掉成交状态
        if (!user.isOrgGeneralManager()) {
            crmCustomerBase.setDealStatus(crmCustomerBaseDb.getDealStatus());
            crmEditDataVo.setDealStatus(CustomerDealStatusEnum.getDealStatusExplainByValue(crmCustomerBaseDb.getDealStatus()));
        }
        if (StringUtils.equals(crmCustomerBaseDb.getDealStatus(), crmCustomerBase.getDealStatus())) {
            return;
        }
        // 管理员 将客户调整为非成交客户 需要校验是否存在销售订单
        if (Objects.equals(crmCustomerBase.getDealStatus(), CustomerDealStatusEnum.UNSETTLED.getDealStatus())) {
            // 跨境订单已经在线订单数量的获取
            int count = bizSaleOrderService.countSaleOrder(crmCustomerBase.getCustomerId());
            // 校验客户是否已提交销售订单
            if (count > 0) {
                crmCustomerBase.setDealStatus(CustomerDealStatusEnum.CLOSED.getDealStatus());
                crmEditDataVo.setDealStatus(CustomerDealStatusEnum.CLOSED.getDealStatusExplain());
            }
        }
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<CrmCustomerBase> manages = this.list(new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, ids));
        for (CrmCustomerBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCustomerCode());
            model.setObjId(info.getCustomerId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 客户字段重复性校验
     *
     * @param crmEditDataVo
     * @return {@link Object }
     */
    public BaseResult<Object> duplicateCheck(CrmEditDataVo crmEditDataVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (StrUtil.isNotBlank(crmEditDataVo.getCustomerName()) || StrUtil.isNotBlank(crmEditDataVo.getCustomerShortName())) {
            CrmCustomerBaseVo crmCustomerBase = new CrmCustomerBaseVo();
            BeanUtil.copyProperties(crmEditDataVo, crmCustomerBase);
            // 客户基础数据校验
            BaseResult<Object> result = checkCustomerBase(crmCustomerBase, Collections.emptyList(), user);
            if (Objects.nonNull(result)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DUPLICATE_CHECK_ERROR.getCode(), result.getMsg());
            }
        } else if (StrUtil.isNotBlank(crmEditDataVo.getCertificatesNo()) || StrUtil.isNotBlank(crmEditDataVo.getWebsite())
                || StrUtil.isNotBlank(crmEditDataVo.getTelephone())) {
            CrmCustomerDetailReqVo crmCustomerDetail = new CrmCustomerDetailReqVo();
            crmCustomerDetail.setCustomerId(crmEditDataVo.getCustomerId());
            crmCustomerDetail.setWebsite(crmEditDataVo.getWebsite());
            crmCustomerDetail.setCertificatesNo(crmEditDataVo.getCertificatesNo());
            crmCustomerDetail.setTelephone(crmEditDataVo.getTelephone());
            // 客户详细信息校验
            BaseResult<Object> result = crmCustomerDetailService.checkCustomerUniquenessData(crmCustomerDetail, Collections.emptyList(), user);
            if (Objects.nonNull(result)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DUPLICATE_CHECK_ERROR.getCode(), result.getMsg());
            }
        }
        return null;
    }

    /**
     * 新增客户数据校验
     *
     * @param customerBase 客户信息
     * @return 是否有误
     */
    public BaseResult<Object> checkCustomerBase(CrmCustomerBaseVo customerBase, List<String> conflictFieldsList, SecurityUserInfo user) {
        // 校验客户名称
        if (StrUtil.isNotBlank(customerBase.getCustomerName())) {
            LambdaQueryWrapper<CrmCustomerBase> nameQueryWrapper = new LambdaQueryWrapper<>();
            nameQueryWrapper.eq(CrmCustomerBase::getOrgId, user.getOrgId())
                    .eq(CrmCustomerBase::getCustomerName, customerBase.getCustomerName())
                    .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType())
                    .ne(Objects.nonNull(customerBase.getCustomerId()), CrmCustomerBase::getCustomerId, customerBase.getCustomerId());
            Long nameCount = baseMapper.selectCount(nameQueryWrapper);
            if (nameCount > 0) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_NAME_EXISTS);
            }
        }
        // 校验客户简称
        if (StrUtil.isNotBlank(customerBase.getCustomerShortName()) && CollUtil.isNotEmpty(conflictFieldsList) &&
                conflictFieldsList.contains(CustomerConflictFieldEnum.CUSTOMER_SHORT_NAME.getFieldCode())) {
            LambdaQueryWrapper<CrmCustomerBase> nameQueryWrapper = new LambdaQueryWrapper<>();
            nameQueryWrapper.eq(CrmCustomerBase::getOrgId, user.getOrgId())
                    .eq(CrmCustomerBase::getCustomerShortName, customerBase.getCustomerShortName())
                    .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType())
                    .ne(Objects.nonNull(customerBase.getCustomerId()), CrmCustomerBase::getCustomerId, customerBase.getCustomerId());
            Long nameCount = baseMapper.selectCount(nameQueryWrapper);
            if (nameCount > 0) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_SHORT_NAME_EXISTS);
            }
        }
        return null;
    }

    /**
     * 回收站恢复客户数据校验
     *
     * @param customerBaseList 客户信息
     * @return 是否有误
     */
    private BaseResult<Object> checkCustomerBaseList(List<CrmCustomerBase> customerBaseList, List<String> conflictFieldsList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(customerBaseList)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        // 校验客户名称
        List<CrmCustomerBase> customerNameVos = customerBaseList.stream().filter(c -> StrUtil.isNotEmpty(c.getCustomerName())).toList();
        if (CollUtil.isNotEmpty(customerNameVos)) {
            Map<String, Long> uniqueCustomerNames = customerNameVos.stream()
                    .collect(Collectors.groupingBy(CrmCustomerBase::getCustomerName, Collectors.counting()));
            // 先校验本批次数据名称是否重复
            if (customerNameVos.size() > 1) {
                if (uniqueCustomerNames.values().stream().anyMatch(c -> c > 1)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECT_CUSTOMER_EXISTS);
                }
            }
            // 校验与数据库数据是否重复
            LambdaQueryWrapper<CrmCustomerBase> nameQueryWrapper = new LambdaQueryWrapper<>();
            nameQueryWrapper.eq(CrmCustomerBase::getOrgId, user.getOrgId())
                    .in(CrmCustomerBase::getCustomerName, uniqueCustomerNames.keySet())
                    .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType());
            Long nameCount = baseMapper.selectCount(nameQueryWrapper);
            if (nameCount > 0) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS);
            }
        }
        // 校验客户简称
        List<CrmCustomerBase> crmCustomerShortNames = customerBaseList.stream().filter(c -> StrUtil.isNotEmpty(c.getCustomerShortName())).toList();
        if (CollUtil.isNotEmpty(crmCustomerShortNames) && CollUtil.isNotEmpty(conflictFieldsList) &&
                conflictFieldsList.contains(CustomerConflictFieldEnum.CUSTOMER_SHORT_NAME.getFieldCode())) {
            Map<String, Long> uniqueCustomerNames = crmCustomerShortNames.stream()
                    .collect(Collectors.groupingBy(CrmCustomerBase::getCustomerShortName, Collectors.counting()));
            // 先校验本批次数据简称是否重复
            if (crmCustomerShortNames.size() > 1) {
                if (uniqueCustomerNames.values().stream().anyMatch(c -> c > 1)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECT_CUSTOMER_EXISTS);
                }
            }
            LambdaQueryWrapper<CrmCustomerBase> nameQueryWrapper = new LambdaQueryWrapper<>();
            nameQueryWrapper.eq(CrmCustomerBase::getOrgId, user.getOrgId())
                    .in(CrmCustomerBase::getCustomerShortName, uniqueCustomerNames.keySet())
                    .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType());
            Long nameCount = baseMapper.selectCount(nameQueryWrapper);
            if (nameCount > 0) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_EXISTS);
            }
        }
        return null;
    }

    public List<CrmCustomerInfoForEnquiryVo> getCustomerInfoByCustomerName(String customerName, Long orgId) {
        return baseMapper.getCustomerInfoByCustomerName(customerName, orgId);
    }

    /**
     * 获取客户操作记录
     *
     * @param userIds             用户id集合
     * @param customerId          客户id
     * @param operationRecordEnum 操作类型枚举
     * @param user                用户信息
     * @return 客户操作记录
     */
    public List<CrmStatOperationRecord> getCrmStatOperationRecord(Collection<Long> userIds, Long customerId,
                                                                  CustomerStatOperationRecordEnum operationRecordEnum,
                                                                  SecurityUserInfo user) {
        List<CrmStatOperationRecord> result = Lists.newArrayList();
        if (CollUtil.isEmpty(userIds) || Objects.isNull(customerId)) {
            return result;
        }
        for (Long userId : userIds) {
            CrmStatOperationRecord crmStatOperationRecord = new CrmStatOperationRecord();
            crmStatOperationRecord.setUserId(userId);
            crmStatOperationRecord.setCustomerId(customerId);
            crmStatOperationRecord.setOperationType(operationRecordEnum.getKey());
            crmStatOperationRecord.setCreateTime(new Date());
            crmStatOperationRecord.setOrgId(user.getOrgId());
            crmStatOperationRecord.setTenantId(user.getTenantId());
            crmStatOperationRecord.setStatOperationRecordId(IdWorker.getId(crmStatOperationRecord));
            result.add(crmStatOperationRecord);
        }
        return result;
    }

    /**
     * 按列表当前查询条件解析命中的全部客户id
     *
     * <p>与列表分页、批量修改「修改全部」共用同一套数据范围、权限和 ES/SQL 口径，
     * 供同步邮件等按范围批量处理的任务复用，避免另写一套筛选规则。</p>
     *
     * @param pageSelVo 列表查询条件
     * @return 命中的客户id，无数据时返回空集合
     */
    public List<Long> resolveCustomerIdsByCondition(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(pageSelVo);
        if (followupQuery) {
            pageSelVo.setIgnorePermission(false);
        }
        if (setParamUserIds(pageSelVo)) {
            return Collections.emptyList();
        }
        List<Long> customerIds = followupQuery && dictTypeService.selectEsEnabledDictData()
                && crmPrivateEsService.supportsEsQuery(pageSelVo)
                ? crmPrivateEsService.selectCustomerIds(pageSelVo)
                : baseMapper.selectCustomerIds(pageSelVo);
        return Objects.isNull(customerIds) ? Collections.emptyList() : customerIds;
    }

    /**
     * 查询数量并缓存到redis中
     *
     * @param pageSelVo 请求参数
     * @param
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> batchModifyFieldCount(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        // 设置公海客户可查询范围信息
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(pageSelVo);
        if (followupQuery) {
            pageSelVo.setIgnorePermission(false);
        }
        if (setParamUserIds(pageSelVo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST);
        }
        if (ObjectUtil.equals(pageSelVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            pageSelVo.setCustomerIds(null);
        }
        List<Long> customerIds = followupQuery && dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(pageSelVo)
                ? crmPrivateEsService.selectCustomerIds(pageSelVo) : baseMapper.selectCustomerIds(pageSelVo);
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST);
        }
        if (ObjectUtil.equals(pageSelVo.getEditType(), NumberConstants.INTEGER_ONE)
                && pageSelVo.getCustomerIds().size() != customerIds.size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        RedisDataKeyEnum redisDataKeyEnum = pageSelVo.getOperateType() == 1 ? RedisDataKeyEnum.CRM_BATCH_UPDATE : RedisDataKeyEnum.CRM_BATCH_CHANGE;
        String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), pageSelVo.getEditId());
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        try {
            // 缓存到redis中
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            RedisUtil.listRightPushAll(key, customerIds);
            RedisUtil.setExpireByKey(key, redisDataKeyEnum.getExpire());
            return BaseResult.ofSuccess((long) customerIds.size());
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }

    /**
     * 批量修改字段
     *
     * @param modifyFieldVo 修改字段参数
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> modifyField(CrmCustomerModifyFieldVo modifyFieldVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        ImportProcess importProcess = importProgressService.start();
        HttpServletRequest servletRequest = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        // 执行异步批量修改
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
            //
            HuakeSecurityContextHolder.setContext(user);
            HuakeSecurityContextHolder.setRequestContext(servletRequest);

            String key = RedisDataKeyEnum.CRM_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), modifyFieldVo.getEditId());
            try {
                if (!RedisUtil.hasKey(key)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                // 从缓存中取出要修改的数据
                List<Long> customerIds = new ArrayList<>();
                List<Long> element;
                while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                    customerIds.addAll(element);
                    // 查询私海客户可查询范围信息
                    if (crmCustomerBaseTwoService.checkCustomerCount(element)) {
                        throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                    }
                }
                if (CollUtil.isEmpty(customerIds)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                Date start = new Date();
                log.info("异步批量更新私海客户信息开始:{}", start);
                for (int i = 0; i < customerIds.size(); i += NumberConstants.ONE_THOUSAND) {
                    int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, customerIds.size());
                    List<Long> batchCustomerIds = customerIds.subList(i, endIndex);
                    crmCustomerBaseTwoService.doModifyField(batchCustomerIds, modifyFieldVo);
                }
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                log.info("异步批量更新私海客户信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("crm batch modifyField exception：{}", e.getMessage(), e);
                transactionManager.rollback(status);
            } finally {
                // 删除数据
                RedisUtil.delete(key);
                // 释放锁
                RedisUtil.unlock(lockKey, 1);
                HuakeSecurityContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
                // 结束任务
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 获取当前用户权限下的用户id
     *
     * @param user 当前用户
     * @return {@link List<Long>}
     */
    private List<Long> getUserIds(SecurityUserInfo user) {
        List<Long> userIds = new ArrayList<>();
        if (!user.isOrgGeneralManager()) {
            HttpServletRequest servletRequest = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
            userIds.addAll(roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey));
        }
        return userIds;
    }

    /**
     * 设置客户详情
     *
     * @param crmCustomerListVoPage 客户列表
     */
    public void setCrmDetail(List<CrmCustomerListVo> crmCustomerListVoPage) {
        if (!LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
            for (CrmCustomerListVo crmCustomerListVo : crmCustomerListVoPage) {
                crmCustomerListVo.setCountryName(crmCustomerListVo.getCountryNameEn());
            }
        }
    }

    /**
     * 校验客户是否存在
     *
     * @param customerId 客户id
     * @return {@link ErrorCodeModel}
     */
    public ErrorCodeModel checkCustomerId(Long customerId) {
        if (Objects.isNull(customerId)) {
            return null;
        }
        // 判断客户是否存在
        CrmCustomerBase customerBase = getById(customerId);
        if (Objects.isNull(customerBase)) {
            return CustomerErrorCode.CUSTOMER_NOT_EXIST;
        }
        // 判断客户是否被删除
        if (Objects.equals(customerBase.getRecycleType(), RecycleTypeEnum.RECYCLE.getType())) {
            return CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST;
        }
        if (Objects.equals(customerBase.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            return CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST;
        }
        return null;
    }
}
