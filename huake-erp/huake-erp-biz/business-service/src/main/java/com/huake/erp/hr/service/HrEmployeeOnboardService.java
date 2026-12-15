package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.hr.dao.HrEmployeeOnboardMapper;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.enums.HrEmployeeIdCardTypeEnum;
import com.huake.erp.hr.enums.HrEmployeeOnboardStatusEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.event.HrTalkApplySubmittedEvent;
import com.huake.erp.hr.service.recruit.RecruitOfferLetterService;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardCancelVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardListSubmitVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPrintRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRelationApprovePrintVo;
import com.huake.erp.hr.vo.resp.RecruitOfferLetterForOnboardVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-05-18
 */
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.EMPLOYEE_ONBOARD, dataCode = "onboards")
@Slf4j
public class HrEmployeeOnboardService extends ServiceImpl<HrEmployeeOnboardMapper, HrEmployeeOnboardBase>
        implements IBizPrintService {

    private static final int APPROVE_GROUP_SIZE = 3;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private HrEmployeeFileService hrEmployeeFileService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private RecruitOfferLetterService recruitOfferLetterService;

    @Resource
    private SysUserDeptService sysUserDeptService;

    @Resource
    private PcsHiExecutionService hiExecutionService;

    @Resource
    private SysUserService sysUserService;


    public BaseResult<Page<HrEmployeeOnboardPageRespVo>> pageList(HrEmployeeOnboardPageReqVo reqVo) {
        Page<HrEmployeeOnboardPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ObjectUtil.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }

        // 排序字段转换
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }

        Page<HrEmployeeOnboardPageRespVo> employeeOnboardPage = baseMapper.getEmployeeOnboardPage(page, reqVo);
        if (CollUtil.isEmpty(employeeOnboardPage.getRecords())) {
            return BaseResult.ofSuccess(employeeOnboardPage);
        }

        return BaseResult.ofSuccess(employeeOnboardPage);
    }

    public BaseResult<HrEmployeeOnboardBase> upsertOnboard(HrEmployeeOnboardUpsertVo upsertVo) {
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        // 最终要返回的对象
        HrEmployeeOnboardBase resultObj;

        // 修改
        if (ObjectUtil.isNotNull(upsertVo.getId())) {
            Long onboardId = upsertVo.getId();
            HrEmployeeOnboardBase onboardBase = baseMapper.selectById(onboardId);
            if (ObjectUtil.isNull(onboardBase)) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
            }
            // 员工校验
            if (Boolean.FALSE.equals(hrEmployeeFileService.onboardCheck(upsertVo.getPhone(), upsertVo.getPersonalEmail(), upsertVo.getIdType(), upsertVo.getIdNo()))) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_FILE_ALREADY_EXISTS);
            }
            // 修改校验（字段变更才校验）
            ErrorCodeModel checkResult = checkUpdateRepeat(upsertVo, onboardBase, originalUser.getOrgId());
            if (checkResult != null) {
                return BaseResult.ofFail(checkResult);
            }

            // 修改后返回更新完的对象
            resultObj = onboardBase;

            // 审核驳回或审批拒绝状态时，保存自动流转为未提交
            if (PcsFlowStateEnum.REJECTED.getCode().equals(onboardBase.getFlowStatus())) {
                resultObj.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
            }

        } else {
            // 新增校验
            Boolean checkResult = checkInsertRepeat(upsertVo.getPhone(), upsertVo.getPersonalEmail(), upsertVo.getIdType(), upsertVo.getIdNo(), originalUser.getOrgId());
            if (Boolean.FALSE.equals(checkResult)) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_ALREADY_EXISTS);
            }
            if (Boolean.FALSE.equals(hrEmployeeFileService.onboardCheck(upsertVo.getPhone(), upsertVo.getPersonalEmail(), upsertVo.getIdType(), upsertVo.getIdNo()))) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_FILE_ALREADY_EXISTS);
            }

            HrEmployeeOnboardBase insertEntity = new HrEmployeeOnboardBase();
            long onboardId = IdWorker.getId();
            insertEntity.setId(onboardId);

            // 编码生成
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_ONBOARD, BizSourceBillTypeEnum.EMPLOYEE_ONBOARD,
                    insertEntity.getId(), insertEntity.getOnboardCode(), originalUser.getOrgId(), originalUser.getTenantId());
            insertEntity.setOnboardCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

            // 新增专属赋值
            fillInsertOnlyFields(insertEntity, originalUser);
            // 修改后返回更新完的对象
            resultObj = insertEntity;
        }

        fillCommonFields(resultObj, upsertVo);
        saveOrUpdate(resultObj);

        // 附件
        handleFile(upsertVo, resultObj.getId());
        return BaseResult.ofSuccess(resultObj);
    }


    /**
     * 【公共字段】新增 + 修改 完全一样的部分（抽离，无重复）
     */
    private void fillCommonFields(HrEmployeeOnboardBase base, HrEmployeeOnboardUpsertVo vo) {
        base.setBillDate(vo.getBillDate());
        base.setEmployeeName(vo.getEmployeeName());
        base.setPhone(vo.getPhone());
        base.setPersonalEmail(vo.getPersonalEmail());
        base.setIdType(vo.getIdType());
        base.setIdNo(vo.getIdNo());
        base.setDeptId(vo.getDeptId());
        base.setDeptName(vo.getDeptName());
        base.setPostId(vo.getPostId());
        base.setPostName(vo.getPostName());
        base.setOnboardTime(vo.getOnboardTime());
        base.setInstanceId(vo.getInstanceId());
        base.setRemark(vo.getRemark());
    }

    /**
     * 【新增专属字段】只有新增需要设置，修改不动
     */
    private void fillInsertOnlyFields(HrEmployeeOnboardBase base, SecurityUserInfo user) {
        base.setBillDate(new Date());
        base.setOnboardStatus(HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal());
        base.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setCreateName(user.getRealName());
        base.setOrgId(user.getOrgId());
        base.setCreateBy(user.getUserId());
        base.setCreateTime(new Date());
    }

    /**
     * 修改时的重复校验（原逻辑 100% 一致）
     */
    private ErrorCodeModel checkUpdateRepeat(HrEmployeeOnboardUpsertVo upsertVo, HrEmployeeOnboardBase onboardBase, Long orgId) {
        Integer pendingStatus = HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal();
        Integer rejectedCode = PcsFlowStateEnum.RETURNED.getCode();
        Long id = onboardBase.getId();

        // 手机号
        if (CharSequenceUtil.isNotBlank(upsertVo.getPhone()) && !CharSequenceUtil.equals(upsertVo.getPhone(), onboardBase.getPhone())) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getPhone, upsertVo.getPhone())
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, rejectedCode)
                    .ne(HrEmployeeOnboardBase::getId, id)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId));
            if (count > 0) {
                return HrErrorCode.HR_EMPLOYEE_ONBOARD_ALREADY_EXISTS;
            }
        }

        // 邮箱
        if (CharSequenceUtil.isNotBlank(upsertVo.getPersonalEmail()) && !CharSequenceUtil.equals(upsertVo.getPersonalEmail(), onboardBase.getPersonalEmail())) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getPersonalEmail, upsertVo.getPersonalEmail())
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, rejectedCode)
                    .ne(HrEmployeeOnboardBase::getId, id)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId));
            if (count > 0) {
                return HrErrorCode.HR_EMPLOYEE_ONBOARD_ALREADY_EXISTS;
            }
        }

        // 证件
        if (ObjectUtil.isNotNull(upsertVo.getIdType()) && ObjectUtil.isNotNull(upsertVo.getIdNo())
                && (!ObjectUtil.equals(upsertVo.getIdType(), onboardBase.getIdType()) || !ObjectUtil.equals(upsertVo.getIdNo(), onboardBase.getIdNo()))) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getIdType, upsertVo.getIdType())
                    .eq(HrEmployeeOnboardBase::getIdNo, upsertVo.getIdNo())
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, rejectedCode)
                    .ne(HrEmployeeOnboardBase::getId, id)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId));
            if (count > 0) {
                return HrErrorCode.HR_EMPLOYEE_ONBOARD_ALREADY_EXISTS;
            }
        }

        return null;
    }

    /**
     * 新增时的重复校验（原逻辑 100% 一致）
     */
    private Boolean checkInsertRepeat(String phone, String personalEmail, Integer idType, String idNo, Long orgId) {
        Integer pendingStatus = HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal();

        if (CharSequenceUtil.isNotBlank(phone)) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getPhone, phone)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId)
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
            if (count > 0) {
                return Boolean.FALSE;
            }
        }

        if (CharSequenceUtil.isNotBlank(personalEmail)) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getPersonalEmail, personalEmail)
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
            if (count > 0) {
                return Boolean.FALSE;
            }
        }

        if (ObjectUtil.isNotNull(idType) && CharSequenceUtil.isNotBlank(idNo)) {
            Long count = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeOnboardBase.class)
                    .eq(HrEmployeeOnboardBase::getIdType, idType)
                    .eq(HrEmployeeOnboardBase::getIdNo, idNo)
                    .eq(HrEmployeeOnboardBase::getOnboardStatus, pendingStatus)
                    .eq(HrEmployeeOnboardBase::getOrgId, orgId)
                    .ne(HrEmployeeOnboardBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
            if (count > 0) {
                return Boolean.FALSE;
            }
        }

        return Boolean.TRUE;
    }

    /**
     * 附件处理
     */
    private void handleFile(HrEmployeeOnboardUpsertVo upsertVo, Long objId) {
        if (CollUtil.isNotEmpty(upsertVo.getFileReqs())) {
            for (BizFileReq fileReq : upsertVo.getFileReqs()) {
                fileReq.setObjId(objId);
                fileReq.setObjType(FileObjTypeEnum.EMPLOYEE_ONBOARD_APPLY.getObjType());
            }
        }
        sysFileService.updateFileRelated(upsertVo.getFileReqs());
    }

    public BaseResult<HrEmployeeOnboardDetailRespVo> getOnboardDetail(Long id) {
        HrEmployeeOnboardBase onboardBase = baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(onboardBase) || !Objects.equals(onboardBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
        }
        HrEmployeeOnboardDetailRespVo detailRespVo = new HrEmployeeOnboardDetailRespVo();
        BeanUtil.copyProperties(onboardBase, detailRespVo);

        // 附件信息
        detailRespVo.setFileReqs(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_ONBOARD_APPLY.getObjType()));
        return BaseResult.ofSuccess(detailRespVo);
    }

    public BaseResult<Boolean> listSubmitOnboard(HrEmployeeOnboardListSubmitVo submitVo) {
        BaseResult<HrEmployeeOnboardDetailRespVo> onboardDetail = getOnboardDetail(submitVo.getId());
        if (!onboardDetail.isSuccess()) {
            return BaseResult.ofFail(onboardDetail.errorCode());
        }
        HrEmployeeOnboardDetailRespVo data = onboardDetail.getData();
        HrEmployeeOnboardUpsertVo upsertVo = new HrEmployeeOnboardUpsertVo();
        BeanUtil.copyProperties(data, upsertVo);
        upsertVo.setId(submitVo.getId());
        upsertVo.setInstanceId(submitVo.getInstanceId());
        return this.submitOnboard(upsertVo);
    }


    /**
     * 提交入职申请并记录成功提交时间；入职面谈由审批通过后触发。
     *
     * @param submitVo 入职申请提交信息
     * @return 提交结果
     */
    public BaseResult<Boolean> submitOnboard(HrEmployeeOnboardUpsertVo submitVo) {
        BaseResult<HrEmployeeOnboardBase> upsertResult = upsertOnboard(submitVo);
        if (!upsertResult.isSuccess()) {
            return BaseResult.ofFail(upsertResult.errorCode());
        }

        HrEmployeeOnboardBase entity = upsertResult.getData();

        // 审批流
        BizCommonCheckUtils.validateExistingRecordForApproval(entity.getFlowStatus());
        // 启动流程
        Integer flowState = processOperation.createProcess(buildSubmitParam(entity))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::returned)
                .setStateColumn(FmsInvoicingApplication::getFlowState)
                .start();

        // 更新本次成功提交时间；入职面谈另以审批通过后的触发时间计算。
        update(new LambdaUpdateWrapper<>(HrEmployeeOnboardBase.class)
                .set(HrEmployeeOnboardBase::getFlowStatus, flowState)
                .set(HrEmployeeOnboardBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(HrEmployeeOnboardBase::getUpdateTime, new Date())
                .setSql("submit_time = NOW()")
                .eq(HrEmployeeOnboardBase::getId, entity.getId()));

        return BaseResult.ofSuccess();
    }

    private PcsSubmitParam buildSubmitParam(HrEmployeeOnboardBase data) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(data.getInstanceId());
        param.setFormId(data.getId());
        param.setFormCode(data.getOnboardCode());
        param.setPreparedBy(data.getCreateBy());
        param.setPreparedName(data.getCreateName());
        param.setBillDate(data.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.EMPLOYEE_ONBOARD.getValue());
        param.setBizFormData(data);
        return param;
    }

    /**
     * 本次入职审批通过后处理档案，并在事务提交后触发面谈；重复回调不重复处理。
     * 工作流反射调用 Spring 代理，需保持 public，才能委托到已注入依赖的目标对象。
     *
     * @param formId 入职申请ID
     * @return 审批回调结果
     * @throws ServiceException 入职申请不存在或完成状态写入失败
     */
    public PcsBizEventResult approved(Long formId) {
        // 1. 按本次申请原子领取审批处理，历史已完成申请不补触发面谈。
        HrEmployeeOnboardBase onboardBase = getById(formId);
        if (onboardBase == null) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
        }
        if (!HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getOnboardStatus())) {
            log.info("入职审批回调跳过，申请已处理或取消，applyId={}", formId);
            return PcsBizEventResult.success();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        boolean claimed = update(new LambdaUpdateWrapper<>(HrEmployeeOnboardBase.class)
                .set(HrEmployeeOnboardBase::getOnboardStatus, HrEmployeeOnboardStatusEnum.EMPLOYED.getVal())
                .set(HrEmployeeOnboardBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrEmployeeOnboardBase::getUpdateBy, simpleUser.getUserId())
                .set(HrEmployeeOnboardBase::getUpdateTime, new Date())
                .eq(HrEmployeeOnboardBase::getId, formId)
                .eq(HrEmployeeOnboardBase::getOnboardStatus, onboardBase.getOnboardStatus())
                .eq(HrEmployeeOnboardBase::getFlowStatus, onboardBase.getFlowStatus())
                .isNull(HrEmployeeOnboardBase::getTalkTriggerTime));
        if (!claimed) {
            log.info("入职审批回调未领取处理机会，applyId={}", formId);
            return PcsBizEventResult.success();
        }
        // 2. 沿用原档案处理；新建与复职均由本次入职审批触发，不监听档案创建或编辑。
        HrEmployeeFileService employeeFileService =
                SpringUtil.getBean(HrEmployeeFileService.class);
        Boolean b = employeeFileService.onboardCheck(onboardBase.getPhone(), onboardBase.getPersonalEmail(),
                onboardBase.getIdType(), onboardBase.getIdNo());
        Long employeeId = null;
        if (Boolean.FALSE.equals(b)) {
            messageSend(onboardBase);
        } else {
            employeeId = employeeFileService.generateEmployeeFromOnboard(onboardBase);
        }
        // 3. 固化本次触发时间及新建档案ID，复职不按旧档案创建时间或历史匹配结果生成。
        boolean completed = update(new LambdaUpdateWrapper<>(HrEmployeeOnboardBase.class)
                .set(JHLongUtil.isNotNullOrZero(employeeId), HrEmployeeOnboardBase::getEmployeeId, employeeId)
                .setSql("talk_trigger_time = NOW()")
                .eq(HrEmployeeOnboardBase::getId, formId)
                .isNull(HrEmployeeOnboardBase::getTalkTriggerTime));
        if (!completed) {
            throw new ServiceException(HrErrorCode.DATA_CHANGED);
        }
        applicationEventPublisher.publishEvent(new HrTalkApplySubmittedEvent(
                HrTalkTriggerApplyEnum.ONBOARD_APPLY.getVal(), formId, onboardBase.getTenantId()));
        log.info("入职审批档案处理完成，已提交面谈触发事件，applyId={}, employeeId={}", formId, employeeId);
        return PcsBizEventResult.success();
    }

    private void messageSend(HrEmployeeOnboardBase onboardBase) {
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messageBodyParam.setContentParams(new Object[]{onboardBase.getOnboardCode()});
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(onboardBase.getCreateBy()));
        pushParam.setBodyParam(messageBodyParam);
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(
                new MessageJumpParamVo(onboardBase.getId(), BizSourceBillTypeEnum.EMPLOYEE_ONBOARD.getValue(), onboardBase.getOnboardCode(), onboardBase.getCreateBy()));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.syncPushMessage(MessageKeyEnum.EMPLOYEE_FILE_GENERATE_ERROR_MSG, pushParam);
    }

    public PcsBizEventResult rejected(Long formId) {
        HrEmployeeOnboardBase onboardBase = getById(formId);
        onboardBase.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        onboardBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        onboardBase.setUpdateTime(new Date());
        updateById(onboardBase);

        return PcsBizEventResult.success();
    }

    public PcsBizEventResult returned(Long formId) {
        HrEmployeeOnboardBase onboardBase = getById(formId);
        onboardBase.setFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        onboardBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        onboardBase.setUpdateTime(new Date());
        updateById(onboardBase);

        return PcsBizEventResult.success();
    }

    public BaseResult<Boolean> cancelOnboard(HrEmployeeOnboardCancelVo cancelVo) {
        HrEmployeeOnboardBase onboardBase = baseMapper.selectById(cancelVo.getId());
        if (ObjectUtil.isNull(onboardBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
        }
        // 校验：只能是待入职和未提交的单据可以取消
        if (!HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getOnboardStatus())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_ALLOW_CANCEL);
        }
        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(onboardBase.getFlowStatus())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_ALLOW_CANCEL);
        }

        onboardBase.setOnboardStatus(HrEmployeeOnboardStatusEnum.BACHELOR.getVal());
        onboardBase.setCancelReasonType(cancelVo.getCancelReasonType());
        onboardBase.setCancelDetail(cancelVo.getCancelDetail());
        updateById(onboardBase);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> withdrawOnboard(Long id) {

        HrEmployeeOnboardBase onboardBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(onboardBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
        }

        // 操作人必须是申请人或上级
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(user.getUserId(), onboardBase.getCreateBy())) {
            List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(onboardBase.getCreateBy(), user.getOrgId());
            if (CollUtil.isEmpty(superiorIds) || !superiorIds.contains(user.getUserId())) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_FORBID_WITHDRAW);
            }
        }

        // 入职状态为待入职，且审核状态为未提交，则提示：“当前申请无需撤回”
        if (HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getOnboardStatus())
                && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(onboardBase.getFlowStatus())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_NEED_WITHDRAW);
        }

        // 入职状态为待入职，且审核状态为：待审核，可撤回，否则提示：当前申请不可撤回
        if (!(HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getOnboardStatus())
                && PcsFlowStateEnum.PENDING.getCode().equals(onboardBase.getFlowStatus()))) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_ALLOW_WITHDRAW);
        }

        // 撤回审批流
        processOperation.cancel(id);

        // 修改单据审批状态
        onboardBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(onboardBase);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> deleteOnboard(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }

        List<HrEmployeeOnboardBase> onboardBases = baseMapper.selectByIds(ids);
        if (CollUtil.isEmpty(onboardBases)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_EXISTS);
        }
        // 校验：只能是待入职和未提交的单据可以删除
        Long count = onboardBases.stream().filter(onboardBase ->
                !(HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getOnboardStatus())
                        && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(onboardBase.getFlowStatus()))
        ).count();
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ONBOARD_NOT_ALLOW_DELETE);
        }

        // 删除关联附件
        sysFileService.deleteFileByObjIds(ids);
        // 删除申请单
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<List<RecruitOfferLetterForOnboardVo>> listOfferEmployees(String keyword) {
        // 获取录取通知中offer状态为已发送的offer信息
        return BaseResult.ofSuccess(recruitOfferLetterService.getSendOfferListForOnboard(keyword));
    }

    public BaseResult<Page<DownListVo>> getCreatorFunnel(HrEmployeeOnboardPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getCreatorFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> getDeptFunnel(HrEmployeeOnboardPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getDeptFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> getPostFunnel(HrEmployeeOnboardPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> postFunnel = baseMapper.getPostFunnel(page, reqVo);
        return BaseResult.ofSuccess(postFunnel);
    }

    public void autoGenerateOnboard(RecruitOfferLetter offerLetter) {
        // 校验
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Boolean checkResult = this.checkInsertRepeat(offerLetter.getPhone(), offerLetter.getEmail(), 1, offerLetter.getIdNumber(), offerLetter.getOrgId());
        Boolean employeeFileCheckResult = hrEmployeeFileService.onboardCheck(offerLetter.getPhone(), offerLetter.getEmail(), 1, offerLetter.getIdNumber());
        if (Boolean.FALSE.equals(checkResult) || Boolean.FALSE.equals(employeeFileCheckResult)) {
            log.info("自动入职失败：手机号或邮箱已存在");
            // 发消息
            MessageBodyParam messageBodyParam = new MessageBodyParam();
            messageBodyParam.setContentParams(new Object[]{offerLetter.getCode()});
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(offerLetter.getCreateBy()));
            pushParam.setBodyParam(messageBodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            messageJumpParamVos.add(
                    new MessageJumpParamVo(offerLetter.getId(), BizSourceBillTypeEnum.OFFER_LETTER.getValue(), offerLetter.getCode(), offerLetter.getCreateBy()));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.syncPushMessage(MessageKeyEnum.EMPLOYEE_ONBOARD_GENERATE_ERROR_MSG, pushParam);

        } else {
            // 新增
            HrEmployeeOnboardBase onboardBase = new HrEmployeeOnboardBase();
            long onboardId = IdWorker.getId();
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_ONBOARD, BizSourceBillTypeEnum.EMPLOYEE_FILE,
                    onboardId, null, user.getOrgId(), user.getTenantId());
            onboardBase.setOnboardCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
            onboardBase.setBillDate(new Date());
            onboardBase.setOnboardStatus(HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal());
            onboardBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
            onboardBase.setEmployeeName(offerLetter.getName());
            onboardBase.setPhone(offerLetter.getPhone());
            onboardBase.setPersonalEmail(offerLetter.getEmail());
            onboardBase.setIdType(1);
            onboardBase.setIdNo(offerLetter.getIdNumber());
            onboardBase.setDeptId(offerLetter.getDeptId());
            onboardBase.setDeptName(offerLetter.getDeptName());
            onboardBase.setPostId(offerLetter.getPostId());
            onboardBase.setPostName(offerLetter.getPostName());

            onboardBase.setCreateBy(user.getUserId());
            onboardBase.setCreateName(user.getRealName());
            onboardBase.setCreateTime(new Date());
            onboardBase.setOrgId(user.getOrgId());
            save(onboardBase);
            log.info("自动入职成功：入职单：{}", onboardBase.getOnboardCode());
        }
    }

    @Override
    public PrintModel getPrintData(Long orderId) {

        // 1. 查询基础入职信息
        HrEmployeeOnboardBase onboardBase = baseMapper.selectById(orderId);
        if (Objects.isNull(onboardBase)) {
            return new HrEmployeeOnboardPrintRespVo();
        }

        // 2. 属性拷贝到打印VO
        HrEmployeeOnboardPrintRespVo printRespVo = new HrEmployeeOnboardPrintRespVo();
        HrEmployeeOnboardPrintRespVo.OnboardBase base = new HrEmployeeOnboardPrintRespVo.OnboardBase();
        BeanUtil.copyProperties(onboardBase, base);
        base.setEmployeeDeptName(onboardBase.getDeptName());
        if (ObjectUtil.isNotNull(base.getCancelReasonType())) {
            if (base.getCancelReasonType() == 0) {
                base.setCancelReasonTypeStr("企业取消");
            } else {
                base.setCancelReasonTypeStr("个人取消");
            }
        }

        // 审批状态
        PcsFlowStateEnum flowStateEnum = PcsFlowStateEnum.getByCode(onboardBase.getFlowStatus());
        base.setFlowStatusStr(flowStateEnum == null ? "" : flowStateEnum.getDesc());

        // 证件类型
        HrEmployeeIdCardTypeEnum cardTypeEnum = HrEmployeeIdCardTypeEnum.getByCode(onboardBase.getIdType());
        base.setIdTypeStr(cardTypeEnum == null ? "" : cardTypeEnum.getDesc());

        // 3. 设置创建人部门名称
        this.setCreateDeptName(base, onboardBase.getCreateBy());
        printRespVo.setBase(base);

        // 4. 组装审批信息
        // 设置审批信息
        List<HrEmployeeRelationApprovePrintVo> approveList = ApprovePrintUtil.buildApproveList(
                hiExecutionService,
                orderId,
                HrEmployeeRelationApprovePrintVo.class
        );
        printRespVo.setApproveList(approveList);

        return printRespVo;
    }

    /**
     * 获取签名数据
     *
     * @param orderIds 订单id集合
     * @return 签名信息
     */
    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(orderIds)) {
            return result;
        }
        List<HrEmployeeOnboardBase> billBaseList = listByIds(orderIds);
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }
        Map<Long, Integer> flowStateMap = Maps.newHashMap();
        for (HrEmployeeOnboardBase billBase : billBaseList) {
            flowStateMap.put(billBase.getId(), billBase.getFlowStatus());
        }
        Set<Long> userIds = new HashSet<>();
        Map<String, Long> signatureUserMap = Maps.newHashMap();
        for (Long orderId : orderIds) {
            List<PcsAppRecordDetailResp> approveRecords = ApprovePrintUtil.getLastApproveRecords(hiExecutionService, orderId);
            for (int i = NumberConstants.ZERO; i < approveRecords.size(); i++) {
                Long userId = approveRecords.get(i).getAppUserId();
                if (Objects.isNull(userId)) {
                    continue;
                }
                userIds.add(userId);
                signatureUserMap.put(getSignature(i + NumberConstants.ONE), userId);
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        Map<Long, String> userSignatureMap = sysUserService.batchGetElectronicSignatureByUserIds(Lists.newArrayList(userIds));
        signatureUserMap.forEach((signatureKey, userId) -> {
            String signaturePath = userSignatureMap.get(userId);
            if (StringUtils.isNotBlank(signaturePath)) {
                result.put(signatureKey, signaturePath);
            }
        });
        return result;
    }

    private String getSignature(Integer signatureIndex) {
        return PrintSignatureConstants.CUSTOM_SIGNATURE
                .concat(String.valueOf(signatureIndex))
                .concat(StrPool.UNDERLINE);
    }

    /**
     * 设置创建人部门名称
     */
    private void setCreateDeptName(HrEmployeeOnboardPrintRespVo.OnboardBase base, Long createBy) {
        Set<SysDept> deptSet = sysUserDeptService.getDeptByUserIds(Collections.singleton(createBy));
        if (CollUtil.isEmpty(deptSet)) {
            return;
        }

        String createDeptNameStr = deptSet.stream()
                .map(SysDept::getDeptName)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(StrPool.COMMA));
        base.setCreateDeptName(createDeptNameStr);
    }

}
