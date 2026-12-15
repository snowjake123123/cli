package com.huake.erp.hr.service.interview;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.RecruitInterviewMgtMapper;
import com.huake.erp.hr.entity.interview.RecruitInterviewLabelRelation;
import com.huake.erp.hr.entity.interview.RecruitInterviewManagement;
import com.huake.erp.hr.entity.interview.RecruitLabelManage;
import com.huake.erp.hr.enums.interview.RecruitInterviewSortFieldEnum;
import com.huake.erp.hr.enums.interview.RecruitInterviewStatusEnum;
import com.huake.erp.hr.service.recruit.RecruitResumeManageService;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtAddVo;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtEditVo;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewMgtPageVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewMgtRespVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewRecordRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitResumeManageRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationInterviewPageVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserCommonService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Slf4j
@Service
public class RecruitInterviewMgtService extends ServiceImpl<RecruitInterviewMgtMapper, RecruitInterviewManagement> {

    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private RecruitResumeManageService resumeManageService;
    @Resource
    private RecruitLabelManageService interviewLabelService;
    @Resource
    private RecruitInterviewLabelRelationService interviewLabelRelationService;
    @Resource
    private SysUserCommonService sysUserCommonService;

    public BaseResult<Page<RecruitInterviewMgtPageVo>> findList(RecruitInterviewMgtReqVo reqVo) {
        setParams(reqVo);
        Page<RecruitInterviewMgtPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RecruitInterviewMgtPageVo> iPage = baseMapper.findList(page, reqVo);
        if (CollUtil.isNotEmpty(iPage.getRecords())) {
            List<RecruitInterviewMgtPageVo> records = iPage.getRecords();
            sysUserCommonService.setUserName(records, RecruitInterviewMgtPageVo::getCreateBy, RecruitInterviewMgtPageVo::setCreateName);
            sysUserCommonService.setUserName(records, RecruitInterviewMgtPageVo::getUpdateBy, RecruitInterviewMgtPageVo::setUpdateName);
        }
        return BaseResult.ofSuccess(iPage);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(RecruitInterviewMgtAddVo addVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitInterviewManagement rim = new RecruitInterviewManagement();
        BeanUtils.copyProperties(addVo, rim);
        long id = IdWorker.getId();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INTERVIEW_MANAGEMENT,
                BizSourceBillTypeEnum.INTERVIEW_MANAGEMENT, id, addVo.getCode(), user.getOrgId(), user.getTenantId());
        rim.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        rim.setStatus(RecruitInterviewStatusEnum.NOT_STARTED.getVal());
        rim.setOrgId(user.getOrgId());
        rim.setCreateName(user.getRealName());
        rim.setUpdateName(user.getRealName());
        rim.setInterviewResult(-1);
        boolean save = save(rim);
        if (save) {
            // 给新面试官推送预约面试消息
            pushMessage(rim.getId(),
                    addVo.getInterviewerId(),
                    addVo.getInterviewTime(),
                    rim.getCode(),
                    MessageKeyEnum.INVITE_INTERVIEW,
                    rim.getCreateBy());
            return BaseResult.ofSuccess();
        }
        log.error(">>> 面试管理新增失败，参数：{}", rim);
        return BaseResult.ofFail(BusinessCenterErrorCode.SAVE_FAILED);
    }

    public BaseResult<RecruitInterviewMgtRespVo> findById(Long id) {
        RecruitInterviewManagement rim = getById(id);
        // 单据属于其它组织时按无数据处理
        if (Objects.isNull(rim) || !Objects.equals(rim.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (Objects.isNull(rim.getResumeId())) {
            log.error(">>> 面试信息对应简历关系缺失，面试信息id：{}", id);
            return BaseResult.ofFail(HrErrorCode.INTERVIEW_INFORMATION_IS_ABNORMAL);
        }

        RecruitInterviewMgtRespVo respVo = new RecruitInterviewMgtRespVo();
        BeanUtils.copyProperties(rim, respVo);
        // 获取对应简历信息
        RecruitResumeManageRespVo rrm = resumeManageService.findById(rim.getResumeId());
        respVo.setResume(rrm);
        // 获取标签信息
        List<RecruitLabelManage> labels = interviewLabelService.listByInterviewId(id);
        respVo.setLabels(labels);
        // 获取面试记录
        List<RecruitInterviewRecordRespVo> records = baseMapper.listByResumeId(id, rim.getResumeId());
        respVo.setRecords(records);
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<RecruitInterviewManagement> rimList = listByIds(ids);
        rimList.forEach(i -> {
            if (!user.getUserId().equals(i.getCreateBy())) {
                throw new ServiceException(HrErrorCode.E72444);
            }
            if (RecruitInterviewStatusEnum.COMPLETED.getVal().equals(i.getStatus())) {
                throw new ServiceException(HrErrorCode.E72445);
            }
        });
        boolean del = removeBatchByIds(ids);
        if (del) {
            // 删除标签关联关系
            interviewLabelRelationService.remove(new LambdaQueryWrapper<RecruitInterviewLabelRelation>()
                    .in(RecruitInterviewLabelRelation::getInterviewId, ids));
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(HrErrorCode.HR_FAIL_TO_DELETE);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, RecruitInterviewMgtEditVo editVo, boolean isSubmit) {
        RecruitInterviewManagement rim = getById(id);
        if (Objects.isNull(rim)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (RecruitInterviewStatusEnum.COMPLETED.getVal().equals(rim.getStatus())) {
            return BaseResult.ofFail(HrErrorCode.ONLY_INTERVIEWS_THAT_HAVE_NOT_STARTED_CAN_BE_MODIFIED);
        }
        if (!user.getUserId().equals(rim.getCreateBy()) && !user.getUserId().equals(rim.getInterviewerId())) {
            return BaseResult.ofFail(HrErrorCode.ONLY_THE_CREATOR_OR_INTERVIEWER_CAN_MODIFY);
        }

        boolean isPushMsg = !editVo.getInterviewerId().equals(rim.getInterviewerId())
                || !editVo.getInterviewTime().equals(rim.getInterviewTime());
        Long preInterviewerId = 0L;
        Date preInterviewTime = new Date();
        if (isPushMsg) {
            preInterviewerId = rim.getInterviewerId();
            preInterviewTime = rim.getInterviewTime();
        }

        BeanUtils.copyProperties(editVo, rim);
        rim.setUpdateName(user.getRealName());
        if (isSubmit) {
            rim.setStatus(RecruitInterviewStatusEnum.COMPLETED.getVal());
        }
        boolean update = updateById(rim);
        if (update) {
            // 删除标签关联关系
            interviewLabelRelationService.remove(new LambdaQueryWrapper<RecruitInterviewLabelRelation>()
                    .eq(RecruitInterviewLabelRelation::getInterviewId, id));
            if (Objects.nonNull(editVo.getLabelIds())) {
                // 保存新的标签关联关系
                List<RecruitInterviewLabelRelation> labelRelations = new LinkedList<>();
                editVo.getLabelIds().forEach(i -> {
                    RecruitInterviewLabelRelation relation = new RecruitInterviewLabelRelation();
                    relation.setInterviewId(id);
                    relation.setLabelId(i);
                    labelRelations.add(relation);
                });
                interviewLabelRelationService.saveBatch(labelRelations);
            }
            // 校验如果变更面试官或面试时间则发送提示消息
            if (isPushMsg) {
                // 给源面试官推送取消面试消息
                pushMessage(id,
                        preInterviewerId,
                        preInterviewTime,
                        rim.getCode(),
                        MessageKeyEnum.CANCEL_INTERVIEW,
                        rim.getCreateBy());
                // 给新面试官推送预约面试消息
                pushMessage(id,
                        editVo.getInterviewerId(),
                        editVo.getInterviewTime(),
                        rim.getCode(),
                        MessageKeyEnum.INVITE_INTERVIEW,
                        rim.getCreateBy());
            }
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(CommonErrorCode.EDIT_FAIL);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, RecruitInterviewMgtEditVo editVo) {
        RecruitInterviewManagement rim = getById(id);
        if (Objects.isNull(rim)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        return edit(id, editVo, true);
    }

    private static void pushMessage(Long id, Long interviewerId, Date interviewTime, String code, MessageKeyEnum messageKeyEnum, Long createBy) {
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(interviewerId));
        MessageBodyParam bodyParam = new MessageBodyParam();
        bodyParam.setContentParams(new Object[]{DateUtil.format(interviewTime, DatePattern.CHINESE_DATE_TIME_PATTERN), code});

        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(
                messagePushParam.addMessageJump(id, BizSourceBillTypeEnum.INTERVIEW_MANAGEMENT, code, createBy)
        );
        MessagePushUtil.syncPushMessage(messageKeyEnum, messagePushParam);
    }

    public BaseResult<List<String>> postFunnel(RecruitInterviewMgtReqVo reqVo) {
        setParams(reqVo);
        List<String> postFunnel = baseMapper.postFunnel(reqVo);
        return BaseResult.ofSuccess(postFunnel.stream().filter(CharSequenceUtil::isNotBlank).toList());
    }

    public List<RecruitInterviewRecordRespVo> listInterviewRecordByResumeId(Long id) {
        return baseMapper.listInterviewRecordByResumeId(id, new PermissionParamVo());
    }

    public List<RecruitTalentFileRelationInterviewPageVo> listInterviewRecordByResumeIds(List<Long> resumeIds,
                                                                                         RecruitTalentFileRelationReqVo reqVo) {
        return baseMapper.listInterviewRecordByResumeIds(resumeIds, reqVo);
    }

    /**
     * 设置参数信息
     *
     * @param reqVo 请求参数
     */
    private static void setParams(RecruitInterviewMgtReqVo reqVo) {
        // 格式化时间查询条件
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        // 格式化排序字段
        if (Objects.nonNull(reqVo.getSortFieldVal())) {
            String sortField = RecruitInterviewSortFieldEnum.getDesc(reqVo.getSortFieldVal());
            reqVo.setSortField(sortField);
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
    }
}
