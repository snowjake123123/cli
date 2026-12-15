package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoPlanManageMapper;
import com.huake.erp.co.entity.CoPlanComment;
import com.huake.erp.co.entity.CoPlanCommentUser;
import com.huake.erp.co.entity.CoPlanKeyResults;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.co.entity.CoPlanStateLog;
import com.huake.erp.co.enums.CoRelationTypeEnum;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.plan.CoCooperatePlanPageReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanCommentVo;
import com.huake.erp.co.vo.req.plan.CoPlanDeleteVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageEditVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageListReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourManagerReqVo;
import com.huake.erp.co.vo.req.work.CoWorkItemReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanCountRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageDetailRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageFunnelRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanRelatedCountRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourManagerPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkItemPageRespVo;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.contants.PlanContants;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.HuakeRequestContextHolder;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderPreBatchAuthorizeVo;
import com.huake.erp.crm.enums.TeamTypeEnum;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.enums.scheme.PerfSchemeCycleTypeEnum;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.ParticipantTypeEnum;
import com.huake.erp.model.base.enums.PlanBaseEnum;
import com.huake.erp.model.base.enums.PlanStateEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.DictUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


/**
 * 计划管理表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.PLAN_MANAGE, FileObjTypeEnum.PLAN_MANAGE_CONTENT})
public class CoPlanManageService extends ServiceImpl<CoPlanManageMapper, CoPlanManage> implements IFileObjService {

    @Resource
    private CoPlanKeyResultsService coPlanKeyResultsService;
    @Resource
    private CoPlanCommentService coPlanCommentService;
    @Resource
    private CoPlanCommentUserService coPlanCommentUserService;
    @Resource
    private CoCollaborativeOfficeService collaborativeOfficeService;
    @Resource
    private CoPlanParticipantsService coPlanParticipantsService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private CoPlanStateLogService coPlanStateLogService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;


    /**
     * 获取分页信息
     *
     * @param pageReqVo 请求参数
     * @return 分页的分类数据
     */
    public BaseResult<Page<CoPlanManagePageRespVo>> page(CoPlanManagePageReqVo pageReqVo) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        Page<CoPlanManagePageRespVo> result = getCoPlanManagePageRespVoPage(pageReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 计划列表分页查询
     *
     * @param pageReqVo 分页查询参数
     * @return 查询数据集合
     */
    private Page<CoPlanManagePageRespVo> getCoPlanManagePageRespVoPage(CoPlanManagePageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        Page<CoPlanManagePageRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<CoPlanManagePageRespVo> result = baseMapper.page(page, pageReqVo);
        List<CoPlanManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handleData(records, user);
        }
        return result;
    }

    /**
     * 校验是否有计划的查看权限
     *
     * @param planId 计划ID
     * @return
     */
    public boolean checkPlanAccess(Long planId) {
        CoPlanManagePageReqVo reqVo = new CoPlanManagePageReqVo();
        reqVo.setPlanId(planId);
        return baseMapper.checkPlanAccess(reqVo);
    }

    /**
     * 计划新增接口
     * 1.保存计划基础信息
     * 2.保存计划动态评论信息 （增加xxx创建了计划）
     * 3.保存关键结果信息
     *
     * @param coPlanManageEditVo 计划新增对象
     * @return 计划新增对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoPlanManageEditVo> insert(CoPlanManageEditVo coPlanManageEditVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        coPlanManageEditVo.setPlanId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PLAN_MANAGE, BizSourceBillTypeEnum.PLAN_MANAGE,
                coPlanManageEditVo.getPlanId(), coPlanManageEditVo.getPlanCode(), user.getOrgId(), user.getTenantId());
        coPlanManageEditVo.setPlanCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 计划的校验逻辑
        BaseResult<CoPlanManageEditVo> baseResult = checkPlanData(coPlanManageEditVo, null);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 计划保存
        CoPlanManageEditVo savePlanManageEditVo = doSave(coPlanManageEditVo, user);
        return BaseResult.ofSuccess(savePlanManageEditVo);
    }


    /**
     * 新增动态评论消息以及动态评论关联人
     *
     * @param coPlanComment 评论信息
     */
    private void insertComments(List<CoPlanComment> coPlanComment) {
        //封装动态评论关联人信息
        List<CoPlanCommentUser> coPlanCommentUsers = new ArrayList<>();
        for (CoPlanComment comment : coPlanComment) {
            List<Long> userDatas = comment.getUserIds();
            for (Long userId : userDatas) {
                CoPlanCommentUser commentUser = new CoPlanCommentUser();
                commentUser.setId(IdWorker.getId());
                commentUser.setCommentId(comment.getId());
                commentUser.setUserId(userId);
                commentUser.setCreateBy(SecurityUtil.getUser().getUserId());
                commentUser.setCreateTime(new Date());
                commentUser.setTenantId(SecurityUtil.getUser().getTenantId());
                coPlanCommentUsers.add(commentUser);
            }
        }
        coPlanCommentService.saveBatch(coPlanComment);
        coPlanCommentUserService.saveBatch(coPlanCommentUsers);
    }

    /**
     * 计划的校验逻辑
     * 1.在未开始状态所有字段均可进行修改，未完成时不允许修改计划标题和计划内容
     * 2.计划编辑验证，已完成和已取消不能相互直接编辑
     * 3.计划开始时间不能大于计划结束时间和期望完成时间
     * 4.计划关键结果校验，包括关键结果数量不能超过5个，关键结果权重之和要为100%
     * 5.编辑的权限只在创建人和负责人，总经理权限！！
     * 6.关键结果编辑只有负责人可修改
     *
     * @param coPlanManageEditVo 计划新增对象
     */
    private BaseResult<CoPlanManageEditVo> checkPlanData(CoPlanManageEditVo coPlanManageEditVo, CoPlanManage oldCoPlanManage) {
        //计划开始时间不能大于计划结束时间和期望完成时间
        if (Objects.nonNull(coPlanManageEditVo.getPlanBeginTime()) && Objects.nonNull(coPlanManageEditVo.getPlanEndTime())
                && DateUtil.compare(coPlanManageEditVo.getPlanBeginTime(), coPlanManageEditVo.getPlanEndTime()) > 0) {
            return BaseResult.ofFail(CoErrorCode.PLAN_START_NOT_LT_END_TIME);
        }
        // 状态变更校验
        if (Objects.nonNull(oldCoPlanManage)) {
            Integer oldState = oldCoPlanManage.getState();
            Integer newState = coPlanManageEditVo.getState();
            if (!oldState.equals(newState)) {
                if (newState.equals(PlanStateEnum.PENDING.getValue()) ||
                        (newState.equals(PlanStateEnum.CLOSED.getValue()) && oldState.equals(PlanStateEnum.FINISHED.getValue()))
                        || (newState.equals(PlanStateEnum.FINISHED.getValue()) && oldState.equals(PlanStateEnum.CLOSED.getValue()))) {
                    return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
                }
            }
        }
        // 计划关键结果校验，包括关键结果数量不能超过5个，关键结果权重之和要为100%
        List<CoPlanKeyResults> coPlanKeyResults = coPlanManageEditVo.getKeyResults();
        if (CollUtil.isNotEmpty(coPlanKeyResults)) {
            int weightSum = 0;
            for (CoPlanKeyResults coPlanKeyResult : coPlanKeyResults) {
                Integer weight = coPlanKeyResult.getWeight();
                Integer targetProgress = coPlanKeyResult.getTargetProgress();
                if (weight > NumberConstants.ONE_HUNDRED) {
                    return BaseResult.ofFail(CoErrorCode.PLAN_KEY_RESULT_WEIGHT_GT_100);
                }
                if (targetProgress > NumberConstants.ONE_HUNDRED) {
                    return BaseResult.ofFail(CoErrorCode.PLAN_KEY_RESULT_PROGRESS_GT_100);
                }
                weightSum += weight;
            }
            if (weightSum != NumberConstants.ONE_HUNDRED) {
                return BaseResult.ofFail(CoErrorCode.PLAN_KEY_RESULT_WEIGHT_SUM_GT_100);
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 计划详情页接口
     *
     * @param planId 计划id
     * @return 计划详情
     */
    public BaseResult<CoPlanManageDetailRespVo> detail(Long planId) {
        CoPlanManage coPlanManage = getPlanManageById(planId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(coPlanManage)
                || !Objects.equals(coPlanManage.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        CoPlanManageDetailRespVo detailRespVo = new CoPlanManageDetailRespVo();
        BeanUtils.copyProperties(coPlanManage, detailRespVo);
        //参与人员
        List<CoPlanParticipants> coPlanParticipantList = coPlanParticipantsService.lambdaQuery().eq(CoPlanParticipants::getPlanId, planId).list();
        Set<Long> userIds = coPlanParticipantList.stream().map(CoPlanParticipants::getUserId).collect(Collectors.toSet());
        userIds.add(coPlanManage.getCreateBy());
        Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(Lists.newArrayList(userIds));
        if (userMap.containsKey(coPlanManage.getCreateBy())) {
            detailRespVo.setCreateName(userMap.get(coPlanManage.getCreateBy()).getRealName());
        }
        coPlanParticipantList.forEach(planParticipant -> {
            SysUser participantUser = userMap.get(planParticipant.getUserId());
            planParticipant.setUserName(Objects.isNull(participantUser) ? "" : participantUser.getRealName());
        });
        detailRespVo.setParticipants(coPlanParticipantList);
        //增加父计划编码和主题
        if (Objects.nonNull(coPlanManage.getParentPlanId())) {
            CoPlanManage parentManage = getPlanManageById(coPlanManage.getParentPlanId());
            if (Objects.nonNull(parentManage)) {
                detailRespVo.setParentPlanCode(parentManage.getPlanCode());
            }
        }
        //查询关键结果信息
        detailRespVo.setKeyResults(coPlanKeyResultsService.getKeyResultByPlanId(planId));
        // 查询计划附件信息
        detailRespVo.setFileResps(fileRelatedSearchService.getFullFileByObjIdAndObjType(planId, FileObjTypeEnum.PLAN_MANAGE.getObjType()));
        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 获取计划信息
     *
     * @param planId 计划id
     * @return {@link CoPlanManage }
     */
    public CoPlanManage getPlanManageById(Long planId) {
        return baseMapper.selectById(planId);
    }

    /**
     * 计划编辑接口
     *
     * @param coPlanManageEditVo 计划编辑对象
     * @return 计划编辑对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoPlanManageEditVo> edit(CoPlanManageEditVo coPlanManageEditVo) {
        //计划的校验逻辑
        CoPlanManage oldCoPlanManage = this.getById(coPlanManageEditVo.getPlanId());
        if (Objects.isNull(oldCoPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<CoPlanManageEditVo> baseResult = checkPlanData(coPlanManageEditVo, oldCoPlanManage);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 执行修改操作
        CoPlanManage coPlanManage = doEdit(coPlanManageEditVo, user);
        // 执行状态变更
        changeState(coPlanManageEditVo, oldCoPlanManage, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 计划保存执行
     *
     * @param coPlanManageEditVo 计划编辑对象
     * @param user               当前用户
     * @return 计划编辑对象
     */
    private CoPlanManageEditVo doSave(CoPlanManageEditVo coPlanManageEditVo, SecurityUserInfo user) {
        // 保存基础数据
        CoPlanManage coPlanManage = new CoPlanManage();
        BeanUtil.copyProperties(coPlanManageEditVo, coPlanManage);
        coPlanManage.setState(PlanStateEnum.PENDING.getValue());
        coPlanManage.setProgress(NumberConstants.ZERO);
        coPlanManage.setOrgId(user.getOrgId());
        // 格式化周期
        if (Objects.nonNull(coPlanManage.getCycleTime()) && Objects.nonNull(coPlanManage.getCycleType())) {
            formatCycleTime(coPlanManage);
        }
        baseMapper.insert(coPlanManage);
        Long planId = coPlanManage.getPlanId();
        coPlanManageEditVo.setPlanId(planId);
        // 保存计划参与人员信息
        List<CoPlanParticipants> planParticipants = coPlanManageEditVo.getPlanParticipants();
        coPlanParticipantsService.saveParticipant(planParticipants, planId, user);
        // 保存状态流转记录
        addStateLog(planId, PlanStateEnum.PENDING.getValue(), user);
        // 保存计划动态评论
        String content = StrFormatter.format(PlanContants.FIRST_DYNAMIC, user.getRealName());
        addComment(planId, content, user);
        // 6.获取计划负责人
        CoPlanParticipants mainParticipant = planParticipants.stream().filter(p -> ParticipantTypeEnum.MAIN.getValue().equals(p.getType()))
                .findFirst().orElseThrow(() -> new ServiceException(CoErrorCode.E71707));
        // 发送新计划消息
        sendNewPlanMessage(coPlanManage, planParticipants, mainParticipant.getUserId());
        return coPlanManageEditVo;
    }

    /**
     * 增加状态log信息
     *
     * @param planId 计划id
     * @param state  状态
     * @param user   当前用户
     */
    private void addStateLog(Long planId, Integer state, SecurityUserInfo user) {
        CoPlanStateLog coPlanStateLog = new CoPlanStateLog();
        coPlanStateLog.setPlanId(planId);
        coPlanStateLog.setPlanState(state);
        coPlanStateLog.setCreateBy(user.getUserId());
        coPlanStateLog.setOrgId(user.getOrgId());
        coPlanStateLog.setTenantId(user.getTenantId());
        coPlanStateLogService.savePlanStateLog(coPlanStateLog);
    }

    /**
     * 增加动态信息
     *
     * @param planId  计划id
     * @param content 动态信息
     */
    private void addComment(Long planId, String content, SecurityUserInfo user) {
        CoPlanComment createComment = new CoPlanComment();
        createComment.setId(IdWorker.getId());
        createComment.setPlanId(planId);
        createComment.setCommentType(PlanBaseEnum.DYNAMIC.getValue());
        createComment.setContent(content);
        createComment.setUserIds(Arrays.asList(user.getUserId()));
        createComment.setCreateBy(user.getUserId());
        createComment.setCreateTime(new Date());
        createComment.setTenantId(user.getTenantId());
        insertComments(Arrays.asList(createComment));
    }

    /**
     * 状态流转业务逻辑
     *
     * @param coPlanManageEditVo 计划编辑对象
     * @param oldPlanManage      当前数据库计划信息
     */
    private void changeState(CoPlanManageEditVo coPlanManageEditVo, CoPlanManage oldPlanManage, SecurityUserInfo user) {
        // 保存状态流转记录
        if (!coPlanManageEditVo.getState().equals(oldPlanManage.getState())) {
            // 新增新的状态
            CoPlanStateLog coPlanStateLog = new CoPlanStateLog();
            coPlanStateLog.setPlanId(coPlanManageEditVo.getPlanId());
            coPlanStateLog.setPlanState(coPlanManageEditVo.getState());
            coPlanStateLog.setCreateBy(user.getUserId());
            coPlanStateLog.setOrgId(user.getOrgId());
            coPlanStateLog.setTenantId(user.getTenantId());
            coPlanStateLogService.savePlanStateLog(coPlanStateLog);
            //增加状态流转记录
            Map<String, String> planStateMap = DictUtils.selectDictByType(DictDataEnum.PLAN_STATE.getDictType());
            String content = StrFormatter.format(PlanContants.STATE_CHANGE, user.getRealName(),
                    planStateMap.get(String.valueOf(oldPlanManage.getState())),
                    planStateMap.get(String.valueOf(coPlanManageEditVo.getState())));
            addComment(coPlanManageEditVo.getPlanId(), content, user);
            CoPlanManage coPlanManage = BeanUtil.copyProperties(coPlanManageEditVo, CoPlanManage.class);
            setActualTimeByState(coPlanManage, oldPlanManage, oldPlanManage.getUpdateTime());
            this.updateById(coPlanManage);
        }
    }

    /**
     * 根据状态设置计划的实际和结束时间
     *
     * @param newPlanManage 新计划
     * @param oldPlanManage 旧计划
     * @param now           当前时间
     */
    public void setActualTimeByState(CoPlanManage newPlanManage, CoPlanManage oldPlanManage, Date now) {
        Integer newState = newPlanManage.getState();
        Integer oldSate = oldPlanManage.getState();
        if (newState.equals(oldSate)) {
            return;
        }
        // 如果老状态为未开始且为空，设置计划实际开始时间
        if (Objects.isNull(oldPlanManage.getActualStartTime()) && (newState.equals(PlanStateEnum.DOING.getValue())
                || newState.equals(PlanStateEnum.FINISHED.getValue()))) {
            newPlanManage.setActualStartTime(now);
        }
        // 如果老状态为已完成/已关闭，清空实际结束时间
        if (oldSate.equals(PlanStateEnum.FINISHED.getValue())) {
            newPlanManage.setActualEndTime(null);
        }
        // 如果新状态为已完成，设置计划实际结束时间
        if (newState.equals(PlanStateEnum.FINISHED.getValue())) {
            newPlanManage.setActualEndTime(now);
        }
    }

    /**
     * 发送新计划消息
     *
     * @param coPlanManage 计划
     * @param participants 参与者
     */
    public void sendNewPlanMessage(CoPlanManage coPlanManage, List<CoPlanParticipants> participants, Long mainUserId) {
        if (Objects.isNull(coPlanManage) || CollUtil.isEmpty(participants)) {
            return;
        }
        // 获取计划消息接收人参数（0：参与人，1：抄送人，2：负责人）
        SysParamSetting paramSettingValue = sysParamSettingService.getParamSettingValue(SysParamKeyEnum.PLAN_MSG_RECEIVE.getParamKey());
        String paramValue = paramSettingValue.getParamValue();
        if (StringUtils.isBlank(paramValue)) {
            return;
        }
        List<Integer> receiveTypeList = Arrays.stream(paramValue.split(StrPool.COMMA)).map(Integer::parseInt).collect(Collectors.toList());
        // 通过系统参数筛选参与人
        List<CoPlanParticipants> receiveParticipants = participants.stream().filter(p -> receiveTypeList.contains(p.getType())).collect(Collectors.toList());
        // 通过优先级去重
        List<CoPlanParticipants> deduplicateParticipants = deduplicateByPriority(receiveParticipants);
        // 按照计划分组
        Map<Integer, List<CoPlanParticipants>> participantTypeMap = deduplicateParticipants.stream().collect(Collectors.groupingBy(CoPlanParticipants::getType));
        // 计划创建人赋名称
        List<Long> userRealNameIds = new ArrayList<>();
        userRealNameIds.add(coPlanManage.getCreateBy());
        userRealNameIds.add(mainUserId);
        Map<Long, String> userIdNameMap = sysUserQueryService.getUserIdNameMapByUserIds(userRealNameIds);
        // 创建人名称
        String createUserName = userIdNameMap.get(coPlanManage.getCreateBy());
        // 负责人名称
        String mainUserName = userIdNameMap.get(mainUserId);
        for (Map.Entry<Integer, List<CoPlanParticipants>> entry : participantTypeMap.entrySet()) {
            Integer type = entry.getKey();
            Set<Long> userIds = entry.getValue().stream().map(CoPlanParticipants::getUserId).collect(Collectors.toSet());
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            messageJumpParamVos.add(new MessageJumpParamVo(coPlanManage.getPlanId(), BizSourceBillTypeEnum.PLAN_MANAGE.getValue(), coPlanManage.getPlanCode(),
                    coPlanManage.getCreateBy()));
            Object[] contentParams;
            // 消息体占位符
            if (ParticipantTypeEnum.JOIN.getValue().equals(type)) {
                contentParams = new Object[]{mainUserName, coPlanManage.getPlanCode(), coPlanManage.getTitle()};
            } else {
                contentParams = new Object[]{createUserName, coPlanManage.getPlanCode(), coPlanManage.getTitle()};
            }
            MessagePushParam pushParam = new MessagePushParam(userIds, coPlanManage.getTenantId(), coPlanManage.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            ParticipantTypeEnum participantTypeEnum = ParticipantTypeEnum.getByValue(type);
            MessageKeyEnum messageKeyEnum = switch (participantTypeEnum) {
                case MAIN -> MessageKeyEnum.NEW_PLAN_MSG_MAIN;
                case JOIN -> MessageKeyEnum.NEW_PLAN_MSG_JOIN;
                case REMIND -> MessageKeyEnum.NEW_PLAN_MSG_REMIND;
                case ALL -> throw new ServiceException(CoErrorCode.E71708);
            };
            MessagePushUtil.asyncPushMessage(messageKeyEnum, pushParam);
        }
    }

    /**
     * 负责人和参与人和抄送人重复时，只发一条消息。
     * 去重优先级：负责人＞参与人＞抄送人
     *
     * @param participants 参与人集合
     * @return {@link List }<{@link CoPlanParticipants }>
     */
    public static List<CoPlanParticipants> deduplicateByPriority(List<CoPlanParticipants> participants) {
        if (CollUtil.isEmpty(participants)) {
            return participants;
        }
        // 定义优先级映射：数值越小优先级越高
        Map<Integer, Integer> priorityMap = new HashMap<>();
        priorityMap.put(2, 0); // 负责人-最高
        priorityMap.put(0, 1); // 参与人-中
        priorityMap.put(1, 2); // 抄送人-最低

        return participants.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(
                                CoPlanParticipants::getUserId,
                                p -> p,
                                (p1, p2) -> priorityMap.get(p1.getType()) < priorityMap.get(p2.getType()) ? p1 : p2
                        ),
                        map -> new ArrayList<>(map.values())
                ));
    }

    /**
     * 计划编辑执行
     *
     * @param coPlanManageEditVo 计划编辑对象
     */
    private CoPlanManageEditVo doEdit(CoPlanManageEditVo coPlanManageEditVo, SecurityUserInfo user) {
        // 原来的参与人
        List<CoPlanParticipants> oldPlanParticipants = coPlanParticipantsService
                .selectListByPlanIds(List.of(coPlanManageEditVo.getPlanId()), ParticipantTypeEnum.ALL.getValue(), user.getOrgId());
        List<Long> userIds = oldPlanParticipants.stream().filter(p -> !(p.getType().equals(ParticipantTypeEnum.REMIND.getValue())))
                .map(CoPlanParticipants::getUserId).distinct().collect(Collectors.toList());
        // 判断权限
        BizOrderPreBatchAuthorizeVo preAuthorizeVo = new BizOrderPreBatchAuthorizeVo();
        userIds.add(coPlanManageEditVo.getCreateBy());
        preAuthorizeVo.setCreateByList(userIds);
        Integer checkOperation = preAuthorizeService.checkOperation(preAuthorizeVo);
        if (checkOperation.equals(NumberConstants.INTEGER_TWO)) {
            throw new ServiceException(CoErrorCode.E71709);
        }
        //保存计划基本信息
        CoPlanManage coPlanManage = new CoPlanManage();
        BeanUtil.copyProperties(coPlanManageEditVo, coPlanManage);
        // 格式化周期
        if (Objects.nonNull(coPlanManage.getCycleTime()) && Objects.nonNull(coPlanManage.getCycleType())) {
            formatCycleTime(coPlanManage);
        }
        baseMapper.updateById(coPlanManage);
        // 新的计划参与人
        List<CoPlanParticipants> newPlanParticipants = coPlanManageEditVo.getPlanParticipants();
        //删除原关键结果信息
        coPlanKeyResultsService.deleteByPlanIds(Lists.newArrayList(coPlanManageEditVo.getPlanId()));
        //保存关键结果信息
        saveBatchKeyResults(coPlanManageEditVo.getKeyResults(), coPlanManage.getPlanId(), user);
        // 保存文件关联关系
        sysFileService.updateFileRelated(coPlanManageEditVo.getFileReq(), coPlanManage.getPlanId());
        // 更新参与人并发送消息
        updateParticipants(coPlanManage, oldPlanParticipants, newPlanParticipants, user);
        return coPlanManageEditVo;
    }

    /**
     * 比较新旧参与人列表，处理数据变更，并发送消息的新增参与人列表
     *
     * @param coPlanManage        修改后的计划信息
     * @param oldPlanParticipants 旧参与人信息
     * @param newPlanParticipants 新参与人信息
     * @param user                当前用户信息
     */
    public void updateParticipants(CoPlanManage coPlanManage, List<CoPlanParticipants> oldPlanParticipants,
                                   List<CoPlanParticipants> newPlanParticipants, SecurityUserInfo user) {
        // 1.提取旧列表用户ID集合（用于快速查找）
        Set<Long> oldUserIds = oldPlanParticipants.stream()
                .map(CoPlanParticipants::getUserId)
                .collect(Collectors.toSet());
        // 2.找出需要删除的参与人（在旧列表但不在新列表）
        List<Long> toDeleteIds = oldPlanParticipants.stream()
                .filter(op -> newPlanParticipants.stream()
                        .noneMatch(np -> np.getUserId().equals(op.getUserId()) && np.getType().equals(op.getType())))
                .map(CoPlanParticipants::getId)
                .collect(Collectors.toList());
        // 3.找出需要新增的参与人（在新列表但不在旧列表）
        List<CoPlanParticipants> toAdd = newPlanParticipants.stream()
                .filter(np -> oldPlanParticipants.stream()
                        .noneMatch(op -> op.getUserId().equals(np.getUserId()) && op.getType().equals(np.getType())))
                .collect(Collectors.toList());
        // 4.保存/删除数据库记录（此处省略具体持久化操作）
        coPlanParticipantsService.removeByIds(toDeleteIds);
        coPlanParticipantsService.saveParticipant(toAdd, coPlanManage.getPlanId(), user);
        // 5.过滤真正需要发消息的新增参与人（排除旧列表中已存在的用户）
        List<CoPlanParticipants> newMessageRecipients = toAdd.stream()
                .filter(p -> !oldUserIds.contains(p.getUserId()))
                .collect(Collectors.toList());
        // 6.获取计划负责人
        CoPlanParticipants mainParticipant = newPlanParticipants.stream().filter(p -> ParticipantTypeEnum.MAIN.getValue().equals(p.getType()))
                .findFirst().orElseThrow(() -> new ServiceException(CoErrorCode.E71707));
        // 7.发送消息
        sendNewPlanMessage(coPlanManage, newMessageRecipients, mainParticipant.getUserId());
    }

    /**
     * 计划删除接口
     *
     * @param deleteVo 计划删除vo
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(CoPlanDeleteVo deleteVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<Long> planIds = deleteVo.getPlanIds();
        if (CollUtil.isEmpty(planIds) || Objects.isNull(deleteVo.getType())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long orgId = user.getOrgId();
        // 删除类型 0：仅删除当前计划 1：删除当前计划及所有子计划
        if (deleteVo.getType().equals(NumberConstants.ZERO)) {
            List<CoPlanManage> coPlanManages = baseMapper.selectList(new LambdaQueryWrapper<CoPlanManage>()
                    .in(CoPlanManage::getPlanId, planIds)
                    .eq(CoPlanManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(CoPlanManage::getOrgId, orgId));
            List<Long> createUserIds = coPlanManages.stream().map(CoPlanManage::getCreateBy).distinct().toList();
            // 判断权限
            BizOrderPreBatchAuthorizeVo preAuthorizeVo = new BizOrderPreBatchAuthorizeVo();
            preAuthorizeVo.setCreateByList(createUserIds);
            Integer checkOperation = preAuthorizeService.checkOperation(preAuthorizeVo);
            if (checkOperation >= NumberConstants.ONE) {
                return BaseResult.ofFail(CoErrorCode.ONLY_THE_CREATOR_AND_THEIR_SUPERVISOR_CAN_DELETE);
            }
            // 删除参与人关联
            coPlanParticipantsService.deleteByPlanIds(planIds, orgId);
            // 清空所有的子计划的父id
            baseMapper.updateSubPlanParentIds(planIds, orgId);
            // 删除计划状态记录表
            coPlanStateLogService.deleteByPlanIds(planIds, orgId);
            // 删除计划评论和动态
            coPlanCommentService.deleteByPlanIds(planIds);
            // 删除计划附件关系表信息
            sysFileService.deleteFileByObjIds(planIds);
            // 删除关联的关键结果
            coPlanKeyResultsService.deleteByPlanIds(planIds);
            // 删除计划与会议/任务关联
            collaborativeOfficeService.deleteBatchByObjectIdAndType(planIds, CoRelationTypeEnum.PLAN.getVal());
            // 删除当前计划
            baseMapper.removePlanDatas(planIds);
        } else {
            // 获取当前计划及子计划
            List<CoPlanManage> planAndSub = baseMapper.getPlanAndSubByPlanIds(planIds, orgId);
            List<Long> createUserIds = planAndSub.stream().map(CoPlanManage::getCreateBy).distinct().collect(Collectors.toList());
            // 判断权限
            BizOrderPreBatchAuthorizeVo preAuthorizeVo = new BizOrderPreBatchAuthorizeVo();
            preAuthorizeVo.setCreateByList(createUserIds);
            Integer checkOperation = preAuthorizeService.checkOperation(preAuthorizeVo);
            if (checkOperation >= NumberConstants.ONE) {
                return BaseResult.ofFail(CoErrorCode.ONLY_THE_CREATOR_AND_THEIR_SUPERVISOR_CAN_DELETE);
            }
            List<Long> allPlanIds = planAndSub.stream().map(CoPlanManage::getPlanId).toList();
            // 删除所有子计划的参与人关联包含自身
            baseMapper.deleteAllSubPlanParticipant(planIds, orgId);
            // 删除计划状态记录表
            coPlanStateLogService.deleteByPlanIds(allPlanIds, orgId);
            // 删除计划评论和动态
            coPlanCommentService.deleteByPlanIds(allPlanIds);
            // 删除计划附件关系表信息
            sysFileService.deleteFileByObjIds(allPlanIds);
            // 删除关联的关键结果
            coPlanKeyResultsService.deleteByPlanIds(allPlanIds);
            // 删除计划与会议/任务关联
            collaborativeOfficeService.deleteBatchByObjectIdAndType(planIds, CoRelationTypeEnum.PLAN.getVal());
            // 删除所有子计划包含自身
            baseMapper.deleteAllSubPlans(planIds, orgId);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 查询可选择的父计划列表
     *
     * @param req 查询参数
     * @return 父计划列表
     */
    public BaseResult<Page<CoPlanManagePageRespVo>> parentPlanPage(CoPlanManagePageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(req, user);
        req.setCategory(0);
        req.setTab(TeamTypeEnum.TERM.getType());
        req.setStates(Lists.newArrayList(PlanStateEnum.PENDING.getValue(), PlanStateEnum.DOING.getValue(), PlanStateEnum.FINISHED.getValue()));
        CoPlanManage currentPlanManage = this.getById(req.getPlanId());
        // 1：第一季度，2：第二季度，3：第三季度，4：第四季度
        List<Integer> cycleTypes = Lists.newArrayList(1, 2, 3, 4);
        if (cycleTypes.contains(currentPlanManage.getCycleType())) {
            req.setCycleType(NumberConstants.INTEGER_ONE);
        } else {
            req.setCycleType(currentPlanManage.getCycleType());
        }
        Page<CoPlanManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoPlanManagePageRespVo> result = baseMapper.parentPlanPage(req, page);
        List<CoPlanManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询可选择的子计划列表
     *
     * @param req 查询参数
     * @return 子计划列表
     */
    public BaseResult<Page<CoPlanManagePageRespVo>> subPlanPage(CoPlanManagePageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(req, user);
        req.setCategory(NumberConstants.INTEGER_ZERO);
        req.setTab(TeamTypeEnum.TERM.getType());
        req.setStates(Lists.newArrayList(PlanStateEnum.PENDING.getValue(), PlanStateEnum.DOING.getValue(), PlanStateEnum.FINISHED.getValue()));
        CoPlanManage currentPlanManage = this.getById(req.getPlanId());
        // 1：第一季度，2：第二季度，3：第三季度，4：第四季度
        List<Integer> cycleTypes = Lists.newArrayList(1, 2, 3, 4);
        if (cycleTypes.contains(currentPlanManage.getCycleType())) {
            req.setCycleType(NumberConstants.INTEGER_FOUR);
        } else {
            req.setCycleType(currentPlanManage.getCycleType());
        }
        Page<CoPlanManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoPlanManagePageRespVo> result = baseMapper.subPlanPage(req, page);
        List<CoPlanManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 协同管理-协同办公外部模块查询关联计划信息
     *
     * @param req 查询参数
     * @return 计划列表
     */
    public BaseResult<Page<CoPlanManagePageRespVo>> cooperatePlan(CoCooperatePlanPageReqVo req) {
        if (req.getId() != null && req.getId() != 0L) {
            SecurityUserInfo user = SecurityUtil.getUser();
            Page<CoPlanManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
            Page<CoPlanManagePageRespVo> result = baseMapper.cooperatePlanPage(page, req);
            List<CoPlanManagePageRespVo> records = result.getRecords();
            if (CollUtil.isNotEmpty(records)) {
                handleData(records, user);
            }
            return BaseResult.ofSuccess(result);
        } else {
            return BaseResult.ofFail(FmsErrorCode.COLLECTION_PARAM_ERROR);
        }
    }

    /**
     * 动态数据权限-参与人信息
     *
     * @param pageReqVo 分页查询
     * @return 动态漏斗
     */
    public BaseResult<CoPlanManageFunnelRespVo> funnel(CoPlanManagePageReqVo pageReqVo) {
        CoPlanManageFunnelRespVo result = new CoPlanManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        // 查询所有的参与人
        List<CoPlanParticipants> participants = baseMapper.planParticipantFunnel(pageReqVo);
        if (CollUtil.isNotEmpty(participants)) {
            Map<Integer, List<CoPlanParticipants>> participantMap = participants.stream()
                    .collect(Collectors.groupingBy(CoPlanParticipants::getType));
            for (Map.Entry<Integer, List<CoPlanParticipants>> entry : participantMap.entrySet()) {
                List<CoPlanParticipants> value = entry.getValue();
                ParticipantTypeEnum participantTypeEnum = ParticipantTypeEnum.getByValue(entry.getKey());
                switch (participantTypeEnum) {
                    case MAIN -> {
                        List<DownListVo> mainList = generateDownList(value, CoPlanParticipants::getUserId, CoPlanParticipants::getUserName);
                        result.setMainFunnel(mainList);
                    }
                    case JOIN -> {
                        List<DownListVo> joinList = generateDownList(value, CoPlanParticipants::getUserId, CoPlanParticipants::getUserName);
                        result.setJoinFunnel(joinList);
                    }
                    case REMIND -> {
                        List<DownListVo> remindList = generateDownList(value, CoPlanParticipants::getUserId, CoPlanParticipants::getUserName);
                        result.setRemindFunnel(remindList);
                    }
                    default -> throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
            }
        }
        // 查询计划创建人
        List<DownListVo> createByFunnel = baseMapper.planCreateByFunnel(pageReqVo);
        result.setCreateByFunnel(createByFunnel);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 计划管理-查询计划动态评论信息
     *
     * @param planId 计划id
     * @return 动态信息
     */
    public BaseResult<List<CoPlanComment>> getCommentByPlanId(Long planId) {
        List<CoPlanComment> result = coPlanCommentService.list(new LambdaQueryWrapper<CoPlanComment>()
                .eq(CoPlanComment::getPlanId, planId)
                .orderByDesc(CoPlanComment::getCreateTime));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增计划动态评论信息
     *
     * @param commentVo 动态信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> commentInsert(CoPlanCommentVo commentVo) {
        //保存动态评论信息
        SecurityUserInfo user = SecurityUtil.getUser();
        CoPlanComment comment = new CoPlanComment();
        BeanUtils.copyProperties(commentVo, comment);
        comment.setId(IdWorker.getId());
        comment.setCreateBy(user.getUserId());
        comment.setCreateTime(new Date());
        comment.setTenantId(user.getTenantId());
        coPlanCommentService.save(comment);
        //保存动态评论关联人员信息
        List<Long> userIds = commentVo.getUserIds();
        List<CoPlanCommentUser> coPlanCommentUsers = new ArrayList<>();
        for (Long userId : userIds) {
            CoPlanCommentUser commentUser = new CoPlanCommentUser();
            commentUser.setCommentId(comment.getId());
            commentUser.setUserId(userId);
            commentUser.setCreateBy(user.getUserId());
            commentUser.setCreateTime(new Date());
            commentUser.setTenantId(user.getTenantId());
            coPlanCommentUsers.add(commentUser);
        }
        coPlanCommentUserService.saveBatch(coPlanCommentUsers);
        return BaseResult.ofSuccess(comment.getId());
    }

    /**
     * 批量删除评论信息
     *
     * @param id 评论id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> commentDelete(Long id) {
        //校验删除评论是否有权限
        CoPlanComment comment = coPlanCommentService.getById(id);
        if (!comment.getCreateBy().equals(SecurityUtil.getUser().getUserId())) {
            throw new ServiceException(CoErrorCode.E71704);
        }
        List<CoPlanComment> allChildrenData = getAllChildren(id);
        allChildrenData.add(comment);
        coPlanCommentService.removeBatchByIds(allChildrenData);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取所有子评论信息
     *
     * @param parentId 父id
     * @return 所有子评论信息
     */
    public List<CoPlanComment> getAllChildren(Long parentId) {
        List<CoPlanComment> children = coPlanCommentService.list(new LambdaQueryWrapper<CoPlanComment>().eq(CoPlanComment::getParentId, parentId));
        List<CoPlanComment> allChildren = new ArrayList<>();
        for (CoPlanComment child : children) {
            allChildren.add(child);
            allChildren.addAll(getAllChildren(child.getId()));
        }
        return allChildren;
    }

    /**
     * 获取所有子计划数量
     *
     * @param planId 计划id
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> selectAllSubPlanCount(Long planId) {
        if (Objects.isNull(planId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(baseMapper.selectAllSubPlanCount(planId, user.getOrgId()));
    }

    /**
     * 查询子计划信息
     *
     * @param reqVo 计划id
     * @return 子计划信息
     */
    public BaseResult<List<CoPlanManagePageRespVo>> getSubPlanByPlanId(CoPlanManageListReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        List<CoPlanManagePageRespVo> pageRespVos = baseMapper.selectFirstSubPlan(reqVo);
        if (CollUtil.isNotEmpty(pageRespVos)) {
            handlePageMainNames(pageRespVos, user.getOrgId());
        }
        return BaseResult.ofSuccess(pageRespVos);
    }

    public BaseResult<List<DownListVo>> getSubPlanMainFunnel(CoPlanManageListReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        List<DownListVo> mainFunnel = baseMapper.selectFirstSubPlanMainFunnel(reqVo);
        return BaseResult.ofSuccess(mainFunnel);
    }

    public void saveBatchKeyResults(List<CoPlanKeyResults> coPlanKeyResults, Long planId, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(coPlanKeyResults)) {
            for (CoPlanKeyResults keyResult : coPlanKeyResults) {
                keyResult.setId(IdWorker.getId());
                keyResult.setPlanId(planId);
                keyResult.setCreateBy(user.getUserId());
                keyResult.setCreateTime(new Date());
                keyResult.setTenantId(user.getTenantId());
            }
            coPlanKeyResultsService.saveBatch(coPlanKeyResults);
        }
    }

    public BaseResult<Page<CoPlanManagePageRespVo>> unrelatedPlan(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        Page<CoPlanManagePageRespVo> pageRespVoPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        CoPlanManagePageReqVo pageReqVo = new CoPlanManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        if (StrUtil.isNotEmpty(reqVo.getKeyword())) {
            pageReqVo.setKeyword(reqVo.getKeyword());
        }
        if (CollUtil.isNotEmpty(relationIds)) {
            pageReqVo.setExcludePlanIds(Lists.newArrayList(relationIds));
        }
        Page<CoPlanManagePageRespVo> result = baseMapper.unrelatedPage(pageRespVoPage, pageReqVo);
        List<CoPlanManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<CoPlanManagePageRespVo>> relatedPlan(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        if (CollUtil.isEmpty(relationIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoPlanManagePageReqVo pageReqVo = new CoPlanManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        pageReqVo.setPlanIds(Lists.newArrayList(relationIds));
        List<CoPlanManagePageRespVo> result = baseMapper.relatedList(pageReqVo);
        if (CollUtil.isNotEmpty(result)) {
            handlePageMainNames(result, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取计划分类数量信息
     *
     * @return {@link BaseResult }<{@link CoPlanCountRespVo }>
     */
    public BaseResult<CoPlanCountRespVo> planCount(CoPlanManagePageReqVo pageReqVo, HttpServletRequest request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        // 全部统计：5待处理的 6进行中的
        pageReqVo.setStates(Lists.newArrayList(5, 6));
        // 计划分类 计划分类 0：全部 1：我负责的 2我参与的 3我创建的 4抄送我的 5未开始的 6进行中的 7已完成的 9已取消的
        // 全部计划
        CompletableFuture<Long> totalFuture = createCountFuture(pageReqVo, user, 0, request);
        CompletableFuture<Long> mainFuture;
        CompletableFuture<Long> joinFuture;
        CompletableFuture<Long> createFuture;
        CompletableFuture<Long> remindFuture;
        if (pageReqVo.getTab().equals(TeamTypeEnum.PERSONAL.getType())) {
            // 我负责的
            mainFuture = createCountFuture(pageReqVo, user, 1, request);
            // 我参与的
            joinFuture = createCountFuture(pageReqVo, user, 2, request);
            // 我创建的
            createFuture = createCountFuture(pageReqVo, user, 3, request);
            // 抄送我的
            remindFuture = createCountFuture(pageReqVo, user, 4, request);
        } else {
            mainFuture = null;
            joinFuture = null;
            createFuture = null;
            remindFuture = null;
        }
        // 未开始的
        CompletableFuture<Long> noStartFuture = createCountFutureWithNullStates(pageReqVo, user, 5, request);
        // 进行中的
        CompletableFuture<Long> doingFuture = createCountFutureWithNullStates(pageReqVo, user, 6, request);
        // 已完成的
        CompletableFuture<Long> finishFuture = createCountFutureWithNullStates(pageReqVo, user, 7, request);
        // 已取消的
        CompletableFuture<Long> closeFuture = createCountFutureWithNullStates(pageReqVo, user, 9, request);
        List<CompletableFuture<?>> futuresList = new ArrayList<>();
        futuresList.add(totalFuture);
        futuresList.add(noStartFuture);
        futuresList.add(doingFuture);
        futuresList.add(finishFuture);
        futuresList.add(closeFuture);
        if (mainFuture != null) {
            futuresList.add(mainFuture);
        }
        if (joinFuture != null) {
            futuresList.add(joinFuture);
        }
        if (createFuture != null) {
            futuresList.add(createFuture);
        }
        if (remindFuture != null) {
            futuresList.add(remindFuture);
        }
        CompletableFuture<?>[] futuresArray = futuresList.toArray(new CompletableFuture[0]);
        // 获取全部采购订单数据
        CompletableFuture<Void> allFuturesCombined = CompletableFuture.allOf(futuresArray);
        // 使用 thenApply 组合结果
        CompletableFuture<CoPlanCountRespVo> combinedFuture = allFuturesCombined.thenApply(v -> {
            CoPlanCountRespVo result = new CoPlanCountRespVo();
            try {
                result.setTotal(totalFuture.join());
                result.setPendingNum(noStartFuture.join());
                result.setDoingNum(doingFuture.join());
                result.setFinishNum(finishFuture.join());
                result.setCloseNum(closeFuture.join());
                if (mainFuture != null) {
                    result.setMainNum(mainFuture.get());
                }
                if (joinFuture != null) {
                    result.setJoinNum(joinFuture.get());
                }
                if (createFuture != null) {
                    result.setCreateNum(createFuture.get());
                }
                if (remindFuture != null) {
                    result.setRemindNum(remindFuture.get());
                }
            } catch (InterruptedException | ExecutionException e) {
                // 转换为运行时异常，由外层处理
                throw new CompletionException(e);
            }
            return result;
        });
        CoPlanCountRespVo finalResult;
        try {
            finalResult = combinedFuture.get();
        } catch (InterruptedException | ExecutionException | CompletionException e) {
            log.error("计划统计失败", e);
            return BaseResult.ofFail(CoErrorCode.PLAN_COUNT_ERROR);
        }
        return BaseResult.ofSuccess(finalResult);
    }

    /**
     * 创建带有指定category的CountFuture
     *
     * @param originalVo 查询请求对象
     * @param user       当前登录用户信息
     * @param category   计划分类
     * @return {@link CompletableFuture }<{@link Long }>
     */
    private CompletableFuture<Long> createCountFuture(CoPlanManagePageReqVo originalVo,
                                                      SecurityUserInfo user,
                                                      Integer category, HttpServletRequest request) {
        CoPlanManagePageReqVo reqVo = new CoPlanManagePageReqVo();
        BeanUtil.copyProperties(originalVo, reqVo);
        reqVo.setCategory(category);
        return countThread(reqVo, user, request);
    }

    /**
     * 创建带有null states和指定category的CountFuture
     *
     * @param originalVo 查询请求对象
     * @param user       当前登录用户信息
     * @param category   计划分类
     * @return {@link CompletableFuture }<{@link Long }>
     */
    private CompletableFuture<Long> createCountFutureWithNullStates(CoPlanManagePageReqVo originalVo,
                                                                    SecurityUserInfo user,
                                                                    Integer category, HttpServletRequest request) {
        CoPlanManagePageReqVo reqVo = new CoPlanManagePageReqVo();
        BeanUtil.copyProperties(originalVo, reqVo);
        reqVo.setStates(null);
        reqVo.setCategory(category);
        return countThread(reqVo, user, request);
    }

    /**
     * 多线程获取并统计
     *
     * @param pageReqVo 请求参数
     * @param user      用户信息
     * @return {@link CompletableFuture }<{@link Long }>
     */
    private CompletableFuture<Long> countThread(CoPlanManagePageReqVo pageReqVo, SecurityUserInfo user, HttpServletRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HuakeRequestContextHolder.setContext(request);
                HuakeSecurityContextHolder.setContext(user);
                return baseMapper.countAllPermission(pageReqVo);
            } finally {
                HuakeSecurityContextHolder.clearContext();
                HuakeRequestContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
    }

    /**
     * 计划管理-获取计划分类数量信息
     *
     * @return 获取计划分类数量信息
     */
    public BaseResult<CoPlanRelatedCountRespVo> planRelatedCount(Long planId) {
        CoPlanRelatedCountRespVo coPlanRelatedCountRespVo = new CoPlanRelatedCountRespVo();
        // 动态评论数量
        coPlanRelatedCountRespVo.setCommentNum(coPlanCommentService.selectCommentCountByPlanId(planId));
        // 子计划数量
        coPlanRelatedCountRespVo.setSubPlanNum(baseMapper.selectFirstSubPlanCount(planId));
        // 会议数量
        CoRelationReqVo meetingReqVo = new CoRelationReqVo();
        meetingReqVo.setObjectId(planId);
        meetingReqVo.setObjectType(CoRelationTypeEnum.PLAN.getVal());
        meetingReqVo.setRelationType(CoRelationTypeEnum.MEETING.getVal());
        coPlanRelatedCountRespVo.setConferenceNum(collaborativeOfficeService.getCountByRelationReqVo(meetingReqVo));
        // 计划数量
        CoRelationReqVo planReqVo = new CoRelationReqVo();
        planReqVo.setObjectId(planId);
        planReqVo.setObjectType(CoRelationTypeEnum.PLAN.getVal());
        planReqVo.setRelationType(CoRelationTypeEnum.TASK.getVal());
        coPlanRelatedCountRespVo.setTaskNum(collaborativeOfficeService.getCountByRelationReqVo(planReqVo));
        // 附件数量
        coPlanRelatedCountRespVo.setFileNum(fileRelatedSearchService.getFileCountByObjectId(planId, FileObjTypeEnum.PLAN_MANAGE.getObjType()));
        // 关键结果数量
        coPlanRelatedCountRespVo.setKeyResultNum(coPlanKeyResultsService.selectKeyResultCountByPlanId(planId));
        return BaseResult.ofSuccess(coPlanRelatedCountRespVo);
    }

    /**
     * 计划状态变更
     *
     * @param planId 计划id
     * @param state  是否启用
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> state(Long planId, Integer state) {
        if (Objects.isNull(state) || Boolean.TRUE.equals(!PlanStateEnum.checkValue(state))) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        CoPlanManage plan = this.getById(planId);
        if (Objects.isNull(plan)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        BaseResult<Object> baseResult = checkPlanState(plan.getState(), state);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Date now = new Date();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 判断权限
        List<CoPlanParticipants> oldPlanParticipants = coPlanParticipantsService
                .selectListByPlanIds(List.of(planId), ParticipantTypeEnum.ALL.getValue(), user.getOrgId());
        List<Long> userIds = oldPlanParticipants.stream().filter(p -> !(p.getType().equals(ParticipantTypeEnum.REMIND.getValue())))
                .map(CoPlanParticipants::getUserId).distinct().collect(Collectors.toList());
        BizOrderPreBatchAuthorizeVo preAuthorizeVo = new BizOrderPreBatchAuthorizeVo();
        userIds.add(plan.getCreateBy());
        preAuthorizeVo.setCreateByList(userIds);
        Integer checkOperation = preAuthorizeService.checkOperation(preAuthorizeVo);
        if (checkOperation.equals(NumberConstants.INTEGER_TWO)) {
            return BaseResult.ofFail(CoErrorCode.NO_PERMISSION_TO_SWITCH_PLAN_STATUS);
        }
        // 新增新的状态
        addStateLog(planId, state, user);
        // 增加动态信息
        Map<String, String> planStateMap = DictUtils.selectDictByType(DictDataEnum.PLAN_STATE.getDictType());
        String content = StrFormatter.format(PlanContants.STATE_CHANGE, user.getRealName(),
                planStateMap.get(String.valueOf(plan.getState())),
                planStateMap.get(String.valueOf(state)));
        addComment(planId, content, user);
        // 修改计划
        CoPlanManage updatePlanManage = BeanUtil.copyProperties(plan, CoPlanManage.class);
        updatePlanManage.setState(state);
        Integer planProgress = getPlanProgress(state);
        if (Objects.nonNull(planProgress)) {
            updatePlanManage.setProgress(planProgress);
        }
        setActualTimeByState(updatePlanManage, plan, now);
        this.updateById(updatePlanManage);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取计划进度
     *
     * @param state 计划状态
     * @return {@link Integer }
     */
    private Integer getPlanProgress(Integer state) {
        if (PlanStateEnum.FINISHED.getValue().equals(state)) {
            return NumberConstants.ONE_HUNDRED;
        }
        return null;
    }

    /**
     * 绑定父计划
     *
     * @param planId   计划id
     * @param parentId 父计划id
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> parentPlanBind(Long planId, Long parentId) {
        //计划校验
        CoPlanManage coPlanManage = this.getById(planId);
        if (Objects.isNull(coPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        if (coPlanManage.getState().equals(PlanStateEnum.CLOSED.getValue())) {
            return BaseResult.ofFail(CoErrorCode.CANCEL_NOT_ALLOW_COOPERATE);
        }
        CoPlanManage parentPlanManage = this.getById(parentId);
        if (Objects.isNull(parentPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PARENT_PLAN_NOT_EXIST);
        }
        if (parentPlanManage.getState().equals(PlanStateEnum.CLOSED.getValue())) {
            return BaseResult.ofFail(CoErrorCode.NOT_ALLOW_COOPERATE_CANCEL);
        }
        BaseResult<Object> baseResult = checkParentPlan(planId, parentId, coPlanManage.getOrgId());
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 绑定父计划
        this.update(new LambdaUpdateWrapper<CoPlanManage>()
                .set(CoPlanManage::getParentPlanId, parentId)
                .eq(CoPlanManage::getPlanId, planId));
        return BaseResult.ofSuccess();
    }

    /**
     * 检查父计划是否为该计划的子计划
     *
     * @param planId   计划id
     * @param parentId 父计划id
     * @param orgId    组织id
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkParentPlan(Long planId, Long parentId, Long orgId) {
        if (baseMapper.checkParentPlan(planId, parentId, orgId) > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(CoErrorCode.SUB_PLAN_NOT_BIND_PARENT_PLAN);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 解绑父计划
     *
     * @param planId   计划id
     * @param parentId 父计划id
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> parentPlanUnBind(Long planId, Long parentId) {
        //计划校验
        CoPlanManage coPlanManage = this.getById(planId);
        if (Objects.isNull(coPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        CoPlanManage coSubPlanManage = this.getById(parentId);
        if (Objects.isNull(coSubPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PARENT_PLAN_NOT_EXIST);
        }
        // 只有当前计划实际关联该父计划时，才发送父计划负责人提醒。
        boolean unbound = this.update(new LambdaUpdateWrapper<CoPlanManage>()
                .set(CoPlanManage::getParentPlanId, null)
                .eq(CoPlanManage::getPlanId, planId)
                .eq(CoPlanManage::getParentPlanId, parentId));
        if (!unbound) {
            return BaseResult.ofSuccess();
        }
        collaborativeOfficeService.publishUnbindEvent(planId, CoRelationTypeEnum.PLAN.getVal(), parentId,
                CoRelationTypeEnum.PLAN.getVal());
        return BaseResult.ofSuccess();
    }

    /**
     * 子计划绑定
     *
     * @param planId    计划id
     * @param subPlanId 子计划id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> subPlanBind(Long planId, Long subPlanId) {
        //计划校验
        CoPlanManage coPlanManage = this.getById(planId);
        if (Objects.isNull(coPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        if (coPlanManage.getState().equals(PlanStateEnum.CLOSED.getValue())) {
            return BaseResult.ofFail(CoErrorCode.CANCEL_NOT_ALLOW_COOPERATE);
        }
        CoPlanManage coSubPlanManage = this.getById(subPlanId);
        if (Objects.isNull(coSubPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.SUB_PLAN_NOT_EXIST);
        }
        if (coSubPlanManage.getState().equals(PlanStateEnum.CLOSED.getValue())) {
            return BaseResult.ofFail(CoErrorCode.CANCEL_NOT_ALLOW_COOPERATE);
        }
        BaseResult<Object> baseResult = checkSubPlan(planId, subPlanId, coPlanManage.getOrgId());
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        //绑定子计划
        this.update(new LambdaUpdateWrapper<CoPlanManage>()
                .set(CoPlanManage::getParentPlanId, planId)
                .eq(CoPlanManage::getPlanId, subPlanId));
        return BaseResult.ofSuccess();
    }

    /**
     * 检查子计划是否为该计划的父计划
     *
     * @param planId    计划id
     * @param subPlanId 子计划id
     * @param orgId     组织id
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkSubPlan(Long planId, Long subPlanId, Long orgId) {
        if (baseMapper.checkSubPlan(planId, subPlanId, orgId) > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(CoErrorCode.PARENT_PLAN_NOT_BIND_SUB_PLAN);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 子计划解绑
     *
     * @param planId    计划id
     * @param subPlanId 子计划id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> subPlanUnBind(Long planId, Long subPlanId) {
        //计划校验
        CoPlanManage coPlanManage = this.getById(planId);
        if (Objects.isNull(coPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.PLAN_NOT_EXIST);
        }
        CoPlanManage coSubPlanManage = this.getById(subPlanId);
        if (Objects.isNull(coSubPlanManage)) {
            return BaseResult.ofFail(CoErrorCode.SUB_PLAN_NOT_EXIST);
        }
        // 限定当前父计划，避免错误请求解除其他父子关系并产生错误提醒。
        boolean unbound = this.update(new LambdaUpdateWrapper<CoPlanManage>()
                .set(CoPlanManage::getParentPlanId, null)
                .eq(CoPlanManage::getPlanId, subPlanId)
                .eq(CoPlanManage::getParentPlanId, planId));
        if (!unbound) {
            return BaseResult.ofSuccess();
        }
        // 父计划为发起对象、子计划为被解绑对象，监听器据此通知子计划负责人。
        collaborativeOfficeService.publishUnbindEvent(planId, CoRelationTypeEnum.PLAN.getVal(), subPlanId,
                CoRelationTypeEnum.PLAN.getVal());
        return BaseResult.ofSuccess();
    }

    /**
     * 分页查询负责人维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public Page<CoWorkHourManagerPageRespVo> pageWorkHour(Page<CoWorkHourManagerPageRespVo> page, CoWorkHourManagerReqVo req) {
        return baseMapper.pageWorkHour(page, req);
    }

    /**
     * 分页查询id下的所有计划和计划
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public Page<CoWorkItemPageRespVo> coWorkItem(Page<CoWorkItemPageRespVo> page, CoWorkItemReqVo req) {
        return baseMapper.coWorkItem(page, req);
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
        List<CoPlanManage> manages = this.list(new LambdaQueryWrapper<CoPlanManage>()
                .in(CoPlanManage::getPlanId, ids));
        for (CoPlanManage plan : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(plan.getPlanCode());
            model.setObjId(plan.getPlanId());
            codes.add(model);
        }
        return codes;
    }

    public Page<CoPlanManagePageRespVo> planDownList(CoPlanManagePageReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getStates())) {
            reqVo.setStates(Lists.newArrayList(PlanStateEnum.PENDING.getValue(), PlanStateEnum.DOING.getValue(), PlanStateEnum.FINISHED.getValue()));
        }
        return getCoPlanManagePageRespVoPage(reqVo);
    }

    public void handlePageReqVo(CoPlanManagePageReqVo pageReqVo, SecurityUserInfo user) {
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setCurrentUserId(user.getUserId());
        List<Integer> cycleTypes = pageReqVo.getCycleTypes();
        if (CollUtil.isNotEmpty(cycleTypes) && cycleTypes.contains(1)) {
            cycleTypes.addAll(Arrays.asList(2, 3, 4));
        }
        List<Long> joinIds = pageReqVo.getJoinIds();
        if (CollUtil.isNotEmpty(joinIds) && joinIds.contains(null)) {
            pageReqVo.setJoinIdsContainNull(true);
            pageReqVo.setJoinIds(joinIds.stream().filter(Objects::nonNull).collect(Collectors.toList()));
        }
        List<Long> remindIds = pageReqVo.getRemindIds();
        if (CollUtil.isNotEmpty(remindIds) && remindIds.contains(null)) {
            pageReqVo.setRemindIdsContainNull(true);
            pageReqVo.setRemindIds(remindIds.stream().filter(Objects::nonNull).collect(Collectors.toList()));
        }
    }

    /**
     * 填充其他数据
     *
     * @param records 列表数据
     * @param user    用户
     */
    private void handleData(List<CoPlanManagePageRespVo> records, SecurityUserInfo user) {
        Long orgId = user.getOrgId();
        List<Long> planIds = records.stream().map(CoPlanManagePageRespVo::getPlanId).toList();
        // 参与人
        List<CoPlanParticipants> coPlanParticipants = coPlanParticipantsService.selectListByPlanIds(planIds, ParticipantTypeEnum.ALL.getValue(), orgId);
        Map<Long, Map<Integer, List<CoPlanParticipants>>> allParticipantsMap = coPlanParticipants.stream()
                .collect(Collectors.groupingBy(CoPlanParticipants::getPlanId, Collectors.groupingBy(CoPlanParticipants::getType)));
        // 是否包含子计划
        List<Long> hasSubPlanIds = baseMapper.existSubPlanByParentPlanId(planIds, orgId);
        for (CoPlanManagePageRespVo record : records) {
            Long planId = record.getPlanId();
            record.setHasSubPlan(hasSubPlanIds.contains(planId));
            // 参与人
            if (allParticipantsMap.containsKey(planId)) {
                Map<Integer, List<CoPlanParticipants>> participantMap = allParticipantsMap.get(planId);
                // 负责人
                List<CoPlanParticipants> mainParticipants = participantMap.get(ParticipantTypeEnum.MAIN.getValue());
                Long mainUserId = mainParticipants.get(0).getUserId();
                record.setMainName(mainParticipants.get(0).getUserName());
                record.setMainId(mainUserId);
                // 参与人
                List<CoPlanParticipants> joinParticipants = participantMap.get(ParticipantTypeEnum.JOIN.getValue());
                if (CollUtil.isNotEmpty(joinParticipants)) {
                    List<Long> userIds = joinParticipants.stream().map(CoPlanParticipants::getUserId).collect(Collectors.toList());
                    List<String> userNames = joinParticipants.stream().map(CoPlanParticipants::getUserName).toList();
                    record.setJoinName(userNames);
                    record.setJoinId(userIds);
                }
                // 抄送人
                List<CoPlanParticipants> remindParticipants = participantMap.get(ParticipantTypeEnum.REMIND.getValue());
                if (CollUtil.isNotEmpty(remindParticipants)) {
                    List<Long> userIds = remindParticipants.stream().map(CoPlanParticipants::getUserId).collect(Collectors.toList());
                    List<String> userNames = remindParticipants.stream().map(CoPlanParticipants::getUserName).toList();
                    record.setRemindName(userNames);
                    record.setRemindId(userIds);
                }
            }
            //增加逾期天数
            if (Objects.nonNull(record.getPlanEndTime())) {
                record.setOverdueDays(DateUtil.between(new Date(), record.getPlanEndTime(), DateUnit.DAY, false));
            }
        }
    }

    /**
     * 填充负责人名称
     *
     * @param records 计划列表
     * @param orgId   组织id
     */
    public void handlePageMainNames(List<CoPlanManagePageRespVo> records, Long orgId) {
        List<Long> planIds = records.stream().map(CoPlanManagePageRespVo::getPlanId).toList();
        List<CoPlanParticipants> planParticipants = coPlanParticipantsService.selectListByPlanIds(planIds, ParticipantTypeEnum.MAIN.getValue(), orgId);
        Map<Long, List<CoPlanParticipants>> planParticipantsMap = planParticipants.stream().collect(Collectors.groupingBy(CoPlanParticipants::getPlanId));
        for (CoPlanManagePageRespVo planManagePageRespVo : records) {
            if (planParticipantsMap.containsKey(planManagePageRespVo.getPlanId())) {
                List<CoPlanParticipants> coPlanParticipants = planParticipantsMap.get(planManagePageRespVo.getPlanId());
                planManagePageRespVo.setMainName(coPlanParticipants.get(0).getUserName());
            }
        }
    }

    /**
     * 检查计划状态
     *
     * @param oldState 原状态
     * @param newState 新状态
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkPlanState(Integer oldState, Integer newState) {
        if (!oldState.equals(newState) && (newState.equals(PlanStateEnum.PENDING.getValue()) ||
                (newState.equals(PlanStateEnum.CLOSED.getValue()) && oldState.equals(PlanStateEnum.FINISHED.getValue()))
                || (newState.equals(PlanStateEnum.FINISHED.getValue()) && oldState.equals(PlanStateEnum.CLOSED.getValue())))) {
            return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
        }

        return BaseResult.ofSuccess();
    }

    private static void formatCycleTime(CoPlanManage base) {
        if (PerfSchemeCycleTypeEnum.MONTHLY.getVal().equals(base.getCycleType())) {
            // 月度 -> 2024年10月
            String formattedDate = DateFormatUtil.format(base.getCycleTime(), "yyyy年MM月");
            base.setCycleTimeStr(formattedDate);
        } else if (PerfSchemeCycleTypeEnum.ANNUAL.getVal().equals(base.getCycleType())) {
            // 年度 -> 2024年
            String formattedDate = DateFormatUtil.format(base.getCycleTime(), "yyyy年");
            base.setCycleTimeStr(formattedDate);
        } else {
            // 季度 -> 2024年第一季度
            String cycleType = PerfSchemeCycleTypeEnum.getDesc(base.getCycleType());
            String formattedDate = DateFormatUtil.format(base.getCycleTime(), "yyyy年" + cycleType);
            base.setCycleTimeStr(formattedDate);
        }
    }

    /**
     * 组装下拉列表
     *
     * @param list
     * @param keyExtractor
     * @param valueExtractor
     * @return {@link List }<{@link DownListVo }>
     */
    private static <T> List<DownListVo> generateDownList(
            List<T> list,
            Function<T, Long> keyExtractor,
            Function<T, String> valueExtractor) {

        // 创建 Map<Long, Set<String>> 来存储键和对应的值集合
        Map<Long, Set<String>> map = list.stream().filter(item -> Objects.nonNull(keyExtractor.apply(item)) && Objects.nonNull(valueExtractor.apply(item)))
                .collect(Collectors.groupingBy(
                        item -> Optional.ofNullable(keyExtractor.apply(item)).orElse(-1L),
                        Collectors.mapping(valueExtractor, Collectors.toSet())
                ));

        // 根据 map 构建 DownListVo 列表
        return map.entrySet().stream().filter(entry -> CollUtil.isNotEmpty(entry.getValue()))
                .flatMap(entry -> {
                    Long id = entry.getKey();
                    Set<String> values = entry.getValue();
                    if (values.size() == 1) {
                        return Stream.of(new DownListVo(id, values.iterator().next()));
                    } else {
                        return values.stream().map(name -> new DownListVo(id, name));
                    }
                })
                .collect(Collectors.toList());
    }
}
