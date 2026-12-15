package com.huake.erp.form.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.PrintContext;
import com.huake.erp.common.tools.util.PrintContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.form.dao.SysCustomFormApplyMapper;
import com.huake.erp.form.dao.SysCustomFormMapper;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.form.entity.SysCustomForm;
import com.huake.erp.form.entity.SysCustomFormApply;
import com.huake.erp.form.entity.SysCustomFormAuth;
import com.huake.erp.form.entity.SysCustomFormCatalog;
import com.huake.erp.form.entity.SysCustomFormFieldData;
import com.huake.erp.form.entity.SysCustomFormFields;
import com.huake.erp.form.entity.SysCustomFormHistory;
import com.huake.erp.form.vo.req.SysCustomFormApplyPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormApplySaveReqVo;
import com.huake.erp.form.vo.req.SysCustomFormApplyStartCheckReqVo;
import com.huake.erp.form.vo.resp.ApprovalSetting;
import com.huake.erp.form.vo.resp.BasicSetting;
import com.huake.erp.form.vo.resp.DesignSetting;
import com.huake.erp.form.vo.resp.SysCustomFormApplyDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyFormNodeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPreparedByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplySaveRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyShowTeamRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyTreeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormSelectNodeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormSelectTreeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormUsageStatRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyApprovePrintRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPrintFieldRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPrintRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.FormErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsReModelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 自定义表单申请表 Service
 *
 * @author 杨海生
 * @since 2026-03-11
 */

@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.CUSTOM_FORM_APPLY, dataCode = "customFormApply")
public class SysCustomFormApplyService extends ServiceImpl<SysCustomFormApplyMapper, SysCustomFormApply>
        implements IBizPrintService {
    private static final int AUTH_TYPE_STARTER = 1;
    private static final int AUTH_TYPE_MAINTAINER = 2;
    private static final int FORM_STATUS_DISABLED = 0;
    private static final int FORM_STATUS_ENABLED = 1;
    private static final int HISTORY_VERSION_DRAFT = 0;
    private static final int APPROVAL_ENABLED = 1;
    private static final int APPROVAL_DISABLED = 0;
    private static final int DATA_TYPE_TEXT = 1;
    private static final int DATA_TYPE_LONG_TEXT = 2;
    private static final int DATA_TYPE_NUMBER = 3;
    private static final int DATA_TYPE_AMOUNT = 4;
    private static final int DATA_TYPE_DATE = 5;
    private static final String SCOPE_ALL = "ALL";
    private static final String SCOPE_USER = "USER";
    private static final String SCOPE_DEPT = "DEPT";
    private static final String SCOPE_ROLE = "ROLE";
    private static final String APPLY_FLOW_LOCK_PREFIX = "custom_form_apply_flow";
    private static final String APPLY_FLOW_NEW_LOCK_PREFIX = "custom_form_apply_flow:new";

    /**
     * 打印时日期、时间范围两端值的连接符
     */
    private static final String PRINT_RANGE_SEPARATOR = " 至 ";

    /**
     * 周选择器保存值解析正则，兼容形如 2026-39th、2026-39 的周文本
     */
    private static final Pattern PRINT_WEEK_PATTERN = Pattern.compile("^(\\d{4})-(\\d{1,2})(?:st|nd|rd|th)?$");

    @Resource
    private SysCustomFormMapper sysCustomFormMapper;
    @Resource
    private SysCustomFormAuthService sysCustomFormAuthService;
    @Resource
    private SysCustomFormCatalogService sysCustomFormCatalogService;
    @Resource
    private SysCustomFormHistoryService sysCustomFormHistoryService;
    @Resource
    private SysCustomFormFieldsService sysCustomFormFieldsService;
    @Resource
    private SysCustomFormFieldDataService sysCustomFormFieldDataService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysUserRoleService sysUserRoleService;
    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private PcsReModelService pcsReModelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private PcsHiExecutionService pcsHiExecutionService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysFileService sysFileService;

    /**
     * 新增申请-表单名称下拉树（只查询启用表单，无最近使用）
     */
    public BaseResult<List<SysCustomFormSelectTreeRespVo>> formTree() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 获取当前用户有发起权限的表单ID
        Set<Long> starterFormIds = getStarterAuthorizedFormIds(user);
        if (starterFormIds.isEmpty()) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }

        // 只查询启用的表单，按分类ID过滤
        List<SysCustomForm> forms = sysCustomFormMapper.selectByIds(starterFormIds).stream()
                .filter(item -> Objects.equals(item.getOrgId(), user.getOrgId()))
                .filter(item -> Objects.equals(item.getFormStatus(), FORM_STATUS_ENABLED))
                .toList();
        if (forms.isEmpty()) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        // 申请端统一返回当前启用版本ID，前端继续沿用 formId/id 字段名。
        Map<Long, SysCustomFormHistory> activeHistoryMap = getActiveHistoryMap(forms.stream()
                .map(SysCustomForm::getId)
                .toList(), user.getOrgId());
        forms = forms.stream()
                .filter(item -> activeHistoryMap.containsKey(item.getId()))
                .toList();
        if (forms.isEmpty()) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        Map<Long, SysCustomFormUsageStatRespVo> formUsageStatMap = getFormUsageStatMap(forms.stream()
                .map(SysCustomForm::getId)
                .toList(), user.getOrgId(), user.getUserId());
        Comparator<SysCustomForm> formUsageComparator = buildFormUsageComparator(formUsageStatMap);

        // 查询分类信息
        Map<Long, SysCustomFormCatalog> catalogMap = sysCustomFormCatalogService.listAllByIds(forms.stream()
                        .map(SysCustomForm::getCatalogId)
                        .filter(Objects::nonNull)
                        .toList(), user.getOrgId()).stream()
                .collect(Collectors.toMap(SysCustomFormCatalog::getId, item -> item, (a, b) -> a));


        // 按分类分组构建树
        List<SysCustomFormSelectTreeRespVo> result = new ArrayList<>();
        Map<Long, List<SysCustomForm>> groupMap = forms.stream()
                .filter(item -> Objects.nonNull(item.getCatalogId()))
                .collect(Collectors.groupingBy(SysCustomForm::getCatalogId, LinkedHashMap::new, Collectors.toList()));
        List<Long> catalogIds = groupMap.keySet().stream()
                .sorted(Long::compareTo)
                .toList();
        for (Long catalogId : catalogIds) {
            SysCustomFormCatalog catalog = catalogMap.get(catalogId);
            List<SysCustomForm> catalogForms = groupMap.get(catalogId).stream()
                    .sorted(formUsageComparator)
                    .toList();
            SysCustomFormSelectTreeRespVo node = new SysCustomFormSelectTreeRespVo();
            node.setId(catalogId);
            node.setName(getCatalogDisplayName(catalog));
            node.setChildren(catalogForms.stream()
                    .map(form -> buildSelectNode(catalogId, form, activeHistoryMap.get(form.getId()).getId()))
                    .toList());
            result.add(node);
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<SysCustomFormApplyTreeRespVo>> tree() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Set<Long> starterFormIds = getStarterAuthorizedFormIds(user);
        List<Long> appliedFormIds = list(new LambdaQueryWrapper<SysCustomFormApply>()
                .select(SysCustomFormApply::getFormId)
                .eq(SysCustomFormApply::getOrgId, user.getOrgId())
                .eq(SysCustomFormApply::getPreparedBy, user.getUserId()))
                .stream()
                .map(SysCustomFormApply::getFormId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Set<Long> appliedFormIdSet = new HashSet<>(appliedFormIds);

        Set<Long> formIds = new HashSet<>(starterFormIds);
        formIds.addAll(appliedFormIdSet);
        List<SysCustomFormApplyTreeRespVo> result = new ArrayList<>();

        // 左侧树节点统一返回最新正式历史版本ID，避免禁用后草稿激活版本干扰申请入口。
        Map<Long, SysCustomFormHistory> latestFormalHistoryMap = getLatestFormalHistoryMap(formIds, user.getOrgId());
        // 最近使用节点固定返回，避免无申请记录时左侧不展示该分组。
        List<SysCustomFormApplyFormNodeRespVo> recentNodes = formIds.isEmpty()
                ? new ArrayList<>()
                : baseMapper.recentFormNodes(user.getOrgId(), user.getUserId(),
                DateUtil.offsetDay(new Date(), -60), new ArrayList<>(formIds));
        if (CollUtil.isEmpty(recentNodes)) {
            recentNodes = new ArrayList<>();
        } else {
            // 为最近使用的节点也生成分类展示ID
            recentNodes.forEach(node -> node.setId(IdWorker.getId()));
        }
        SysCustomFormApplyTreeRespVo recent = new SysCustomFormApplyTreeRespVo();
        recent.setType("RECENT");
        recent.setCatalogName(i18nConverter.convertConstant("custom.form.apply.recent", UserLocaleContextHolder.getLocale()));
        recent.setChildren(recentNodes);
        result.add(recent);

        if (formIds.isEmpty()) {
            return BaseResult.ofSuccess(result);
        }

        List<SysCustomForm> forms = sysCustomFormMapper.selectByIds(formIds).stream()
                .filter(item -> Objects.equals(item.getOrgId(), user.getOrgId()))
                // 左侧树仅展示：已申请过的表单，或当前有权限且已启用的表单
                .filter(item -> appliedFormIdSet.contains(item.getId())
                        || (starterFormIds.contains(item.getId()) && Objects.equals(item.getFormStatus(), FORM_STATUS_ENABLED)))
                .filter(item -> latestFormalHistoryMap.containsKey(item.getId()))
                .toList();
        if (forms.isEmpty()) {
            return BaseResult.ofSuccess(result);
        }
        Map<Long, SysCustomFormUsageStatRespVo> formUsageStatMap = getFormUsageStatMap(forms.stream()
                .map(SysCustomForm::getId)
                .toList(), user.getOrgId(), user.getUserId());
        Comparator<SysCustomForm> formUsageComparator = buildFormUsageComparator(formUsageStatMap);

        Map<Long, SysCustomFormCatalog> catalogMap = sysCustomFormCatalogService.listAllByIds(forms.stream()
                        .map(SysCustomForm::getCatalogId)
                        .filter(Objects::nonNull)
                        .toList(), user.getOrgId()).stream()
                .collect(Collectors.toMap(SysCustomFormCatalog::getId, item -> item, (a, b) -> a));


        Map<Long, List<SysCustomForm>> groupMap = forms.stream()
                .collect(Collectors.groupingBy(SysCustomForm::getCatalogId, LinkedHashMap::new, Collectors.toList()));
        List<Long> catalogIds = groupMap.keySet().stream()
                .sorted(Comparator.nullsLast(Long::compareTo))
                .toList();
        for (Long catalogId : catalogIds) {
            SysCustomFormCatalog catalog = catalogMap.get(catalogId);
            List<SysCustomForm> catalogForms = groupMap.get(catalogId).stream()
                    .sorted(formUsageComparator)
                    .toList();
            SysCustomFormApplyTreeRespVo node = new SysCustomFormApplyTreeRespVo();
            node.setType("CATALOG");
            node.setCatalogId(catalogId);
            node.setCatalogName(getCatalogDisplayName(catalog));
            node.setChildren(catalogForms.stream()
                    .map(form -> buildFormNode(form, latestFormalHistoryMap.get(form.getId()).getId()))
                    .toList());
            result.add(node);
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<SysCustomFormDetailRespVo> form(Long id) {
        if (JHLongUtil.isNullOrZero(id)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysCustomFormHistory history = getHistory(id, user.getOrgId());
        if (Objects.isNull(history)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
        }
        SysCustomForm form = getForm(history.getFormId(), user.getOrgId());
        if (Objects.isNull(form)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }
        // 已发起申请再次进入编辑/查看时，只按历史版本取表单结构，不再校验当前发起权限。
        return BaseResult.ofSuccess(buildFormDetail(form, history));
    }

    public BaseResult<Object> checkStart(SysCustomFormApplyStartCheckReqVo reqVo) {
        if (Objects.isNull(reqVo) || JHLongUtil.isNullOrZero(reqVo.getFormId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<?> validateResult = validateFormStart(reqVo.getFormId(), user);
        if (Objects.nonNull(validateResult)) {
            return BaseResult.ofFail(validateResult.getCode(), validateResult.getMsg());
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<SysCustomFormApplyShowTeamRespVo> showTeamApply() {
        SecurityUserInfo user = SecurityUtil.getUser();
        long myCount = count(new LambdaQueryWrapper<SysCustomFormApply>()
                .eq(SysCustomFormApply::getOrgId, user.getOrgId())
                .eq(SysCustomFormApply::getPreparedBy, user.getUserId()));

        SysCustomFormApplyShowTeamRespVo respVo = new SysCustomFormApplyShowTeamRespVo();
        if (myCount > 0) {
            respVo.setShowTeamApply(Boolean.FALSE);
            return BaseResult.ofSuccess(respVo);
        }

        Set<Long> userIds = getTeamVisibleUserIds(user);
        long teamCount = count(new LambdaQueryWrapper<SysCustomFormApply>()
                .eq(SysCustomFormApply::getOrgId, user.getOrgId())
                .in(CollUtil.isNotEmpty(userIds), SysCustomFormApply::getPreparedBy, userIds));
        respVo.setShowTeamApply(teamCount > 0);
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<Page<SysCustomFormApplyPreparedByFunnelRespVo>> preparedByFunnel(SysCustomFormApplyPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<?> normalizeResult = normalizePageReq(reqVo, user);
        if (normalizeResult != null) {
            return BaseResult.ofFail(normalizeResult.getCode(), normalizeResult.getMsg());
        }
        Page<SysCustomFormApplyPreparedByFunnelRespVo> page = baseMapper.preparedByFunnel(
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo, user.getOrgId());
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<SysCustomFormApplyPageRespVo>> page(SysCustomFormApplyPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<?> normalizeResult = normalizePageReq(reqVo, user);
        if (normalizeResult != null) {
            return BaseResult.ofFail(normalizeResult.getCode(), normalizeResult.getMsg());
        }
        Page<SysCustomFormApplyPageRespVo> page = baseMapper.page(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo, user.getOrgId());
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<SysCustomFormApplyDetailRespVo> detail(Long id) {
        if (Objects.isNull(id)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        // 当前组织只取一次，保证本次详情各查询的组织口径一致
        Long orgId = SecurityUtil.getCurrentOrgId();
        SysCustomFormApply apply = getApply(id, orgId);
        if (Objects.isNull(apply)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }

        SysCustomFormHistory history = getHistory(apply.getHistoryId(), orgId);
        if (Objects.isNull(history)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
        }
        SysCustomForm form = getForm(apply.getFormId(), orgId);
        if (Objects.isNull(form)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
        }

        // 忽略 formData：Entity 中是 String，RespVo 中是 Map，需手动解析转换
        SysCustomFormApplyDetailRespVo respVo = BeanUtil.copyProperties(apply, SysCustomFormApplyDetailRespVo.class, "formData");
        fillLatestPreparedName(respVo, orgId);
        respVo.setFormId(history.getId());
        respVo.setHistoryId(history.getId());
        respVo.setFormData(parseFormData(apply.getFormData()));
        DesignSetting designSetting = new DesignSetting();
        designSetting.setRulesJson(history.getRules());
        designSetting.setOptionsJson(history.getOptions());
        respVo.setDesignSetting(designSetting);
        respVo.setApprovalSetting(buildApprovalSetting(history.getId()));
        return BaseResult.ofSuccess(respVo);
    }


    /**
     * 获取自定义表单申请单打印数据，业务字段严格按申请单绑定的历史版本输出。
     *
     * @param orderId 申请单ID
     * @return 统一打印数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        // 当前组织只取一次，保证打印数据各查询的组织口径一致
        Long orgId = SecurityUtil.getCurrentOrgId();
        SysCustomFormApply apply = getApply(orderId, orgId);
        if (Objects.isNull(apply)) {
            throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        SysCustomFormHistory history = getHistory(apply.getHistoryId(), orgId);
        if (Objects.isNull(history)) {
            throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_DATA_ERROR);
        }

        SysCustomFormApplyPrintRespVo printRespVo = new SysCustomFormApplyPrintRespVo();
        printRespVo.setFormId(apply.getId());
        printRespVo.setPrintOrgId(apply.getOrgId());
        printRespVo.setPrintUserId(apply.getPreparedBy());
        printRespVo.setOrderFlowStatus(apply.getFlowState());
        printRespVo.setIsEnableApproval(Objects.equals(resolveHistoryIsApproval(history.getId()), APPROVAL_ENABLED));
        printRespVo.setFormName(apply.getFormName());
        printRespVo.setCode(apply.getCode());
        // 打印引擎会把 Date 全局格式化为 yyyy-MM-dd，申请时间需带时分秒，业务侧先格式化为字符串
        printRespVo.setApplyTime(DateUtil.format(apply.getCreateTime(), "yyyy-MM-dd HH:mm:ss"));
        printRespVo.setPreparedName(getLatestPreparedName(apply));
        printRespVo.setDeptName(apply.getDeptName());
        printRespVo.setBillStatusName(StringUtils.defaultString(BizOrderStatusEnum.getDescByValue(apply.getBillStatus())));
        PcsFlowStateEnum flowState = PcsFlowStateEnum.getByCode(apply.getFlowState());
        printRespVo.setFlowStateName(Objects.isNull(flowState) ? StringUtils.EMPTY : flowState.getDesc());
        printRespVo.setFieldList(buildPrintFieldList(apply, history));
        printRespVo.setApproveList(buildPrintApproveList(apply.getId()));
        return printRespVo;
    }


    /**
     * 返回历史表单版本中上传控件对应的单据附件；自定义表单没有产品关联文件。
     */
    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        if (Objects.isNull(attachmentTypeEnum)
                || Objects.equals(attachmentTypeEnum, AttachmentTypeEnum.PRODUCT_ASSOCIATION_FILE)) {
            return Collections.emptyList();
        }
        return getCustomFormAttachments(orderId);
    }

    /**
     * 获取所有申请单的审批人电子签名占位符映射。
     */
    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, Long> signatureUserMap = new LinkedHashMap<>();
        Set<Long> userIds = new HashSet<>();
        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyMap();
        }
        List<Long> distinctOrderIds = orderIds.stream()
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        for (Long orderId : distinctOrderIds) {
            if (Objects.isNull(getApply(orderId, SecurityUtil.getCurrentOrgId()))) {
                throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
            }
            List<PcsAppRecordDetailResp> approveRecords = ApprovePrintUtil.getLastApproveRecords(pcsHiExecutionService, orderId);
            for (int i = 0; i < approveRecords.size(); i++) {
                Long userId = approveRecords.get(i).getAppUserId();
                if (!JHLongUtil.isNotNullOrZero(userId)) {
                    continue;
                }
                userIds.add(userId);
                signatureUserMap.put(getPrintSignature(i + 1), userId);
            }
        }
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> userSignatureMap = sysUserService.batchGetElectronicSignatureByUserIds(new ArrayList<>(userIds));
        Map<String, String> result = new LinkedHashMap<>();
        signatureUserMap.forEach((signature, userId) -> {
            String signaturePath = userSignatureMap.get(userId);
            if (StringUtils.isNotBlank(signaturePath)) {
                result.put(signature, signaturePath);
            }
        });
        return result;
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        SysCustomFormApply apply = getApply(orderId, SecurityUtil.getCurrentOrgId());
        if (Objects.isNull(apply)) {
            throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo result = new BizExcelPrintCodeAccountVo();
        result.setOrderId(apply.getId());
        result.setOrderCode(apply.getCode());
        // 表单类型名（如“请假单”）用于打印文件名“表单类型_单据编号_时间戳”拼接
        result.setOrderName(apply.getFormName());
        return result;
    }

    private String getLatestPreparedName(SysCustomFormApply apply) {
        if (!JHLongUtil.isNotNullOrZero(apply.getPreparedBy())) {
            return StringUtils.defaultString(apply.getPreparedName());
        }
        SysUser preparedUser = sysUserQueryService.selectOrgUserSimpleByOrgId(apply.getOrgId(), apply.getPreparedBy());
        return Objects.nonNull(preparedUser) && StringUtils.isNotBlank(preparedUser.getRealName())
                ? preparedUser.getRealName() : StringUtils.defaultString(apply.getPreparedName());
    }

    /**
     * 按历史字段定义顺序组装打印字段，字段值从申请单字段值表读取。
     */
    private List<SysCustomFormApplyPrintFieldRespVo> buildPrintFieldList(SysCustomFormApply apply,
                                                                         SysCustomFormHistory history) {
        List<SysCustomFormFields> fields = sysCustomFormFieldsService.list(new LambdaQueryWrapper<SysCustomFormFields>()
                .eq(SysCustomFormFields::getHistoryId, apply.getHistoryId())
                .eq(SysCustomFormFields::getOrgId, apply.getOrgId())
                .orderByAsc(SysCustomFormFields::getSortOrder, SysCustomFormFields::getId));
        Map<String, SysCustomFormFieldData> fieldDataMap = getPrintFieldDataMap(apply);
        // 打印值优先取字段值表；日期范围、多选等控件历史数据未落值列时回退申请单formData，避免打印空白
        Map<String, Object> fieldValueMap = buildPrintFieldValueMap(apply, fields, fieldDataMap);
        Map<String, JSONObject> ruleMap = getPrintRuleMap(history);
        Set<Long> userIds = new HashSet<>();
        Set<Long> deptIds = new HashSet<>();
        for (SysCustomFormFields field : fields) {
            JSONObject rule = ruleMap.get(field.getFieldCode());
            String ruleType = getPrintRuleType(rule);
            Object value = fieldValueMap.get(field.getFieldCode());
            if (StringUtils.equalsAny(ruleType, "formselectuserids", "selectdeptpostuser")) {
                collectPrintSelectorIds(value, userIds);
            } else if (isPrintDeptSelector(ruleType, rule)) {
                collectPrintSelectorIds(value, deptIds);
            }
        }
        // 选择器只按申请单所属组织批量查询，避免逐字段访问用户、部门服务
        Map<Long, String> userNameMap = getPrintUserNameMap(userIds, apply.getOrgId());
        Map<Long, String> deptNameMap = getPrintDeptNameMap(deptIds, apply.getOrgId());
        // 以设计器规则树顺序输出字段行，提示、文字等无字段编码的静态组件按设计位置插入
        Map<String, SysCustomFormFields> fieldMap = fields.stream()
                .collect(Collectors.toMap(SysCustomFormFields::getFieldCode, item -> item,
                        (left, right) -> left, LinkedHashMap::new));
        List<SysCustomFormApplyPrintFieldRespVo> result = new ArrayList<>();
        Set<String> printedCodes = new HashSet<>();
        appendRuleOrderPrintFields(parseRules(history.getRules()), fieldMap, fieldValueMap, ruleMap,
                userNameMap, deptNameMap, result, printedCodes);
        // 兜底：规则树缺失的字段表记录仍按字段表顺序输出，避免历史数据丢字段；规则标记隐藏的字段不输出
        for (SysCustomFormFields field : fields) {
            if (printedCodes.add(field.getFieldCode())) {
                JSONObject rule = ruleMap.get(field.getFieldCode());
                if (Objects.isNull(rule) || isStaticPrintVisible(rule)) {
                    result.add(buildDataPrintField(field, fieldValueMap, ruleMap, userNameMap, deptNameMap));
                }
            }
        }
        return result;
    }

    /**
     * 按设计器规则顺序递归输出打印字段行，提示、文字组件在原设计位置输出。
     */
    private void appendRuleOrderPrintFields(JSONArray rules, Map<String, SysCustomFormFields> fieldMap,
                                            Map<String, Object> fieldValueMap,
                                            Map<String, JSONObject> ruleMap, Map<Long, String> userNameMap,
                                            Map<Long, String> deptNameMap, List<SysCustomFormApplyPrintFieldRespVo> result,
                                            Set<String> printedCodes) {
        if (Objects.isNull(rules)) {
            return;
        }
        for (Object node : rules) {
            if (!(node instanceof JSONObject rule)) {
                continue;
            }
            String ruleType = getPrintRuleType(rule);
            String fieldCode = StringUtils.trimToNull(rule.getString("field"));
            if (StringUtils.equalsAny(ruleType, "el-alert", "span")) {
                // 提示、文字组件没有字段编码和用户数据，直接输出设计时配置的文案
                if (isStaticPrintVisible(rule)) {
                    result.add(buildStaticPrintField(rule, ruleType));
                }
            } else if (Objects.nonNull(fieldCode) && fieldMap.containsKey(fieldCode) && printedCodes.add(fieldCode)) {
                if (isStaticPrintVisible(rule)) {
                    result.add(buildDataPrintField(fieldMap.get(fieldCode), fieldValueMap, ruleMap, userNameMap, deptNameMap));
                }
            }
            appendRuleOrderPrintFields(rule.getJSONArray("children"), fieldMap, fieldValueMap, ruleMap,
                    userNameMap, deptNameMap, result, printedCodes);
        }
    }

    /**
     * 普通字段按字段表名称与历史规则格式化输出打印行。
     */
    private SysCustomFormApplyPrintFieldRespVo buildDataPrintField(SysCustomFormFields field,
                                                                   Map<String, Object> fieldValueMap,
                                                                   Map<String, JSONObject> ruleMap,
                                                                   Map<Long, String> userNameMap,
                                                                   Map<Long, String> deptNameMap) {
        SysCustomFormApplyPrintFieldRespVo fieldRespVo = new SysCustomFormApplyPrintFieldRespVo();
        fieldRespVo.setFieldName(field.getFieldName());
        Object value = fieldValueMap.get(field.getFieldCode());
        fieldRespVo.setFieldValue(formatPrintFieldValue(value, ruleMap.get(field.getFieldCode()),
                userNameMap, deptNameMap));
        return fieldRespVo;
    }

    /**
     * 提示、文字组件转换为打印行：字段名取组件标题，字段值取设计时配置的静态文案。
     */
    private SysCustomFormApplyPrintFieldRespVo buildStaticPrintField(JSONObject rule, String ruleType) {
        SysCustomFormApplyPrintFieldRespVo fieldRespVo = new SysCustomFormApplyPrintFieldRespVo();
        String defaultName = StringUtils.equals(ruleType, "el-alert") ? "提示" : "文字";
        fieldRespVo.setFieldName(StringUtils.defaultIfBlank(rule.getString("title"), defaultName));
        fieldRespVo.setFieldValue(extractStaticPrintText(rule, ruleType));
        return fieldRespVo;
    }

    /**
     * 提取提示、文字组件配置的静态文案；提示组件拼接标题与辅助说明，文字组件拼接children文本。
     */
    private String extractStaticPrintText(JSONObject rule, String ruleType) {
        if (StringUtils.equals(ruleType, "el-alert")) {
            JSONObject props = rule.getJSONObject("props");
            String title = Objects.isNull(props) ? null : props.getString("title");
            String description = Objects.isNull(props) ? null : props.getString("description");
            if (StringUtils.isNotBlank(title) && StringUtils.isNotBlank(description)) {
                return title + "：" + description;
            }
            return StringUtils.defaultString(StringUtils.defaultIfBlank(title, description));
        }
        StringBuilder text = new StringBuilder();
        appendStaticRuleText(rule.getJSONArray("children"), text);
        return text.toString().trim();
    }

    /**
     * 递归拼接文字组件children中的文本节点。
     */
    private void appendStaticRuleText(JSONArray children, StringBuilder text) {
        if (Objects.isNull(children)) {
            return;
        }
        for (Object node : children) {
            if (node instanceof String segment && StringUtils.isNotBlank(segment)) {
                text.append(segment.trim());
            } else if (node instanceof JSONObject childRule) {
                appendStaticRuleText(childRule.getJSONArray("children"), text);
            }
        }
    }

    /**
     * 设计器中隐藏的静态组件不参与打印。
     */
    private boolean isStaticPrintVisible(JSONObject rule) {
        return !Boolean.TRUE.equals(rule.getBoolean("hidden")) && !Boolean.FALSE.equals(rule.getBoolean("display"));
    }

    private List<SysCustomFormApplyApprovePrintRespVo> buildPrintApproveList(Long orderId) {
        List<PcsAppRecordDetailResp> approveRecords = ApprovePrintUtil.getLastApproveRecords(pcsHiExecutionService, orderId);
        List<SysCustomFormApplyApprovePrintRespVo> result = new ArrayList<>(approveRecords.size());
        for (int i = 0; i < approveRecords.size(); i++) {
            PcsAppRecordDetailResp record = approveRecords.get(i);
            SysCustomFormApplyApprovePrintRespVo approveRespVo = new SysCustomFormApplyApprovePrintRespVo();
            approveRespVo.setNodeName(record.getDisplayName());
            approveRespVo.setApproverName(record.getAppUser());
            approveRespVo.setOpinion(StringUtils.defaultIfBlank(record.getComment(), record.getAppResult()));
            approveRespVo.setSignature(getPrintSignature(i + 1));
            approveRespVo.setApproveTime(record.getAppTime());
            result.add(approveRespVo);
        }
        if (result.isEmpty()) {
            // 保留审批区模板行，避免未审批申请单残留循环占位符
            result.add(new SysCustomFormApplyApprovePrintRespVo());
        }
        return result;
    }

    private String getPrintSignature(int index) {
        return PrintSignatureConstants.CUSTOM_SIGNATURE + index + "_";
    }

    /**
     * 根据历史控件规则格式化类型化字段值。
     */
    private String formatPrintFieldValue(Object value, JSONObject rule, Map<Long, String> userNameMap,
                                         Map<Long, String> deptNameMap) {
        if (value == null) {
            return StringUtils.EMPTY;
        }
        String ruleType = getPrintRuleType(rule);
        if (StringUtils.equals(ruleType, "switch")) {
            return formatPrintSwitchValue(value, rule);
        }
        if (StringUtils.equals(ruleType, "rate")) {
            return formatPrintRateValue(value);
        }
        if (StringUtils.equals(ruleType, "fc-editor")) {
            return formatPrintRichText(value);
        }
        if (StringUtils.equalsAny(ruleType, "formselectuserids", "selectdeptpostuser")) {
            return resolvePrintSelectorNames(value, userNameMap);
        }
        if (isPrintDeptSelector(ruleType, rule)) {
            return resolvePrintSelectorNames(value, deptNameMap);
        }
        // 日期、时间控件单独分流：范围、多选、周等值需按控件语义格式化，不能走通用数组拼接
        if (StringUtils.equalsAny(ruleType, "datepicker", "timepicker")) {
            return formatPrintDateTimeValue(value, rule, ruleType);
        }
        if (value instanceof Date date) {
            return formatPrintDateValue(date, rule);
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(item -> formatPrintFieldValue(item, rule, userNameMap, deptNameMap))
                    .filter(StringUtils::isNotBlank).collect(Collectors.joining("、"));
        }
        if (value instanceof Map<?, ?> map) {
            Object displayValue = getPrintMapDisplayValue(map);
            return Objects.nonNull(displayValue) ? String.valueOf(displayValue) : JSON.toJSONString(value);
        }
        if (StringUtils.equalsAny(ruleType, "radio", "checkbox", "select")) {
            return resolvePrintOptionLabel(value, rule);
        }
        return String.valueOf(value);
    }

    /**
     * 格式化开关值，兼容旧申请单将关闭状态保存为空字符串的情况。
     */
    private String formatPrintSwitchValue(Object value, JSONObject rule) {
        JSONObject props = Objects.isNull(rule) ? null : rule.getJSONObject("props");
        String activeText = Objects.isNull(props) ? null : props.getString("activeText");
        String inactiveText = Objects.isNull(props) ? null : props.getString("inactiveText");
        Object activeValue = Objects.isNull(props) ? null : props.get("activeValue");
        Object inactiveValue = Objects.isNull(props) ? null : props.get("inactiveValue");
        String valueText = StringUtils.trimToEmpty(String.valueOf(value));
        if (Objects.nonNull(activeValue) && StringUtils.equals(String.valueOf(activeValue), String.valueOf(value))) {
            return StringUtils.defaultIfBlank(activeText, "是");
        }
        if (Objects.nonNull(inactiveValue) && StringUtils.equals(String.valueOf(inactiveValue), String.valueOf(value))) {
            return StringUtils.defaultIfBlank(inactiveText, "否");
        }
        if (StringUtils.equalsAnyIgnoreCase(valueText, "true", "1")) {
            return StringUtils.defaultIfBlank(activeText, "是");
        }
        if (StringUtils.isBlank(valueText) || StringUtils.equalsAnyIgnoreCase(valueText, "false", "0")) {
            return StringUtils.defaultIfBlank(inactiveText, "否");
        }
        return valueText;
    }

    /**
     * 评分统一输出“数字+星”文本，例如1星、1.5星；未评分输出为空。
     */
    private String formatPrintRateValue(Object value) {
        try {
            BigDecimal score = new BigDecimal(String.valueOf(value)).stripTrailingZeros();
            if (score.compareTo(BigDecimal.ZERO) <= 0) {
                return StringUtils.EMPTY;
            }
            return score.toPlainString() + "星";
        } catch (NumberFormatException | ArithmeticException ex) {
            return String.valueOf(value) + "星";
        }
    }

    /**
     * 富文本打印值按输出形态分流：PDF链路保留白名单清洗后的HTML并包裹还原标记，打印引擎还原后交由iText
     * 渲染字号、颜色、表格等样式；Excel文件输出链路清理为纯文本，避免HTML源码进入单元格。
     */
    private String formatPrintRichText(Object value) {
        if (value == null) {
            return StringUtils.EMPTY;
        }
        if (isPdfOutputPrint()) {
            return cleanPrintRichTextHtml(String.valueOf(value));
        }
        return cleanPrintRichTextText(String.valueOf(value));
    }

    /**
     * 判断当前打印是否为PDF输出链路；无上下文时按文件输出兜底为纯文本。
     */
    private boolean isPdfOutputPrint() {
        PrintContext printContext = PrintContextHolder.getContext();
        return Objects.nonNull(printContext) && Boolean.TRUE.equals(printContext.getPdfOutput());
    }

    /**
     * PDF链路富文本清洗：白名单保留段落、内联样式、表格、代码块等结构，剥离脚本等危险内容；
     * 清洗后包裹标记div——Aspose导出中间HTML时单元格内容会整体按文本转义，打印引擎按标记还原为HTML节点渲染。
     */
    private String cleanPrintRichTextHtml(String richText) {
        Safelist safelist = Safelist.relaxed().addAttributes(":all", "style", "class");
        Document.OutputSettings outputSettings = new Document.OutputSettings().prettyPrint(false);
        String cleaned = StringUtils.trim(Jsoup.clean(richText, StringUtils.EMPTY, safelist, outputSettings));
        if (StringUtils.isBlank(cleaned)) {
            return StringUtils.EMPTY;
        }
        // 换行归一为空格：单元格内换行经Aspose导出会破坏还原后的标签属性结构
        String normalized = cleaned.replace("\r", StringUtils.EMPTY).replace("\n", StringUtils.SPACE);
        return "<div class=\"" + PrintSignatureConstants.RICH_TEXT_MARK + "\">" + normalized + "</div>";
    }

    /**
     * Excel文件输出链路富文本清洗：清理标签并保留段落、换行结构。
     */
    private String cleanPrintRichTextText(String richText) {
        Document document = Jsoup.parse(richText);
        Document.OutputSettings outputSettings = new Document.OutputSettings().prettyPrint(false);
        document.outputSettings(outputSettings);
        document.select("br").append("\\n");
        document.select("p").append("\\n");
        String text = document.html().replace("\\n", "\n");
        return StringUtils.trim(Jsoup.clean(text, StringUtils.EMPTY, Safelist.none(), outputSettings));
    }

    /**
     * 从历史对象值中读取可展示名称。
     */
    private Object getPrintMapDisplayValue(Map<?, ?> map) {
        for (String key : List.of("fileRealName", "realName", "deptName", "roleName", "name", "label")) {
            if (Objects.nonNull(map.get(key))) {
                return map.get(key);
            }
        }
        return null;
    }

    /**
     * 判断历史规则是否为部门来源的部门选择器。
     */
    private boolean isPrintDeptSelector(String ruleType, JSONObject rule) {
        if (!StringUtils.equals(ruleType, "formselectdeprole")) {
            return false;
        }
        JSONObject props = Objects.isNull(rule) ? null : rule.getJSONObject("props");
        return Objects.isNull(props) || StringUtils.isBlank(props.getString("selectSource"))
                || StringUtils.equalsIgnoreCase(props.getString("selectSource"), "dept");
    }

    /**
     * 递归收集单选、多选选择器中的ID。
     */
    private void collectPrintSelectorIds(Object value, Set<Long> ids) {
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> collectPrintSelectorIds(item, ids));
            return;
        }
        if (value instanceof Map<?, ?> map) {
            for (String key : List.of("userId", "deptId", "id", "value")) {
                Long id = parsePrintId(map.get(key));
                if (JHLongUtil.isNotNullOrZero(id)) {
                    ids.add(id);
                    return;
                }
            }
            return;
        }
        Long id = parsePrintId(value);
        if (JHLongUtil.isNotNullOrZero(id)) {
            ids.add(id);
        }
    }

    /**
     * 批量查询申请单所属组织的用户名称。
     */
    private Map<Long, String> getPrintUserNameMap(Set<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return sysUserQueryService.selectUserListByIds(new ArrayList<>(userIds), orgId).stream()
                .filter(user -> StringUtils.isNotBlank(user.getRealName()))
                .collect(Collectors.toMap(SysUserListVo::getUserId, SysUserListVo::getRealName,
                        (left, right) -> left));
    }

    /**
     * 批量查询申请单所属组织的部门名称。
     */
    private Map<Long, String> getPrintDeptNameMap(Set<Long> deptIds, Long orgId) {
        if (CollUtil.isEmpty(deptIds)) {
            return Collections.emptyMap();
        }
        return sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                        .select(SysDept::getDeptId, SysDept::getDeptName)
                        .eq(SysDept::getOrgId, orgId)
                        .in(SysDept::getDeptId, deptIds)).stream()
                .filter(dept -> StringUtils.isNotBlank(dept.getDeptName()))
                .collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName, (left, right) -> left));
    }

    /**
     * 按原值顺序将选择器ID转换为名称，失效ID保留原值。
     */
    private String resolvePrintSelectorNames(Object value, Map<Long, String> nameMap) {
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(item -> resolvePrintSelectorNames(item, nameMap))
                    .filter(StringUtils::isNotBlank).collect(Collectors.joining("、"));
        }
        if (value instanceof Map<?, ?> map) {
            Object displayValue = getPrintMapDisplayValue(map);
            if (Objects.nonNull(displayValue)) {
                return String.valueOf(displayValue);
            }
            for (String key : List.of("userId", "deptId", "id", "value")) {
                Long id = parsePrintId(map.get(key));
                if (JHLongUtil.isNotNullOrZero(id)) {
                    return StringUtils.defaultIfBlank(nameMap.get(id), String.valueOf(map.get(key)));
                }
            }
            return JSON.toJSONString(value);
        }
        Long id = parsePrintId(value);
        return JHLongUtil.isNotNullOrZero(id)
                ? StringUtils.defaultIfBlank(nameMap.get(id), String.valueOf(value)) : String.valueOf(value);
    }

    /**
     * 一次查询当前申请单的全部字段值，并按字段编码建立索引。
     */
    private Map<String, SysCustomFormFieldData> getPrintFieldDataMap(SysCustomFormApply apply) {
        return sysCustomFormFieldDataService.list(new LambdaQueryWrapper<SysCustomFormFieldData>()
                        .eq(SysCustomFormFieldData::getApplyId, apply.getId())
                        .eq(SysCustomFormFieldData::getOrgId, apply.getOrgId()))
                .stream()
                .collect(Collectors.toMap(SysCustomFormFieldData::getFieldCode, item -> item,
                        (left, right) -> left, LinkedHashMap::new));
    }

    /**
     * 组装字段编码到打印实际值的映射：优先读字段值表类型列，值列全空时回退申请单formData原始值。
     * 历史版本曾把日期范围、多选日期、时间范围等数组值在落库时丢失（值列全NULL），回退保证存量单据打印不空白。
     */
    private Map<String, Object> buildPrintFieldValueMap(SysCustomFormApply apply, List<SysCustomFormFields> fields,
                                                        Map<String, SysCustomFormFieldData> fieldDataMap) {
        Map<String, Object> formDataMap = parseFormData(apply.getFormData());
        Map<String, Object> fieldValueMap = new LinkedHashMap<>();
        for (SysCustomFormFields field : fields) {
            fieldValueMap.put(field.getFieldCode(),
                    getPrintFieldValue(fieldDataMap.get(field.getFieldCode()), formDataMap.get(field.getFieldCode())));
        }
        return fieldValueMap;
    }

    /**
     * 从字段值表的类型列中读取实际值；字段值表未落值时回退申请单formData原始值。
     */
    private Object getPrintFieldValue(SysCustomFormFieldData fieldData, Object rawValue) {
        if (Objects.nonNull(fieldData)) {
            if (Objects.nonNull(fieldData.getNumberValue())) {
                return fieldData.getNumberValue().stripTrailingZeros().toPlainString();
            }
            if (Objects.nonNull(fieldData.getDateValue())) {
                return fieldData.getDateValue();
            }
            if (StringUtils.isNotBlank(fieldData.getTextValue())) {
                return parseStoredPrintValue(fieldData.getTextValue());
            }
            if (StringUtils.isNotBlank(fieldData.getStringValue())) {
                return parseStoredPrintValue(fieldData.getStringValue());
            }
        }
        return rawValue;
    }

    /**
     * 将字段值表中保存的数组或对象JSON恢复为结构化值。
     */
    private Object parseStoredPrintValue(String value) {
        if (StringUtils.isBlank(value)) {
            return StringUtils.defaultString(value);
        }
        if (JSON.isValidArray(value)) {
            return JSON.parseArray(value);
        }
        if (JSON.isValidObject(value)) {
            return JSON.parseObject(value);
        }
        return value;
    }

    /**
     * 从申请单绑定的历史规则中建立字段控件索引。
     */
    private Map<String, JSONObject> getPrintRuleMap(SysCustomFormHistory history) {
        Map<String, JSONObject> ruleMap = new LinkedHashMap<>();
        collectPrintRules(parseRules(history.getRules()), ruleMap);
        return ruleMap;
    }

    /**
     * 递归收集历史规则中的字段控件。
     */
    private void collectPrintRules(JSONArray rules, Map<String, JSONObject> ruleMap) {
        for (Object node : rules) {
            if (!(node instanceof JSONObject rule)) {
                continue;
            }
            String fieldCode = StringUtils.trimToNull(rule.getString("field"));
            if (Objects.nonNull(fieldCode)) {
                ruleMap.put(fieldCode, rule);
            }
            JSONArray children = rule.getJSONArray("children");
            if (Objects.nonNull(children)) {
                collectPrintRules(children, ruleMap);
            }
        }
    }

    /**
     * 使用历史选项将旧版本保存的value转换为展示名称。
     */
    private String resolvePrintOptionLabel(Object value, JSONObject rule) {
        if (Objects.isNull(rule)) {
            return String.valueOf(value);
        }
        JSONArray options = rule.getJSONArray("options");
        if (Objects.isNull(options)) {
            return String.valueOf(value);
        }
        for (Object node : options) {
            if (!(node instanceof JSONObject option)) {
                continue;
            }
            if (StringUtils.equals(String.valueOf(option.get("value")), String.valueOf(value))) {
                return StringUtils.defaultIfBlank(option.getString("label"), String.valueOf(value));
            }
        }
        return String.valueOf(value);
    }

    /**
     * 根据历史日期控件类型格式化字段值。
     */
    private String formatPrintDateValue(Date value, JSONObject rule) {
        String ruleType = getPrintRuleType(rule);
        if (StringUtils.equals(ruleType, "timepicker")) {
            return DateUtil.format(value, "HH:mm:ss");
        }
        JSONObject props = Objects.isNull(rule) ? null : rule.getJSONObject("props");
        String dateType = Objects.isNull(props) ? null : props.getString("type");
        return StringUtils.containsIgnoreCase(dateType, "datetime")
                ? DateUtil.formatDateTime(value) : DateUtil.formatDate(value);
    }

    /**
     * 按日期、时间控件语义格式化打印值：范围类（daterange、datetimerange、monthrange、isRange时间）
     * 两端格式化后用“至”连接，多日期（dates）用“、”连接；单项按控件类型格式化文本。
     */
    private String formatPrintDateTimeValue(Object value, JSONObject rule, String ruleType) {
        if (value == null) {
            return StringUtils.EMPTY;
        }
        if (value instanceof Collection<?> collection) {
            String separator = isPrintRangePicker(rule) ? PRINT_RANGE_SEPARATOR : "、";
            return collection.stream().map(item -> formatPrintDateTimeValue(item, rule, ruleType))
                    .filter(StringUtils::isNotBlank).collect(Collectors.joining(separator));
        }
        if (value instanceof Date date) {
            return formatPrintDateValue(date, rule);
        }
        if (value instanceof Map<?, ?>) {
            return JSON.toJSONString(value);
        }
        return formatPrintDateTextValue(String.valueOf(value), rule, ruleType);
    }

    /**
     * 判断控件是否为范围选择：日期范围类型或开启isRange的时间选择器。
     */
    private boolean isPrintRangePicker(JSONObject rule) {
        JSONObject props = Objects.isNull(rule) ? null : rule.getJSONObject("props");
        String dateType = Objects.isNull(props) ? null : StringUtils.lowerCase(props.getString("type"));
        return StringUtils.equalsAny(dateType, "daterange", "datetimerange", "monthrange")
                || (Objects.nonNull(props) && Boolean.TRUE.equals(props.getBoolean("isRange")));
    }

    /**
     * 格式化日期、时间控件的文本值：周转为“yyyy年第w周”，年、月保留原文；
     * 其余按控件类型输出日期或日期时间，无法解析时保留原文。
     */
    private String formatPrintDateTextValue(String text, JSONObject rule, String ruleType) {
        if (StringUtils.isBlank(text)) {
            return StringUtils.EMPTY;
        }
        if (StringUtils.equals(ruleType, "timepicker")) {
            return formatPrintTimeTextValue(text);
        }
        JSONObject props = Objects.isNull(rule) ? null : rule.getJSONObject("props");
        String dateType = Objects.isNull(props) ? null : StringUtils.lowerCase(props.getString("type"));
        if (StringUtils.equals(dateType, "week")) {
            return formatPrintWeekTextValue(text);
        }
        // 年、月控件保存值本身就是展示文本，直接输出
        if (StringUtils.equalsAny(dateType, "year", "month")) {
            return text;
        }
        String pattern = StringUtils.equalsAny(dateType, "datetime", "datetimerange") ? "yyyy-MM-dd HH:mm:ss"
                : StringUtils.equals(dateType, "monthrange") ? "yyyy-MM" : "yyyy-MM-dd";
        try {
            return DateUtil.format(DateUtil.parse(text), pattern);
        } catch (Exception ex) {
            // 无法按日期解析的脏值保留原文，与通用兜底行为一致
            return text;
        }
    }

    /**
     * 时间选择器文本值统一输出HH:mm:ss；无法解析时保留原文。
     */
    private String formatPrintTimeTextValue(String text) {
        try {
            return DateUtil.format(DateUtil.parse(text), "HH:mm:ss");
        } catch (Exception ex) {
            return text;
        }
    }

    /**
     * 周选择器保存文本（如2026-39th）转为“2026年第39周”；不匹配时保留原文。
     */
    private String formatPrintWeekTextValue(String text) {
        Matcher matcher = PRINT_WEEK_PATTERN.matcher(StringUtils.trim(text));
        if (matcher.matches()) {
            return matcher.group(1) + "年第" + matcher.group(2) + "周";
        }
        return text;
    }

    /**
     * 获取历史控件类型，优先使用设计器拖拽标识。
     */
    private String getPrintRuleType(JSONObject rule) {
        if (Objects.isNull(rule)) {
            return StringUtils.EMPTY;
        }
        return StringUtils.lowerCase(StringUtils.defaultIfBlank(rule.getString("_fc_drag_tag"),
                rule.getString("type")));
    }

    private List<BizFileResp> getCustomFormAttachments(Long orderId) {
        SysCustomFormApply apply = getApply(orderId, SecurityUtil.getCurrentOrgId());
        if (Objects.isNull(apply)) {
            throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        SysCustomFormHistory history = getHistory(apply.getHistoryId(), apply.getOrgId());
        if (Objects.isNull(history)) {
            throw new ServiceException(FormErrorCode.CUSTOM_FORM_APPLY_DATA_ERROR);
        }
        Set<String> uploadFieldCodes = new HashSet<>();
        collectUploadFieldCodes(parseRules(history.getRules()), uploadFieldCodes);
        if (uploadFieldCodes.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, SysCustomFormFieldData> fieldDataMap = getPrintFieldDataMap(apply);
        Set<Long> fileIds = new HashSet<>();
        uploadFieldCodes.forEach(fieldCode -> collectFileIds(getPrintFieldValue(fieldDataMap.get(fieldCode), null), fileIds));
        if (fileIds.isEmpty()) {
            return Collections.emptyList();
        }
        return sysFileService.selectUnDelFileByFileIds(fileIds).stream()
                .map(file -> BeanUtil.copyProperties(file, BizFileResp.class))
                .toList();
    }

    private JSONArray parseRules(String rulesJson) {
        if (StringUtils.isBlank(rulesJson)) {
            return new JSONArray();
        }
        try {
            return JSON.parseArray(rulesJson);
        } catch (Exception ex) {
            log.warn("parse custom form print rules fail", ex);
            return new JSONArray();
        }
    }

    private void collectUploadFieldCodes(JSONArray rules, Set<String> fieldCodes) {
        if (Objects.isNull(rules)) {
            return;
        }
        for (Object node : rules) {
            if (!(node instanceof JSONObject rule)) {
                continue;
            }
            if (StringUtils.equalsAny(getPrintRuleType(rule), "formuploadimage", "formuploadfile", "upload")) {
                String fieldCode = StringUtils.trimToNull(rule.getString("field"));
                if (Objects.nonNull(fieldCode)) {
                    fieldCodes.add(fieldCode);
                }
            }
            collectUploadFieldCodes(rule.getJSONArray("children"), fieldCodes);
        }
    }

    private void collectFileIds(Object value, Set<Long> fileIds) {
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> collectFileIds(item, fileIds));
            return;
        }
        if (!(value instanceof Map<?, ?> map)) {
            return;
        }
        Object fileIdValue = Objects.nonNull(map.get("fileId")) ? map.get("fileId") : map.get("id");
        Long fileId = parsePrintId(fileIdValue);
        if (JHLongUtil.isNotNullOrZero(fileId)) {
            fileIds.add(fileId);
        }
    }

    /**
     * 兼容JSON数字和数字字符串形式的打印ID。
     */
    private Long parsePrintId(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.isNumeric(text)) {
            return Long.parseLong(text);
        }
        return null;
    }

    /**
     * 申请详情优先展示用户表中的最新申请人姓名，查不到时保留申请单快照。
     */
    private void fillLatestPreparedName(SysCustomFormApplyDetailRespVo respVo, Long orgId) {
        if (respVo == null || Objects.isNull(respVo.getPreparedBy())) {
            return;
        }
        SysUser preparedUser = sysUserQueryService.selectOrgUserSimpleByOrgId(orgId, respVo.getPreparedBy());
        if (Objects.nonNull(preparedUser) && StringUtils.isNotBlank(preparedUser.getRealName())) {
            respVo.setPreparedName(preparedUser.getRealName());
        }
    }

    /**
     * 自定义表单操作权限：审核、反审核沿用流程中心，取消提交按自定义表单权限口径覆盖。
     */
    public BaseResult<PcsOperationVo> operation(Long formId) {
        if (Objects.isNull(formId)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysCustomFormApply apply = getApply(formId, user.getOrgId());
        if (Objects.isNull(apply)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }

        BaseResult<PcsOperationVo> workflowResult = pcsHiExecutionService.getOperationForUser(formId);
        if (!workflowResult.isSuccess()) {
            return workflowResult;
        }
        PcsOperationVo operationVo = Objects.nonNull(workflowResult.getData()) ? workflowResult.getData() : new PcsOperationVo();
        fillCustomCancelable(apply, user, operationVo);
        workflowResult.setData(operationVo);
        return workflowResult;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysCustomFormApplySaveRespVo> save(SysCustomFormApplySaveReqVo reqVo) {
        BaseResult<SysCustomFormApplySaveRespVo> validate = validateReq(reqVo);
        if (validate != null) {
            return validate;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SaveContext context = prepareSaveContext(reqVo, user, false);
        if (context.errorResult != null) {
            return context.errorResult;
        }

        persistApply(context.apply, context.reqFormData, user, false);
        return BaseResult.ofSuccess(buildSaveResp(context.apply));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysCustomFormApplySaveRespVo> submit(SysCustomFormApplySaveReqVo reqVo) {
        BaseResult<SysCustomFormApplySaveRespVo> validate = validateReq(reqVo);
        if (validate != null) {
            return validate;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SaveContext context = prepareSaveContext(reqVo, user, true);
        if (context.errorResult != null) {
            return context.errorResult;
        }

        String applyFlowLockKey = buildApplyFlowLockKey(context, reqVo, user);
        if (!tryLockApplyFlow(applyFlowLockKey, context.apply.getOrgId(), context.apply.getHistoryId(), context.apply.getId(), user.getUserId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_OPERATING);
        }
        try {
            persistApply(context.apply, context.reqFormData, user, true);
            PcsReModel model = getCurrentWorkflowModel(context.apply.getHistoryId());
            if (Objects.nonNull(model)) {
                long processStartTime = System.currentTimeMillis();
                log.info("自定义表单提交进入审批流程，applyId={}, historyId={}, userId={}",
                        context.apply.getId(), context.apply.getHistoryId(), user.getUserId());
                context.apply.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                context.apply.setFlowState(PcsFlowStateEnum.PENDING.getCode());
                updateById(context.apply);
                processOperation.createProcess(buildSubmitParam(context.apply, model.getId()))
                        .setAutoUpdateBizFormFlowState(false)
                        .setUserId(context.apply.getPreparedBy())
                        .addTrigger(PcsHiTriggerEnum.AGREE, this::approvePass)
                        .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                        .addTrigger(PcsHiTriggerEnum.RETURN, this::returned)
                        .start();
                log.info("自定义表单提交流程完成，applyId={}, historyId={}, userId={}, cost={}ms",
                        context.apply.getId(), context.apply.getHistoryId(), user.getUserId(), System.currentTimeMillis() - processStartTime);
            } else {
                log.info("自定义表单提交无需审批流程，applyId={}, historyId={}, userId={}",
                        context.apply.getId(), context.apply.getHistoryId(), user.getUserId());
                context.apply.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
                context.apply.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
                updateById(context.apply);
            }
            return BaseResult.ofSuccess(buildSaveResp(getById(context.apply.getId())));
        } finally {
            unlockApplyFlow(applyFlowLockKey);
        }
    }

    public BaseResult<Object> checkDelete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_DELETE_IDS_EMPTY);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        DeleteApplyValidationContext context = validateDeleteApplies(ids, user);
        return Objects.nonNull(context.errorResult) ? context.errorResult : BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        BaseResult<Object> checkResult = checkDelete(ids);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<Long> applyIds = normalizeIds(ids);
        // 先整批校验通过，再批量删除字段数据与申请单主表。
        sysCustomFormFieldDataService.remove(new LambdaUpdateWrapper<SysCustomFormFieldData>()
                .in(SysCustomFormFieldData::getApplyId, applyIds)
                .eq(SysCustomFormFieldData::getOrgId, user.getOrgId()));
        removeByIds(applyIds);
        return BaseResult.ofSuccess();
    }

    public PcsBizEventResult approvePass(Long applyId) {
        SysCustomFormApply apply = getById(applyId);
        if (Objects.isNull(apply)) {
            return PcsBizEventResult.fail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        update(new LambdaUpdateWrapper<SysCustomFormApply>()
                .set(SysCustomFormApply::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(SysCustomFormApply::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(SysCustomFormApply::getId, applyId));
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult reject(Long applyId) {
        SysCustomFormApply apply = getById(applyId);
        if (Objects.isNull(apply)) {
            return PcsBizEventResult.fail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        update(new LambdaUpdateWrapper<SysCustomFormApply>()
                .set(SysCustomFormApply::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(SysCustomFormApply::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .eq(SysCustomFormApply::getId, applyId));
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult returned(Long applyId) {
        SysCustomFormApply apply = getById(applyId);
        if (Objects.isNull(apply)) {
            return PcsBizEventResult.fail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        update(new LambdaUpdateWrapper<SysCustomFormApply>()
                .set(SysCustomFormApply::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(SysCustomFormApply::getFlowState, PcsFlowStateEnum.RETURNED.getCode())
                .eq(SysCustomFormApply::getId, applyId));
        return PcsBizEventResult.success();
    }

    /**
     * 取消提交（仅执行中的申请单允许取消提交）
     *
     * @param id 申请单ID
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long id) {
        if (Objects.isNull(id)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SysCustomFormApply apply = getApply(id, user.getOrgId());
        if (Objects.isNull(apply)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
        }
        if (!canOperateApply(apply, user.getUserId(), user.getOrgId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_CANCEL_SUBMIT_FORBID);
        }
        // 仅执行中且审批中的申请单允许取消提交，保证按钮状态与后端执行结果一致。
        if (!Objects.equals(apply.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || !Objects.equals(apply.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_CANCEL_SUBMIT_FORBID);
        }
        String applyFlowLockKey = buildApplyFlowLockKey(apply.getOrgId(), apply.getId());
        if (!tryLockApplyFlow(applyFlowLockKey, apply.getOrgId(), apply.getHistoryId(), apply.getId(), user.getUserId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_OPERATING);
        }
        try {
            // 更新状态为未完成，流程状态为未提交
            update(new LambdaUpdateWrapper<SysCustomFormApply>()
                    .set(SysCustomFormApply::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(SysCustomFormApply::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(SysCustomFormApply::getId, id));
            // 取消审批流程
            processOperation.cancel(id);
            return BaseResult.ofSuccess();
        } finally {
            unlockApplyFlow(applyFlowLockKey);
        }
    }

    private BaseResult<?> normalizePageReq(SysCustomFormApplyPageReqVo reqVo, SecurityUserInfo user) {
        if (reqVo == null) {
            return null;
        }
        if (!Objects.equals(reqVo.getApplyType(), 2)) {
            reqVo.setApplyType(1);
        }
        reqVo.setUserId(user.getUserId());
        if (Objects.isNull(reqVo.getFormId())) {
            reqVo.setActualFormId(null);
            return null;
        }
        SysCustomFormHistory history = getHistory(reqVo.getFormId(), user.getOrgId());
        if (Objects.isNull(history)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
        }
        if (Objects.isNull(history.getFormId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
        }
        // 左树传最新正式历史版本ID，分页统一转换为真实表单ID后查询申请表。
        reqVo.setActualFormId(history.getFormId());
        return null;
    }

    private DeleteApplyValidationContext validateDeleteApplies(List<Long> ids, SimpleUserInfo user) {
        DeleteApplyValidationContext context = new DeleteApplyValidationContext();
        context.applyIds = normalizeIds(ids);
        if (CollUtil.isEmpty(context.applyIds)) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_DELETE_IDS_EMPTY);
            return context;
        }
        context.applies = list(new LambdaQueryWrapper<SysCustomFormApply>()
                .in(SysCustomFormApply::getId, context.applyIds)
                .eq(SysCustomFormApply::getOrgId, user.getOrgId()));
        if (context.applies.size() != context.applyIds.size()) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
            return context;
        }
        boolean forbidDelete = context.applies.stream().anyMatch(apply ->
                Objects.equals(apply.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        || Objects.equals(apply.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
        if (forbidDelete) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_DELETE_FORBID);
            return context;
        }

        // 批量构建“申请人 -> 递归所有上级（含本人）”映射，统一删除权限口径。
        List<Long> preparedByIds = context.applies.stream()
                .map(SysCustomFormApply::getPreparedBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Set<Long>> superiorIdMap = buildOperateSuperiorIdMap(preparedByIds, user.getOrgId());
        for (SysCustomFormApply apply : context.applies) {
            if (!canOperateApply(apply, user.getUserId(), user.getOrgId(), superiorIdMap)) {
                context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_DELETE_AUTH_FORBID);
                return context;
            }
        }
        return context;
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private SaveContext prepareSaveContext(SysCustomFormApplySaveReqVo reqVo,
                                           SecurityUserInfo user,
                                           boolean submit) {
        SaveContext context = new SaveContext();
        context.reqFormData = new LinkedHashMap<>(reqVo.getFormData());

        if (JHLongUtil.isNotNullOrZero(reqVo.getId())) {
            context.apply = getApply(reqVo.getId(), user.getOrgId());
            if (Objects.isNull(context.apply)) {
                context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NOT_EXIST);
                return context;
            }
            // 已存在申请的后续操作按“申请人/其上级”口径处理，不重复校验当前发起权限。
            // 编辑场景先校验当前申请人的操作权限，避免已知单据ID后直接越权修改。
            if (!canOperateApply(context.apply, user.getUserId(), user.getOrgId())) {
                context.errorResult = BaseResult.ofFail(submit ? FormErrorCode.CUSTOM_FORM_APPLY_SUBMIT_FORBID : FormErrorCode.CUSTOM_FORM_APPLY_SAVE_FORBID);
                return context;
            }
            if (Objects.equals(context.apply.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue()) || Objects.equals(context.apply.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                context.errorResult = BaseResult.ofFail(submit ? FormErrorCode.CUSTOM_FORM_APPLY_SUBMIT_FORBID : FormErrorCode.CUSTOM_FORM_APPLY_SAVE_FORBID);
                return context;
            }
            context.history = getHistory(context.apply.getHistoryId(), user.getOrgId());
            if (Objects.isNull(context.history)) {
                context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
                return context;
            }
            context.form = getForm(context.apply.getFormId(), user.getOrgId());
            if (Objects.isNull(context.form)) {
                context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
                return context;
            }
            // 编辑时按最终生效的申请人再次校验，防止先拿到权限再改成无关人员。
            fillApplicantInfo(context.apply, reqVo);
            if (!canOperateApply(context.apply, user.getUserId(), user.getOrgId())) {
                context.errorResult = BaseResult.ofFail(submit ? FormErrorCode.CUSTOM_FORM_APPLY_SUBMIT_FORBID : FormErrorCode.CUSTOM_FORM_APPLY_SAVE_FORBID);
                return context;
            }
            context.apply.setHistoryId(context.history.getId());
            return context;
        }

        context.history = getHistory(reqVo.getFormId(), user.getOrgId());
        if (Objects.isNull(context.history)) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
            return context;
        }
        context.form = getForm(context.history.getFormId(), user.getOrgId());
        if (Objects.isNull(context.form)) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
            return context;
        }
        // 仅新增/复制发起时校验当前发起权限，权限调整不影响已存在申请的后续操作。
        if (!hasStarterAuth(context.form.getId(), user)) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_NO_STARTER_AUTH);
            return context;
        }

        SysCustomFormApply apply = new SysCustomFormApply();
        // 新增申请落库时，formId存真实表单ID，historyId存历史版本ID。
        apply.setFormId(context.history.getFormId());
        apply.setFormName(context.form.getFormName());
        apply.setHistoryId(context.history.getId());
        apply.setPreparedBy(user.getUserId());
        apply.setPreparedName(user.getRealName());
        // 部门信息由前端传入
        apply.setDeptId(reqVo.getDeptId());
        apply.setDeptName(reqVo.getDeptName());
        apply.setBillDate(new Date());
        apply.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        apply.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        apply.setOrgId(user.getOrgId());
        fillApplicantInfo(apply, reqVo);
        if (!canOperateApply(apply, user.getUserId(), user.getOrgId())) {
            context.errorResult = BaseResult.ofFail(submit ? FormErrorCode.CUSTOM_FORM_APPLY_SUBMIT_FORBID : FormErrorCode.CUSTOM_FORM_APPLY_SAVE_FORBID);
            return context;
        }
        context.apply = apply;
        return context;
    }


    private void fillApplicantInfo(SysCustomFormApply apply, SysCustomFormApplySaveReqVo reqVo) {
        if (apply == null || reqVo == null) {
            return;
        }
        if (reqVo.getPreparedBy() != null) {
            apply.setPreparedBy(reqVo.getPreparedBy());
            SysUser preparedUser = sysUserQueryService.selectOrgUserSimpleByOrgId(apply.getOrgId(), reqVo.getPreparedBy());
            apply.setPreparedName(preparedUser == null ? null : preparedUser.getRealName());
        }
        // 部门信息直接使用前端传入的值
        apply.setDeptId(reqVo.getDeptId());
        apply.setDeptName(reqVo.getDeptName());
    }

    private void persistApply(SysCustomFormApply apply,
                              Map<String, Object> formData,
                              SecurityUserInfo user,
                              boolean submit) {
        boolean isNew = JHLongUtil.isNullOrZero(apply.getId());
        apply.setFormData(JSON.toJSONString(formData));
        // 单据日期只在新建时写入，提交不再刷新，与付款申请等申请单口径一致
        if (!submit && !Objects.equals(apply.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
            apply.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        fillApplyCode(apply, user);

        if (isNew) {
            save(apply);
        } else {
            updateById(apply);
        }
        replaceFieldData(apply, formData, user.getOrgId());
    }

    private void replaceFieldData(SysCustomFormApply apply, Map<String, Object> formData, Long orgId) {
        sysCustomFormFieldDataService.remove(new LambdaUpdateWrapper<SysCustomFormFieldData>()
                .eq(SysCustomFormFieldData::getApplyId, apply.getId())
                .eq(SysCustomFormFieldData::getOrgId, orgId));

        Map<String, SysCustomFormFields> fieldMap = sysCustomFormFieldsService.list(new LambdaQueryWrapper<SysCustomFormFields>()
                        .eq(SysCustomFormFields::getHistoryId, apply.getHistoryId())
                        .eq(SysCustomFormFields::getOrgId, orgId))
                .stream()
                .collect(Collectors.toMap(SysCustomFormFields::getFieldCode, item -> item, (a, b) -> a));

        List<SysCustomFormFieldData> saveList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : formData.entrySet()) {
            String fieldCode = entry.getKey();
            Object value = entry.getValue();
            SysCustomFormFields field = fieldMap.get(fieldCode);
            Integer dataType = field == null ? resolveValueType(value) : field.getDataType();

            SysCustomFormFieldData data = new SysCustomFormFieldData();
            data.setApplyId(apply.getId());
            data.setFieldCode(fieldCode);
            data.setFieldName(field == null ? fieldCode : field.getFieldName());
            data.setVersionNo(1);
            data.setOrgId(orgId);
            fillFieldValue(data, dataType, value);
            saveList.add(data);
        }
        if (CollUtil.isNotEmpty(saveList)) {
            sysCustomFormFieldDataService.saveBatch(saveList);
        }
    }

    private void fillFieldValue(SysCustomFormFieldData data, Integer dataType, Object value) {
        if (value == null) {
            return;
        }
        if (Objects.equals(dataType, DATA_TYPE_DATE)) {
            Date dateValue = castDate(value);
            if (Objects.nonNull(dateValue)) {
                data.setDateValue(dateValue);
                return;
            }
            // 日期范围、多选日期、时间范围等数组值无法落日期列，退回文本列保存JSON，避免值整体丢失
            fillTextValue(data, dataType, normalizeText(value));
            return;
        }
        if (Objects.equals(dataType, DATA_TYPE_NUMBER) || Objects.equals(dataType, DATA_TYPE_AMOUNT)) {
            data.setNumberValue(castNumber(value));
            return;
        }
        fillTextValue(data, dataType, normalizeText(value));
    }

    /**
     * 按文本长度落文本列：长文本类型或超长值进text_value，其余进string_value。
     */
    private void fillTextValue(SysCustomFormFieldData data, Integer dataType, String text) {
        if (Objects.equals(dataType, DATA_TYPE_LONG_TEXT) || StringUtils.length(text) > 255) {
            data.setTextValue(text);
            return;
        }
        data.setStringValue(text);
    }

    private PcsSubmitParam buildSubmitParam(SysCustomFormApply apply, Long modelId) {
        return PcsSubmitParam.builder()
                .modelId(modelId)
                .userId(apply.getPreparedBy())
                .preparedBy(apply.getPreparedBy())
                .preparedName(apply.getPreparedName())
                .deptId(apply.getDeptId())
                .deptName(apply.getDeptName())
                .billDate(apply.getBillDate())
                .formId(apply.getId())
                .formCode(apply.getCode())
                .billName(apply.getFormName())
                .billType(BizSourceBillTypeEnum.CUSTOM_FORM_APPLY.getValue())
                .bizFormData(buildWorkflowFormData(apply))
                .build();
    }

    /**
     * 首次保存时补齐申请单编号，保证草稿和消息都能展示统一编码。
     */
    private void fillApplyCode(SysCustomFormApply apply, SecurityUserInfo user) {
        if (apply == null || StringUtils.isNotBlank(apply.getCode())) {
            return;
        }
        if (JHLongUtil.isNullOrZero(apply.getId())) {
            apply.setId(IdWorker.getId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CUSTOM_FORM_APPLY,
                BizSourceBillTypeEnum.CUSTOM_FORM_APPLY, apply.getId(), apply.getCode(), user.getOrgId(), user.getTenantId());
        apply.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
    }

    private Map<String, Object> buildWorkflowFormData(SysCustomFormApply apply) {
        Map<String, Object> rawMap = parseFormData(apply.getFormData());
        Map<String, SysCustomFormFields> fieldMap = sysCustomFormFieldsService.list(new LambdaQueryWrapper<SysCustomFormFields>()
                        .eq(SysCustomFormFields::getHistoryId, apply.getHistoryId())
                        .eq(SysCustomFormFields::getOrgId, apply.getOrgId()))
                .stream()
                .collect(Collectors.toMap(SysCustomFormFields::getFieldCode, item -> item, (a, b) -> a));

        Map<String, Object> result = new LinkedHashMap<>();
        rawMap.forEach((key, value) -> {
            Integer dataType = fieldMap.containsKey(key) ? fieldMap.get(key).getDataType() : resolveValueType(value);
            result.put(key, convertWorkflowValue(dataType, value));
        });
        result.put("preparedBy", apply.getPreparedBy());
        result.put("deptId", apply.getDeptId());
        result.put("billDate", apply.getBillDate());
        return result;
    }

    private Object convertWorkflowValue(Integer dataType, Object value) {
        if (value == null) {
            return null;
        }
        if (Objects.equals(dataType, DATA_TYPE_DATE)) {
            Date dateValue = castDate(value);
            if (Objects.nonNull(dateValue)) {
                return dateValue;
            }
            // 日期范围、多选、时间范围等无法转Date的值走通用转换，避免流程中心表单数据被置空
        } else if (Objects.equals(dataType, DATA_TYPE_NUMBER) || Objects.equals(dataType, DATA_TYPE_AMOUNT)) {
            return castNumber(value);
        }
        if (value instanceof Map<?, ?> || value instanceof Collection<?>) {
            return JSON.toJSONString(value);
        }
        return value;
    }

    private BaseResult<SysCustomFormApplySaveRespVo> validateReq(SysCustomFormApplySaveReqVo reqVo) {
        if (Objects.isNull(reqVo.getId()) && Objects.isNull(reqVo.getFormId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_FORM_ID_EMPTY);
        }
        return null;
    }

    /**
     * 新增、复制统一按发起权限校验表单是否可用。
     */
    private BaseResult<?> validateFormStart(Long historyId, SecurityUserInfo user) {
        SysCustomFormHistory history = getHistory(historyId, user.getOrgId());
        if (Objects.isNull(history)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST);
        }
        SysCustomForm form = getForm(history.getFormId(), user.getOrgId());
        if (Objects.isNull(form)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }
        if (Objects.equals(form.getFormStatus(), FORM_STATUS_DISABLED)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CLOSED_CAN_NOT_START);
        }
        if (!hasStarterAuth(form.getId(), user)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NO_STARTER_AUTH);
        }
        return null;
    }

    private Set<Long> getStarterAuthorizedFormIds(SimpleUserInfo user) {
        List<Long> deptIds = sysDeptService.getAffiliationDeptIdsByUserId(user.getUserId());
        Set<Long> roleIds = sysUserRoleService.getRoleIdsByUserIdAndOrgId(user.getUserId(), user.getOrgId());
        return sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                        .eq(SysCustomFormAuth::getOrgId, user.getOrgId())
                        .eq(SysCustomFormAuth::getAuthType, AUTH_TYPE_STARTER))
                .stream()
                .filter(item -> hitAuth(item, user.getUserId(), deptIds, roleIds))
                .map(SysCustomFormAuth::getFormId)
                .collect(Collectors.toSet());
    }

    private boolean hasStarterAuth(Long formId, SecurityUserInfo user) {
        return hasFormAuth(formId, AUTH_TYPE_STARTER, user);
    }

    private boolean hasFormAuth(Long formId, Integer authType, SecurityUserInfo user) {
        List<Long> deptIds = sysDeptService.getAffiliationDeptIdsByUserId(user.getUserId());
        Set<Long> roleIds = sysUserRoleService.getRoleIdsByUserIdAndOrgId(user.getUserId(), user.getOrgId());
        return sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                        .eq(SysCustomFormAuth::getOrgId, user.getOrgId())
                        .eq(SysCustomFormAuth::getFormId, formId)
                        .eq(SysCustomFormAuth::getAuthType, authType))
                .stream()
                .anyMatch(item -> hitAuth(item, user.getUserId(), deptIds, roleIds));
    }

    /**
     * 维护者权限仅认用户和角色，避免异常 DEPT/ALL 数据影响权限判断。
     */
    private boolean hasMaintainerAuth(List<SysCustomFormAuth> authList, Long userId, Set<Long> roleIds) {
        if (CollUtil.isEmpty(authList)) {
            return false;
        }
        return authList.stream().anyMatch(item -> hitMaintainerAuth(item, userId, roleIds));
    }

    private boolean hitAuth(SysCustomFormAuth auth, Long userId, List<Long> deptIds, Set<Long> roleIds) {
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ALL)) {
            return true;
        }
        Long authTargetId = auth.getAuthTargetId();
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_USER)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.equals(authTargetId, userId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_DEPT)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.nonNull(deptIds) && deptIds.contains(authTargetId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ROLE)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.nonNull(roleIds) && roleIds.contains(authTargetId);
        }
        return false;
    }

    private boolean hitMaintainerAuth(SysCustomFormAuth auth, Long userId, Set<Long> roleIds) {
        Long authTargetId = auth.getAuthTargetId();
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_USER)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.equals(authTargetId, userId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ROLE)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.nonNull(roleIds) && roleIds.contains(authTargetId);
        }
        return false;
    }

    private Set<Long> getTeamVisibleUserIds(SecurityUserInfo user) {
        Set<Long> userIds = sysRoleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        if (CollUtil.isEmpty(userIds)) {
            userIds = new HashSet<>();
        }
        userIds.add(user.getUserId());
        return userIds;
    }

    private void fillCustomCancelable(SysCustomFormApply apply,
                                      SecurityUserInfo user,
                                      PcsOperationVo operationVo) {
        if (Objects.isNull(operationVo)) {
            return;
        }
        if (!canOperateApply(apply, user.getUserId(), user.getOrgId())) {
            operationVo.setCancelable(0);
            operationVo.setCancelableReason("无取消提交权限");
            return;
        }
        if (!Objects.equals(apply.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || !Objects.equals(apply.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            operationVo.setCancelable(0);
            operationVo.setCancelableReason("当前状态不允许取消提交");
            return;
        }
        operationVo.setCancelable(1);
        operationVo.setCancelableReason(StringUtils.EMPTY);
    }

    private Map<Long, Set<Long>> buildOperateSuperiorIdMap(Collection<Long> preparedByIds, Long orgId) {
        Map<Long, Set<Long>> superiorIdMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(preparedByIds)) {
            return superiorIdMap;
        }
        preparedByIds.stream()
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .forEach(preparedBy -> superiorIdMap.put(preparedBy, getOperateSuperiorIds(preparedBy, orgId)));
        return superiorIdMap;
    }

    private Set<Long> getOperateSuperiorIds(Long preparedBy, Long orgId) {
        if (!JHLongUtil.isNotNullOrZero(preparedBy)) {
            return Collections.emptySet();
        }
        Set<Long> superiorIds = sysUserQueryService.selectUserLeader(preparedBy, orgId);
        return CollUtil.isEmpty(superiorIds) ? Collections.emptySet() : superiorIds;
    }

    private boolean canOperateApply(SysCustomFormApply apply, Long userId, Long orgId) {
        return canOperateApply(apply, userId, orgId, null);
    }

    private boolean canOperateApply(SysCustomFormApply apply,
                                    Long userId,
                                    Long orgId,
                                    Map<Long, Set<Long>> superiorIdMap) {
        if (Objects.isNull(apply)) {
            return false;
        }
        return canOperatePreparedBy(apply.getPreparedBy(), userId, orgId, superiorIdMap);
    }

    private boolean canOperatePreparedBy(Long preparedBy,
                                         Long userId,
                                         Long orgId,
                                         Map<Long, Set<Long>> superiorIdMap) {
        if (!JHLongUtil.isNotNullOrZero(preparedBy) || !JHLongUtil.isNotNullOrZero(userId)) {
            return false;
        }
        Set<Long> superiorIds = superiorIdMap == null
                ? Collections.emptySet()
                : superiorIdMap.getOrDefault(preparedBy, Collections.emptySet());
        if (CollUtil.isEmpty(superiorIds)) {
            superiorIds = getOperateSuperiorIds(preparedBy, orgId);
        }
        return superiorIds.contains(userId);
    }

    private SysCustomFormApply getApply(Long id, Long orgId) {
        return getOne(new LambdaQueryWrapper<SysCustomFormApply>()
                .eq(SysCustomFormApply::getId, id)
                .eq(SysCustomFormApply::getOrgId, orgId));
    }

    private SysCustomForm getForm(Long formId, Long orgId) {
        if (Objects.isNull(formId)) {
            return null;
        }
        SysCustomForm form = sysCustomFormMapper.selectById(formId);
        if (form == null || !Objects.equals(form.getOrgId(), orgId)) {
            return null;
        }
        return form;
    }

    private SysCustomFormHistory getActiveHistory(Long formId, Long orgId) {
        return sysCustomFormHistoryService.getOne(new LambdaQueryWrapper<SysCustomFormHistory>()
                .eq(SysCustomFormHistory::getFormId, formId)
                .eq(SysCustomFormHistory::getOrgId, orgId)
                .eq(SysCustomFormHistory::getIsActive, 1)
                .orderByDesc(SysCustomFormHistory::getVersionNo)
                .last("limit 1"));
    }

    private Map<Long, SysCustomFormHistory> getActiveHistoryMap(Collection<Long> formIds, Long orgId) {
        if (CollUtil.isEmpty(formIds)) {
            return new LinkedHashMap<>();
        }
        return sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .in(SysCustomFormHistory::getFormId, formIds)
                        .eq(SysCustomFormHistory::getOrgId, orgId)
                        .eq(SysCustomFormHistory::getIsActive, 1)
                        .orderByDesc(SysCustomFormHistory::getVersionNo))
                .stream()
                .collect(Collectors.toMap(SysCustomFormHistory::getFormId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 左侧树统一取最新正式历史版本，避免拿到禁用表单的草稿激活版本。
     */
    private Map<Long, SysCustomFormHistory> getLatestFormalHistoryMap(Collection<Long> formIds, Long orgId) {
        if (CollUtil.isEmpty(formIds)) {
            return new LinkedHashMap<>();
        }
        return sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .in(SysCustomFormHistory::getFormId, formIds)
                        .eq(SysCustomFormHistory::getOrgId, orgId)
                        .gt(SysCustomFormHistory::getVersionNo, HISTORY_VERSION_DRAFT)
                        .orderByDesc(SysCustomFormHistory::getVersionNo)
                        .orderByDesc(SysCustomFormHistory::getId))
                .stream()
                .collect(Collectors.toMap(SysCustomFormHistory::getFormId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 查询当前用户在当前组织下的表单使用统计，用于树节点排序。
     */
    private Map<Long, SysCustomFormUsageStatRespVo> getFormUsageStatMap(Collection<Long> formIds, Long orgId, Long userId) {
        if (CollUtil.isEmpty(formIds) || JHLongUtil.isNullOrZero(userId)) {
            return new LinkedHashMap<>();
        }
        List<Long> distinctFormIds = formIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(distinctFormIds)) {
            return new LinkedHashMap<>();
        }
        return baseMapper.listFormUsageStats(orgId, userId, distinctFormIds).stream()
                .collect(Collectors.toMap(SysCustomFormUsageStatRespVo::getFormId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 表单排序规则：使用次数倒序、最近使用时间倒序、表单ID升序。
     */
    private Comparator<SysCustomForm> buildFormUsageComparator(Map<Long, SysCustomFormUsageStatRespVo> formUsageStatMap) {
        return Comparator.comparing((SysCustomForm form) -> getFormUseCount(formUsageStatMap, form.getId()), Comparator.reverseOrder())
                .thenComparing((SysCustomForm form) -> getFormLastUseTime(formUsageStatMap, form.getId()), Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SysCustomForm::getId, Comparator.nullsLast(Long::compareTo));
    }

    /**
     * 无使用记录时默认按0次处理。
     */
    private Long getFormUseCount(Map<Long, SysCustomFormUsageStatRespVo> formUsageStatMap, Long formId) {
        SysCustomFormUsageStatRespVo statRespVo = formUsageStatMap.get(formId);
        if (Objects.isNull(statRespVo) || Objects.isNull(statRespVo.getUseCount())) {
            return 0L;
        }
        return statRespVo.getUseCount();
    }

    /**
     * 无使用记录时最近使用时间为空，排序时自动排到后面。
     */
    private Date getFormLastUseTime(Map<Long, SysCustomFormUsageStatRespVo> formUsageStatMap, Long formId) {
        SysCustomFormUsageStatRespVo statRespVo = formUsageStatMap.get(formId);
        return Objects.isNull(statRespVo) ? null : statRespVo.getLastUseTime();
    }

    private SysCustomFormHistory getHistory(Long historyId, Long orgId) {
        if (Objects.isNull(historyId)) {
            return null;
        }
        return sysCustomFormHistoryService.getOne(new LambdaQueryWrapper<SysCustomFormHistory>()
                .eq(SysCustomFormHistory::getId, historyId)
                .eq(SysCustomFormHistory::getOrgId, orgId));
    }

    private Map<Long, SysCustomFormHistory> getHistoryMap(Collection<Long> historyIds, Long orgId) {
        if (CollUtil.isEmpty(historyIds)) {
            return new LinkedHashMap<>();
        }
        return sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .in(SysCustomFormHistory::getId, historyIds)
                        .eq(SysCustomFormHistory::getOrgId, orgId))
                .stream()
                .collect(Collectors.toMap(SysCustomFormHistory::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    private PcsReModel getCurrentWorkflowModel(Long historyId) {
        if (Objects.isNull(historyId)) {
            return null;
        }
        return pcsReModelService.listForBill(historyId).stream()
                .max(Comparator.comparing(PcsReModel::getId))
                .orElse(null);
    }

    private SysCustomFormApplySaveRespVo buildSaveResp(SysCustomFormApply apply) {
        SysCustomFormApplySaveRespVo respVo = new SysCustomFormApplySaveRespVo();
        respVo.setId(apply.getId());
        respVo.setCode(apply.getCode());
        respVo.setBillStatus(apply.getBillStatus());
        respVo.setFlowState(apply.getFlowState());
        return respVo;
    }

    private SysCustomFormApplyFormNodeRespVo buildFormNode(SysCustomForm form, Long historyId) {
        SysCustomFormApplyFormNodeRespVo node = new SysCustomFormApplyFormNodeRespVo();
        node.setId(IdWorker.getId());
        node.setFormId(historyId);
        node.setFormName(form.getFormName());
        node.setFormStatus(form.getFormStatus());
        return node;
    }

    /**
     * 返回分类展示名称（始终使用原始分类名称，不做语言切换）
     */
    private String getCatalogDisplayName(SysCustomFormCatalog catalog) {
        if (catalog == null) {
            return "";
        }
        return catalog.getCatalogName();
    }

    private SysCustomFormSelectNodeRespVo buildSelectNode(Long catalogId, SysCustomForm form, Long historyId) {
        SysCustomFormSelectNodeRespVo node = new SysCustomFormSelectNodeRespVo();
        node.setParentId(catalogId);
        node.setId(historyId);
        node.setName(form.getFormName());
        return node;
    }

    private SysCustomFormDetailRespVo buildFormDetail(SysCustomForm form, SysCustomFormHistory history) {
        SysCustomFormDetailRespVo respVo = new SysCustomFormDetailRespVo();
        respVo.setId(form.getId());
        respVo.setCatalogId(form.getCatalogId());
        respVo.setFormName(form.getFormName());
        respVo.setDescription(form.getDescription());
        respVo.setFormStatus(form.getFormStatus());
        respVo.setFormSource(form.getFormSource());
        respVo.setCreateTime(form.getCreateTime());

        SysUser createUser = sysUserQueryService.selectOrgUserSimpleByOrgId(form.getOrgId(), form.getCreateBy());
        if (Objects.nonNull(createUser)) {
            respVo.setCreateName(createUser.getRealName());
        }

        BasicSetting basicSetting = new BasicSetting();
        basicSetting.setFormName(form.getFormName());
        basicSetting.setDescription(form.getDescription());
        basicSetting.setIsApproval(resolveHistoryIsApproval(history.getId()));
        respVo.setBasicSetting(basicSetting);

        DesignSetting designSetting = new DesignSetting();
        designSetting.setRulesJson(history.getRules());
        designSetting.setOptionsJson(history.getOptions());
        respVo.setDesignSetting(designSetting);
        respVo.setApprovalSetting(buildApprovalSetting(history.getId()));
        return respVo;
    }

    private ApprovalSetting buildApprovalSetting(Long historyId) {
        PcsReModel model = getCurrentWorkflowModel(historyId);
        if (model == null) {
            return null;
        }
        PcsReModelVo modelVo = pcsReModelService.getModel(model.getId());
        ApprovalSetting setting = new ApprovalSetting();
        setting.setId(modelVo.getId());
        setting.setName(modelVo.getName());
        setting.setDescription(modelVo.getDescription());
        setting.setBpmn(modelVo.getBpmnStr());
        setting.setAgreeTrigger(modelVo.getAgreeTrigger());
        setting.setRejectTrigger(modelVo.getRejectTrigger());
        setting.setReturnTrigger(modelVo.getReturnTrigger());
        setting.setCancelTrigger(modelVo.getCancelTrigger());
        return setting;
    }

    /**
     * 历史版本是否审批以绑定的流程模型为准，避免回看主表当前开关导致语义错位。
     */
    private Integer resolveHistoryIsApproval(Long historyId) {
        return Objects.nonNull(getCurrentWorkflowModel(historyId)) ? APPROVAL_ENABLED : APPROVAL_DISABLED;
    }

    /**
     * 自定义表单提交流程锁：
     * 已有申请按申请单ID串行，新增/复制按用户+历史版本+负载摘要串行。
     */
    private String buildApplyFlowLockKey(SaveContext context, SysCustomFormApplySaveReqVo reqVo, SecurityUserInfo user) {
        if (Objects.isNull(context) || Objects.isNull(context.apply)) {
            return null;
        }
        if (JHLongUtil.isNotNullOrZero(context.apply.getId())) {
            return buildApplyFlowLockKey(context.apply.getOrgId(), context.apply.getId());
        }
        Long historyId = Objects.nonNull(context.history) ? context.history.getId() : reqVo.getFormId();
        String payloadMd5 = buildApplyPayloadMd5(reqVo, historyId, context.reqFormData);
        return APPLY_FLOW_NEW_LOCK_PREFIX + ":" + context.apply.getOrgId() + ":" + user.getUserId() + ":" + historyId + ":" + payloadMd5;
    }

    private String buildApplyFlowLockKey(Long orgId, Long applyId) {
        return APPLY_FLOW_LOCK_PREFIX + ":" + orgId + ":" + applyId;
    }

    private boolean tryLockApplyFlow(String lockKey, Long orgId, Long historyId, Long applyId, Long userId) {
        if (StringUtils.isBlank(lockKey)) {
            return true;
        }
        boolean locked = RedissonUtil.tryLock(lockKey, 0, TimeUnit.SECONDS);
        if (!locked) {
            log.warn("自定义表单流程正在处理中，拒绝重复请求，orgId={}, historyId={}, applyId={}, userId={}, lockKey={}",
                    orgId, historyId, applyId, userId, lockKey);
        }
        return locked;
    }

    private void unlockApplyFlow(String lockKey) {
        if (StringUtils.isBlank(lockKey)) {
            return;
        }
        RedissonUtil.unlock(lockKey);
    }

    private String buildApplyPayloadMd5(SysCustomFormApplySaveReqVo reqVo, Long historyId, Map<String, Object> formData) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("historyId", historyId);
        payload.put("formId", reqVo.getFormId());
        payload.put("preparedBy", reqVo.getPreparedBy());
        payload.put("deptId", reqVo.getDeptId());
        payload.put("deptName", reqVo.getDeptName());
        payload.put("formData", normalizeApplyLockValue(Objects.nonNull(formData) ? formData : Collections.emptyMap()));
        return DigestUtil.md5Hex(JSON.toJSONString(payload));
    }

    /**
     * 生成锁摘要时按字段编码排序，避免前端同一负载因Map顺序不同产生不同锁Key。
     */
    private Object normalizeApplyLockValue(Object value) {
        if (value instanceof Map<?, ?> mapValue) {
            Map<String, Object> normalizedMap = new TreeMap<>();
            mapValue.forEach((key, item) -> normalizedMap.put(String.valueOf(key), normalizeApplyLockValue(item)));
            return normalizedMap;
        }
        if (value instanceof Collection<?> collectionValue) {
            return collectionValue.stream().map(this::normalizeApplyLockValue).collect(Collectors.toList());
        }
        return value;
    }

    private Map<String, Object> parseFormData(String formData) {
        if (StringUtils.isBlank(formData)) {
            return new LinkedHashMap<>();
        }
        try {
            return JSON.parseObject(formData);
        } catch (Exception ex) {
            log.warn("parse custom form data fail", ex);
            return new LinkedHashMap<>();
        }
    }

    private Integer resolveValueType(Object value) {
        if (value instanceof Number) {
            return DATA_TYPE_NUMBER;
        }
        if (value instanceof Date) {
            return DATA_TYPE_DATE;
        }
        if (value instanceof Collection<?> || value instanceof Map<?, ?>) {
            return DATA_TYPE_TEXT;
        }
        String text = value == null ? StringUtils.EMPTY : ObjectUtil.toString(value);
        if (StringUtils.length(text) > 255) {
            return DATA_TYPE_LONG_TEXT;
        }
        if (StringUtils.isNotBlank(text) && StringUtils.isNumeric(text.replace(".", StringUtils.EMPTY))) {
            return DATA_TYPE_NUMBER;
        }
        if (looksLikeDate(text)) {
            return DATA_TYPE_DATE;
        }
        return DATA_TYPE_TEXT;
    }

    private boolean looksLikeDate(String value) {
        if (StringUtils.isBlank(value)) {
            return false;
        }
        return StringUtils.contains(value, "-") || StringUtils.contains(value, "/") || StringUtils.contains(value, ":");
    }

    private Date castDate(Object value) {
        if (value instanceof Date date) {
            return date;
        }
        String text = normalizeText(value);
        if (StringUtils.isBlank(text)) {
            return null;
        }
        try {
            return DateUtil.parse(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private BigDecimal castNumber(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(String.valueOf(number));
        }
        String text = normalizeText(value);
        if (StringUtils.isBlank(text)) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeText(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> || value instanceof Collection<?>) {
            return JSON.toJSONString(value);
        }
        return String.valueOf(value);
    }

    private static class SaveContext {
        private SysCustomFormApply apply;
        private SysCustomForm form;
        private SysCustomFormHistory history;
        private Map<String, Object> reqFormData;
        private BaseResult<SysCustomFormApplySaveRespVo> errorResult;
    }

    private static class DeleteApplyValidationContext {
        private List<Long> applyIds;
        private List<SysCustomFormApply> applies;
        private BaseResult<Object> errorResult;
    }
}

