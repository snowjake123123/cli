package com.huake.erp.hr.service.recruit;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.RecruitInterviewMgtMapper;
import com.huake.erp.hr.dao.RecruitResumeManageMapper;
import com.huake.erp.hr.entity.interview.RecruitInterviewManagement;
import com.huake.erp.hr.entity.recruit.RecruitPlanInterviewer;
import com.huake.erp.hr.entity.recruit.RecruitResumeManage;
import com.huake.erp.hr.enums.interview.RecruitInterviewStatusEnum;
import com.huake.erp.hr.service.interview.RecruitInterviewMgtService;
import com.huake.erp.hr.vo.req.recruit.RecruitResumeManageVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.req.recruit.ResumeManageReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitResumeManageRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationInterviewPageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import com.huake.erp.hr.vo.resp.recruit.ResumeManagePageVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Service
public class RecruitResumeManageService extends ServiceImpl<RecruitResumeManageMapper, RecruitResumeManage> {

    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService iFileRelatedSearchService;
    @Resource
    private RecruitInterviewMgtMapper interviewMgtMapper;
    /**
     * 编码规则生成服务 SysRuleBillCodeEnum
     */
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private RecruitPlanInterviewerService recruitPlanInterviewerService;
    @Resource
    private RecruitInterviewMgtService recruitInterviewMgtService;
    @Resource
    private SysUserQueryService sysUserQueryService;


    public Page<ResumeManagePageVo> findList(ResumeManageReqVo reqVo) {
        setParams(reqVo);
        Page<ResumeManagePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<ResumeManagePageVo> iPage = baseMapper.findList(page, reqVo);
        List<ResumeManagePageVo> records = iPage.getRecords();
        List<Long> recruitPlanIds = records.stream().map(ResumeManagePageVo::getRecruitPlanId).toList();
        if (CollUtil.isNotEmpty(recruitPlanIds)) {
            // 查询对应招聘计划面试官信息
            List<RecruitPlanInterviewer> interviewers =
                    recruitPlanInterviewerService.list(new LambdaQueryWrapper<RecruitPlanInterviewer>()
                            .in(RecruitPlanInterviewer::getRecruitPlanId, recruitPlanIds));
            Map<Long, List<RecruitPlanInterviewer>> interviewerMap = interviewers.stream()
                    .collect(Collectors.groupingBy(RecruitPlanInterviewer::getRecruitPlanId));
            records.forEach(i -> {
                if (interviewerMap.containsKey(i.getRecruitPlanId())) {
                    i.setInterviewerList(interviewerMap.get(i.getRecruitPlanId()));
                }
            });
        }
        return iPage;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(List<RecruitResumeManageVo> infoVo) {
        if (CollUtil.isEmpty(infoVo)) {
            return BaseResult.ofSuccess();
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<RecruitResumeManage> resumeManages = new LinkedList<>();
        List<BizFileReq> fileReqList = new LinkedList<>();
        infoVo.forEach(i -> {
            RecruitResumeManage resumeManage = new RecruitResumeManage();
            BeanUtils.copyProperties(i, resumeManage);
            long id = IdWorker.getId();
            resumeManage.setId(id);
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.RECRUIT_RESUME_MANAGE,
                    BizSourceBillTypeEnum.RECRUIT_RESUME_MANAGE, id, i.getCode(), user.getOrgId(), user.getTenantId());
            resumeManage.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
            resumeManage.setOrgId(user.getOrgId());
            resumeManage.setCreateName(user.getRealName());
            resumeManages.add(resumeManage);
            BizFileReq fileReq = i.getFileReq();
            fileReq.setObjId(id);
            fileReqList.add(fileReq);
        });
        if (CollUtil.isNotEmpty(resumeManages)) {
            saveBatch(resumeManages);
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            sysFileService.updateFileRelated(fileReqList, null);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }

        // 删除简历
        boolean isSuccess = removeBatchByIds(ids);
        if (isSuccess) {
            // 删除简历附件
            sysFileService.deleteFileByObjIds(ids);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long edit(Long id, RecruitResumeManageVo infoVo) {
        RecruitResumeManage resumeManage = getById(id);
        if (Objects.isNull(resumeManage)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        Long count = interviewMgtMapper.selectCount(new LambdaQueryWrapper<RecruitInterviewManagement>()
                .eq(RecruitInterviewManagement::getResumeId, id)
                .eq(RecruitInterviewManagement::getStatus, RecruitInterviewStatusEnum.COMPLETED.getVal()));
        if (count > 0) {
            throw new ServiceException(HrErrorCode.E72433);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BeanUtils.copyProperties(infoVo, resumeManage);
        resumeManage.setUpdateBy(user.getUserId());
        resumeManage.setUpdateTime(new Date());
        boolean isSuccess = updateById(resumeManage);
        if (isSuccess) {
            // 更新附件
            BizFileReq fileReq = infoVo.getFileReq();
            fileReq.setObjId(id);
            sysFileService.updateFileRelated(fileReq);
        }
        return id;
    }

    public RecruitResumeManageRespVo findById(Long id) {
        RecruitResumeManage resumeManage = getById(id);
        // 简历属于其它组织时按无数据处理
        if (Objects.isNull(resumeManage) || !Objects.equals(resumeManage.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.E72468);
        }
        // 获取简历附件
        List<BizFileResp> fileRelatedList = iFileRelatedSearchService.getFullFileByObjId(id);
        RecruitResumeManageRespVo respVo = new RecruitResumeManageRespVo();
        respVo.setResumeManageVo(resumeManage);
        respVo.setFileResp(fileRelatedList);
        return respVo;
    }

    public BaseResult<List<BizFileResp>> previewFile(Long id) {
        RecruitResumeManage resumeManage = getById(id);
        // 简历属于其它组织时按无数据处理
        if (Objects.isNull(resumeManage) || !Objects.equals(resumeManage.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess();
        }
        // 获取简历附件
        List<BizFileResp> fileResp = iFileRelatedSearchService.getFullFileByObjId(id);
        return BaseResult.ofSuccess(fileResp);
    }

    public BaseResult<List<String>> category() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> categories = baseMapper.listCategory(user.getOrgId(), new PermissionParamVo());
        if (CollUtil.isNotEmpty(categories)) {
            categories = categories.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(categories);
    }

    public BaseResult<List<String>> postFunnel(ResumeManageReqVo reqVo) {
        setParams(reqVo);
        List<String> resp = baseMapper.postFunnel(reqVo);
        if (CollUtil.isNotEmpty(resp)) {
            resp = resp.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(resp);
    }

    public BaseResult<List<String>> seekStatusFunnel() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> resp = baseMapper.seekStatusFunnel(user.getOrgId(), new PermissionParamVo());
        if (CollUtil.isNotEmpty(resp)) {
            resp = resp.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(resp);
    }

    public BaseResult<List<String>> genderFunnel() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> resp = baseMapper.genderFunnel(user.getOrgId(), new PermissionParamVo());
        if (CollUtil.isNotEmpty(resp)) {
            resp = resp.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(resp);
    }

    public BaseResult<List<String>> educationFunnel() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> resp = baseMapper.educationFunnel(user.getOrgId(), new PermissionParamVo());
        if (CollUtil.isNotEmpty(resp)) {
            resp = resp.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(resp);
    }

    public BaseResult<Boolean> existInterviewRecord(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.E72412);
        }
        long count = interviewMgtMapper.countByResumeIds(ids);
        if (count > 0) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public Page<RecruitTalentFileRelationPageVo> findListByTalent(RecruitTalentFileRelationReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<RecruitTalentFileRelationPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(user.getOrgId());
        if (CharSequenceUtil.isNotBlank(reqVo.getSortField()) && "birthDate".equals(reqVo.getSortField())) {
            boolean mark = true;
            if ("DESC".equals(reqVo.getSortMark())) {
                reqVo.setSortMark("ASC");
                mark = false;
            }
            if (mark && "ASC".equals(reqVo.getSortMark())) {
                reqVo.setSortMark("DESC");
            }
        }
        Page<RecruitTalentFileRelationPageVo> iPage = baseMapper.findListByTalent(page, reqVo);
        List<RecruitTalentFileRelationPageVo> records = iPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return iPage;
        }
        List<Long> resumeIds = records.stream().map(RecruitTalentFileRelationPageVo::getId).toList();
        setInterviewInfo(reqVo, resumeIds, records);
        return page;
    }

    private void setInterviewInfo(RecruitTalentFileRelationReqVo reqVo, List<Long> resumeIds, List<RecruitTalentFileRelationPageVo> records) {
        List<RecruitTalentFileRelationInterviewPageVo> relationInterviews =
                recruitInterviewMgtService.listInterviewRecordByResumeIds(resumeIds, reqVo);
        if (CollUtil.isNotEmpty(relationInterviews)) {
            Map<Long, List<RecruitTalentFileRelationInterviewPageVo>> interviewMap = relationInterviews.stream()
                    .collect(Collectors.groupingBy(RecruitTalentFileRelationInterviewPageVo::getResumeId));
            records.forEach(i -> {
                if (interviewMap.containsKey(i.getId())) {
                    List<RecruitTalentFileRelationInterviewPageVo> relationInterviewPageVos = interviewMap.get(i.getId());
                    if (CollUtil.isNotEmpty(relationInterviewPageVos)) {
                        relationInterviewPageVos = relationInterviewPageVos.stream()
                                .sorted(Comparator.comparingInt(RecruitTalentFileRelationInterviewPageVo::getInterviewType))
                                .toList();
                    }
                    i.setInterviewPageVos(relationInterviewPageVos);
                }
            });
        }
    }

    public BaseResult<Object> duplicateCheck(Long id, RecruitResumeManageVo reqVo) {
        if (CharSequenceUtil.isBlank(reqVo.getName())) {
            return BaseResult.ofFail(HrErrorCode.E72458);
        }
        if (CharSequenceUtil.isBlank(reqVo.getPhone())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72459);
        }

        Long count = baseMapper.selectCount(new LambdaQueryWrapper<RecruitResumeManage>()
                .eq(RecruitResumeManage::getName, reqVo.getName())
                .eq(RecruitResumeManage::getPhone, reqVo.getPhone())
                .ne(RecruitResumeManage::getId, id));
        if (count > 0) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72460);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public BaseResult<Boolean> editPermissionVerify(Long id) {
        RecruitResumeManage resumeManage = getById(id);
        if (Objects.isNull(resumeManage)) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(resumeManage.getCreateBy(), user.getOrgId());
        superiorIds.add(resumeManage.getCreateBy());

        if (!superiorIds.contains(user.getUserId())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72400);
        }

        // 查询对应面试记录
        long interviewCount = recruitInterviewMgtService.count(new LambdaQueryWrapper<RecruitInterviewManagement>()
                .eq(RecruitInterviewManagement::getResumeId, id)
                .eq(RecruitInterviewManagement::getStatus, RecruitInterviewStatusEnum.COMPLETED.getVal()));
        if (interviewCount > 0) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72433);
        }

        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public BaseResult<Boolean> delPermissionVerify(List<Long> ids) {
        List<RecruitResumeManage> recruitResumeManages = listByIds(ids);
        if (CollUtil.isEmpty(recruitResumeManages)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        List<Long> createIds = recruitResumeManages.stream().map(RecruitResumeManage::getCreateBy).toList();

        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(createIds, user.getOrgId());
        superiorIds.addAll(createIds);

        // 判断多选还是单选
        if (ids.size() == 1) {
            // 单选
            RecruitResumeManage recruitResumeManage = recruitResumeManages.get(0);
            if (!superiorIds.contains(user.getUserId())) {
                return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
            }

            List<RecruitInterviewManagement> completed = recruitInterviewMgtService.list(new LambdaQueryWrapper<RecruitInterviewManagement>()
                    .eq(RecruitInterviewManagement::getResumeId, recruitResumeManage.getId())
                    .eq(RecruitInterviewManagement::getStatus, RecruitInterviewStatusEnum.COMPLETED.getVal()));
            if (CollUtil.isNotEmpty(completed)) {
                return BaseResult.ofFail(HrErrorCode.E72461);
            }

            return BaseResult.ofSuccess(Boolean.TRUE);
        }

        boolean flag = true;

        for (Long i : createIds) {
            List<Long> superiorIds1 = sysUserQueryService.selectUserAllSuperiorIds(i, user.getOrgId());
            superiorIds1.add(i);
            if (!superiorIds1.contains(user.getUserId())) {
                flag = false;
            }
        }

        // 查询对应面试记录
        long interviewCount = recruitInterviewMgtService.count(new LambdaQueryWrapper<RecruitInterviewManagement>()
                .in(RecruitInterviewManagement::getResumeId, ids)
                .eq(RecruitInterviewManagement::getStatus, RecruitInterviewStatusEnum.COMPLETED.getVal()));
        if (interviewCount > 0) {
            flag = false;
        }

        return flag ? BaseResult.ofSuccess(Boolean.TRUE) : BaseResult.ofFail(HrErrorCode.E72462);
    }

    public Page<ResumeManagePageVo> listResumeByStatus(ResumeManageReqVo reqVo) {
        Page<ResumeManagePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.listResumeByStatus(page, reqVo);
    }

    public List<DownListVo> resumePostFunnel(Long orgId, PermissionParamVo paramVo) {
        List<DownListVo> postFunnel = baseMapper.resumePostFunnel(orgId, paramVo);
        return postFunnel.stream().filter(Objects::nonNull).toList();
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    private static void setParams(ResumeManageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
    }
}
