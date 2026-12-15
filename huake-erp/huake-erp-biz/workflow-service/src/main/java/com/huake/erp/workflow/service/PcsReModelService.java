package com.huake.erp.workflow.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.EnableOrDisableReqVoV2;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsDeTransition;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.entity.PcsReModelBpmn;
import com.huake.erp.model.workflow.entity.PcsReVariable;
import com.huake.erp.model.workflow.vo.dto.PcsDeProcInstVo;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;
import com.huake.erp.model.workflow.vo.req.PcsReModelPageV2Vo;
import com.huake.erp.model.workflow.vo.req.PcsReModelSave;
import com.huake.erp.model.workflow.vo.req.PcsReModelSaveV2;
import com.huake.erp.model.workflow.vo.req.PcsReModelUpdate;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.UserStatusEnum;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.CurrUserOrgRespVo;
import com.huake.erp.workflow.dao.CustomFormFieldMapper;
import com.huake.erp.workflow.dao.PcsReModelBpmnMapper;
import com.huake.erp.workflow.dao.PcsReModelMapper;
import com.huake.erp.workflow.dao.dto.CustomFormFieldColumnDto;
import com.huake.erp.workflow.util.BpmnConvertUtil;
import com.huake.erp.workflow.util.BpmnParseUtil;
import com.huake.erp.workflow.util.BpmnValidUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 定义-流程模型(PcsReModel)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service
public class PcsReModelService extends ServiceImpl<PcsReModelMapper, PcsReModel> {

    public static final int TRIGGER_MAX_NUM = 10;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private PcsDeProcInstService pcsDeProcService;
    @Resource
    private PcsDeTaskService pcsDeTaskService;
    @Resource
    private PcsDeTransitionService pcsDeTransitionService;
    @Resource
    private PcsDeVariableService pcsDeVariableService;
    @Resource
    private PcsReModelBpmnMapper pcsReModelBpmnMapper;
    @Resource
    private PcsReVariableService reVariableService;
    @Resource
    private CustomFormFieldMapper customFormFieldMapper;
    @Resource
    @Lazy
    private PcsReConfigService pcsReConfigService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private MessageSource messageSource;

    /**
     * 分页查询
     *
     * @param pageVo 分页对象
     * @return 结果
     */
    public BaseResult<Page<PcsReModelVo>> pageListV2(PcsReModelPageV2Vo pageVo) {
        Page<PcsReModel> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());

        // 设置组织信息
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        pageVo.setTenantId(user.getTenantId());
        setOrgInfo(pageVo, user);
        Page<PcsReModelVo> result = baseMapper.getListV2(pageVo, page);
        // 国际化处理
        applyBillNameI18n(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 应用单据名称国际化处理
     *
     * @param records 流程模型列表
     */
    private void applyBillNameI18n(List<PcsReModelVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsReModelVo model : records) {
            if (model != null && StringUtils.isNotBlank(model.getBillCode()) && StringUtils.isNotBlank(model.getBillName())) {
                String billKey = "bill." + model.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, model.getBillName(), locale);
                model.setBillName(i18nBillName);
            }
        }
    }

    /**
     * 分页查询
     *
     * @param billId 单据ID
     * @return 结果
     */
    public List<PcsReModel> listForBill(Long billId) {
        return baseMapper.getListForBill(billId,
                SecurityUtil.getUser().getOrgId());
    }

    /**
     * 校验流程是否可部署，不产生真实部署数据
     *
     * @param id 模型id
     * @return 校验结果
     */
    public BaseResult<Object> checkDeployable(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsReModel model = baseMapper.selectByPrimaryKey(id, user.getOrgId());
        if (Objects.isNull(model)) {
            return BaseResult.ofFail(PcsErrorCode.E4219);
        }
        try {
            PcsReModelVo modelVo = getModel(id);
            BpmnProcess process = parseAndValidateProcess(modelVo);
            validateTransitionVariables(model, process);
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFail(e.getResultCode().getCode(), e.getResultCode().getMessage(), null, e.getArgs());
        }
    }

    /**
     * 判断模型是否存在启用中的部署实例
     *
     * @param id 模型ID
     * @return true-已部署 false-未部署
     */
    public boolean hasEnabledDeploy(Long id) {
        if (Objects.isNull(id)) {
            return false;
        }
        return pcsDeProcService.hasDeploy(List.of(id));
    }

    /**
     * 部署流程
     *
     * @param id 模型id
     */
    @Transactional(rollbackFor = Exception.class)
    public void deploy(Long id) {
        PcsReModelVo model = getModel(id);
        // 先完成无副作用校验，再写入真实部署数据，避免前置校验与真实部署口径不一致。
        BpmnProcess process = parseAndValidateProcess(model);
        // 停用本组织该流程模型下的旧部署：只停当前组织，避免影响共享内置模型在其他组织的部署。
        // 旧写法 disabledHistory(modelId) 未带 orgId 且被注释，导致每次部署都会叠加一个 is_enabled=1 的实例，
        // PcsDeProcInstService.getByModelId 用 selectOne + orderByDesc(version) 取实例时可能命中旧实例或直接抛多结果异常。
        pcsDeProcService.update(new LambdaUpdateWrapper<PcsDeProcInst>()
                .eq(PcsDeProcInst::getModelId, model.getId())
                .eq(PcsDeProcInst::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(PcsDeProcInst::getIsEnabled, true)
                .set(PcsDeProcInst::getIsEnabled, false));
        // 部署流程
        PcsDeProcInstVo inst = pcsDeProcService.insert(model);
        // 部署流程节点
        List<PcsDeTask> taskList = BpmnConvertUtil.convertTasks(process.getTasks(), inst);
        if (!pcsDeTaskService.saveBatch(taskList)) {
            throw new ServiceException(PcsErrorCode.E1012);
        }
        // 部署流程路由
        List<PcsDeTransition> transitionList = BpmnConvertUtil.convertTransitions(process.getTasks(), taskList);
        if (!pcsDeTransitionService.saveBatch(transitionList)) {
            throw new ServiceException(PcsErrorCode.E1013);
        }
        // 部署流程变量
        List<PcsDeVariable> variableList = BpmnConvertUtil.convertTransitionVariables(
                process.getTasks(),
                transitionList);
        fillVariableColumn(model, variableList);
        if (CollUtil.isNotEmpty(variableList)
                && !pcsDeVariableService.saveBatch(variableList)) {
            throw new ServiceException(PcsErrorCode.E1014);
        }
    }

    /**
     * 新增数据
     *
     * @param modelSave 新增入参
     * @return 新增的流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> insert(PcsReModelSave modelSave) {
        //校验单据ID
        if (validBillId(modelSave.getBillId()) > 0) {
            throw new ServiceException(PcsErrorCode.E1017);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsReModel pcsReModel = BeanUtil.copyProperties(modelSave, PcsReModel.class);
        PcsReModelBpmn modelBpmn = new PcsReModelBpmn();
        try {
            if (Objects.isNull(modelSave.getBillId())) {
                pcsReModel.setBillId(0L);
            } else {
                pcsReModel.setBillId(modelSave.getBillId());
            }
            pcsReModel.setIsEnabled(true);
            pcsReModel.setCreateBy(user.getUserId());
            pcsReModel.setCreateTime(new Date());
            pcsReModel.setUpdateBy(pcsReModel.getCreateBy());
            pcsReModel.setUpdateTime(pcsReModel.getCreateTime());
            pcsReModel.setVersion(1);
            pcsReModel.setOrgId(user.getOrgId());
            this.save(pcsReModel);
            modelBpmn.setModelId(pcsReModel.getId());
            modelBpmn.setBpmn(modelSave.getBpmn().getBytes(StandardCharsets.UTF_8));
            pcsReModelBpmnMapper.insert(modelBpmn);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new ServiceException(PcsErrorCode.E1015);
        }
        PcsReModelVo modelVo = BeanUtil.copyProperties(pcsReModel, PcsReModelVo.class);
        modelVo.setBpmn(modelBpmn.getBpmn());
        modelVo.setBpmnStr(modelSave.getBpmn());
        // 部署流程
        deploy(modelVo.getId());
        return BaseResult.ofSuccess(modelVo);
    }

    /**
     * 保存流程模型
     *
     * @param modelSave 保存入参
     * @return 流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> save(PcsReModelSaveV2 modelSave) {
        if (Objects.isNull(modelSave.getId())) {
            return insert(modelSave);
        }
        return update(modelSave);
    }

    /**
     * 保存并部署
     *
     * @param modelSave 保存入参
     * @return 流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> saveAndDeploy(PcsReModelSaveV2 modelSave) {
        BaseResult<PcsReModelVo> rs;
        if (Objects.isNull(modelSave.getId())) {
            rs = insert(modelSave);
        } else {
            rs = update(modelSave);
        }

        if (Objects.nonNull(rs.getData())) {
            // 需要停止当前流程的部署
            pcsDeProcService.disabledHistory(rs.getData().getId());
            // 部署流程
            BaseResult<Object> deployRs = deployAndEnable(rs.getData().getId());
            if (!deployRs.isSuccess()) {
                return BaseResult.ofFail(deployRs.getCode(), deployRs.getMsg());
            }
        }
        return rs;
    }

    /**
     * 部署并启用
     *
     * @param id 模型ID
     * @return 流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deployAndEnable(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //判断是否已存在其他部署的流程
        PcsReModel model = baseMapper.selectByPrimaryKey(id, user.getOrgId());
        if (Objects.isNull(model)) {
            return BaseResult.ofFail(PcsErrorCode.E4219);
        }

       /* long count = baseMapper.selectCountDeployProcess(model, user.getOrgId());
        if (count > 0) {
            return BaseResult.ofFail(PcsErrorCode.E4220);
        }*/
        // 部署流程
        deploy(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 解析并校验流程定义
     *
     * @param model 流程模型
     * @return BPMN流程对象
     */
    private BpmnProcess parseAndValidateProcess(PcsReModelVo model) {
        BpmnProcess process;
        try {
            process = BpmnParseUtil.parse(Base64Decoder.decodeStr(model.getBpmnStr()));
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new ServiceException(PcsErrorCode.E1011);
        }
        List<BpmnTask> validTaskList = process.getTasks().stream().filter(task -> !"sequenceFlow".equals(task.getTag()))
                .toList();
        validateAbnormalAssignee(validTaskList);
        ErrorCodeModel result = BpmnValidUtil.valid(process);
        if (Objects.nonNull(result)) {
            throw new ServiceException(result);
        }
        return process;
    }

    /**
     * 校验异常审批人配置
     *
     * @param validTaskList 非流转节点
     */
    private void validateAbnormalAssignee(List<BpmnTask> validTaskList) {
        BpmnTask adminTask = validTaskList.stream().filter(t ->
                        "FORWARD_GM".equals(t.getParam().getAssigneeAbnormal()))
                .findFirst().orElse(null);
        if (Objects.nonNull(adminTask)) {
            SecurityUserInfo userInfo = SecurityUtil.getUser();
            // 如果审批人为空后自动转交总经理，则需要提前确认总经理已配置。
            SysUser adminUser = organizationService.getOrgGeneralManager(userInfo.getOrgId(), userInfo.getTenantId());
            if (Objects.isNull(adminUser) || Objects.isNull(adminUser.getUserId())) {
                throw new ServiceException(PcsErrorCode.E4216);
            }
        }

        BpmnTask userTask = validTaskList.stream().filter(t ->
                        t.getParam().getAssigneeAbnormal().startsWith("_USER"))
                .findFirst().orElse(null);
        if (Objects.isNull(userTask)) {
            return;
        }
        String userId = userTask.getParam().getAssigneeAbnormal().replace("_USER#", "");
        SysUser user = sysUserService.getUserInfoByUserId(Long.parseLong(userId));
        if (Objects.isNull(user)) {
            throw new ServiceException(PcsErrorCode.E4217);
        }
        if (Objects.equals(user.getUserStatus(), UserStatusEnum.DISABLED.getValue())) {
            throw new ServiceException(PcsErrorCode.E4218, user.getRealName(), user.getUserId());
        }
    }

    /**
     * 预校验路由变量转换是否成功
     *
     * @param model   流程模型
     * @param process BPMN流程对象
     */
    private void validateTransitionVariables(PcsReModel model, BpmnProcess process) {
        PcsDeProcInstVo inst = new PcsDeProcInstVo();
        inst.setId(0L);
        List<PcsDeTask> taskList = BpmnConvertUtil.convertTasks(process.getTasks(), inst);
        List<PcsDeTransition> transitionList = BpmnConvertUtil.convertTransitions(process.getTasks(), taskList);
        List<PcsDeVariable> variableList = BpmnConvertUtil.convertTransitionVariables(process.getTasks(), transitionList);
        fillVariableColumn(model, variableList);
    }

    /**
     * 将变量ID转换成字段编码，校验部署时变量配置是否正确
     *
     * @param model        流程模型
     * @param variableList 路由变量集合
     */
    private void fillVariableColumn(PcsReModel model, List<PcsDeVariable> variableList) {
        Set<String> variableIdList = variableList.stream().map(PcsDeVariable::getVariable).collect(Collectors.toSet());
        if (CollUtil.isEmpty(variableIdList)) {
            return;
        }
        if (isCustomFormBill(model)) {
            fillCustomFormVariableColumn(model, variableList);
            return;
        }
        fillSystemVariableColumn(variableList, variableIdList);
    }

    /**
     * 系统单据沿用原有变量配置表解析逻辑
     *
     * @param variableList   路由变量集合
     * @param variableIdList 变量ID集合
     */
    private void fillSystemVariableColumn(List<PcsDeVariable> variableList, Set<String> variableIdList) {
        List<PcsReVariable> reVariableList = reVariableService.listByIds(variableIdList);
        Map<Long, PcsReVariable> reVariableMap = reVariableList.stream()
                .filter(Objects::nonNull)
                .filter(item -> Objects.nonNull(item.getId()))
                .collect(Collectors.toMap(PcsReVariable::getId, item -> item, (a, b) -> a));
        try {
            variableList.forEach(v -> {
                Long vId = Long.parseLong(v.getVariable());
                PcsReVariable reVariable = reVariableMap.get(vId);
                v.setVariable(reVariable != null ? reVariable.getFColumn() : "");
            });
        } catch (NumberFormatException e) {
            throw new ServiceException(PcsErrorCode.E1014);
        }
    }

    /**
     * 自定义表单按当前活动历史版本解析变量，避免字段跟随新版本串值
     *
     * @param model        流程模型
     * @param variableList 路由变量集合
     */
    private void fillCustomFormVariableColumn(PcsReModel model, List<PcsDeVariable> variableList) {
        Long historyId = resolveCustomFormHistoryId(model.getBillId(), model.getOrgId());
        if (JHLongUtil.isNullOrZero(historyId)) {
            throw new ServiceException(PcsErrorCode.E1014);
        }
        List<CustomFormFieldColumnDto> fieldList = customFormFieldMapper.selectFieldListByHistoryId(historyId, model.getOrgId());
        Map<String, String> fieldColumnMap = new HashMap<>(fieldList.size() * 2);
        fieldList.forEach(field -> {
            if (StringUtils.isBlank(field.getFieldCode())) {
                return;
            }
            fieldColumnMap.putIfAbsent(field.getFieldCode(), field.getFieldCode());
            if (JHLongUtil.isNotNullOrZero(field.getId())) {
                fieldColumnMap.putIfAbsent(String.valueOf(field.getId()), field.getFieldCode());
            }
        });
        for (PcsDeVariable variable : variableList) {
            String fieldColumn = fieldColumnMap.get(variable.getVariable());
            if (StringUtils.isBlank(fieldColumn)) {
                throw new ServiceException(PcsErrorCode.E1014);
            }
            variable.setVariable(fieldColumn);
        }
    }

    /**
     * 判断当前流程是否绑定自定义表单
     *
     * @param model 流程模型
     * @return true-自定义表单 false-系统单据
     */
    private boolean isCustomFormBill(PcsReModel model) {
        if (Objects.isNull(model) || JHLongUtil.isNullOrZero(model.getBillId()) || Objects.isNull(model.getOrgId())) {
            return false;
        }
        return JHLongUtil.isNotNullOrZero(resolveCustomFormHistoryId(model.getBillId(), model.getOrgId()));
    }

    /**
     * 取消部署
     *
     * @param id 模型ID
     * @return 流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long id) {
        List<Long> idList = ListUtil.list(false, id);
        List<Map<String, Long>> executionMapList = baseMapper.getExecutionCountForModel(idList,
                SecurityUtil.getUser().getOrgId());

        pcsDeProcService.disableEnable(Collections.singletonList(id));
        if (executionMapList.stream().noneMatch(m -> m.get("executionCount") > 0)) {
            //不存运行记录的, 删除流程实例
            pcsDeProcService.deleteForModel(idList);
        }
        baseMapper.update(
                new LambdaUpdateWrapper<PcsReModel>()
                        .set(PcsReModel::getIsEnabled, false)
                        .eq(PcsReModel::getId, id));
        return BaseResult.ofSuccess();
    }

    /**
     * 取消部署
     *
     * @param billId 取消部署单据的所有流程
     * @return 流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelAll(Long billId) {
        List<PcsReModel> modelList = listForBill(billId);
        List<Long> idList = modelList.stream().map(PcsReModel::getId).toList();
        List<Map<String, Long>> executionMapList = baseMapper.getExecutionCountForModel(
                idList,
                SecurityUtil.getUser().getOrgId());
        pcsDeProcService.disableEnable(idList);
        if (executionMapList.stream().noneMatch(m -> m.get("executionCount") > 0)) {
            //不存运行记录的, 删除流程实例
            pcsDeProcService.deleteForModel(idList);
        }
        baseMapper.update(
                new LambdaUpdateWrapper<PcsReModel>()
                        .set(PcsReModel::getIsEnabled, false)
                        .in(PcsReModel::getId, idList));
        return BaseResult.ofSuccess();
    }

    /**
     * 新增流程模型
     *
     * @param modelSave 新增入参
     * @return 新增的流程对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> insert(PcsReModelSaveV2 modelSave) {
        validTriggerLength(modelSave.getAgreeTrigger());
        validTriggerLength(modelSave.getRejectTrigger());
        validTriggerLength(modelSave.getReturnTrigger());
        validTriggerLength(modelSave.getCancelTrigger());
        PcsReModel pcsReModel = BeanUtil.copyProperties(modelSave, PcsReModel.class);
        PcsReModelBpmn modelBpmn = new PcsReModelBpmn();
        SecurityUserInfo user = SecurityUtil.getUser();
        try {
            pcsReModel.setIsEnabled(false);
            pcsReModel.setCreateBy(user.getUserId());
            pcsReModel.setCreateTime(new Date());
            pcsReModel.setUpdateBy(pcsReModel.getCreateBy());
            pcsReModel.setUpdateTime(pcsReModel.getCreateTime());
            pcsReModel.setVersion(1);
            pcsReModel.setOrgId(user.getOrgId());
            this.save(pcsReModel);
            modelBpmn.setModelId(pcsReModel.getId());
            modelBpmn.setBpmn(modelSave.getBpmn().getBytes(StandardCharsets.UTF_8));
            pcsReModelBpmnMapper.insert(modelBpmn);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new ServiceException(PcsErrorCode.E1015);
        }
        PcsReModelVo modelVo = BeanUtil.copyProperties(pcsReModel, PcsReModelVo.class);
        modelVo.setBpmn(modelBpmn.getBpmn());
        modelVo.setBpmnStr(modelSave.getBpmn());
        return BaseResult.ofSuccess(modelVo);
    }

    /**
     * 校验触发器数量
     *
     * @param trigger 触发器内容
     */
    private void validTriggerLength(String trigger) {
        if (CharSequenceUtil.isBlank(trigger)) {
            return;
        }
        String[] triggers = trigger.split(StrPool.COMMA);
        if (triggers.length > TRIGGER_MAX_NUM) {
            throw new ServiceException(PcsErrorCode.E4221);
        }
    }

    /**
     * 查询流程模型
     *
     * @param id 模型ID
     * @return 模型对象
     */
    public PcsReModelVo getModel(Long id) {
        PcsReModelVo modelVo = this.baseMapper.getWithBpmn(id);
        if (!Objects.isNull(modelVo.getBpmn())) {
            modelVo.setBpmnStr(new String(modelVo.getBpmn(), StandardCharsets.UTF_8));
        }

        // 组织ID为0，表示系统创建
        Locale locale = UserLocaleContextHolder.getLocale();
        if (Objects.equals(modelVo.getOrgId(), CommonConstants.SYSTEM_BY)) {
            modelVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, locale));
            modelVo.setUpdateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, locale));
        }
        modelVo.setBillName(messageSource.getMessage("bill." + modelVo.getBillCode(), null, modelVo.getBillName(), locale));
        return modelVo;
    }

    /**
     * 查询流程模型ID - 根据单据查询
     *
     * @param menuId 菜单ID
     * @param operation 操作场景 默认0-提交场景
     * @return 模型对象
     */
    public List<PcsReModel> getModelIdByBill(Long menuId, Integer operation) {
//        if (!pcsReConfigService.isOpenApproveForMenu(menuId)) {
//            // 未开启审核，返回0
//            return Collections.emptyList();
//        }
        List<PcsReModel> models = baseMapper.getByMenuId(menuId, SecurityUtil.getCurrentOrgId(), operation);
        if (Objects.isNull(models) || models.isEmpty()) {
//            throw new ServiceException(PcsErrorCode.E1004);
            // 拿不到的话默认认为是未开启审核，返回0    2024/12/12
            return Collections.emptyList();
        }
        return models;
    }

    /**
     * 修改数据
     *
     * @param modelUpdate 修改入参
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> update(PcsReModelUpdate modelUpdate) {
        //校验单据ID
        if (validBillId(modelUpdate.getBillId()) > 1) {
            throw new ServiceException(PcsErrorCode.E1017);
        }

        PcsReModel pcsReModel = this.getById(modelUpdate.getId());
        byte[] bpmn;
        try {
            BeanUtil.copyProperties(
                    modelUpdate,
                    pcsReModel,
                    CopyOptions.create().setIgnoreNullValue(true).setIgnoreError(true));
            if (Objects.isNull(modelUpdate.getBillId())) {
                pcsReModel.setBillId(0L);
            } else {
                pcsReModel.setBillId(modelUpdate.getBillId());
            }
            pcsReModel.setUpdateBy(SecurityUtil.getUser().getUserId());
            pcsReModel.setUpdateTime(new Date());
            pcsReModel.setVersion(pcsReModel.getVersion() + 1);
            this.updateById(pcsReModel);

            bpmn = modelUpdate.getBpmn().getBytes(StandardCharsets.UTF_8);
            pcsReModelBpmnMapper.update(
                    new LambdaUpdateWrapper<PcsReModelBpmn>()
                            .eq(PcsReModelBpmn::getModelId, pcsReModel.getId())
                            .set(PcsReModelBpmn::getBpmn, bpmn));


        } catch (Exception e) {
            throw new ServiceException(PcsErrorCode.E1015);
        }
        PcsReModelVo modelVo = BeanUtil.copyProperties(pcsReModel, PcsReModelVo.class);
        modelVo.setBpmn(bpmn);
        modelVo.setBpmnStr(modelUpdate.getBpmn());
        // 部署流程
        deploy(modelVo.getId());
        return BaseResult.ofSuccess(modelVo);
    }

    /**
     * 修改数据
     *
     * @param modelSave 修改入参
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PcsReModelVo> update(PcsReModelSaveV2 modelSave) {
        validTriggerLength(modelSave.getAgreeTrigger());
        validTriggerLength(modelSave.getRejectTrigger());
        validTriggerLength(modelSave.getReturnTrigger());
        validTriggerLength(modelSave.getCancelTrigger());
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsReModel pcsReModel = baseMapper.selectByPrimaryKey(modelSave.getId(),
                user.getOrgId());
        // 模型不存在（跨租户id或已被删除）时返回可读错误，而非空指针500
        if (Objects.isNull(pcsReModel)) {
            return BaseResult.ofFail(PcsErrorCode.E4219);
        }
        if (Objects.equals(pcsReModel.getOrgId(), CommonConstants.SYSTEM_BY)) {
            throw new ServiceException(PcsErrorCode.E4100);
        }
        byte[] bpmn;
        try {
            BeanUtil.copyProperties(
                    modelSave,
                    pcsReModel,
                    CopyOptions.create().setIgnoreNullValue(true).setIgnoreError(true));
            pcsReModel.setIsEnabled(false);
            pcsReModel.setUpdateBy(user.getUserId());
            pcsReModel.setUpdateTime(new Date());
            pcsReModel.setVersion(pcsReModel.getVersion() + 1);
            this.updateById(pcsReModel);

            bpmn = modelSave.getBpmn().getBytes(StandardCharsets.UTF_8);
            pcsReModelBpmnMapper.update(
                    new LambdaUpdateWrapper<PcsReModelBpmn>()
                            .eq(PcsReModelBpmn::getModelId, pcsReModel.getId())
                            .set(PcsReModelBpmn::getBpmn, bpmn));
        } catch (Exception e) {
            throw new ServiceException(PcsErrorCode.E1015);
        }
        PcsReModelVo modelVo = BeanUtil.copyProperties(pcsReModel, PcsReModelVo.class);
        modelVo.setBpmn(bpmn);
        modelVo.setBpmnStr(modelSave.getBpmn());
        return BaseResult.ofSuccess(modelVo);
    }

    /**
     * 校验单据ID是否已存在
     *
     * @param billIdReq 单据ID
     */
    private int validBillId(Long billIdReq) {
        if (Objects.nonNull(billIdReq)
                && billIdReq > 0) {
            return this.baseMapper.selectCount(
                    new LambdaQueryWrapper<PcsReModel>()
                            .eq(PcsReModel::getBillId, billIdReq)).intValue();
        }
        return 0;
    }

    /**
     * 启用/禁用
     *
     * @param reqVoV2 启用停用公用VO对象
     * @return 操作结果
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVoV2 reqVoV2) {
        return QuickSqlUtil.enableOrDisable(reqVoV2, baseMapper, null, null);
    }


    /**
     * 删除
     *
     * @param idList 模型ID集合
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteList(List<Long> idList) {
        List<PcsReModel> pcsReModels = baseMapper.selectByPrimaryKeys(idList);
        if (pcsReModels.stream()
                .anyMatch(model -> Objects.equals(model.getOrgId(), CommonConstants.SYSTEM_BY))) {
            throw new ServiceException(PcsErrorCode.E4101);
        }
        //不存运行记录的
        List<Map<String, Long>> executionMapList = baseMapper.getExecutionCountForModel(idList,
                SecurityUtil.getUser().getOrgId());
        if (executionMapList.stream().anyMatch(m -> m.get("executionCount") > 0)) {
            return BaseResult.ofFail(PcsErrorCode.E1016);
        }
        //删除流程实例
        if (pcsDeProcService.deleteForModel(idList)) {
            this.baseMapper.deleteByIds(idList);
            pcsReModelBpmnMapper.deleteByIds(idList);
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(CommonErrorCode.DELETION_FAILED);
    }

    /**
     * 获取组织信息
     *
     * @param billId 单据ID
     */
    public BaseResult<List<SysOrganization>> getOrganizationListByBillId(Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long resolvedBillId = resolveCustomFormHistoryId(billId, user.getOrgId());
        List<Long> orgIdList = baseMapper.getOrganizationIdListByBillId(
                JHLongUtil.isNullOrZero(resolvedBillId) ? billId : resolvedBillId,
                user.getOrgId());
        List<SysOrganization> result = Lists.newArrayList();
        if (CollUtil.isEmpty(orgIdList)) {
            return BaseResult.ofSuccess(result);
        }
        if (orgIdList.contains(user.getOrgId())) {
            SysOrganization organization = new SysOrganization();
            organization.setOrgId(user.getOrgId());
            String orgName = user.getOrgList().stream()
                    .filter(o -> o.getOrgId().equals(user.getOrgId()))
                    .findFirst().map(CurrUserOrgRespVo::getOrgName).orElse(StringUtils.EMPTY);
            organization.setOrgName(orgName);
            result.add(organization);
        }
        if (orgIdList.contains(CommonConstants.SYSTEM_BY)) {
            SysOrganization organization = new SysOrganization();
            organization.setOrgId(CommonConstants.SYSTEM_BY);
            organization.setOrgName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, UserLocaleContextHolder.getLocale()));
            result.add(organization);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 自定义表单流程模型改为绑定 historyId，同时兼容前端仍传 formId 的查询场景。
     *
     * @param billId 单据ID
     * @param orgId  组织ID
     * @return 历史版本ID；不是自定义表单时返回 null
     */
    private Long resolveCustomFormHistoryId(Long billId, Long orgId) {
        if (JHLongUtil.isNullOrZero(billId) || JHLongUtil.isNullOrZero(orgId)) {
            return null;
        }
        Long historyCount = customFormFieldMapper.countCustomFormByHistoryId(billId, orgId);
        if (Objects.nonNull(historyCount) && historyCount > 0) {
            return billId;
        }
        Long formCount = customFormFieldMapper.countCustomFormByFormId(billId, orgId);
        if (Objects.nonNull(formCount) && formCount > 0) {
            return customFormFieldMapper.selectActiveHistoryId(billId, orgId);
        }
        return null;
    }

    /**
     * 复制
     *
     * @param id 模型ID
     * @return 复制结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> copy(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsReModel pcsReModel = baseMapper.selectByPrimaryKey(id, user.getOrgId());

        if (Objects.isNull(pcsReModel)) {
            throw new ServiceException(PcsErrorCode.E1018);
        }


        PcsReModel pcsReModelCopy = new PcsReModel();
        BeanUtil.copyProperties(pcsReModel, pcsReModelCopy, CopyOptions.create().setIgnoreNullValue(true));
        pcsReModelCopy.setOrgId(user.getOrgId());
        pcsReModelCopy.setCreateBy(user.getUserId());
        pcsReModelCopy.setCreateTime(new Date());
        pcsReModelCopy.setUpdateBy(pcsReModelCopy.getCreateBy());
        pcsReModelCopy.setUpdateTime(pcsReModelCopy.getCreateTime());
        pcsReModelCopy.setTenantId(user.getTenantId());
        pcsReModelCopy.setVersion(NumberConstants.ONE);
        pcsReModelCopy.setId(IdWorker.getId(pcsReModelCopy));
        save(pcsReModelCopy);

        PcsReModelBpmn bpmn = pcsReModelBpmnMapper.selectByModelId(id);
        if (Objects.nonNull(bpmn)) {
            PcsReModelBpmn insertBpmn = new PcsReModelBpmn();
            BeanUtil.copyProperties(bpmn, insertBpmn, CopyOptions.create().setIgnoreNullValue(true));
            insertBpmn.setModelId(pcsReModelCopy.getId());
            insertBpmn.setTenantId(pcsReModelCopy.getTenantId());
            insertBpmn.setId(IdWorker.getId(insertBpmn));
            pcsReModelBpmnMapper.insert(insertBpmn);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 设置组织信息
     *
     * @param pageVo 分页查询入参
     * @param user
     */
    private void setOrgInfo(PcsReModelPageV2Vo pageVo, SimpleUserInfo user) {
        if (CollUtil.isEmpty(pageVo.getOrgIdList())) {
            pageVo.setCustom(Boolean.TRUE);
            pageVo.setSystem(Boolean.TRUE);
            return;
        }
        if (pageVo.getOrgIdList().contains(user.getOrgId())) {
            pageVo.setCustom(Boolean.TRUE);
        }
        if (pageVo.getOrgIdList().contains(CommonConstants.SYSTEM_BY)) {
            pageVo.setSystem(Boolean.TRUE);
        }
    }
}

