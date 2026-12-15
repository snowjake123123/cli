package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bo.enums.BoClueTraceStatusEnum;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.client.douyin.DouyinLaikeLeadClient;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSourceMapper;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationSourceBasicDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationCustomFieldConfig;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationFieldConfig;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationResponseStatus;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationWhiteDomain;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationBusinessTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationFieldTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportTargetEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationResponseStatusTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationEmbedJsReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationFieldConfigReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationRegenerateTokenReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationResponseStatusReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicSaveReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicUpdateReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceDeleteReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceNameCheckReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePlatformDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePlatformSaveReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationWebhookUrlReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationWhiteDomainReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationEmbedJsRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationFieldConfigRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceBasicDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourcePageRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourcePlatformDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceSaveRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationWebhookUrlRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationWhiteDomainRespVo;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.UserStatusEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 线索聚合来源配置服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Service
public class MarketingLeadAggregationSourceService extends ServiceImpl<MarketingLeadAggregationSourceMapper, MarketingLeadAggregationSource> {

    private static final int SOURCE_NAME_MAX_LENGTH = 20;
    private static final int CUSTOMER_LEVEL_MIN = 1;
    private static final int CUSTOMER_LEVEL_MAX = 5;
    private static final int WEBSITE_DOMAIN_LIMIT = 5;
    private static final String WEBSITE_FIELD_CODE_NAME = "name";
    private static final String WEBSITE_FIELD_CODE_PHONE = "phone";
    private static final String RESPONSE_STATUS_KEY = "code";
    private static final String RESPONSE_MESSAGE_KEY = "message";
    private static final String RESPONSE_SUCCESS_CODE = "0";
    private static final String RESPONSE_SUCCESS_MESSAGE = "success";
    private static final String RESPONSE_TENCENT_SUCCESS_MESSAGE = "ok";
    private static final String RESPONSE_FAILED_MESSAGE = "fail";
    private static final String RESPONSE_SUCCESS_DESC = "成功状态";
    private static final String DEFAULT_WEBHOOK_BASE_URL = "https://erp.jiufire.com";
    private static final String WEBHOOK_PATH_PREFIX = "/api/marketing/lead/";
    private static final String WEBSITE_EMBED_JS_PATH_PREFIX = "/api/marketing/lead/form/embed/";
    private static final String WEBSITE_EMBED_JS_PATH_SUFFIX = ".js";
    private static final int CONNECTION_STATUS_UNCONNECTED = 0;
    private static final int CONNECTION_STATUS_NORMAL = 1;
    private static final int CONNECTION_STATUS_EXCEPTION = 2;
    private static final int CONFIG_CHECK_STATUS_UNCHECKED = 0;
    private static final int CONFIG_CHECK_STATUS_VALID = 1;
    private static final int CONFIG_CHECK_STATUS_INVALID = 2;
    private static final String CONFIG_CHECK_INVALID_MESSAGE = "配置无效";
    private static final String UK_TEN_ORG_NAME_ACTIVE = "uk_ten_org_name_active";

    @Value("${marketing.lead.aggregation.webhook-base-url:https://erp.jiufire.com}")
    private String webhookBaseUrl;
    @Resource
    private MarketingLeadAggregationResponseStatusService responseStatusService;
    @Resource
    private MarketingLeadAggregationWhiteDomainService whiteDomainService;
    @Resource
    private MarketingLeadAggregationFieldConfigService fieldConfigService;
    @Resource
    private MarketingLeadAggregationCustomFieldConfigService customFieldConfigService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    @Resource
    private DouyinLaikeLeadClient douyinLaikeLeadClient;
    @Resource
    private MarketingLeadAggregationWebsiteEmbedJsService websiteEmbedJsService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;


    public BaseResult<Page<MarketingLeadAggregationSourcePageRespVo>> page(MarketingLeadAggregationSourcePageReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            reqVo = new MarketingLeadAggregationSourcePageReqVo();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        BaseResult<Void> fillResult = fillPageQuery(reqVo);
        if (!fillResult.isSuccess()) {
            return BaseResult.ofFail(fillResult.errorCode());
        }
        Page<MarketingLeadAggregationSourcePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<MarketingLeadAggregationSourcePageRespVo> marketingLeadAggregationSourcePageRespVoPage = baseMapper.selectSourcePage(page, reqVo);

        handlerPersonChargeName(marketingLeadAggregationSourcePageRespVoPage.getRecords());
        return BaseResult.ofSuccess(marketingLeadAggregationSourcePageRespVoPage);
    }

    public BaseResult<MarketingLeadAggregationSourceDetailRespVo> detail(MarketingLeadAggregationSourceDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSourceDetailRespVo detail = baseMapper.selectDetail(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(detail)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        fillSourceDetail(detail, simpleUser.getOrgId());
        return BaseResult.ofSuccess(detail);
    }

    public BaseResult<MarketingLeadAggregationSourceBasicDetailRespVo> basicDetail(MarketingLeadAggregationSourceBasicDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        return BaseResult.ofSuccess(buildBasicDetailResp(source, simpleUser.getOrgId()));
    }

    /**
     * 校验当前组织下的来源名称是否可用。
     *
     * @param reqVo 校验参数
     * @return 校验结果
     */
    public BaseResult<Void> checkSourceName(MarketingLeadAggregationSourceNameCheckReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_REQUIRED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long excludeSourceId = null;
        if (JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
            if (Objects.isNull(source)) {
                return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
            }
            // 编辑时排除当前来源，避免名称未修改时误判为重复。
            excludeSourceId = source.getSourceId();
        }
        return validateSourceName(reqVo.getSourceName(), simpleUser.getOrgId(), excludeSourceId);
    }

    public BaseResult<MarketingLeadAggregationSourcePlatformDetailRespVo> platformDetail(MarketingLeadAggregationSourcePlatformDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform());
        if (Objects.isNull(platformEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_PLATFORM_INVALID);
        }
        return BaseResult.ofSuccess(buildPlatformDetailResp(source, platformEnum));
    }

    public List<MarketingLeadAggregationSource> listPullableDouyinSources(Long sourceId) {
        return baseMapper.selectPullableDouyinSources(
                JHLongUtil.isNotNullOrZero(sourceId) ? sourceId : null,
                MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.getCode(),
                NormalDeleteEnum.NORMAL.getKey());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> saveBasicSource(MarketingLeadAggregationSourceBasicSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_REQUIRED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(reqVo.getSourcePlatform());
        if (Objects.isNull(platformEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_PLATFORM_INVALID);
        }

        MarketingLeadAggregationSource source = new MarketingLeadAggregationSource();
        source.setOrgId(simpleUser.getOrgId());
        source.setSourcePlatform(platformEnum.getCode());
        source.setRuleCode(newSimpleUuid());
        source.setWebhookUrl(buildWebhookUrl(platformEnum, source.getRuleCode()));
        if (MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            source.setWebsiteToken(newSimpleUuid());
        }

        BaseResult<Void> fillResult = fillBasicFields(source, buildBasicDto(reqVo, simpleUser.getOrgId(), null));
        if (!fillResult.isSuccess()) {
            return BaseResult.ofFail(fillResult.errorCode());
        }
        source.setConfigCheckStatus(CONFIG_CHECK_STATUS_UNCHECKED);
        try {
            baseMapper.insert(source);
        } catch (DuplicateKeyException ex) {
            if (isSourceNameDuplicate(ex)) {
                return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_EXIST);
            }
            throw ex;
        }
        BaseResult<MarketingLeadAggregationSourceSaveRespVo> platformInitResult = initializeDefaultPlatformConfig(source,
                platformEnum, simpleUser);
        if (!platformInitResult.isSuccess()) {
            // 默认平台配置与基础配置必须原子保存，初始化失败时回滚本次新增。
            throw new ServiceException(platformInitResult.errorCode());
        }
        return platformInitResult;
    }

    /**
     * 初始化新增来源的默认平台配置
     *
     * @param source       来源配置
     * @param platformEnum 来源平台
     * @param simpleUser   当前用户
     * @return 保存结果
     */
    private BaseResult<MarketingLeadAggregationSourceSaveRespVo> initializeDefaultPlatformConfig(
            MarketingLeadAggregationSource source,
            MarketingLeadAggregationSourcePlatformEnum platformEnum,
            SimpleUserInfo simpleUser) {
        if (MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.equals(platformEnum)) {
            return BaseResult.ofSuccess(buildSaveResp(source));
        }
        MarketingLeadAggregationSourcePlatformSaveReqVo platformReqVo = new MarketingLeadAggregationSourcePlatformSaveReqVo();
        platformReqVo.setSourceId(source.getSourceId());
        if (MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            platformReqVo.setFieldConfigs(buildDefaultWebsiteFieldConfigs());
            platformReqVo.setWhiteDomains(Collections.emptyList());
            return saveWebsitePlatform(source, platformReqVo, simpleUser);
        }
        if (isWebhookPlatform(platformEnum)) {
            return saveWebhookPlatform(source, platformReqVo, simpleUser, platformEnum);
        }
        return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_PLATFORM_CONFIG_NOT_SUPPORTED);
    }

    /**
     * 构建官网默认表单字段
     *
     * @return 官网默认字段配置
     */
    private List<MarketingLeadAggregationFieldConfigReqVo> buildDefaultWebsiteFieldConfigs() {
        MarketingLeadAggregationFieldConfigReqVo nameField = new MarketingLeadAggregationFieldConfigReqVo();
        nameField.setFieldCode(WEBSITE_FIELD_CODE_NAME);
        nameField.setFieldName("姓名");
        nameField.setShowFlag(Boolean.TRUE);
        nameField.setRequiredFlag(Boolean.TRUE);
        nameField.setFieldType(MarketingLeadAggregationFieldTypeEnum.TEXT.getCode());
        nameField.setLength(50);

        MarketingLeadAggregationFieldConfigReqVo phoneField = new MarketingLeadAggregationFieldConfigReqVo();
        phoneField.setFieldCode(WEBSITE_FIELD_CODE_PHONE);
        phoneField.setFieldName("手机号");
        phoneField.setShowFlag(Boolean.TRUE);
        phoneField.setRequiredFlag(Boolean.TRUE);
        phoneField.setFieldType(MarketingLeadAggregationFieldTypeEnum.TEL.getCode());
        phoneField.setLength(30);
        return Arrays.asList(nameField, phoneField);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> updateBasicSource(MarketingLeadAggregationSourceBasicUpdateReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getSourceId, reqVo.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        // 权限校验
        ErrorCodeModel errorCodeModel = checkPermission(source);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        BaseResult<Void> fillResult = fillBasicFields(source, buildBasicDto(reqVo, simpleUser.getOrgId(), source.getSourceId()));
        if (!fillResult.isSuccess()) {
            return BaseResult.ofFail(fillResult.errorCode());
        }

        boolean updateSuccess;
        try {
            updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                    .set(MarketingLeadAggregationSource::getSourceName, source.getSourceName())
                    .set(MarketingLeadAggregationSource::getImportTarget, source.getImportTarget())
                    .set(MarketingLeadAggregationSource::getAssignUserIds, source.getAssignUserIds())
                    .set(MarketingLeadAggregationSource::getAssignUserNames, source.getAssignUserNames())
                    .set(MarketingLeadAggregationSource::getPublicDeptIds, source.getPublicDeptIds())
                    .set(MarketingLeadAggregationSource::getPublicDeptNames, source.getPublicDeptNames())
                    .set(MarketingLeadAggregationSource::getSourceAuxId, source.getSourceAuxId())
                    .set(MarketingLeadAggregationSource::getPersonChargeId, source.getPersonChargeId())
                    .set(MarketingLeadAggregationSource::getSourceAuxName, source.getSourceAuxName())
                    .set(MarketingLeadAggregationSource::getCustomerLevel, source.getCustomerLevel())
                    .set(MarketingLeadAggregationSource::getTraceStatus, source.getTraceStatus())
                    .set(MarketingLeadAggregationSource::getUpdateTime, new Date())
                    .set(MarketingLeadAggregationSource::getUpdateBy, simpleUser.getOriginalUserId())
                    .eq(MarketingLeadAggregationSource::getSourceId, source.getSourceId())
                    .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        } catch (DuplicateKeyException ex) {
            if (isSourceNameDuplicate(ex)) {
                return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_EXIST);
            }
            throw ex;
        }
        if (!updateSuccess && !existsNormalSource(source.getSourceId(), simpleUser.getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        return BaseResult.ofSuccess(buildSaveResp(source));
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = IllegalStateException.class)
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> savePlatformSource(MarketingLeadAggregationSourcePlatformSaveReqVo reqVo) {
        return saveOrUpdatePlatformSource(reqVo);
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = IllegalStateException.class)
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> updatePlatformSource(MarketingLeadAggregationSourcePlatformSaveReqVo reqVo) {
        return saveOrUpdatePlatformSource(reqVo);
    }

    private BaseResult<MarketingLeadAggregationSourceSaveRespVo> saveOrUpdatePlatformSource(MarketingLeadAggregationSourcePlatformSaveReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_PLATFORM_CONFIG_REQUIRED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        ErrorCodeModel errorCodeModel = checkPermission(source);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform());
        if (Objects.isNull(platformEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_PLATFORM_INVALID);
        }
        if (MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.equals(platformEnum)) {
            return saveDouyinLaikePlatform(source, reqVo, simpleUser);
        }
        if (MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            return saveWebsitePlatform(source, reqVo, simpleUser);
        }
        if (isWebhookPlatform(platformEnum)) {
            return saveWebhookPlatform(source, reqVo, simpleUser, platformEnum);
        }
        return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_PLATFORM_CONFIG_NOT_SUPPORTED);
    }

    public BaseResult<Boolean> deleteSource(MarketingLeadAggregationSourceDeleteReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        // 仅逻辑删除来源配置，历史导入记录、接收日志和子配置保留用于追溯。
        boolean updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                .set(MarketingLeadAggregationSource::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .eq(MarketingLeadAggregationSource::getSourceId, reqVo.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        if (!updateSuccess) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        websiteEmbedJsService.invalidCache(source.getRuleCode());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public BaseResult<MarketingLeadAggregationWebhookUrlRespVo> webhookUrl(MarketingLeadAggregationWebhookUrlReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBHOOK_PLATFORM_NOT_SUPPORTED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = null;
        if (JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        }
        MarketingLeadAggregationSourcePlatformEnum platformEnum = Objects.nonNull(source)
                ? MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform())
                : MarketingLeadAggregationSourcePlatformEnum.getByCode(reqVo.getSourcePlatform());
        if (Objects.isNull(platformEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBHOOK_PLATFORM_NOT_SUPPORTED);
        }
        if (MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.equals(platformEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBHOOK_PLATFORM_NOT_SUPPORTED);
        }
        if (Objects.isNull(source) && StrUtil.isNotBlank(platformEnum.getPlatformCode())) {
            source = getOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                    .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId())
                    .eq(MarketingLeadAggregationSource::getSourcePlatform, platformEnum.getCode()));
        }
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        MarketingLeadAggregationWebhookUrlRespVo respVo = new MarketingLeadAggregationWebhookUrlRespVo();
        respVo.setSourceId(source.getSourceId());
        respVo.setRuleCode(source.getRuleCode());
        respVo.setPlatformCode(platformEnum.getPlatformCode());
        respVo.setWebhookUrl(source.getWebhookUrl());
        respVo.setEmbedJsUrl(MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)
                ? buildWebsiteEmbedJsUrl(source.getRuleCode())
                : null);
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<MarketingLeadAggregationEmbedJsRespVo> embedJs(MarketingLeadAggregationEmbedJsReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BaseResult<String> renderResult = websiteEmbedJsService.renderBySourceId(reqVo.getSourceId(), simpleUser.getOrgId());
        if (!renderResult.isSuccess()) {
            return BaseResult.ofFail(renderResult.errorCode());
        }
        MarketingLeadAggregationEmbedJsRespVo respVo = new MarketingLeadAggregationEmbedJsRespVo();
        respVo.setSourceId(reqVo.getSourceId());
        respVo.setJsContent(renderResult.getData());
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> regenerateToken(MarketingLeadAggregationRegenerateTokenReqVo reqVo) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getSourceId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationSource source = getNormalSource(reqVo.getSourceId(), simpleUser.getOrgId());
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        if (!MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getCode().equals(source.getSourcePlatform())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_TOKEN_ONLY_SUPPORT_WEBSITE);
        }
        String websiteToken = newSimpleUuid();
        boolean updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                .set(MarketingLeadAggregationSource::getWebsiteToken, websiteToken)
                .eq(MarketingLeadAggregationSource::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId())
                .eq(MarketingLeadAggregationSource::getSourcePlatform, MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getCode()));
        if (!updateSuccess) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        source.setWebsiteToken(websiteToken);
        websiteEmbedJsService.invalidCache(source.getRuleCode());
        return BaseResult.ofSuccess(buildSaveResp(source));
    }

    private BaseResult<Void> fillPageQuery(MarketingLeadAggregationSourcePageReqVo reqVo) {
        reqVo.setSourceName(trimToNull(reqVo.getSourceName()));
        reqVo.setKeyword(trimToNull(reqVo.getKeyword()));
        BaseResult<List<Integer>> sourcePlatformsResult = normalizeSourcePlatforms(reqVo.getSourcePlatforms());
        if (!sourcePlatformsResult.isSuccess()) {
            return BaseResult.ofFail(sourcePlatformsResult.errorCode());
        }
        reqVo.setSourcePlatforms(sourcePlatformsResult.getData());

        BaseResult<List<Integer>> importTargetsResult = normalizeImportTargets(reqVo.getImportTargets());
        if (!importTargetsResult.isSuccess()) {
            return BaseResult.ofFail(importTargetsResult.errorCode());
        }
        reqVo.setImportTargets(importTargetsResult.getData());

        BaseResult<List<Integer>> connectionStatusResult = normalizeConnectionStatus(reqVo.getConnectionStatusList());
        if (!connectionStatusResult.isSuccess()) {
            return BaseResult.ofFail(connectionStatusResult.errorCode());
        }
        reqVo.setConnectionStatusList(connectionStatusResult.getData());
        reqVo.setKeywordSourcePlatforms(resolveKeywordSourcePlatforms(reqVo.getKeyword()));
        return BaseResult.ofSuccess();
    }

    private BaseResult<List<Integer>> normalizeSourcePlatforms(List<Integer> sourcePlatforms) {
        List<Integer> normalizedValues = normalizeIntegerList(sourcePlatforms);
        boolean invalid = normalizedValues.stream()
                .anyMatch(item -> Objects.isNull(MarketingLeadAggregationSourcePlatformEnum.getByCode(item)));
        if (invalid || hasNullItem(sourcePlatforms)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_PLATFORM_INVALID);
        }
        return BaseResult.ofSuccess(normalizedValues);
    }

    private BaseResult<List<Integer>> normalizeImportTargets(List<Integer> importTargets) {
        List<Integer> normalizedValues = normalizeIntegerList(importTargets);
        boolean invalid = normalizedValues.stream()
                .anyMatch(item -> Objects.isNull(MarketingLeadAggregationImportTargetEnum.getByCode(item)));
        if (invalid || hasNullItem(importTargets)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_IMPORT_TARGET_INVALID);
        }
        return BaseResult.ofSuccess(normalizedValues);
    }

    private BaseResult<List<Integer>> normalizeConnectionStatus(List<Integer> connectionStatusList) {
        List<Integer> normalizedValues = normalizeIntegerList(connectionStatusList);
        boolean invalid = normalizedValues.stream()
                .anyMatch(item -> !Objects.equals(item, CONNECTION_STATUS_UNCONNECTED)
                        && !Objects.equals(item, CONNECTION_STATUS_NORMAL)
                        && !Objects.equals(item, CONNECTION_STATUS_EXCEPTION));
        if (invalid || hasNullItem(connectionStatusList)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_CONNECTION_STATUS_INVALID);
        }
        return BaseResult.ofSuccess(normalizedValues);
    }

    private boolean hasNullItem(List<Integer> values) {
        return CollUtil.isNotEmpty(values) && values.stream().anyMatch(Objects::isNull);
    }

    private List<Integer> normalizeIntegerList(List<Integer> values) {
        if (CollUtil.isEmpty(values)) {
            return Collections.emptyList();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<Integer> resolveKeywordSourcePlatforms(String keyword) {
        String trimKeyword = StrUtil.trim(keyword);
        if (StrUtil.isBlank(trimKeyword)) {
            return Collections.emptyList();
        }
        String lowerKeyword = trimKeyword.toLowerCase(Locale.ROOT);
        return Arrays.stream(MarketingLeadAggregationSourcePlatformEnum.values())
                .filter(platformEnum -> platformNameMatches(platformEnum, lowerKeyword))
                .map(MarketingLeadAggregationSourcePlatformEnum::getCode)
                .toList();
    }

    private boolean platformNameMatches(MarketingLeadAggregationSourcePlatformEnum platformEnum, String lowerKeyword) {
        String platformName = platformEnum.getDesc().toLowerCase(Locale.ROOT);
        return platformName.contains(lowerKeyword) || lowerKeyword.contains(platformName);
    }

    private BaseResult<MarketingLeadAggregationSourceSaveRespVo> saveWebhookPlatform(MarketingLeadAggregationSource source,
                                                                                     MarketingLeadAggregationSourcePlatformSaveReqVo reqVo,
                                                                                     SimpleUserInfo simpleUser,
                                                                                     MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        BaseResult<List<MarketingLeadAggregationResponseStatus>> responseStatusResult = buildWebhookResponseStatuses(reqVo.getResponseStatuses(),
                source, simpleUser, platformEnum);
        if (!responseStatusResult.isSuccess()) {
            return BaseResult.ofFail(responseStatusResult.errorCode());
        }
        boolean updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                .set(MarketingLeadAggregationSource::getResponseStatusKey, RESPONSE_STATUS_KEY)
                .set(MarketingLeadAggregationSource::getResponseMessageKey, RESPONSE_MESSAGE_KEY)
                .set(MarketingLeadAggregationSource::getClientKey, null)
                .set(MarketingLeadAggregationSource::getClientSecret, null)
                .set(MarketingLeadAggregationSource::getLaikeAccountId, null)
                .set(MarketingLeadAggregationSource::getUpdateTime, new Date())
                .set(MarketingLeadAggregationSource::getUpdateBy, simpleUser.getOriginalUserId())
                .eq(MarketingLeadAggregationSource::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        if (!updateSuccess && !existsNormalSource(source.getSourceId(), simpleUser.getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        saveWebhookResponseStatuses(source, reqVo.getResponseStatuses(), responseStatusResult.getData(), simpleUser, platformEnum);
        source.setResponseStatusKey(RESPONSE_STATUS_KEY);
        source.setResponseMessageKey(RESPONSE_MESSAGE_KEY);
        source.setClientKey(null);
        source.setClientSecret(null);
        source.setLaikeAccountId(null);
        return BaseResult.ofSuccess(buildSaveResp(source));
    }

    private BaseResult<MarketingLeadAggregationSourceSaveRespVo> saveDouyinLaikePlatform(MarketingLeadAggregationSource source,
                                                                                         MarketingLeadAggregationSourcePlatformSaveReqVo reqVo,
                                                                                         SimpleUserInfo simpleUser) {
        if (StrUtil.isBlank(reqVo.getClientKey())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_LAIKE_CLIENT_KEY_REQUIRED);
        }
        if (StrUtil.isBlank(reqVo.getLaikeAccountId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_LAIKE_ACCOUNT_REQUIRED);
        }
        String encryptedClientSecret = source.getClientSecret();
        String currentClientSecret = decodeClientSecretSafely(source.getClientSecret());
        if (StrUtil.isNotBlank(reqVo.getClientSecret())) {
            encryptedClientSecret = encodeClientSecret(reqVo.getClientSecret());
            if (StrUtil.isBlank(encryptedClientSecret)) {
                return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_CLIENT_SECRET_ENCRYPT_FAIL);
            }
        } else if (StrUtil.isBlank(encryptedClientSecret)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_LAIKE_CLIENT_SECRET_REQUIRED);
        }
        String targetClientKey = StrUtil.trim(reqVo.getClientKey());
        String targetClientSecret = StrUtil.isNotBlank(reqVo.getClientSecret())
                ? StrUtil.trim(reqVo.getClientSecret())
                : currentClientSecret;
        boolean tokenConfigChanged = shouldValidateDouyinToken(source, targetClientKey, targetClientSecret, currentClientSecret);
        boolean shouldCheckDouyinConfig = tokenConfigChanged || isDouyinConfigUnchecked(source.getConfigCheckStatus());
        MarketingLeadAggregationSource oldTokenCacheSource = buildTokenCacheSource(source.getSourceId(), source.getClientKey());
        Date configCheckTime = new Date();
        boolean updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                .set(MarketingLeadAggregationSource::getResponseStatusKey, null)
                .set(MarketingLeadAggregationSource::getResponseMessageKey, null)
                .set(MarketingLeadAggregationSource::getClientKey, targetClientKey)
                .set(MarketingLeadAggregationSource::getClientSecret, encryptedClientSecret)
                .set(MarketingLeadAggregationSource::getLaikeAccountId, StrUtil.trim(reqVo.getLaikeAccountId()))
                .set(MarketingLeadAggregationSource::getUpdateTime, new Date())
                .set(MarketingLeadAggregationSource::getUpdateBy, simpleUser.getOriginalUserId())
                .eq(MarketingLeadAggregationSource::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        if (!updateSuccess && !existsNormalSource(source.getSourceId(), simpleUser.getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        source.setResponseStatusKey(null);
        source.setResponseMessageKey(null);
        source.setClientKey(targetClientKey);
        source.setClientSecret(encryptedClientSecret);
        source.setLaikeAccountId(StrUtil.trim(reqVo.getLaikeAccountId()));
        if (shouldCheckDouyinConfig) {
            try {
                validateDouyinToken(oldTokenCacheSource, source, targetClientSecret);
                updateDouyinConfigCheckStatus(source.getSourceId(), source.getTenantId(),
                        CONFIG_CHECK_STATUS_VALID, null, configCheckTime);
                source.setConfigCheckStatus(CONFIG_CHECK_STATUS_VALID);
                source.setConfigCheckFailReason(null);
                source.setConfigCheckTime(configCheckTime);
            } catch (IllegalStateException ex) {
                String failReason = StrUtil.blankToDefault(StrUtil.trim(ex.getMessage()), CONFIG_CHECK_INVALID_MESSAGE);
                updateDouyinConfigCheckStatus(source.getSourceId(), source.getTenantId(),
                        CONFIG_CHECK_STATUS_INVALID, failReason, configCheckTime);
                source.setConfigCheckStatus(CONFIG_CHECK_STATUS_INVALID);
                source.setConfigCheckFailReason(failReason);
                source.setConfigCheckTime(configCheckTime);
            }
        }
        return BaseResult.ofSuccess(buildSaveResp(source));
    }

    private BaseResult<MarketingLeadAggregationSourceSaveRespVo> saveWebsitePlatform(MarketingLeadAggregationSource source,
                                                                                     MarketingLeadAggregationSourcePlatformSaveReqVo reqVo,
                                                                                     SimpleUserInfo simpleUser) {
        BaseResult<List<MarketingLeadAggregationFieldConfig>> fieldConfigResult = buildWebsiteFieldConfigs(reqVo.getFieldConfigs(), source.getSourceId(), simpleUser);
        if (!fieldConfigResult.isSuccess()) {
            return BaseResult.ofFail(fieldConfigResult.errorCode());
        }
        BaseResult<List<MarketingLeadAggregationWhiteDomain>> whiteDomainResult = buildWhiteDomains(reqVo.getWhiteDomains(), source.getSourceId(), simpleUser);
        if (!whiteDomainResult.isSuccess()) {
            return BaseResult.ofFail(whiteDomainResult.errorCode());
        }
        boolean updateSuccess = update(new LambdaUpdateWrapper<MarketingLeadAggregationSource>()
                .set(MarketingLeadAggregationSource::getResponseStatusKey, RESPONSE_STATUS_KEY)
                .set(MarketingLeadAggregationSource::getResponseMessageKey, RESPONSE_MESSAGE_KEY)
                .set(MarketingLeadAggregationSource::getClientKey, null)
                .set(MarketingLeadAggregationSource::getClientSecret, null)
                .set(MarketingLeadAggregationSource::getLaikeAccountId, null)
                .set(MarketingLeadAggregationSource::getIsCustomFieldConfig, reqVo.getIsCustomFieldConfig())
                .set(MarketingLeadAggregationSource::getUpdateTime, new Date())
                .set(MarketingLeadAggregationSource::getUpdateBy, simpleUser.getOriginalUserId())
                .eq(MarketingLeadAggregationSource::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationSource::getOrgId, simpleUser.getOrgId()));
        if (!updateSuccess && !existsNormalSource(source.getSourceId(), simpleUser.getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        clearPlatformChildren(source.getSourceId(), true, true, true, true);
        responseStatusService.saveBatch(Collections.singletonList(buildDefaultResponseStatus(source, simpleUser, MarketingLeadAggregationSourcePlatformEnum.WEBSITE)));
        fieldConfigService.saveBatch(fieldConfigResult.getData());
        if (CollUtil.isNotEmpty(whiteDomainResult.getData())) {
            whiteDomainService.saveBatch(whiteDomainResult.getData());
        }
        if (CollUtil.isNotEmpty(reqVo.getCustomFieldConfigs())) {
            reqVo.getCustomFieldConfigs().forEach(custom -> custom.setSourceId(source.getSourceId()));
            customFieldConfigService.saveBatch(reqVo.getCustomFieldConfigs());
        }
        websiteEmbedJsService.invalidCache(source.getRuleCode());
        source.setResponseStatusKey(RESPONSE_STATUS_KEY);
        source.setResponseMessageKey(RESPONSE_MESSAGE_KEY);
        source.setClientKey(null);
        source.setClientSecret(null);
        source.setLaikeAccountId(null);
        return BaseResult.ofSuccess(buildSaveResp(source));
    }

    private void clearPlatformChildren(Long sourceId, boolean clearResponseStatus, boolean clearFieldConfig, boolean clearWhiteDomain, boolean cleanCustomFieldConfig) {
        if (clearResponseStatus) {
            clearResponseStatuses(sourceId);
        }
        if (clearFieldConfig) {
            fieldConfigService.remove(new LambdaQueryWrapper<MarketingLeadAggregationFieldConfig>()
                    .eq(MarketingLeadAggregationFieldConfig::getSourceId, sourceId));
        }
        if (clearWhiteDomain) {
            whiteDomainService.remove(new LambdaQueryWrapper<MarketingLeadAggregationWhiteDomain>()
                    .eq(MarketingLeadAggregationWhiteDomain::getSourceId, sourceId));
        }
        if (cleanCustomFieldConfig) {
            customFieldConfigService.remove(new LambdaQueryWrapper<MarketingLeadAggregationCustomFieldConfig>()
                    .eq(MarketingLeadAggregationCustomFieldConfig::getSourceId, sourceId));
        }
    }

    private void saveWebhookResponseStatuses(MarketingLeadAggregationSource source,
                                             List<MarketingLeadAggregationResponseStatusReqVo> reqVos,
                                             List<MarketingLeadAggregationResponseStatus> responseStatuses,
                                             SimpleUserInfo simpleUser,
                                             MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        if (Objects.isNull(reqVos)) {
            ensureDefaultWebhookResponseStatus(source, simpleUser, platformEnum);
            return;
        }
        clearResponseStatuses(source.getSourceId());
        responseStatusService.saveBatch(responseStatuses);
    }

    private void ensureDefaultWebhookResponseStatus(MarketingLeadAggregationSource source,
                                                    SimpleUserInfo simpleUser,
                                                    MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        long successCount = responseStatusService.count(new LambdaQueryWrapper<MarketingLeadAggregationResponseStatus>()
                .eq(MarketingLeadAggregationResponseStatus::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationResponseStatus::getStatusType, MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode()));
        if (successCount > 0) {
            return;
        }
        // 兼容当前前端未传Webhook响应码的场景，后端兜底维护默认成功码。
        responseStatusService.saveBatch(Collections.singletonList(buildDefaultResponseStatus(source, simpleUser, platformEnum)));
    }

    private void clearResponseStatuses(Long sourceId) {
        responseStatusService.remove(new LambdaQueryWrapper<MarketingLeadAggregationResponseStatus>()
                .eq(MarketingLeadAggregationResponseStatus::getSourceId, sourceId));
    }

    private MarketingLeadAggregationResponseStatus buildDefaultResponseStatus(MarketingLeadAggregationSource source,
                                                                              SimpleUserInfo simpleUser,
                                                                              MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        MarketingLeadAggregationResponseStatus responseStatus = new MarketingLeadAggregationResponseStatus();
        responseStatus.setSourceId(source.getSourceId());
        responseStatus.setStatusType(MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode());
        responseStatus.setStatusCode(RESPONSE_SUCCESS_CODE);
        responseStatus.setStatusMessage(defaultSuccessMessage(platformEnum));
        responseStatus.setMessageDesc(RESPONSE_SUCCESS_DESC);
        responseStatus.setOrgId(simpleUser.getOrgId());
        responseStatus.setTenantId(simpleUser.getTenantId());
        return responseStatus;
    }

    private BaseResult<List<MarketingLeadAggregationResponseStatus>> buildWebhookResponseStatuses(List<MarketingLeadAggregationResponseStatusReqVo> reqVos,
                                                                                                  MarketingLeadAggregationSource source,
                                                                                                  SimpleUserInfo simpleUser,
                                                                                                  MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        if (Objects.isNull(reqVos)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        if (CollUtil.isEmpty(reqVos)) {
            return BaseResult.ofSuccess(Collections.singletonList(buildDefaultResponseStatus(source, simpleUser, platformEnum)));
        }
        if (reqVos.stream().anyMatch(Objects::isNull)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RESPONSE_STATUS_INVALID);
        }
        if (reqVos.stream().anyMatch(this::isInvalidWebhookResponseStatus)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RESPONSE_STATUS_INVALID);
        }
        Set<String> statusCodes = reqVos.stream()
                .map(MarketingLeadAggregationResponseStatusReqVo::getStatusCode)
                .map(this::normalizeStatusCode)
                .collect(Collectors.toSet());
        if (statusCodes.size() != reqVos.size()) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RESPONSE_STATUS_INVALID);
        }
        boolean hasSuccessStatus = reqVos.stream()
                .anyMatch(reqVo -> MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode().equals(reqVo.getStatusType()));
        if (!hasSuccessStatus) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RESPONSE_STATUS_INVALID);
        }
        List<MarketingLeadAggregationResponseStatus> responseStatuses = reqVos.stream()
                .map(reqVo -> buildWebhookResponseStatus(reqVo, source, simpleUser, platformEnum))
                .toList();
        return BaseResult.ofSuccess(responseStatuses);
    }

    private boolean isInvalidWebhookResponseStatus(MarketingLeadAggregationResponseStatusReqVo reqVo) {
        return !isValidResponseStatusType(reqVo.getStatusType())
                || StrUtil.isBlank(normalizeStatusCode(reqVo.getStatusCode()));
    }

    private boolean isValidResponseStatusType(Integer statusType) {
        return MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode().equals(statusType)
                || MarketingLeadAggregationResponseStatusTypeEnum.FAILED.getCode().equals(statusType);
    }

    private MarketingLeadAggregationResponseStatus buildWebhookResponseStatus(MarketingLeadAggregationResponseStatusReqVo reqVo,
                                                                              MarketingLeadAggregationSource source,
                                                                              SimpleUserInfo simpleUser,
                                                                              MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        MarketingLeadAggregationResponseStatus responseStatus = new MarketingLeadAggregationResponseStatus();
        responseStatus.setSourceId(source.getSourceId());
        responseStatus.setStatusType(reqVo.getStatusType());
        responseStatus.setStatusCode(normalizeStatusCode(reqVo.getStatusCode()));
        responseStatus.setStatusMessage(resolveResponseStatusMessage(reqVo, platformEnum));
        responseStatus.setMessageDesc(trimToNull(reqVo.getMessageDesc()));
        responseStatus.setOrgId(simpleUser.getOrgId());
        responseStatus.setTenantId(simpleUser.getTenantId());
        return responseStatus;
    }

    private String resolveResponseStatusMessage(MarketingLeadAggregationResponseStatusReqVo reqVo,
                                                MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        String statusMessage = StrUtil.trim(reqVo.getStatusMessage());
        if (StrUtil.isNotBlank(statusMessage)) {
            return statusMessage;
        }
        if (MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode().equals(reqVo.getStatusType())) {
            return defaultSuccessMessage(platformEnum);
        }
        return RESPONSE_FAILED_MESSAGE;
    }

    private String normalizeStatusCode(String statusCode) {
        return StrUtil.trim(statusCode);
    }

    private BaseResult<List<MarketingLeadAggregationFieldConfig>> buildWebsiteFieldConfigs(List<MarketingLeadAggregationFieldConfigReqVo> fieldConfigReqVos,
                                                                                           Long sourceId,
                                                                                           SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(fieldConfigReqVos)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        if (fieldConfigReqVos.stream().anyMatch(Objects::isNull)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        // 官网字段配置按有效字段全量覆盖，空白字段行表示前端删除该项。
        List<MarketingLeadAggregationFieldConfigReqVo> validFieldConfigReqVos = fieldConfigReqVos.stream()
                .filter(reqVo -> !isBlankWebsiteFieldConfig(reqVo))
                .toList();
        if (CollUtil.isEmpty(validFieldConfigReqVos)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        Set<String> fieldCodes = validFieldConfigReqVos.stream()
                .map(MarketingLeadAggregationFieldConfigReqVo::getFieldCode)
                .map(this::normalizeFieldCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        if (fieldCodes.size() != validFieldConfigReqVos.size()) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        List<MarketingLeadAggregationFieldConfig> fieldConfigs = validFieldConfigReqVos.stream()
                .map(reqVo -> buildWebsiteFieldConfig(reqVo, sourceId, simpleUser))
                .toList();
        if (fieldConfigs.stream().anyMatch(Objects::isNull)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        return BaseResult.ofSuccess(fieldConfigs);
    }

    private boolean isBlankWebsiteFieldConfig(MarketingLeadAggregationFieldConfigReqVo reqVo) {
        return StrUtil.isBlank(reqVo.getFieldCode())
                && StrUtil.isBlank(reqVo.getFieldName())
                && StrUtil.isBlank(reqVo.getFieldType());
    }

    private MarketingLeadAggregationFieldConfig buildWebsiteFieldConfig(MarketingLeadAggregationFieldConfigReqVo reqVo,
                                                                        Long sourceId,
                                                                        SimpleUserInfo simpleUser) {
        String fieldCode = normalizeFieldCode(reqVo.getFieldCode());
        String fieldType = normalizeFieldType(reqVo.getFieldType());
        String fieldName = StrUtil.trim(reqVo.getFieldName());
        if (StrUtil.isBlank(fieldCode)
                || StrUtil.isBlank(fieldName)
                || isInvalidWebsiteFieldLength(reqVo.getLength())
                || MarketingLeadAggregationFieldTypeEnum.getByCode(fieldType) == null) {
            return null;
        }
        MarketingLeadAggregationFieldConfig fieldConfig = new MarketingLeadAggregationFieldConfig();
        fieldConfig.setSourceId(sourceId);
        fieldConfig.setFieldCode(fieldCode);
        fieldConfig.setFieldName(fieldName);
        fieldConfig.setFieldType(fieldType);
        fieldConfig.setLength(reqVo.getLength());
        fieldConfig.setShowFlag(resolveWebsiteShowFlag(fieldCode, reqVo.getShowFlag()));
        fieldConfig.setRequiredFlag(resolveWebsiteRequiredFlag(fieldCode, reqVo.getRequiredFlag()));
        fieldConfig.setTenantId(simpleUser.getTenantId());
        return fieldConfig;
    }

    private boolean isInvalidWebsiteFieldLength(Integer length) {
        return Objects.nonNull(length) && length <= 0;
    }

    private Boolean resolveWebsiteShowFlag(String fieldCode, Boolean showFlag) {
        if (isWebsiteDefaultRequiredField(fieldCode)) {
            return Boolean.TRUE;
        }
        return Objects.isNull(showFlag) ? Boolean.TRUE : showFlag;
    }

    private Boolean resolveWebsiteRequiredFlag(String fieldCode, Boolean requiredFlag) {
        if (isWebsiteDefaultRequiredField(fieldCode)) {
            return Boolean.TRUE;
        }
        return Objects.isNull(requiredFlag) ? Boolean.FALSE : requiredFlag;
    }

    private boolean isWebsiteDefaultRequiredField(String fieldCode) {
        return Objects.equals(WEBSITE_FIELD_CODE_NAME, fieldCode)
                || Objects.equals(WEBSITE_FIELD_CODE_PHONE, fieldCode);
    }

    private String normalizeFieldCode(String fieldCode) {
        String trimFieldCode = StrUtil.trim(fieldCode);
        return StrUtil.isBlank(trimFieldCode) ? null : trimFieldCode.toLowerCase(Locale.ROOT);
    }

    private String normalizeFieldType(String fieldType) {
        String trimFieldType = StrUtil.trim(fieldType);
        return StrUtil.isBlank(trimFieldType) ? null : trimFieldType.toLowerCase(Locale.ROOT);
    }

    private BaseResult<List<MarketingLeadAggregationWhiteDomain>> buildWhiteDomains(List<MarketingLeadAggregationWhiteDomainReqVo> whiteDomainReqVos,
                                                                                    Long sourceId,
                                                                                    SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(whiteDomainReqVos)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        if (whiteDomainReqVos.stream().anyMatch(Objects::isNull)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_DOMAIN_INVALID);
        }
        // 官网白名单按本次有效域名全量覆盖，空白域名表示前端删除该项。
        List<String> normalizedDomains = whiteDomainReqVos.stream()
                .filter(reqVo -> StrUtil.isNotBlank(reqVo.getDomain()))
                .map(MarketingLeadAggregationWhiteDomainReqVo::getDomain)
                .map(this::normalizeDomain)
                .toList();
        if (normalizedDomains.stream().anyMatch(StrUtil::isBlank)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_DOMAIN_INVALID);
        }
        List<String> domains = normalizedDomains.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(domains)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        if (domains.size() > WEBSITE_DOMAIN_LIMIT) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_DOMAIN_LIMIT);
        }
        List<MarketingLeadAggregationWhiteDomain> whiteDomains = domains.stream()
                .map(domain -> buildWhiteDomain(domain, sourceId, simpleUser))
                .toList();
        return BaseResult.ofSuccess(whiteDomains);
    }

    private MarketingLeadAggregationWhiteDomain buildWhiteDomain(String domain,
                                                                 Long sourceId,
                                                                 SimpleUserInfo simpleUser) {
        MarketingLeadAggregationWhiteDomain whiteDomain = new MarketingLeadAggregationWhiteDomain();
        whiteDomain.setSourceId(sourceId);
        whiteDomain.setDomain(domain);
        // 域名解析失败不阻断配置保存，接收链路白名单校验再按域名与IP综合判断。
        whiteDomain.setIps(resolveDomainIps(domain));
        whiteDomain.setTenantId(simpleUser.getTenantId());
        return whiteDomain;
    }

    private String normalizeDomain(String domain) {
        String trimDomain = StrUtil.trim(domain);
        if (StrUtil.isBlank(trimDomain)) {
            return null;
        }
        try {
            URI uri = trimDomain.contains("://") ? new URI(trimDomain) : new URI("https://" + trimDomain);
            String host = uri.getHost();
            if (StrUtil.isBlank(host)) {
                return null;
            }
            return host.toLowerCase(Locale.ROOT);
        } catch (URISyntaxException ex) {
            return null;
        }
    }

    private String resolveDomainIps(String domain) {
        String trimDomain = StrUtil.trim(domain);
        if (StrUtil.isBlank(trimDomain)) {
            return null;
        }
        // 输入本身是IP时直接存储，避免DNS解析失败导致白名单IP为空。
        String ipAddress = resolveIpAddress(trimDomain);
        if (StrUtil.isNotBlank(ipAddress)) {
            return ipAddress;
        }
        try {
            return Arrays.stream(InetAddress.getAllByName(trimDomain))
                    .map(InetAddress::getHostAddress)
                    .distinct()
                    .collect(Collectors.joining(","));
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolveIpAddress(String domain) {
        if (StrUtil.isBlank(domain)) {
            return null;
        }
        if (isIpv4Address(domain)) {
            return domain;
        }
        String ipv6Domain = unwrapIpv6Brackets(domain);
        if (!ipv6Domain.contains(":")) {
            return null;
        }
        try {
            InetAddress inetAddress = InetAddress.getByName(ipv6Domain);
            return inetAddress instanceof Inet6Address ? inetAddress.getHostAddress() : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private String unwrapIpv6Brackets(String domain) {
        if (domain.startsWith("[") && domain.endsWith("]")) {
            return domain.substring(1, domain.length() - 1);
        }
        return domain;
    }

    private boolean isIpv4Address(String domain) {
        String[] items = domain.split("\\.", -1);
        if (items.length != 4) {
            return false;
        }
        for (String item : items) {
            if (StrUtil.isBlank(item) || item.length() > 3) {
                return false;
            }
            for (int index = 0; index < item.length(); index++) {
                char currentChar = item.charAt(index);
                if (currentChar < '0' || currentChar > '9') {
                    return false;
                }
            }
            int value = Integer.parseInt(item);
            if (value > 255) {
                return false;
            }
        }
        return true;
    }

    private boolean isWebhookPlatform(MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        return MarketingLeadAggregationSourcePlatformEnum.FEIYU_CRM.equals(platformEnum)
                || MarketingLeadAggregationSourcePlatformEnum.BAIDU_MARKETING.equals(platformEnum)
                || MarketingLeadAggregationSourcePlatformEnum.TENCENT_ADS.equals(platformEnum);
    }

    private String defaultSuccessMessage(MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        if (MarketingLeadAggregationSourcePlatformEnum.TENCENT_ADS.equals(platformEnum)) {
            return RESPONSE_TENCENT_SUCCESS_MESSAGE;
        }
        return RESPONSE_SUCCESS_MESSAGE;
    }

    private String trimToNull(String value) {
        String trimValue = StrUtil.trim(value);
        return StrUtil.isBlank(trimValue) ? null : trimValue;
    }

    private String encodeClientSecret(String clientSecret) {
        return passwordEncoder.encode(StrUtil.trim(clientSecret));
    }

    private String decodeClientSecretSafely(String clientSecret) {
        if (StrUtil.isBlank(clientSecret)) {
            return null;
        }
        try {
            return passwordEncoder.decode(clientSecret);
        } catch (Exception ex) {
            return null;
        }
    }

    private String decodeClientSecret(String clientSecret) {
        if (StrUtil.isBlank(clientSecret)) {
            return null;
        }
        return passwordEncoder.decode(clientSecret);
    }

    private boolean shouldValidateDouyinToken(MarketingLeadAggregationSource source,
                                              String targetClientKey,
                                              String targetClientSecret,
                                              String currentClientSecret) {
        if (StrUtil.isBlank(targetClientKey) || StrUtil.isBlank(targetClientSecret)) {
            return false;
        }
        if (!Objects.equals(StrUtil.trim(source.getClientKey()), targetClientKey)) {
            return true;
        }
        return !Objects.equals(StrUtil.trim(currentClientSecret), targetClientSecret);
    }

    private boolean isDouyinConfigUnchecked(Integer configCheckStatus) {
        return Objects.isNull(configCheckStatus) || Objects.equals(configCheckStatus, CONFIG_CHECK_STATUS_UNCHECKED);
    }

    private void validateDouyinToken(MarketingLeadAggregationSource oldSource,
                                     MarketingLeadAggregationSource targetSource,
                                     String targetClientSecret) {
        if (Objects.nonNull(oldSource) && StrUtil.isNotBlank(oldSource.getClientKey())) {
            douyinLaikeLeadClient.evictAccessToken(oldSource);
        }
        if (Objects.nonNull(targetSource) && StrUtil.isNotBlank(targetSource.getClientKey())) {
            douyinLaikeLeadClient.evictAccessToken(targetSource);
        }
        douyinLaikeLeadClient.getAccessToken(targetSource, targetClientSecret);
    }

    private void updateDouyinConfigCheckStatus(Long sourceId,
                                               Long tenantId,
                                               Integer configCheckStatus,
                                               String configCheckFailReason,
                                               Date configCheckTime) {
        baseMapper.updateConfigCheckStatusQuietly(sourceId, tenantId, configCheckStatus, configCheckFailReason,
                configCheckTime, NormalDeleteEnum.NORMAL.getKey());
    }

    private MarketingLeadAggregationSource buildTokenCacheSource(Long sourceId, String clientKey) {
        MarketingLeadAggregationSource tokenCacheSource = new MarketingLeadAggregationSource();
        tokenCacheSource.setSourceId(sourceId);
        tokenCacheSource.setClientKey(StrUtil.trim(clientKey));
        return tokenCacheSource;
    }

    private MarketingLeadAggregationSourceBasicDto buildBasicDto(MarketingLeadAggregationSourceBasicSaveReqVo reqVo,
                                                                 Long orgId,
                                                                 Long excludeSourceId) {
        MarketingLeadAggregationSourceBasicDto basicDto = new MarketingLeadAggregationSourceBasicDto();
        basicDto.setSourceName(reqVo.getSourceName());
        basicDto.setImportTarget(reqVo.getImportTarget());
        basicDto.setAssignUserIds(reqVo.getAssignUserIds());
        basicDto.setPublicDeptIds(reqVo.getPublicDeptIds());
        basicDto.setSourceAuxId(reqVo.getSourceAuxId());
        basicDto.setCustomerLevel(reqVo.getCustomerLevel());
        basicDto.setPersonChargeId(reqVo.getPersonChargeId());
        basicDto.setTraceStatus(reqVo.getTraceStatus());
        basicDto.setOrgId(orgId);
        basicDto.setExcludeSourceId(excludeSourceId);
        return basicDto;
    }

    private MarketingLeadAggregationSourceBasicDto buildBasicDto(MarketingLeadAggregationSourceBasicUpdateReqVo reqVo,
                                                                 Long orgId,
                                                                 Long excludeSourceId) {
        MarketingLeadAggregationSourceBasicDto basicDto = new MarketingLeadAggregationSourceBasicDto();
        basicDto.setSourceName(reqVo.getSourceName());
        basicDto.setImportTarget(reqVo.getImportTarget());
        basicDto.setAssignUserIds(reqVo.getAssignUserIds());
        basicDto.setPublicDeptIds(reqVo.getPublicDeptIds());
        basicDto.setSourceAuxId(reqVo.getSourceAuxId());
        basicDto.setCustomerLevel(reqVo.getCustomerLevel());
        basicDto.setTraceStatus(reqVo.getTraceStatus());
        basicDto.setPersonChargeId(reqVo.getPersonChargeId());
        basicDto.setOrgId(orgId);
        basicDto.setExcludeSourceId(excludeSourceId);
        return basicDto;
    }

    private BaseResult<Void> fillBasicFields(MarketingLeadAggregationSource source,
                                             MarketingLeadAggregationSourceBasicDto basicDto) {
        BaseResult<Void> sourceNameResult = validateSourceName(basicDto.getSourceName(), basicDto.getOrgId(), basicDto.getExcludeSourceId());
        if (!sourceNameResult.isSuccess()) {
            return sourceNameResult;
        }
        MarketingLeadAggregationImportTargetEnum importTargetEnum = MarketingLeadAggregationImportTargetEnum.getByCode(basicDto.getImportTarget());
        if (Objects.isNull(importTargetEnum)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_IMPORT_TARGET_INVALID);
        }
        if (!JHLongUtil.isNotNullOrZero(basicDto.getSourceAuxId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_AUX_REQUIRED);
        }
        String sourceAuxName = resolveSourceAuxName(basicDto.getSourceAuxId());
        if (StrUtil.isBlank(sourceAuxName)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_AUX_INVALID);
        }
        if (!isValidCustomerLevel(basicDto.getCustomerLevel())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_CUSTOMER_LEVEL_INVALID);
        }

        if (hasInvalidIds(basicDto.getAssignUserIds())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_ASSIGN_USER_INVALID);
        }
        if (hasInvalidIds(basicDto.getPublicDeptIds())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_DEPT_INVALID);
        }
        List<Long> normalizedAssignUserIds = normalizeIds(basicDto.getAssignUserIds());
        List<Long> normalizedPublicDeptIds = normalizeIds(basicDto.getPublicDeptIds());

        if (requiresAssignUser(importTargetEnum) && CollUtil.isEmpty(normalizedAssignUserIds)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_ASSIGN_USER_REQUIRED);
        }
        if (requiresDept(importTargetEnum) && CollUtil.isEmpty(normalizedPublicDeptIds)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_DEPT_REQUIRED);
        }

        BaseResult<String> assignUserNamesResult = resolveAssignUserNames(normalizedAssignUserIds, basicDto.getOrgId());
        if (!assignUserNamesResult.isSuccess()) {
            return BaseResult.ofFail(assignUserNamesResult.errorCode());
        }
        BaseResult<String> publicDeptNamesResult = resolveDeptNames(normalizedPublicDeptIds, basicDto.getOrgId());
        if (!publicDeptNamesResult.isSuccess()) {
            return BaseResult.ofFail(publicDeptNamesResult.errorCode());
        }

        Long targetTraceStatus = resolveTraceStatus(importTargetEnum, basicDto.getTraceStatus(), basicDto.getOrgId());
        if (Objects.isNull(targetTraceStatus)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_TRACE_STATUS_INVALID);
        }

        boolean saveAssignUser = requiresAssignUser(importTargetEnum);
        boolean saveDept = usesDept(importTargetEnum);
        source.setSourceName(StrUtil.trim(basicDto.getSourceName()));
        source.setImportTarget(importTargetEnum.getCode());
        source.setAssignUserIds(saveAssignUser ? joinLongList(normalizedAssignUserIds) : null);
        source.setAssignUserNames(saveAssignUser ? assignUserNamesResult.getData() : null);
        source.setPublicDeptIds(saveDept ? joinLongList(normalizedPublicDeptIds) : null);
        source.setPublicDeptNames(saveDept ? publicDeptNamesResult.getData() : null);
        source.setSourceAuxId(basicDto.getSourceAuxId());
        source.setSourceAuxName(sourceAuxName);
        source.setCustomerLevel(basicDto.getCustomerLevel());
        source.setPersonChargeId(basicDto.getPersonChargeId());
        source.setTraceStatus(targetTraceStatus);
        return BaseResult.ofSuccess();
    }

    private BaseResult<Void> validateSourceName(String sourceName, Long orgId, Long excludeSourceId) {
        String trimSourceName = StrUtil.trim(sourceName);
        if (StrUtil.isBlank(trimSourceName)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_REQUIRED);
        }
        if (StrUtil.length(trimSourceName) > SOURCE_NAME_MAX_LENGTH) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_LENGTH_ERROR);
        }
        Long count = baseMapper.countBySourceName(trimSourceName, orgId, excludeSourceId);
        if (Objects.nonNull(count) && count > 0) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NAME_EXIST);
        }
        return BaseResult.ofSuccess();
    }

    private boolean isSourceNameDuplicate(DuplicateKeyException ex) {
        if (Objects.isNull(ex)) {
            return false;
        }
        if (StrUtil.containsIgnoreCase(ex.getMessage(), UK_TEN_ORG_NAME_ACTIVE)) {
            return true;
        }
        Throwable mostSpecificCause = ex.getMostSpecificCause();
        return Objects.nonNull(mostSpecificCause)
                && StrUtil.containsIgnoreCase(mostSpecificCause.getMessage(), UK_TEN_ORG_NAME_ACTIVE);
    }

    private boolean existsNormalSource(Long sourceId, Long orgId) {
        return count(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getSourceId, sourceId)
                .eq(MarketingLeadAggregationSource::getOrgId, orgId)) > 0;
    }

    private MarketingLeadAggregationSource getNormalSource(Long sourceId, Long orgId) {
        return getOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getSourceId, sourceId)
                .eq(MarketingLeadAggregationSource::getOrgId, orgId));
    }

    private BaseResult<String> resolveAssignUserNames(List<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess(null);
        }
        List<SysUser> users = sysUserQueryService.getUserByIds(userIds).stream()
                .filter(user -> Objects.equals(user.getOrgId(), orgId)
                        && Objects.equals(user.getUserStatus(), UserStatusEnum.NORMAL.getValue()))
                .toList();
        if (users.size() != userIds.size()) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_ASSIGN_USER_INVALID);
        }
        Map<Long, String> userNameMap = users.stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (v1, v2) -> v1));
        if (userIds.stream().map(userNameMap::get).anyMatch(StrUtil::isBlank)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_ASSIGN_USER_INVALID);
        }
        String userNames = joinOrderedNames(userIds, userNameMap);
        if (StrUtil.isBlank(userNames)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_ASSIGN_USER_INVALID);
        }
        return BaseResult.ofSuccess(userNames);
    }

    private BaseResult<String> resolveDeptNames(List<Long> deptIds, Long orgId) {
        if (CollUtil.isEmpty(deptIds)) {
            return BaseResult.ofSuccess(null);
        }
        List<SysDept> depts = sysDeptService.getEnableDeptByDeptIds(deptIds).stream()
                .filter(dept -> Objects.equals(dept.getOrgId(), orgId))
                .toList();
        if (depts.size() != deptIds.size()) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_DEPT_INVALID);
        }
        Map<Long, String> deptNameMap = depts.stream()
                .collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName, (v1, v2) -> v1));
        if (deptIds.stream().map(deptNameMap::get).anyMatch(StrUtil::isBlank)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_DEPT_INVALID);
        }
        String deptNames = joinOrderedNames(deptIds, deptNameMap);
        if (StrUtil.isBlank(deptNames)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_DEPT_INVALID);
        }
        return BaseResult.ofSuccess(deptNames);
    }

    private String joinOrderedNames(List<Long> ids, Map<Long, String> nameMap) {
        // 用户、部门查询不保证顺序，名称快照必须按前端入参ID顺序回填。
        return ids.stream()
                .map(nameMap::get)
                .map(StrUtil::trim)
                .collect(Collectors.joining(","));
    }

    private String resolveSourceAuxName(Long sourceAuxId) {
        Map<Long, String> sourceAuxMap = sysAuxiliaryService.customerSourceMap();
        return sourceAuxMap.get(sourceAuxId);
    }

    private Long resolveTraceStatus(MarketingLeadAggregationImportTargetEnum importTargetEnum,
                                    Long traceStatus,
                                    Long orgId) {
        if (Objects.equals(importTargetEnum.getBusinessType(), MarketingLeadAggregationBusinessTypeEnum.CLUE.getCode())) {
            return Long.valueOf(BoClueTraceStatusEnum.TRACE_STATUS_ONE.getCode());
        }
        // CRM跟进状态辅助资料允许0值，是否有效以辅助资料配置为准。
        if (Objects.isNull(traceStatus)) {
            return null;
        }
        Map<Long, String> traceStatusMap = sysAuxiliaryService.auxiliaryByOrgMap(AuxiliaryConstants.CRM_FOLLOW_UP_STATUS, orgId);
        return traceStatusMap.containsKey(traceStatus) ? traceStatus : null;
    }

    private boolean isValidCustomerLevel(Integer customerLevel) {
        return Objects.nonNull(customerLevel)
                && customerLevel >= CUSTOMER_LEVEL_MIN
                && customerLevel <= CUSTOMER_LEVEL_MAX;
    }

    private boolean requiresAssignUser(MarketingLeadAggregationImportTargetEnum importTargetEnum) {
        return MarketingLeadAggregationImportTargetEnum.PRIVATE_CLUE.equals(importTargetEnum)
                || MarketingLeadAggregationImportTargetEnum.PRIVATE_CUSTOMER.equals(importTargetEnum);
    }

    private boolean requiresDept(MarketingLeadAggregationImportTargetEnum importTargetEnum) {
        return MarketingLeadAggregationImportTargetEnum.PRIVATE_CUSTOMER.equals(importTargetEnum)
                || MarketingLeadAggregationImportTargetEnum.PUBLIC_CUSTOMER.equals(importTargetEnum);
    }

    private boolean usesDept(MarketingLeadAggregationImportTargetEnum importTargetEnum) {
        return MarketingLeadAggregationImportTargetEnum.PUBLIC_CLUE.equals(importTargetEnum)
                || MarketingLeadAggregationImportTargetEnum.PRIVATE_CUSTOMER.equals(importTargetEnum)
                || MarketingLeadAggregationImportTargetEnum.PUBLIC_CUSTOMER.equals(importTargetEnum);
    }

    private boolean hasInvalidIds(List<Long> ids) {
        return CollUtil.isNotEmpty(ids) && ids.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id));
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
    }

    private String joinLongList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return null;
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private MarketingLeadAggregationSourceBasicDetailRespVo buildBasicDetailResp(MarketingLeadAggregationSource source, Long orgId) {
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform());
        MarketingLeadAggregationImportTargetEnum importTargetEnum = MarketingLeadAggregationImportTargetEnum.getByCode(source.getImportTarget());
        MarketingLeadAggregationSourceBasicDetailRespVo respVo = new MarketingLeadAggregationSourceBasicDetailRespVo();
        respVo.setSourceId(source.getSourceId());
        respVo.setSourceName(source.getSourceName());
        respVo.setSourcePlatform(source.getSourcePlatform());
        respVo.setSourcePlatformName(Objects.nonNull(platformEnum) ? platformEnum.getDesc() : null);
        respVo.setImportTarget(source.getImportTarget());
        respVo.setImportTargetName(Objects.nonNull(importTargetEnum) ? importTargetEnum.getDesc() : null);
        respVo.setAssignUserIds(splitLongList(source.getAssignUserIds()));
        respVo.setAssignUserNames(splitStringList(source.getAssignUserNames()));
        respVo.setPublicDeptIds(splitLongList(source.getPublicDeptIds()));
        respVo.setPublicDeptNames(splitStringList(source.getPublicDeptNames()));
        respVo.setSourceAuxId(source.getSourceAuxId());
        respVo.setSourceAuxName(source.getSourceAuxName());
        respVo.setCustomerLevel(source.getCustomerLevel());
        respVo.setTraceStatus(source.getTraceStatus());
        respVo.setTraceStatusName(resolveTraceStatusName(source.getImportTarget(), source.getTraceStatus(), orgId));
        respVo.setPersonChargeId(source.getPersonChargeId());
        SysUser sysUser = sysUserQueryService.getUserById(source.getPersonChargeId());
        respVo.setPersonChargeDisabled(false);
        if (Objects.nonNull(sysUser)) {
            respVo.setPersonChargeName(sysUser.getRealName());
            if (Objects.equals(sysUser.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                respVo.setPersonChargeDisabled(true);
            }
        }
        return respVo;
    }

    private MarketingLeadAggregationSourcePlatformDetailRespVo buildPlatformDetailResp(MarketingLeadAggregationSource source,
                                                                                       MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        MarketingLeadAggregationSourcePlatformDetailRespVo respVo = new MarketingLeadAggregationSourcePlatformDetailRespVo();
        respVo.setSourceId(source.getSourceId());
        respVo.setSourcePlatform(source.getSourcePlatform());
        respVo.setSourcePlatformName(platformEnum.getDesc());
        respVo.setIsCustomFieldConfig(source.getIsCustomFieldConfig());
        if (MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.equals(platformEnum)) {
            respVo.setClientKey(source.getClientKey());
            respVo.setLaikeAccountId(source.getLaikeAccountId());
            respVo.setClientSecret(decodeClientSecret(source.getClientSecret()));
            return respVo;
        }
        if (MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            respVo.setWebsiteToken(source.getWebsiteToken());
            respVo.setWebhookUrl(source.getWebhookUrl());
            respVo.setEmbedJsUrl(buildWebsiteEmbedJsUrl(source.getRuleCode()));
            respVo.setFieldConfigs(listFieldConfigResp(source.getSourceId()));
            respVo.setWhiteDomains(listWhiteDomainResp(source.getSourceId()));
            respVo.setCustomFieldConfigs(listCustomFieldConfigResp(source.getSourceId()));
            return respVo;
        }
        if (isWebhookPlatform(platformEnum)) {
            respVo.setWebhookUrl(source.getWebhookUrl());
        }
        return respVo;
    }

    private List<MarketingLeadAggregationFieldConfigRespVo> listFieldConfigResp(Long sourceId) {
        return fieldConfigService.list(new LambdaQueryWrapper<MarketingLeadAggregationFieldConfig>()
                        .eq(MarketingLeadAggregationFieldConfig::getSourceId, sourceId)
                        .orderByAsc(MarketingLeadAggregationFieldConfig::getFieldId))
                .stream()
                .map(this::buildFieldConfigResp)
                .toList();
    }

    private MarketingLeadAggregationFieldConfigRespVo buildFieldConfigResp(MarketingLeadAggregationFieldConfig fieldConfig) {
        MarketingLeadAggregationFieldConfigRespVo respVo = new MarketingLeadAggregationFieldConfigRespVo();
        respVo.setFieldId(fieldConfig.getFieldId());
        respVo.setFieldCode(fieldConfig.getFieldCode());
        respVo.setFieldName(fieldConfig.getFieldName());
        respVo.setFieldType(fieldConfig.getFieldType());
        respVo.setLength(fieldConfig.getLength());
        respVo.setShowFlag(fieldConfig.getShowFlag());
        respVo.setRequiredFlag(fieldConfig.getRequiredFlag());
        return respVo;
    }

    private List<MarketingLeadAggregationWhiteDomainRespVo> listWhiteDomainResp(Long sourceId) {
        return whiteDomainService.list(new LambdaQueryWrapper<MarketingLeadAggregationWhiteDomain>()
                        .eq(MarketingLeadAggregationWhiteDomain::getSourceId, sourceId)
                        .orderByAsc(MarketingLeadAggregationWhiteDomain::getId))
                .stream()
                .map(this::buildWhiteDomainResp)
                .toList();
    }

    private List<MarketingLeadAggregationCustomFieldConfig> listCustomFieldConfigResp(Long sourceId) {
        return customFieldConfigService.list(new LambdaQueryWrapper<MarketingLeadAggregationCustomFieldConfig>()
                .eq(MarketingLeadAggregationCustomFieldConfig::getSourceId, sourceId));
    }

    private MarketingLeadAggregationWhiteDomainRespVo buildWhiteDomainResp(MarketingLeadAggregationWhiteDomain whiteDomain) {
        MarketingLeadAggregationWhiteDomainRespVo respVo = new MarketingLeadAggregationWhiteDomainRespVo();
        respVo.setId(whiteDomain.getId());
        respVo.setDomain(whiteDomain.getDomain());
        respVo.setIps(whiteDomain.getIps());
        return respVo;
    }

    private MarketingLeadAggregationSourceSaveRespVo buildSaveResp(MarketingLeadAggregationSource source) {
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByCode(source.getSourcePlatform());
        MarketingLeadAggregationSourceSaveRespVo respVo = new MarketingLeadAggregationSourceSaveRespVo();
        respVo.setSourceId(source.getSourceId());
        respVo.setSourcePlatform(source.getSourcePlatform());
        respVo.setSourcePlatformName(Objects.nonNull(platformEnum) ? platformEnum.getDesc() : null);
        respVo.setRuleCode(source.getRuleCode());
        respVo.setWebhookUrl(source.getWebhookUrl());
        respVo.setWebsiteToken(source.getWebsiteToken());
        if (MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            respVo.setEmbedJsUrl(buildWebsiteEmbedJsUrl(source.getRuleCode()));
        }
        return respVo;
    }

    private String newSimpleUuid() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String buildWebhookUrl(MarketingLeadAggregationSourcePlatformEnum platformEnum, String ruleCode) {
        if (Objects.isNull(platformEnum) || StrUtil.isBlank(platformEnum.getPlatformCode()) || StrUtil.isBlank(ruleCode)) {
            return null;
        }
        return buildAddressUrl(WEBHOOK_PATH_PREFIX + platformEnum.getPlatformCode() + "/" + ruleCode);
    }

    private String buildWebsiteEmbedJsUrl(String ruleCode) {
        if (StrUtil.isBlank(ruleCode)) {
            return null;
        }
        return buildAddressUrl(WEBSITE_EMBED_JS_PATH_PREFIX + ruleCode + WEBSITE_EMBED_JS_PATH_SUFFIX);
    }

    private String buildAddressUrl(String path) {
        if (StrUtil.isBlank(path)) {
            return null;
        }
        String baseUrl = StrUtil.blankToDefault(StrUtil.trim(webhookBaseUrl), DEFAULT_WEBHOOK_BASE_URL);
        return StrUtil.removeSuffix(baseUrl, "/") + path;
    }

    private void fillSourceDetail(MarketingLeadAggregationSourceDetailRespVo detail, Long orgId) {
        fillDetailBasicLists(detail);
        normalizeDetailAssignTarget(detail);
        fillTraceStatusName(detail, orgId);
    }

    private void normalizeDetailAssignTarget(MarketingLeadAggregationSourceDetailRespVo detail) {
        MarketingLeadAggregationImportTargetEnum importTargetEnum =
                MarketingLeadAggregationImportTargetEnum.getByCode(detail.getImportTarget());
        if (!requiresAssignUser(importTargetEnum)) {
            detail.setAssignUserNames(Collections.emptyList());
        }
    }

    private void fillTraceStatusName(MarketingLeadAggregationSourceDetailRespVo detail, Long orgId) {
        detail.setTraceStatusName(resolveTraceStatusName(detail.getImportTarget(), detail.getTraceStatus(), orgId));
    }

    private String resolveTraceStatusName(Integer importTarget, Long traceStatus, Long orgId) {
        MarketingLeadAggregationImportTargetEnum importTargetEnum = MarketingLeadAggregationImportTargetEnum.getByCode(importTarget);
        if (Objects.isNull(importTargetEnum)) {
            return null;
        }
        if (Objects.equals(importTargetEnum.getBusinessType(), MarketingLeadAggregationBusinessTypeEnum.CLUE.getCode())) {
            return BoClueTraceStatusEnum.TRACE_STATUS_ONE.getDesc();
        }
        if (Objects.isNull(traceStatus)) {
            return null;
        }
        Map<Long, String> traceStatusMap = sysAuxiliaryService.auxiliaryByOrgMap(AuxiliaryConstants.CRM_FOLLOW_UP_STATUS, orgId);
        return traceStatusMap.get(traceStatus);
    }

    private void fillDetailBasicLists(MarketingLeadAggregationSourceDetailRespVo detail) {
        detail.setAssignUserNames(splitStringList(detail.getAssignUserNamesStr()));
        detail.setPublicDeptNames(splitStringList(detail.getPublicDeptNamesStr()));
        detail.setPersonChargeDisabled(false);
        SysUser sysUser = sysUserQueryService.getUserById(detail.getPersonChargeId());
        if (Objects.nonNull(sysUser)) {
            detail.setPersonChargeName(sysUser.getRealName());
            if (Objects.equals(sysUser.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                detail.setPersonChargeDisabled(true);
            }
        }
    }

    private List<String> splitStringList(String value) {
        if (StrUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        return Arrays.stream(value.split(","))
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    private List<Long> splitLongList(String value) {
        if (StrUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        return Arrays.stream(value.split(","))
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .map(this::parseLongId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
    }

    private Long parseLongId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 处理负责人名称和状态
     */
    private void handlerPersonChargeName(List<MarketingLeadAggregationSourcePageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> userIdList = records.stream().map(MarketingLeadAggregationSourcePageRespVo::getPersonChargeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(userIdList)) {
            return;
        }
        List<SysUser> userList = sysUserQueryService.getUserByIds(userIdList);
        Map<Long, SysUser> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
        for (MarketingLeadAggregationSourcePageRespVo r : records) {
            SysUser sysUser = userMap.get(r.getPersonChargeId());
            if (Objects.isNull(sysUser)) {
                continue;
            }
            r.setPersonChargeName(sysUser.getRealName());
            r.setPersonChargeDisabled(false);
            if (Objects.equals(sysUser.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                r.setPersonChargeDisabled(true);
            }
        }
    }

    /**
     * 编辑权限校验
     *
     * @param source 来源信息
     * @return 是否可以修改
     */
    private ErrorCodeModel checkPermission(MarketingLeadAggregationSource source) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return null;
        }
        HttpServletRequest servletRequest = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        Set<Long> currentUserAuthScopeUser = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);
        if (CollUtil.isEmpty(currentUserAuthScopeUser)) {
            return BusinessCenterErrorCode.BIZ_SELECTED_PERMISSION_NOT_UPDATE;
        }
        if (currentUserAuthScopeUser.contains(NumberConstants.LONG_ZERO) || currentUserAuthScopeUser.contains(source.getCreateBy()) || currentUserAuthScopeUser.contains(source.getPersonChargeId())) {
            return null;
        }
        return BusinessCenterErrorCode.BIZ_SELECTED_PERMISSION_NOT_UPDATE;
    }

}
