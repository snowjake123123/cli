package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrTemplateFieldMapper;
import com.huake.erp.co.dao.report.CoWrTemplateMapper;
import com.huake.erp.co.dao.report.CoWrTemplateScopeMapper;
import com.huake.erp.co.entity.report.CoWrTemplate;
import com.huake.erp.co.entity.report.CoWrTemplateField;
import com.huake.erp.co.entity.report.CoWrTemplateScope;
import com.huake.erp.co.enums.report.FieldTypeEnum;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import com.huake.erp.co.vo.req.report.CoWrTemplateFieldVo;
import com.huake.erp.co.vo.req.report.CoWrTemplateIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplatePageReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplatePreviewReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplateSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplateScopeVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplateDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplateFieldRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplatePageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplatePreviewRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 工作报告中心-模板服务
 * <p>
 * 负责模板分页、保存、启停、删除、预览与适用人员预览；
 * 字段定义以「版本 0」承载草稿，启用时复制为正式发布版本。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrTemplateService extends ServiceImpl<CoWrTemplateMapper, CoWrTemplate> {

    /**
     * 字段数量上限
     */
    private static final int FIELD_MAX_SIZE = 30;

    /**
     * 草稿版本号
     */
    private static final int DRAFT_VERSION = 0;

    /**
     * 未配置展示占位
     */
    private static final String EMPTY_PLACEHOLDER = "—";

    @Resource
    private CoWrTemplateFieldMapper coWrTemplateFieldMapper;

    @Resource
    private CoWrTemplateScopeMapper coWrTemplateScopeMapper;

    @Resource
    private CoWrRecordMapper coWrRecordMapper;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    @Resource
    private CoWrLogService coWrLogService;

    /**
     * 模板分页查询
     *
     * @param reqVo 查询参数
     * @return 模板分页结果
     */
    public BaseResult<Page<CoWrTemplatePageRespVo>> page(CoWrTemplatePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrTemplatePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoWrTemplatePageRespVo> result = baseMapper.page(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (CoWrTemplatePageRespVo vo : result.getRecords()) {
                ReportTypeEnum type = ReportTypeEnum.of(vo.getReportType());
                vo.setReportTypeName(type == null ? null : type.getDesc());
                vo.setDeptNames(blankToDash(vo.getDeptNames()));
                vo.setPostNames(blankToDash(vo.getPostNames()));
                vo.setRoleNames(blankToDash(vo.getRoleNames()));
                vo.setUserNames(blankToDash(vo.getUserNames()));
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 模板列表动态漏斗查询
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(CoWrTemplatePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrFunnelItemVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnel(page, reqVo));
    }

    /**
     * 模板详情（编辑回显，优先返回待发布草稿版本字段）
     *
     * @param templateId 模板ID
     * @param version    指定字段版本（历史报告回显时传报告记录的 templateVersion）
     * @return 模板详情
     */
    public BaseResult<CoWrTemplateDetailRespVo> detail(Long templateId, Integer version) {
        CoWrTemplate template = baseMapper.selectById(templateId);
        if (template == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "模板不存在");
        }
        CoWrTemplateDetailRespVo respVo = new CoWrTemplateDetailRespVo();
        respVo.setTemplateId(template.getTemplateId());
        respVo.setTemplateName(template.getTemplateName());
        respVo.setReportType(template.getReportType());
        respVo.setStatus(template.getStatus());
        respVo.setCurrentVersion(template.getCurrentVersion());
        int currentVersion = template.getCurrentVersion() == null ? DRAFT_VERSION : template.getCurrentVersion();
        List<CoWrTemplateField> fields;
        if (version != null && version > 0) {
            // 历史报告回显：按报告保存时的模板版本读取字段，避免模板修改影响历史内容
            fields = coWrTemplateFieldMapper.selectByTemplateId(templateId, version);
        } else {
            fields = coWrTemplateFieldMapper.selectByTemplateId(templateId, currentVersion + 1);
            if (CollUtil.isEmpty(fields)) {
                fields = coWrTemplateFieldMapper.selectByTemplateId(templateId, currentVersion);
            }
        }
        respVo.setFieldList(buildFieldRespFromEntity(fields));
        List<CoWrTemplateScope> scopes = coWrTemplateScopeMapper.selectByTemplateId(templateId);
        List<CoWrRuleScopeVo> scopeList = new ArrayList<>(scopes.size());
        for (CoWrTemplateScope scope : scopes) {
            CoWrRuleScopeVo scopeVo = new CoWrRuleScopeVo();
            scopeVo.setScopeType(scope.getScopeType());
            scopeVo.setTargetId(scope.getTargetId());
            scopeVo.setTargetName(scope.getTargetName());
            scopeList.add(scopeVo);
        }
        respVo.setScopeList(scopeList);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 模板字段实体转展示数据
     *
     * @param fields 字段实体集合
     * @return 字段展示集合
     */
    private List<CoWrTemplateFieldRespVo> buildFieldRespFromEntity(List<CoWrTemplateField> fields) {
        if (CollUtil.isEmpty(fields)) {
            return Collections.emptyList();
        }
        List<CoWrTemplateFieldVo> fieldList = new ArrayList<>(fields.size());
        for (CoWrTemplateField field : fields) {
            CoWrTemplateFieldVo vo = new CoWrTemplateFieldVo();
            vo.setFieldId(field.getFieldId());
            vo.setFieldKey(field.getFieldKey());
            vo.setFieldLabel(field.getFieldLabel());
            vo.setFieldType(field.getFieldType());
            vo.setRequiredFlag(field.getRequiredFlag());
            vo.setSortNo(field.getSortNo());
            vo.setOptionsJson(field.getOptionsJson());
            vo.setUnit(field.getUnit());
            vo.setMaxLength(field.getMaxLength());
            vo.setDecimalPlaces(field.getDecimalPlaces());
            vo.setScoreMax(field.getScoreMax());
            vo.setScoreMin(field.getScoreMin());
            vo.setPercentMax(field.getPercentMax());
            fieldList.add(vo);
        }
        return buildFieldResp(fieldList);
    }

    /**
     * 保存模板（新增或修改）
     *
     * @param reqVo 保存参数
     * @return 模板ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(CoWrTemplateSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        if (reqVo.getReportType() == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告类型不能为空");
        }
        validateFields(reqVo.getFieldList());
        boolean isNew = JHLongUtil.isNullOrZero(reqVo.getTemplateId());
        CoWrTemplate template;
        if (isNew) {
            template = new CoWrTemplate();
            template.setOrgId(orgId);
            template.setStatus(0);
            template.setCurrentVersion(DRAFT_VERSION);
            template.setCreateName(simpleUser == null ? null : simpleUser.getRealName());
        } else {
            template = baseMapper.selectById(reqVo.getTemplateId());
            if (template == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "模板不存在");
            }
            // 启用状态的模板不可修改，需先停用
            if (Objects.equals(template.getStatus(), 1)) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "启用状态的模板不可修改，请先停用");
            }
            if (!Objects.equals(template.getReportType(), reqVo.getReportType())) {
                throw new ServiceException(WrErrorCode.WR_TEMPLATE_TYPE_IMMUTABLE);
            }
        }
        // 模板名同组织同报告类型唯一
        Long nameCount = baseMapper.countByTemplateName(orgId, reqVo.getReportType(),
                reqVo.getTemplateName(), reqVo.getTemplateId());
        if (nameCount != null && nameCount > 0) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "模板名称已存在");
        }
        // 编辑已存在模板时，字段写入「待发布草稿版本」（currentVersion+1），不覆盖已发布版本
        int currentVersion = template.getCurrentVersion() == null ? DRAFT_VERSION : template.getCurrentVersion();
        int fieldVersion = isNew ? DRAFT_VERSION : currentVersion + 1;
        if (!isNew) {
            // 编辑后回到草稿态，需重新启用发布
            template.setStatus(0);
        }
        template.setTemplateName(reqVo.getTemplateName());
        template.setReportType(reqVo.getReportType());
        saveOrUpdate(template);
        Long templateId = template.getTemplateId();
        // 明细先删后加（仅清理目标草稿版本）
        coWrTemplateScopeMapper.deleteByTemplateId(templateId);
        coWrTemplateFieldMapper.delete(new LambdaQueryWrapper<CoWrTemplateField>()
                .eq(CoWrTemplateField::getTemplateId, templateId)
                .eq(CoWrTemplateField::getVersion, fieldVersion));
        saveScopes(templateId, orgId, reqVo.getScopeList());
        saveFields(templateId, orgId, fieldVersion, reqVo.getFieldList());
        coWrLogService.record(LogObjectTypeEnum.TEMPLATE.getCode(), templateId, template.getTemplateName(),
                isNew ? "新增" : "修改", null);
        return BaseResult.ofSuccess(templateId);
    }

    /**
     * 启用模板（发布新版本并复制字段定义）
     *
     * @param reqVo 启用参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> enable(CoWrTemplateIdReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getTemplateIds())) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        for (Long templateId : reqVo.getTemplateIds()) {
            CoWrTemplate template = baseMapper.selectById(templateId);
            if (template == null) {
                continue;
            }
            int currentVersion = template.getCurrentVersion() == null ? DRAFT_VERSION : template.getCurrentVersion();
            int newVersion = currentVersion + 1;
            // 优先发布编辑产生的草稿版本；无草稿时复制当前版本
            List<CoWrTemplateField> draftFields = coWrTemplateFieldMapper.selectByTemplateId(templateId, newVersion);
            if (CollUtil.isEmpty(draftFields)) {
                List<CoWrTemplateField> currentFields = coWrTemplateFieldMapper.selectByTemplateId(templateId, currentVersion);
                if (CollUtil.isEmpty(currentFields)) {
                    throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, "模板字段不能为空");
                }
                List<CoWrTemplateField> publishFields = new ArrayList<>(currentFields.size());
                for (CoWrTemplateField field : currentFields) {
                    CoWrTemplateField copy = new CoWrTemplateField();
                    copy.setTemplateId(templateId);
                    copy.setOrgId(orgId);
                    copy.setVersion(newVersion);
                    copy.setFieldKey(field.getFieldKey());
                    copy.setFieldLabel(field.getFieldLabel());
                    copy.setFieldType(field.getFieldType());
                    copy.setRequiredFlag(field.getRequiredFlag());
                    copy.setSortNo(field.getSortNo());
                    copy.setOptionsJson(field.getOptionsJson());
                    copy.setUnit(field.getUnit());
                    copy.setMaxLength(field.getMaxLength());
                    copy.setDecimalPlaces(field.getDecimalPlaces());
                    copy.setScoreMax(field.getScoreMax());
                    copy.setScoreMin(field.getScoreMin());
                    copy.setPercentMax(field.getPercentMax());
                    publishFields.add(copy);
                }
                for (CoWrTemplateField field : publishFields) {
                    coWrTemplateFieldMapper.insert(field);
                }
            }
            template.setStatus(1);
            template.setCurrentVersion(newVersion);
            updateById(template);
            coWrLogService.record(LogObjectTypeEnum.TEMPLATE.getCode(), templateId, template.getTemplateName(), "启用", null);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 停用模板
     *
     * @param reqVo 停用参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> disable(CoWrTemplateIdReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getTemplateIds())) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long templateId : reqVo.getTemplateIds()) {
            CoWrTemplate template = baseMapper.selectById(templateId);
            if (template == null) {
                continue;
            }
            template.setStatus(0);
            updateById(template);
            coWrLogService.record(LogObjectTypeEnum.TEMPLATE.getCode(), templateId, template.getTemplateName(), "停用", null);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除模板（启用状态或被任意报告引用时阻断，避免引用数据无法打开）
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(CoWrTemplateIdReqVo reqVo) {
        List<Long> templateIds = reqVo.getTemplateIds();
        if (CollUtil.isEmpty(templateIds)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long templateId : templateIds) {
            CoWrTemplate template = baseMapper.selectById(templateId);
            if (template == null) {
                continue;
            }
            if (Objects.equals(template.getStatus(), 1)) {
                throw new ServiceException(WrErrorCode.WR_TEMPLATE_ENABLE_NOT_DELETE);
            }
        }
        for (Long templateId : templateIds) {
            Long count = coWrRecordMapper.countReferencedByTemplate(templateId);
            if (count != null && count > 0) {
                throw new ServiceException(WrErrorCode.WR_TEMPLATE_REFERENCED);
            }
        }
        for (Long templateId : templateIds) {
            CoWrTemplate template = baseMapper.selectById(templateId);
            if (template == null) {
                continue;
            }
            coWrTemplateScopeMapper.deleteByTemplateId(templateId);
            coWrTemplateFieldMapper.deleteByTemplateId(templateId);
            coWrLogService.record(LogObjectTypeEnum.TEMPLATE.getCode(), templateId, template.getTemplateName(), "删除", null);
        }
        baseMapper.deleteBatchIds(templateIds);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 模板预览（不落库、不返回版本号）
     *
     * @param reqVo 预览参数
     * @return 预览结果
     */
    public BaseResult<CoWrTemplatePreviewRespVo> preview(CoWrTemplatePreviewReqVo reqVo) {
        CoWrTemplatePreviewRespVo respVo = new CoWrTemplatePreviewRespVo();
        // 已保存模板：按模板最新字段预览
        if (!JHLongUtil.isNullOrZero(reqVo.getTemplateId())) {
            CoWrTemplate template = baseMapper.selectById(reqVo.getTemplateId());
            if (template == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "模板不存在");
            }
            int currentVersion = template.getCurrentVersion() == null ? DRAFT_VERSION : template.getCurrentVersion();
            List<CoWrTemplateField> fields = coWrTemplateFieldMapper.selectByTemplateId(template.getTemplateId(), currentVersion + 1);
            if (CollUtil.isEmpty(fields)) {
                fields = coWrTemplateFieldMapper.selectByTemplateId(template.getTemplateId(), currentVersion);
            }
            respVo.setReportType(template.getReportType());
            ReportTypeEnum type = ReportTypeEnum.of(template.getReportType());
            respVo.setReportTypeName(type == null ? null : type.getDesc());
            respVo.setFieldList(buildFieldRespFromEntity(fields));
            return BaseResult.ofSuccess(respVo);
        }
        // 未保存模板：按请求字段预览
        validateFields(reqVo.getFieldList());
        respVo.setReportType(reqVo.getReportType());
        ReportTypeEnum type = ReportTypeEnum.of(reqVo.getReportType());
        respVo.setReportTypeName(type == null ? null : type.getDesc());
        respVo.setFieldList(buildFieldResp(reqVo.getFieldList()));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 模板适用人员预览
     *
     * @param reqVo 查询参数
     * @return 命中人员列表
     */
    public BaseResult<List<CoWrRuleMemberRespVo>> members(CoWrTemplateIdReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        if (JHLongUtil.isNullOrZero(reqVo.getTemplateId())) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<CoWrTemplateScope> scopes = coWrTemplateScopeMapper.selectByTemplateId(reqVo.getTemplateId());
        if (CollUtil.isEmpty(scopes)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<CoWrRuleScopeVo> scopeList = new ArrayList<>(scopes.size());
        for (CoWrTemplateScope scope : scopes) {
            CoWrRuleScopeVo vo = new CoWrRuleScopeVo();
            vo.setScopeType(scope.getScopeType());
            vo.setTargetId(scope.getTargetId());
            vo.setTargetName(scope.getTargetName());
            scopeList.add(vo);
        }
        return BaseResult.ofSuccess(ruleMatchEngine.hitMembers(scopeList, orgId));
    }

    /**
     * 校验模板字段配置
     *
     * @param fieldList 字段定义
     */
    private void validateFields(List<CoWrTemplateFieldVo> fieldList) {
        if (CollUtil.isEmpty(fieldList)) {
            throw new ServiceException(WrErrorCode.WR_FIELD_EMPTY);
        }
        if (fieldList.size() > FIELD_MAX_SIZE) {
            throw new ServiceException(WrErrorCode.WR_FIELD_OVER_LIMIT);
        }
        Set<String> labels = new HashSet<>();
        for (int i = 0; i < fieldList.size(); i++) {
            CoWrTemplateFieldVo field = fieldList.get(i);
            if (CharSequenceUtil.isBlank(field.getFieldLabel())) {
                throw new ServiceException(WrErrorCode.WR_FIELD_LABEL_REQUIRED, i + 1);
            }
            if (!labels.add(field.getFieldLabel())) {
                throw new ServiceException(WrErrorCode.WR_FIELD_LABEL_DUPLICATE, field.getFieldLabel());
            }
            FieldTypeEnum type = FieldTypeEnum.of(field.getFieldType());
            // 单选/多选必须配置枚举值
            if ((type == FieldTypeEnum.SINGLE_SELECT || type == FieldTypeEnum.MULTI_SELECT)
                    && parseOptions(field.getOptionsJson()).isEmpty()) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR,
                        "字段【" + field.getFieldLabel() + "】的选项不能为空");
            }
        }
    }

    /**
     * 解析选项JSON（兼容 JSON 数组与顿号/逗号分隔串）
     *
     * @param optionsJson 选项配置
     * @return 选项集合
     */
    private List<String> parseOptions(String optionsJson) {
        if (CharSequenceUtil.isBlank(optionsJson)) {
            return Collections.emptyList();
        }
        try {
            List<String> list = JSON.parseArray(optionsJson, String.class);
            if (CollUtil.isNotEmpty(list)) {
                List<String> result = new ArrayList<>(list.size());
                for (String item : list) {
                    if (CharSequenceUtil.isNotBlank(item)) {
                        result.add(item.trim());
                    }
                }
                return result;
            }
        } catch (Exception ignored) {
            // 非 JSON 数组时按分隔符兜底
        }
        List<String> result = new ArrayList<>();
        for (String item : optionsJson.split("[、,，]")) {
            if (CharSequenceUtil.isNotBlank(item)) {
                result.add(item.trim());
            }
        }
        return result;
    }

    /**
     * 保存模板字段定义
     *
     * @param templateId 模板ID
     * @param orgId      组织ID
     * @param version    版本号
     * @param fieldList  字段定义
     */
    private void saveFields(Long templateId, Long orgId, Integer version, List<CoWrTemplateFieldVo> fieldList) {
        if (CollUtil.isEmpty(fieldList)) {
            return;
        }
        int sort = 1;
        for (CoWrTemplateFieldVo fieldVo : fieldList) {
            CoWrTemplateField field = new CoWrTemplateField();
            field.setTemplateId(templateId);
            field.setOrgId(orgId);
            field.setVersion(version);
            // 字段标识由后端兜底生成，避免前端未传导致 field_key 为空
            field.setFieldKey(CharSequenceUtil.isBlank(fieldVo.getFieldKey())
                    ? "field_" + sort : fieldVo.getFieldKey());
            field.setFieldLabel(fieldVo.getFieldLabel());
            field.setFieldType(fieldVo.getFieldType());
            field.setRequiredFlag(fieldVo.getRequiredFlag());
            field.setSortNo(fieldVo.getSortNo() == null ? sort : fieldVo.getSortNo());
            field.setOptionsJson(fieldVo.getOptionsJson());
            field.setUnit(fieldVo.getUnit());
            field.setMaxLength(fieldVo.getMaxLength());
            field.setDecimalPlaces(fieldVo.getDecimalPlaces());
            field.setScoreMax(fieldVo.getScoreMax());
            field.setScoreMin(fieldVo.getScoreMin());
            field.setPercentMax(fieldVo.getPercentMax());
            coWrTemplateFieldMapper.insert(field);
            sort++;
        }
    }

    /**
     * 保存模板适用范围
     *
     * @param templateId 模板ID
     * @param orgId      组织ID
     * @param scopeList  适用范围
     */
    private void saveScopes(Long templateId, Long orgId, List<CoWrTemplateScopeVo> scopeList) {
        if (CollUtil.isEmpty(scopeList)) {
            return;
        }
        for (CoWrTemplateScopeVo scopeVo : scopeList) {
            CoWrTemplateScope scope = new CoWrTemplateScope();
            scope.setTemplateId(templateId);
            scope.setOrgId(orgId);
            scope.setScopeType(scopeVo.getScopeType());
            scope.setTargetId(scopeVo.getTargetId());
            scope.setTargetName(scopeVo.getTargetName());
            coWrTemplateScopeMapper.insert(scope);
        }
    }

    /**
     * 字段请求 VO 转展示 VO
     *
     * @param fieldList 字段请求 VO
     * @return 字段展示 VO
     */
    private List<CoWrTemplateFieldRespVo> buildFieldResp(List<CoWrTemplateFieldVo> fieldList) {
        if (CollUtil.isEmpty(fieldList)) {
            return Collections.emptyList();
        }
        List<CoWrTemplateFieldRespVo> respList = new ArrayList<>(fieldList.size());
        for (CoWrTemplateFieldVo fieldVo : fieldList) {
            CoWrTemplateFieldRespVo respVo = new CoWrTemplateFieldRespVo();
            respVo.setFieldId(fieldVo.getFieldId());
            respVo.setFieldKey(fieldVo.getFieldKey());
            respVo.setFieldLabel(fieldVo.getFieldLabel());
            respVo.setFieldType(fieldVo.getFieldType());
            FieldTypeEnum type = FieldTypeEnum.of(fieldVo.getFieldType());
            respVo.setFieldTypeName(type == null ? null : type.getDesc());
            respVo.setRequiredFlag(fieldVo.getRequiredFlag());
            respVo.setSortNo(fieldVo.getSortNo());
            respVo.setOptionsJson(fieldVo.getOptionsJson());
            respVo.setUnit(fieldVo.getUnit());
            respVo.setMaxLength(fieldVo.getMaxLength());
            respVo.setDecimalPlaces(fieldVo.getDecimalPlaces());
            respVo.setScoreMax(fieldVo.getScoreMax());
            respVo.setScoreMin(fieldVo.getScoreMin());
            respVo.setPercentMax(fieldVo.getPercentMax());
            respVo.setSupportFormat(buildSupportFormat(fieldVo));
            respList.add(respVo);
        }
        return respList;
    }

    /**
     * 构建字段校验/展示格式说明
     *
     * @param fieldVo 字段定义
     * @return 格式说明
     */
    private String buildSupportFormat(CoWrTemplateFieldVo fieldVo) {
        FieldTypeEnum type = FieldTypeEnum.of(fieldVo.getFieldType());
        if (type == null) {
            return null;
        }
        switch (type) {
            case RICH_TEXT:
                return "富文本，最长 " + defaultInt(fieldVo.getMaxLength(), 10000) + " 字符";
            case TEXT:
                return "文本，最长 " + defaultInt(fieldVo.getMaxLength(), 500) + " 字符";
            case NUMBER:
                return "数值，最多 " + defaultInt(fieldVo.getDecimalPlaces(), 4) + " 位小数";
            case PERCENT:
                return "百分比，0～" + defaultInt(fieldVo.getPercentMax(), 100);
            case DATE:
                return "日期 yyyy-MM-dd";
            case IMAGE:
                return "图片";
            case SCORE:
                return "评分，" + defaultInt(fieldVo.getScoreMin(), 0) + "～" + defaultInt(fieldVo.getScoreMax(), 5);
            case SINGLE_SELECT:
                return "单选，共 " + parseOptions(fieldVo.getOptionsJson()).size() + " 个选项";
            case MULTI_SELECT:
                return "多选，共 " + parseOptions(fieldVo.getOptionsJson()).size() + " 个选项";
            default:
                return null;
        }
    }

    /**
     * 取默认整数值
     *
     * @param value        原值
     * @param defaultValue 默认值
     * @return 整数值
     */
    private int defaultInt(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    /**
     * 空串转占位符
     *
     * @param value 原值
     * @return 非空原值或占位符
     */
    private String blankToDash(String value) {
        return CharSequenceUtil.isBlank(value) ? EMPTY_PLACEHOLDER : value;
    }
}
