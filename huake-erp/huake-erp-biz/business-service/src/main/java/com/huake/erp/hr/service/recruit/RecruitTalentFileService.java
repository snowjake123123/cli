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
import com.huake.erp.hr.dao.RecruitTalentFileMapper;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.hr.entity.recruit.RecruitTalentLabelRelation;
import com.huake.erp.hr.entity.recruit.RecruitTalentResumeRelation;
import com.huake.erp.hr.enums.recruit.RecruitTalentFileSortFieldEnum;
import com.huake.erp.hr.service.interview.RecruitInterviewMgtService;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitLabelRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileBaseRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFilePageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationInterviewPageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PostIdName;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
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
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Slf4j
@Service
public class RecruitTalentFileService extends ServiceImpl<RecruitTalentFileMapper, RecruitTalentFile> {

    @Resource
    private RecruitTalentFileMapper recruitTalentFileMapper;
    @Resource
    private RecruitTalentLabelRelationService talentLabelRelationService;
    @Resource
    private RecruitTalentResumeRelationService talentResumeRelationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private RecruitInterviewMgtService recruitInterviewMgtService;
    @Resource
    private RecruitOfferLetterService recruitOfferLetterService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数
     * @return 分页列表
     */
    public BaseResult<Page<RecruitTalentFilePageVo>> findList(RecruitTalentFileReqVo reqVo) {
        setParams(reqVo);
        Page<RecruitTalentFilePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RecruitTalentFilePageVo> iPage = recruitTalentFileMapper.findList(page, reqVo);
        List<RecruitTalentFilePageVo> records = iPage.getRecords();
        // 获取对应的档案标签
        if (CollUtil.isNotEmpty(records)) {
            List<Long> currentPageIds = records.stream().map(RecruitTalentFilePageVo::getId).toList();
            Map<Long, List<RecruitLabelRespVo>> labelMap =
                    talentLabelRelationService.getLabelByTalentIds(currentPageIds);
            if (CollUtil.isNotEmpty(labelMap)) {
                records.forEach(i -> i.setLabels(labelMap.getOrDefault(i.getId(), new LinkedList<>())));
            }
        }
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<RecruitTalentFileBaseRespVo> findById(Long id) {
        RecruitTalentFile talentFile = getById(id);
        // 单据属于其它组织时按无数据处理
        if (Objects.isNull(talentFile) || !Objects.equals(talentFile.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 获取档案标签
        List<RecruitLabelRespVo> labels = talentLabelRelationService.getLabelByTalentId(id);
        RecruitTalentFileBaseRespVo respVo = new RecruitTalentFileBaseRespVo();
        respVo.setRecruitTalentFile(talentFile);
        respVo.setLabelRespVo(labels);
        // offer信息
        List<RecruitOfferLetter> offerLetters =
                recruitOfferLetterService.list(new LambdaQueryWrapper<RecruitOfferLetter>()
                        .eq(RecruitOfferLetter::getTalentId, id));
        respVo.setOfferLetters(offerLetters);
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<List<RecruitOfferLetter>> listRelationOfferByTalentId(Long id,
                                                                            RecruitTalentFileRelationReqVo reqVo) {
        LambdaQueryWrapper<RecruitOfferLetter> wrapper = new LambdaQueryWrapper<RecruitOfferLetter>()
                .eq(RecruitOfferLetter::getTalentId, id);
        if (CollUtil.isNotEmpty(reqVo.getStatus())) {
            wrapper.in(RecruitOfferLetter::getStatus, reqVo.getStatus());
        }
        List<RecruitOfferLetter> offerLetters = recruitOfferLetterService.list(wrapper);
        return BaseResult.ofSuccess(offerLetters);
    }

    public BaseResult<List<RecruitTalentFileRelationPageVo>> listRelationResumeByTalentId(
            Long id, RecruitTalentFileRelationReqVo reqVo) {
        // 简历信息
        List<RecruitTalentFileRelationPageVo> resumeList =
                talentResumeRelationService.listRelationResumeByTalentId(id, reqVo);
        if (CollUtil.isEmpty(resumeList)) {
            // 如果没有简历信息也表示没有面试记录，所以直接返回
            return BaseResult.ofSuccess();
        }
        // 面试记录
        List<Long> resumeIds = resumeList.stream().map(RecruitTalentFileRelationPageVo::getId).toList();
        List<RecruitTalentFileRelationInterviewPageVo> relationInterviews =
                recruitInterviewMgtService.listInterviewRecordByResumeIds(resumeIds, reqVo);
        if (CollUtil.isNotEmpty(relationInterviews)) {
            Map<Long, List<RecruitTalentFileRelationInterviewPageVo>> interviewMap = relationInterviews.stream()
                    .collect(Collectors.groupingBy(RecruitTalentFileRelationInterviewPageVo::getResumeId));
            resumeList.forEach(i -> {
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
        return BaseResult.ofSuccess(resumeList);
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(RecruitTalentFileVo talentFileVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitTalentFile recruitTalentFile = talentFileVo.getRecruitTalentFile();
        long id = IdWorker.getId();
        recruitTalentFile.setId(id);
        recruitTalentFile.setOrgId(user.getOrgId());
        recruitTalentFile.setCreateName(user.getRealName());
        if (Objects.isNull(recruitTalentFile.getPostId())) {
            recruitTalentFile.setPostId(NumberConstants.LONG_ZERO);
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TALENT_FILE_MANAGE,
                BizSourceBillTypeEnum.TALENT_FILE_MANAGE, id, recruitTalentFile.getCode(), user.getOrgId(), user.getTenantId());
        recruitTalentFile.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        boolean save = save(recruitTalentFile);
        if (!save) {
            log.error(">> 人才档案保存失败，{}", recruitTalentFile);
            throw new ServiceException(HrErrorCode.E72415);
        }
        Long talentId = recruitTalentFile.getId();
        // 保存标签信息
        List<Long> fileTags = talentFileVo.getFileTags();
        saveTalentFileLabel(fileTags, talentId);
        // 保存简历信息
        List<Long> resumeIds = talentFileVo.getResumeIds();
        saveTalentFileRelationResume(resumeIds, talentId, user);
        return BaseResult.ofSuccess();
    }

    private void saveTalentFileRelationResume(List<Long> resumeIds, Long talentId, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(resumeIds)) {
            List<RecruitTalentResumeRelation> resumeRelations = new LinkedList<>();
            resumeIds.forEach(i -> {
                RecruitTalentResumeRelation resumeRelation = new RecruitTalentResumeRelation();
                resumeRelation.setTalentId(talentId);
                resumeRelation.setResumeId(i);
                resumeRelation.setCreateBy(user.getUserId());
                resumeRelation.setCreateName(user.getRealName());
                resumeRelation.setCreateTime(new Date());
                resumeRelation.setOrgId(user.getOrgId());
                resumeRelation.setTenantId(user.getTenantId());
                resumeRelations.add(resumeRelation);
            });
            talentResumeRelationService.saveBatch(resumeRelations);
        }
    }

    private void saveTalentFileLabel(List<Long> fileTags, Long talentId) {
        if (CollUtil.isNotEmpty(fileTags)) {
            List<RecruitTalentLabelRelation> labelRelations = new LinkedList<>();
            fileTags.forEach(i -> {
                RecruitTalentLabelRelation labelRelation = new RecruitTalentLabelRelation();
                labelRelation.setTalentId(talentId);
                labelRelation.setLabelId(i);
                labelRelations.add(labelRelation);
            });
            talentLabelRelationService.saveBatch(labelRelations);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        boolean del = removeBatchByIds(ids);
        if (!del) {
            log.error(">> 删除人才档案失败，{}", ids);
            throw new ServiceException(HrErrorCode.E72414);
        }
        // 删除关联标签信息
        talentLabelRelationService.remove(new LambdaQueryWrapper<RecruitTalentLabelRelation>()
                .in(RecruitTalentLabelRelation::getTalentId, ids));
        // 删除关联简历信息
        talentResumeRelationService.remove(new LambdaQueryWrapper<RecruitTalentResumeRelation>()
                .in(RecruitTalentResumeRelation::getTalentId, ids));
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> checkDel(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除权限仅为创建人以及创建人的上级可以进行删除操作
        List<RecruitTalentFile> recruitTalentFiles = listByIds(ids);
        List<Long> createByList = recruitTalentFiles.stream().map(RecruitTalentFile::getCreateBy).distinct().toList();
        Set<Long> userAsLeader = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        userAsLeader.add(user.getUserId());
        if (userAsLeader.containsAll(createByList)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, RecruitTalentFileVo talentFileVo) {
        RecruitTalentFile talentFile = getById(id);
        if (Objects.isNull(talentFile)) {
            throw new ServiceException(HrErrorCode.E72413);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitTalentFile recruitTalentFileVo = talentFileVo.getRecruitTalentFile();
        BeanUtils.copyProperties(recruitTalentFileVo, talentFile);
        talentFile.setUpdateBy(user.getUserId());
        talentFile.setUpdateTime(new Date());
        updateById(talentFile);
        // 标签信息更新
        // 删除原来标签信息
        talentLabelRelationService.remove(new LambdaQueryWrapper<RecruitTalentLabelRelation>()
                .eq(RecruitTalentLabelRelation::getTalentId, id));
        List<Long> fileTags = talentFileVo.getFileTags();
        saveTalentFileLabel(fileTags, id);
        // 简历信息更新
        // 删除原来简历信息
        talentResumeRelationService.remove(new LambdaQueryWrapper<RecruitTalentResumeRelation>()
                .eq(RecruitTalentResumeRelation::getTalentId, id));
        List<Long> resumeIds = talentFileVo.getResumeIds();
        saveTalentFileRelationResume(resumeIds, id, user);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkUpdate(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 修改权限仅为创建人以及创建人的上级可以进行修改操作
        RecruitTalentFile recruitTalentFiles = getById(id);
        if (Objects.isNull(recruitTalentFiles)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        List<Long> superiorIds =
                sysUserQueryService.selectUserAllSuperiorIds(recruitTalentFiles.getCreateBy(), user.getOrgId());
        superiorIds.add(recruitTalentFiles.getCreateBy());
        if (superiorIds.contains(user.getUserId())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    public BaseResult<List<RecruitTalentFile>> checkSave(RecruitTalentFile talentFile) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String name = talentFile.getName();
        Integer gender = talentFile.getGender();
        LambdaQueryWrapper<RecruitTalentFile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RecruitTalentFile::getName, name)
                .eq(RecruitTalentFile::getGender, gender)
                .eq(RecruitTalentFile::getOrgId, user.getOrgId());
        if (Objects.nonNull(talentFile.getId())) {
            wrapper.ne(RecruitTalentFile::getId, talentFile.getId());
        }
        List<RecruitTalentFile> talentFiles = list(wrapper);
        if (CollUtil.isNotEmpty(talentFiles)) {
            return BaseResult.ofSuccess(talentFiles);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<List<PostIdName>> postFunnel(RecruitTalentFileReqVo reqVo) {
        setParams(reqVo);
        List<PostIdName> postFunnel = recruitTalentFileMapper.postFunnel(reqVo);
        return BaseResult.ofSuccess(postFunnel.stream().filter(Objects::nonNull).distinct().toList());
    }

    public BaseResult<List<SysUser>> creatorFunnel(RecruitTalentFileReqVo reqVo) {
        setParams(reqVo);
        List<SysUser> creatorFunnel = recruitTalentFileMapper.creatorFunnel(reqVo);
        return BaseResult.ofSuccess(creatorFunnel.stream().filter(Objects::nonNull).toList());
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    private static void setParams(RecruitTalentFileReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        if (CharSequenceUtil.isNotBlank(reqVo.getSortField())) {
            if (RecruitTalentFileSortFieldEnum.AGE.getVal().equals(Integer.valueOf(reqVo.getSortField()))) {
                boolean mark = true;
                if ("DESC".equalsIgnoreCase(reqVo.getSortMark())) {
                    reqVo.setSortMark("ASC");
                    mark = false;
                }
                if (mark && "ASC".equalsIgnoreCase(reqVo.getSortMark())) {
                    reqVo.setSortMark("DESC");
                }
            }
            String sortField = RecruitTalentFileSortFieldEnum.getDesc(Integer.valueOf(reqVo.getSortField()));
            reqVo.setSortField(sortField);
        }
    }
}
