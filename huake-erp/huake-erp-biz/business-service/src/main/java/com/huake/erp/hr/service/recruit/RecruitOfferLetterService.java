package com.huake.erp.hr.service.recruit;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.RecruitOfferLetterMapper;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.hr.enums.interview.RecruitInterviewStatusEnum;
import com.huake.erp.hr.enums.recruit.RecruitOfferLetterSortFieldEnum;
import com.huake.erp.hr.enums.recruit.RecruitOfferLetterStatusEnum;
import com.huake.erp.hr.service.HrEmployeeOnboardService;
import com.huake.erp.hr.service.HrEmployeeParamSettingService;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferLetterReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferLetterVo;
import com.huake.erp.hr.vo.req.recruit.ResumeManageReqVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.hr.vo.resp.RecruitOfferLetterForOnboardVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferLetterPageVo;
import com.huake.erp.hr.vo.resp.recruit.ResumeManagePageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.SortTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Service
public class RecruitOfferLetterService extends ServiceImpl<RecruitOfferLetterMapper, RecruitOfferLetter> {

    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private RecruitResumeManageService recruitResumeManageService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private HrEmployeeParamSettingService paramSettingService;
    @Resource
    private RecruitTalentFileService recruitTalentFileService;
    @Resource
    private HrEmployeeOnboardService employeeOnboardService;

    public BaseResult<Page<RecruitOfferLetterPageVo>> findList(RecruitOfferLetterReqVo reqVo) {
        setParams(reqVo);

        Page<RecruitOfferLetterPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RecruitOfferLetterPageVo> iPage = baseMapper.findList(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<RecruitOfferLetter> findById(Long id) {
        RecruitOfferLetter offerLetter = getById(id);
        // 单据属于其它组织时按无数据处理
        if (Objects.isNull(offerLetter) || !Objects.equals(offerLetter.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        List<BizFileResp> fileResps =
                fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(id), FileObjTypeEnum.RECRUIT_OFFER_LETTER.getObjType());
        offerLetter.setFileResp(fileResps);

        return BaseResult.ofSuccess(offerLetter);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(RecruitOfferLetterVo offerLetterVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitOfferLetter offerLetter = new RecruitOfferLetter();
        BeanUtils.copyProperties(offerLetterVo, offerLetter);
        long id = IdWorker.getId();
        offerLetter.setId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OFFER_LETTER,
                BizSourceBillTypeEnum.OFFER_LETTER, id, offerLetterVo.getCode(), user.getOrgId(), user.getTenantId());
        offerLetter.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        offerLetter.setOrgId(user.getOrgId());
        offerLetter.setCreateBy(user.getUserId());
        offerLetter.setCreateName(user.getRealName());
        if (RecruitOfferLetterStatusEnum.SENT.getValue().equals(offerLetterVo.getStatus())) {
            offerLetter.setSendTime(new Date());
            generateOnboardHandler(offerLetter);
        }
        save(offerLetter);
        // 保存附件
        sysFileService.updateFileRelated(offerLetterVo.getFileReq(), offerLetter.getId());
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        removeBatchByIds(ids);
        // 删除相关附件
        sysFileRelatedService.deleteFileRelatedByObjIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> checkDel(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }

        List<RecruitOfferLetter> recruitOfferLetters = listByIds(ids);
        if (recruitOfferLetters.stream()
                .anyMatch(s -> RecruitOfferLetterStatusEnum.SENT.getValue().equals(s.getStatus()))) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> createByList = recruitOfferLetters.stream().map(RecruitOfferLetter::getCreateBy).distinct().toList();
        Set<Long> userAsLeader = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        userAsLeader.add(user.getUserId());
        if (userAsLeader.containsAll(createByList)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, RecruitOfferLetterVo talentFileVo) {
        RecruitOfferLetter offerLetter = getById(id);
        if (Objects.isNull(offerLetter)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaUpdateWrapper<RecruitOfferLetter> wrapper = new LambdaUpdateWrapper<RecruitOfferLetter>()
                .set(RecruitOfferLetter::getPostId, talentFileVo.getPostId())
                .set(RecruitOfferLetter::getPostName, talentFileVo.getPostName())
                .set(RecruitOfferLetter::getDeptId, talentFileVo.getDeptId())
                .set(RecruitOfferLetter::getDeptName, talentFileVo.getDeptName())
                .set(RecruitOfferLetter::getUpdateBy, user.getUserId())
                .set(RecruitOfferLetter::getUpdateTime, new Date())
                .set(RecruitOfferLetter::getOfferContent, talentFileVo.getOfferContent())
                .eq(RecruitOfferLetter::getId, id);
        if (RecruitOfferLetterStatusEnum.SENT.getValue().equals(talentFileVo.getStatus())) {
            wrapper.set(RecruitOfferLetter::getStatus, talentFileVo.getStatus())
                    .set(RecruitOfferLetter::getSendTime, new Date());
            generateOnboardHandler(offerLetter);
        }
        update(wrapper);
        // 保存附件
        sysFileService.updateFileRelated(talentFileVo.getFileReq(), id);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkUpdate(Long id) {
        RecruitOfferLetter offerLetter = getById(id);
        if (Objects.isNull(offerLetter)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        if (RecruitOfferLetterStatusEnum.SENT.getValue().equals(offerLetter.getStatus())) {
            throw new ServiceException(HrErrorCode.E72400);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 修改权限仅为创建人以及创建人的上级可以进行修改操作
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(offerLetter.getCreateBy(), user.getOrgId());
        superiorIds.add(offerLetter.getCreateBy());
        if (superiorIds.contains(user.getUserId())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    public BaseResult<List<DownListVo>> category(Integer type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> downListVos = new LinkedList<>();
        if (NumberConstants.INTEGER_ZERO.equals(type)) {
            downListVos = baseMapper.listDeptCategory(user.getOrgId(), new PermissionParamVo());
        }
        if (NumberConstants.INTEGER_ONE.equals(type)) {
            downListVos = baseMapper.listPostCategory(user.getOrgId(), new PermissionParamVo());
        }
        // 过滤null值
        downListVos = downListVos.stream().filter(i -> Objects.nonNull(i.getId())).toList();
        return BaseResult.ofSuccess(downListVos);
    }

    public BaseResult<List<String>> postFunnel(RecruitOfferLetterReqVo reqVo) {
        setParams(reqVo);
        List<String> postNames = baseMapper.postFunnel(reqVo);
        if (CollUtil.isNotEmpty(postNames)) {
            postNames = postNames.stream().filter(CharSequenceUtil::isNotBlank).toList();
        }
        return BaseResult.ofSuccess(postNames);
    }

    public BaseResult<Object> updateStatus(Long id, Integer status) {
        RecruitOfferLetter offerLetter = getById(id);
        if (Objects.isNull(offerLetter)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        if (RecruitOfferLetterStatusEnum.SENT.getValue().equals(offerLetter.getStatus())) {
            throw new ServiceException(HrErrorCode.E72400);
        }

        update(new LambdaUpdateWrapper<RecruitOfferLetter>()
                .set(RecruitOfferLetter::getStatus, status)
                .set(RecruitOfferLetter::getSendTime, new Date())
                .eq(RecruitOfferLetter::getId, id));
        if (RecruitOfferLetterStatusEnum.SENT.getValue().equals(status)) {
            generateOnboardHandler(offerLetter);
        }

        return BaseResult.ofSuccess();
    }

    private void generateOnboardHandler(RecruitOfferLetter offerLetter) {
        // 获取员工设置配置
        List<HrParamSettingRespVo> settingsResp = paramSettingService.getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_ONBOARD.getValue()));
        if (CollUtil.isNotEmpty(settingsResp)) {
            HrParamSettingRespVo hrParamSettingRespVo = settingsResp.get(0);
            String paramValue = hrParamSettingRespVo.getParamValue();
            if ("true".equals(paramValue)) {
                // 需要自动生成
                // 根据offer获取关联人才档案证件信息
                RecruitTalentFile talentFile = recruitTalentFileService.getById(offerLetter.getTalentId());
                if (ObjectUtil.isNotNull(talentFile) && CharSequenceUtil.isBlank(offerLetter.getIdNumber())) {
                    offerLetter.setIdNumber(talentFile.getIdNumber());
                }
                // 执行生成操作
                employeeOnboardService.autoGenerateOnboard(offerLetter);
            } else {
                log.warn("员工入职配置未开启，不自动生成入职单");
            }
        }
    }

    public BaseResult<Page<ResumeManagePageVo>> resumeManagePage(ResumeManageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setInterviewStatus(RecruitInterviewStatusEnum.COMPLETED.getVal());
        Page<ResumeManagePageVo> iPage = recruitResumeManageService.listResumeByStatus(reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<List<DownListVo>> resumePostFunnel() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> postFunnel = recruitResumeManageService.resumePostFunnel(user.getOrgId(), new PermissionParamVo());
        return BaseResult.ofSuccess(postFunnel);
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    private static void setParams(RecruitOfferLetterReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        if (CharSequenceUtil.isNotBlank(reqVo.getSortField())) {
            if (RecruitOfferLetterSortFieldEnum.AGE.getVal().equals(Integer.valueOf(reqVo.getSortField()))) {
                if (SortTypeEnum.DESC.getDesc().equalsIgnoreCase(reqVo.getSortMark())) {
                    reqVo.setSortMark(SortTypeEnum.ASC.getDesc());
                }
                if (SortTypeEnum.ASC.getDesc().equalsIgnoreCase(reqVo.getSortMark())) {
                    reqVo.setSortMark(SortTypeEnum.DESC.getDesc());
                }
            }
            String sortField = RecruitOfferLetterSortFieldEnum.getDesc(Integer.valueOf(reqVo.getSortField()));
            reqVo.setSortField(sortField);
        }
    }


    public List<RecruitOfferLetterForOnboardVo> getSendOfferListForOnboard(String keyword) {
        return baseMapper.getSendOfferListForOnboard(SecurityUtil.getUser().getOrgId(), keyword);
    }
}
