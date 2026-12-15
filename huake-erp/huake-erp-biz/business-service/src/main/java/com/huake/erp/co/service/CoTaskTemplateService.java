package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoTaskTemplateMapper;
import com.huake.erp.co.entity.CoTaskComment;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.entity.CoTaskStateLog;
import com.huake.erp.co.entity.CoTaskTagReference;
import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.entity.CoTaskTemplateParticipant;
import com.huake.erp.co.entity.CoTaskTemplateVisible;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.co.vo.req.task.CoTaskTemplatePageReqVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageFunnelRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplatePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplateRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplateVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.contants.TaskConstants;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeCollUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.ParticipantTypeEnum;
import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import com.huake.erp.model.base.enums.TaskBaseEnum;
import com.huake.erp.model.base.enums.TaskMainTypeEnum;
import com.huake.erp.model.base.enums.TaskSourceEnum;
import com.huake.erp.model.base.enums.TaskStateEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 任务管理表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.TASK_TEMPLATE_IMAGE})
public class CoTaskTemplateService extends ServiceImpl<CoTaskTemplateMapper, CoTaskTemplate> implements IFileObjService {
    @Resource
    private CoTaskTemplateParticipantService templateParticipantService;
    @Resource
    private CoTaskManageService taskManageService;
    @Resource
    private CoTaskParticipantService taskParticipantService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private CoTaskTagService coTaskTagService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private CoTaskTagReferenceService tagReferenceService;
    @Resource
    private CoTaskTemplateVisibleService templateVisibleService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysScheduleRuleService sysScheduleRuleService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private CoTaskStateLogService coTaskStateLogService;
    @Value("${huake.erp.task.template.common.query.days:90}")
    private Integer commonDays;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 模板分类数量统计
     *
     * @return {@link BaseResult }<{@link CoTaskTemplateRespVo }>
     */
    public BaseResult<CoTaskTemplateRespVo> templateCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskTemplateRespVo coTaskTemplateRespVo = new CoTaskTemplateRespVo();
        CoTaskTemplatePageReqVo pageReqVo = new CoTaskTemplatePageReqVo();
        pageReqVo.setCategory(0);
        handlePageReqVo(pageReqVo, user);
        coTaskTemplateRespVo.setTotal(baseMapper.templateTotalCount(pageReqVo));
        pageReqVo.setCategory(1);
        handlePageReqVo(pageReqVo, user);
        coTaskTemplateRespVo.setLatestNum(baseMapper.templateLastCount(pageReqVo));
        return BaseResult.ofSuccess(coTaskTemplateRespVo);
    }

    /**
     * 获取分类分页信息
     *
     * @param pageReqVo 请求参数
     * @return 分页的分类数据
     */
    public BaseResult<Page<CoTaskTemplatePageRespVo>> page(CoTaskTemplatePageReqVo pageReqVo) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        Page<CoTaskTemplatePageRespVo> result = getCoTaskTemplatePageRespVoPage(pageReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 任务新增接口
     * 1.保存任务基础信息
     * 2.保存参与人员
     * 3.保存创建人操作记录
     *
     * @param coTaskTemplateVo 任务详情信息
     * @return 任务详情信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoTaskTemplateVo> insert(CoTaskTemplateVo coTaskTemplateVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        coTaskTemplateVo.setTemplateId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TASK_TEMPLATE, BizSourceBillTypeEnum.TASK_TEMPLATE,
                coTaskTemplateVo.getTemplateId(), coTaskTemplateVo.getTemplateCode(), user.getOrgId(), user.getTenantId());
        coTaskTemplateVo.setTemplateCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        BaseResult<CoTaskTemplateVo> baseResult = checkData(coTaskTemplateVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 任务保存
        CoTaskTemplateVo saveTaskTemplateEditVo = doSave(coTaskTemplateVo, user);
        return BaseResult.ofSuccess(saveTaskTemplateEditVo);
    }


    /**
     * 执行保存操作
     *
     * @param coTaskTemplateVo 任务详情信息
     * @return 任务详情信息
     */
    private CoTaskTemplateVo doSave(CoTaskTemplateVo coTaskTemplateVo, SecurityUserInfo user) {
        if (Objects.isNull(coTaskTemplateVo.getTemplateId())) {
            coTaskTemplateVo.setTemplateId(IdWorker.getId());
        }
        //保存主表数据
        CoTaskTemplate coTaskTemplate = new CoTaskTemplate();
        BeanUtils.copyProperties(coTaskTemplateVo, coTaskTemplate);
        coTaskTemplate.setEnable(EnableDisableEnum.ENABLE.getValue());
        coTaskTemplate.setOrgId(user.getOrgId());
        this.save(coTaskTemplate);
        coTaskTemplateVo.setTemplateId(coTaskTemplate.getTemplateId());
        // 保存责任人和参与人信息
        templateParticipantService.saveParticipant(coTaskTemplateVo.getTemplateParticipants(), coTaskTemplate.getTemplateId(), user);
        // 保存可见范围
        templateVisibleService.saveVisibles(coTaskTemplateVo.getTemplateVisibles(), coTaskTemplate.getTemplateId(), user);
        // 保存标签
        tagReferenceService.buildAndSaveAll(coTaskTemplateVo.getTaskTags(), coTaskTemplateVo.getTemplateId(), user);
        // 保存周期
        if (coTaskTemplateVo.getAuto()) {
            SysScheduleRule scheduleRule = coTaskTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coTaskTemplate.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.TASK_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
        }
        // 保存文件关联关系
        sysFileService.updateFileRelated(coTaskTemplateVo.getFileReq(), coTaskTemplateVo.getTemplateId());
        return coTaskTemplateVo;
    }

    /**
     * 任务的校验逻辑
     *
     * @param coTaskTemplateVo 任务详情信息
     */
    private BaseResult<CoTaskTemplateVo> checkData(CoTaskTemplateVo coTaskTemplateVo) {
        if (Boolean.TRUE.equals(coTaskTemplateVo.getAuto())) {
            List<CoTaskTemplateParticipant> templateParticipants = coTaskTemplateVo.getTemplateParticipants();
            if (CollUtil.isEmpty(templateParticipants)) {
                return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_PARTICIPANTS_NOT_NULL);
            }
            Map<Integer, List<CoTaskTemplateParticipant>> taskParticipantsMap = templateParticipants.stream().collect(Collectors.groupingBy(CoTaskTemplateParticipant::getType));
            List<CoTaskTemplateParticipant> mains = taskParticipantsMap.get(ParticipantTypeEnum.MAIN.getValue());
            if (CollUtil.isEmpty(mains)) {
                return BaseResult.ofFail(CoErrorCode.MANAGER_NOT_NULL);
            }
        }
        //预计工时判断，预计工时不能小于0.5
        if (Objects.nonNull(coTaskTemplateVo.getPlanWorkHour()) && coTaskTemplateVo.getPlanWorkHour() < 0.5) {
            return BaseResult.ofFail(CoErrorCode.TASK_ESTIMATED_WORK_HOUR);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 任务详情页接口
     *
     * @param templateId 任务id
     * @return 任务详情对象
     */
    public BaseResult<CoTaskTemplateVo> detail(Long templateId) {
        CoTaskTemplate coTaskTemplate = baseMapper.selectById(templateId);
        if (Objects.isNull(coTaskTemplate)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskTemplateVo detailRespVo = new CoTaskTemplateVo();
        List<Long> userDatas = new ArrayList<>();
        userDatas.add(coTaskTemplate.getCreateBy());
        Map<Long, SysUser> userDataMap = sysUserQueryService.getUserMapByUserIds(userDatas);
        if (userDataMap.containsKey(coTaskTemplate.getCreateBy())) {
            coTaskTemplate.setCreateName(userDataMap.get(coTaskTemplate.getCreateBy()).getRealName());
        }
        BeanUtils.copyProperties(coTaskTemplate, detailRespVo);
        //参与人员
        Map<Long, Map<Integer, List<CoTaskTemplateParticipant>>> taskTemplateParticipantsMap =
                getTaskTemplateParticipants(Lists.newArrayList(templateId), user.getOrgId());
        if (CollUtil.isNotEmpty(taskTemplateParticipantsMap)) {
            List<CoTaskTemplateParticipant> templateParticipants = taskTemplateParticipantsMap.values().stream()
                    .flatMap(value -> value.values().stream())
                    .flatMap(List::stream)
                    .toList();
            detailRespVo.setTemplateParticipants(templateParticipants);
        }
        // 查询可见范围
        List<CoTaskTemplateVisible> coTaskTemplateVisibles = templateVisibleService.selectListByTaskIds(Lists.newArrayList(templateId), user.getOrgId());
        if (CollUtil.isNotEmpty(coTaskTemplateVisibles)) {
            detailRespVo.setTemplateVisibles(coTaskTemplateVisibles);
        }
        //查询任务的标签
        List<CoTaskTagReferenceVo> tagReferenceVos = coTaskTagService.getTagByTaskIds(Lists.newArrayList(templateId));
        if (CollUtil.isNotEmpty(tagReferenceVos)) {
            detailRespVo.setTaskTags(tagReferenceVos);
        }
        // 查询周期
        if (coTaskTemplate.getAuto()) {
            List<SysScheduleRule> sysScheduleRules = sysScheduleRuleService.getByObjectId(templateId, user.getOrgId());
            if (CollUtil.isNotEmpty(sysScheduleRules)) {
                detailRespVo.setScheduleRule(sysScheduleRules.get(0));
            }
        }
        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 任务编辑接口
     *
     * @param coTaskTemplateVo 任务编辑对象
     * @return 任务编辑对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoTaskTemplateVo> update(CoTaskTemplateVo coTaskTemplateVo) {
        //任务的校验逻辑
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskTemplate coTaskTemplateOld = this.getById(coTaskTemplateVo.getTemplateId());
        if (Objects.isNull(coTaskTemplateOld)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_NOT_EXIST);
        }
        BaseResult<CoTaskTemplateVo> baseResult = checkData(coTaskTemplateVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 查询原来的任务参与人
        doEdit(coTaskTemplateVo, user);
        // 修改周期
        // 修改
        if (coTaskTemplateOld.getAuto() && coTaskTemplateVo.getAuto()) {
            SysScheduleRule scheduleRule = coTaskTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coTaskTemplateVo.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.TASK_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.updateSysScheduleRuleById(scheduleRule);
        } else if (coTaskTemplateOld.getAuto()) {
            // 删除
            sysScheduleRuleService.deleteByObjectIds(Lists.newArrayList(coTaskTemplateVo.getTemplateId()), user.getOrgId());
        } else if (coTaskTemplateVo.getAuto()) {
            // 新增
            SysScheduleRule scheduleRule = coTaskTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coTaskTemplateVo.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.TASK_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
        }
        return BaseResult.ofSuccess(coTaskTemplateVo);
    }

    /**
     * 执行修改操作
     *
     * @param coTaskTemplateVo 任务编辑对象
     * @param user             用户信息
     * @return 任务编辑对象
     */
    private CoTaskTemplateVo doEdit(CoTaskTemplateVo coTaskTemplateVo, SecurityUserInfo user) {
        //保存任务基本信息
        CoTaskTemplate coTaskTemplate = new CoTaskTemplate();
        BeanUtil.copyProperties(coTaskTemplateVo, coTaskTemplate);
        baseMapper.updateById(coTaskTemplate);
        //删除原联系人新增新的联系人
        templateParticipantService.remove(new LambdaQueryWrapper<CoTaskTemplateParticipant>()
                .eq(CoTaskTemplateParticipant::getTemplateId, coTaskTemplateVo.getTemplateId()));
        //保存新关联信息
        templateParticipantService.saveParticipant(coTaskTemplateVo.getTemplateParticipants(), coTaskTemplateVo.getTemplateId(), user);
        // 删除关联可见范围
        templateVisibleService.remove(new LambdaQueryWrapper<CoTaskTemplateVisible>().eq(CoTaskTemplateVisible::getTemplateId, coTaskTemplateVo.getTemplateId()));
        //保存新关联可见范围
        templateVisibleService.saveVisibles(coTaskTemplateVo.getTemplateVisibles(), coTaskTemplateVo.getTemplateId(), user);
        //删除关联标签
        tagReferenceService.deleteTagByTaskIds(Lists.newArrayList(coTaskTemplateVo.getTemplateId()), user.getOrgId());
        // 保存关联标签
        tagReferenceService.buildAndSaveAll(coTaskTemplateVo.getTaskTags(), coTaskTemplateVo.getTemplateId(), user);
        // 保存文件关联关系
        if (ObjectUtil.isNotNull(coTaskTemplateVo.getFileReq())) {
            List<BizFileReq> fileReqList = coTaskTemplateVo.getFileReq();
            for (BizFileReq fileReq : fileReqList) {
                fileReq.setObjId(coTaskTemplateVo.getTemplateId());
            }
            sysFileService.updateFileRelated(fileReqList, coTaskTemplateVo.getTemplateId());
        }
        return coTaskTemplateVo;
    }

    /**
     * 模板删除接口
     *
     * @param templateIds 模板id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> templateIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(templateIds)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long orgId = user.getOrgId();
        if (!user.isOrgGeneralManager()) {
            List<CoTaskTemplate> taskTemplates = baseMapper.selectList(new LambdaQueryWrapper<CoTaskTemplate>()
                    .in(CoTaskTemplate::getTemplateId, templateIds)
                    .eq(CoTaskTemplate::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(CoTaskTemplate::getCreateBy, user.getUserId())
                    .eq(CoTaskTemplate::getOrgId, orgId));
            if (templateIds.size() != taskTemplates.size()) {
                return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_NOT_PERMISSION_DELETE);
            }
        }
        // 删除关联标签
        tagReferenceService.deleteTagByTaskIds(templateIds, orgId);
        // 删除关联参与人
        templateParticipantService.deleteByTemplateIds(templateIds, orgId);
        // 删除关联的可见人
        templateVisibleService.deleteByTemplateIds(templateIds, orgId);
        //删除任务基本信息
        baseMapper.removeTaskDatas(templateIds);
        // 删除任务附件关系表信息
        sysFileService.deleteFileByObjIds(templateIds);
        // 删除周期
        sysScheduleRuleService.deleteByObjectIds(templateIds, orgId);
        return BaseResult.ofSuccess();
    }

    public void handleData(List<CoTaskTemplatePageRespVo> coTaskTemplateVos, Long orgId) {
        List<Long> templateIds = coTaskTemplateVos.stream().map(CoTaskTemplatePageRespVo::getTemplateId).toList();
        // 标签
        List<CoTaskTagReferenceVo> coTaskTags = coTaskTagService.getTagByTaskIds(templateIds);
        Map<Long, List<CoTaskTagReferenceVo>> tagMap = coTaskTags.stream().collect(Collectors.groupingBy(CoTaskTagReferenceVo::getTaskId));
        // 参与人
        Map<Long, Map<Integer, List<CoTaskTemplateParticipant>>> taskTemplateParticipantsMap = getTaskTemplateParticipants(templateIds, orgId);
        // 创建人
        List<Long> createUserIds = coTaskTemplateVos.stream().map(CoTaskTemplatePageRespVo::getCreateBy).distinct().toList();
        Map<Long, String> createUserMap = sysUserQueryService.getUserIdNameMapByUserIds(createUserIds);
        for (CoTaskTemplatePageRespVo coTaskTemplate : coTaskTemplateVos) {
            Long templateId = coTaskTemplate.getTemplateId();
            if (tagMap.containsKey(templateId)) {
                coTaskTemplate.setTaskTags(tagMap.get(templateId));
            }
            if (createUserMap.containsKey(coTaskTemplate.getCreateBy())) {
                coTaskTemplate.setCreateName(createUserMap.get(coTaskTemplate.getCreateBy()));
            }
            if (taskTemplateParticipantsMap.containsKey(templateId)) {
                Map<Integer, List<CoTaskTemplateParticipant>> participantMap = taskTemplateParticipantsMap.get(templateId);
                for (Map.Entry<Integer, List<CoTaskTemplateParticipant>> participantEntry : participantMap.entrySet()) {
                    List<CoTaskTemplateParticipant> participants = participantEntry.getValue();
                    if (participantEntry.getKey().equals(ParticipantTypeEnum.MAIN.getValue())) {
                        coTaskTemplate.setMainName(participants.stream().map(CoTaskTemplateParticipant::getUserName).toList());
                        coTaskTemplate.setMainType(participants.get(0).getMainType());
                    } else if (participantEntry.getKey().equals(ParticipantTypeEnum.JOIN.getValue())) {
                        coTaskTemplate.setJoinName(participants.stream().map(CoTaskTemplateParticipant::getUserName).toList());
                    } else if (participantEntry.getKey().equals(ParticipantTypeEnum.REMIND.getValue())) {
                        coTaskTemplate.setRemindName(participants.stream().map(CoTaskTemplateParticipant::getUserName).toList());
                    }
                }
            }
        }
    }

    /**
     * 获取模板的参与人填充名称
     *
     * @param templateIds 模板id
     * @param orgId       组织id
     * @return {@link Map }<{@link Long }, {@link Map }<{@link Integer }, {@link List }<{@link CoTaskTemplateParticipant }>>>
     */
    public Map<Long, Map<Integer, List<CoTaskTemplateParticipant>>> getTaskTemplateParticipants(List<Long> templateIds, Long orgId) {
        Map<Long, Map<Integer, List<CoTaskTemplateParticipant>>> templateParticipantsMap = new HashMap<>();
        // 所有模板的参与人
        List<CoTaskTemplateParticipant> allTemplateParticipants = templateParticipantService
                .selectListByTemplateIds(templateIds, ParticipantTypeEnum.ALL.getValue(), orgId);
        if (CollUtil.isNotEmpty(allTemplateParticipants)) {
            templateParticipantsMap = allTemplateParticipants.stream()
                    .collect(Collectors.groupingBy(CoTaskTemplateParticipant::getTemplateId,
                            Collectors.groupingBy(CoTaskTemplateParticipant::getType)));
            // 员工
            Set<Long> userIds = new HashSet<>();
            Set<Long> postIds = new HashSet<>();
            Set<Long> deptIds = new HashSet<>();
            for (CoTaskTemplateParticipant taskTemplateParticipant : allTemplateParticipants) {
                if (taskTemplateParticipant.getType().equals(ParticipantTypeEnum.MAIN.getValue())) {
                    if (TaskMainTypeEnum.EMPLOYEE.getValue().equals(taskTemplateParticipant.getMainType())) {
                        userIds.add(taskTemplateParticipant.getUserId());
                    } else if (TaskMainTypeEnum.POST.getValue().equals(taskTemplateParticipant.getMainType())) {
                        postIds.add(taskTemplateParticipant.getUserId());
                    } else if (TaskMainTypeEnum.DEPARTMENT.getValue().equals(taskTemplateParticipant.getMainType())) {
                        deptIds.add(taskTemplateParticipant.getUserId());
                    }
                } else if (taskTemplateParticipant.getType().equals(ParticipantTypeEnum.JOIN.getValue())) {
                    userIds.add(taskTemplateParticipant.getUserId());
                } else if (taskTemplateParticipant.getType().equals(ParticipantTypeEnum.REMIND.getValue())) {
                    userIds.add(taskTemplateParticipant.getUserId());
                }
            }
            // 参与人名称
            Map<Long, String> userNameMap = new HashMap<>();
            if (CollUtil.isNotEmpty(userIds)) {
                userNameMap.putAll(sysUserQueryService.getUserIdNameMapByUserIds(new ArrayList<>(userIds)));
            }
            // 岗位名称
            if (CollUtil.isNotEmpty(postIds)) {
                List<SysPost> postByIds = sysPostService.getPostByIds(new ArrayList<>(postIds));
                userNameMap.putAll(postByIds.stream().collect(Collectors.toMap(SysPost::getPostId, SysPost::getPostName)));
            }
            // 部门名称
            if (CollUtil.isNotEmpty(deptIds)) {
                List<SysDeptListVo> deptListByIds = sysDeptService.getDeptListByIds(new ArrayList<>(deptIds));
                userNameMap.putAll(deptListByIds.stream().collect(Collectors.toMap(SysDeptListVo::getDeptId, SysDeptListVo::getDeptName)));
            }
            templateParticipantsMap.values().forEach(integerListMap ->
                    integerListMap.values().forEach(templateParticipants ->
                            templateParticipants.forEach(participant -> {
                                if (userNameMap.containsKey(participant.getUserId())) {
                                    participant.setUserName(userNameMap.get(participant.getUserId()));
                                }
                            })
                    ));
        }
        return templateParticipantsMap;
    }

    /**
     * 任务模板列表分页查询
     *
     * @param pageReqVo 分页查询接口
     * @return 任务数据
     */
    private Page<CoTaskTemplatePageRespVo> getCoTaskTemplatePageRespVoPage(CoTaskTemplatePageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        Page<CoTaskTemplatePageRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<CoTaskTemplatePageRespVo> result = baseMapper.page(page, pageReqVo);
        List<CoTaskTemplatePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handleData(records, user.getOrgId());
        }
        return result;
    }

    public void handlePageReqVo(CoTaskTemplatePageReqVo pageReqVo, SecurityUserInfo user) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setCurrentUserId(user.getUserId());
        // 用 Objects.equals 判空：前端不传 category 时不再 NPE（test/UAT 共有的既有问题）
        if (Objects.equals(pageReqVo.getCategory(), 1)) {
            // 设置常用模板时间
            pageReqVo.setCommonTemplateDate(DateUtil.offsetDay(new Date(), -commonDays));
        }
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (CollUtil.contains(pageReqVo.getJoinIds(), nullStr)) {
            pageReqVo.getJoinIds().add(CommonConstants.EMPTY_ID_STR);
        }
        if (CollUtil.contains(pageReqVo.getRemindIds(), nullStr)) {
            pageReqVo.getRemindIds().add(CommonConstants.EMPTY_ID_STR);
        }
        if (CollUtil.contains(pageReqVo.getTaskTags(), nullStr)) {
            pageReqVo.getTaskTags().add(CommonConstants.EMPTY_ID_STR);
        }
    }

    /**
     * 获取任务漏斗数据
     *
     * @param pageReqVo 查询参数
     * @return 漏斗数据
     */
    public BaseResult<CoTaskManageFunnelRespVo> funnel(CoTaskTemplatePageReqVo pageReqVo) {
        CoTaskManageFunnelRespVo result = new CoTaskManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setTypes(Lists.newArrayList(ParticipantTypeEnum.MAIN.getValue(), ParticipantTypeEnum.JOIN.getValue(), ParticipantTypeEnum.REMIND.getValue()));
        // 查询所有的参与人
        List<CoTaskTemplateParticipant> participants = baseMapper.templateParticipantFunnel(pageReqVo);
        List<String> joinUserNames = new ArrayList<>();
        List<String> remindUserNames = new ArrayList<>();
        if (CollUtil.isNotEmpty(participants)) {
            List<Long> joinUserIds = new ArrayList<>();
            List<Long> remindUserIds = new ArrayList<>();
            Map<Integer, List<CoTaskTemplateParticipant>> participantMap = participants.stream()
                    .collect(Collectors.groupingBy(CoTaskTemplateParticipant::getType));
            // 参与人
            List<CoTaskTemplateParticipant> joinParticipants = participantMap.get(ParticipantTypeEnum.JOIN.getValue());
            if (CollUtil.isNotEmpty(joinParticipants)) {
                joinUserIds.addAll(joinParticipants.stream().map(CoTaskTemplateParticipant::getUserId).toList());
            }
            // 抄送人
            List<CoTaskTemplateParticipant> remindParticipants = participantMap.get(ParticipantTypeEnum.REMIND.getValue());
            if (CollUtil.isNotEmpty(remindParticipants)) {
                remindUserIds.addAll(remindParticipants.stream().map(CoTaskTemplateParticipant::getUserId).toList());
            }
            List<Long> userIds = new ArrayList<>();
            userIds.addAll(joinUserIds);
            userIds.addAll(remindUserIds);
            userIds = userIds.stream().filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(userIds)) {
                Map<Long, SysUser> userMapByUserIds = sysUserQueryService.getUserMapByUserIds(userIds);
                if (CollUtil.isNotEmpty(joinUserIds)) {
                    joinUserNames.addAll(userMapByUserIds.entrySet().stream()
                            .filter(entry -> joinUserIds.contains(entry.getKey())).map(entry -> entry.getValue().getRealName()).toList());
                }
                if (CollUtil.isNotEmpty(remindUserIds)) {
                    remindUserNames.addAll(userMapByUserIds.entrySet().stream()
                            .filter(entry -> remindUserIds.contains(entry.getKey())).map(entry -> entry.getValue().getRealName()).toList());
                }
            }
        }
        pageReqVo.setPersonType(ParticipantTypeEnum.JOIN.getValue());
        Integer count = baseMapper.noTemplatePerson(pageReqVo);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (count > 0) {
            result.setJoinFunnel(HuakeCollUtil.addFirst(joinUserNames, nullStr));
        } else {
            result.setJoinFunnel(joinUserNames);
        }
        pageReqVo.setPersonType(ParticipantTypeEnum.REMIND.getValue());
        count = baseMapper.noTemplatePerson(pageReqVo);
        if (count > 0) {
            result.setRemindFunnel(HuakeCollUtil.addFirst(remindUserNames, nullStr));
        } else {
            result.setRemindFunnel(remindUserNames);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 启用禁用
     *
     * @param templateId 模板id
     * @param enable     启用禁用
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> enableOrDisable(Long templateId, Integer enable) {
        if (!EnableDisableEnum.checkValue(enable)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 周期启用禁用
        sysScheduleRuleService.enableOrDisable(templateId, enable, user.getOrgId());
        // 模板启用禁用
        LambdaUpdateWrapper<CoTaskTemplate> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.set(CoTaskTemplate::getEnable, enable)
                .eq(CoTaskTemplate::getTemplateId, templateId)
                .eq(CoTaskTemplate::getOrgId, user.getOrgId());
        this.update(lambdaUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<CoTaskManageFunnelRespVo> mainFunnel(CoTaskTemplatePageReqVo pageReqVo) {
        CoTaskManageFunnelRespVo result = new CoTaskManageFunnelRespVo();
        List<String> mainNames = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setTypes(Lists.newArrayList(ParticipantTypeEnum.MAIN.getValue()));
        // 查询所有的参与人
        List<CoTaskTemplateParticipant> participants = baseMapper.templateParticipantFunnel(pageReqVo);
        if (CollUtil.isNotEmpty(participants)) {
            List<Long> mainUserIds = new ArrayList<>();
            List<Long> postIds = new ArrayList<>();
            List<Long> deptIds = new ArrayList<>();
            Map<Integer, List<CoTaskTemplateParticipant>> participantMap = participants.stream()
                    .collect(Collectors.groupingBy(CoTaskTemplateParticipant::getType));
            // 负责人
            List<CoTaskTemplateParticipant> mainParticipants = participantMap.get(ParticipantTypeEnum.MAIN.getValue());
            if (CollUtil.isNotEmpty(mainParticipants)) {
                Map<Integer, List<CoTaskTemplateParticipant>> mainParticipantMap = mainParticipants.stream()
                        .collect(Collectors.groupingBy(CoTaskTemplateParticipant::getMainType));
                // 人员
                if (CollUtil.isNotEmpty(mainParticipantMap.get(0))) {
                    mainUserIds.addAll(mainParticipantMap.get(0).stream().map(CoTaskTemplateParticipant::getUserId).toList());
                }
                // 岗位
                if (CollUtil.isNotEmpty(mainParticipantMap.get(1))) {
                    postIds.addAll(mainParticipantMap.get(1).stream().map(CoTaskTemplateParticipant::getUserId).toList());
                }
                // 部门
                if (CollUtil.isNotEmpty(mainParticipantMap.get(2))) {
                    deptIds.addAll(mainParticipantMap.get(2).stream().map(CoTaskTemplateParticipant::getUserId).toList());
                }
            }
            // 负责人名称
            List<String> mainUserNames = new ArrayList<>();
            if (CollUtil.isNotEmpty(mainUserIds)) {
                Map<Long, SysUser> userMapByUserIds = sysUserQueryService.getUserMapByUserIds(mainUserIds);
                if (CollUtil.isNotEmpty(mainUserIds)) {
                    mainUserNames.addAll(userMapByUserIds.entrySet().stream()
                            .filter(entry -> mainUserIds.contains(entry.getKey())).map(entry -> entry.getValue().getRealName()).toList());
                }
            }
            // 岗位名称
            List<String> postNames = new ArrayList<>();
            if (CollUtil.isNotEmpty(postIds)) {
                List<SysPost> postByIds = sysPostService.getPostByIds(postIds);
                postNames.addAll(postByIds.stream().map(SysPost::getPostName).toList());
            }
            // 部门名称
            List<String> deptNames = new ArrayList<>();
            if (CollUtil.isNotEmpty(deptIds)) {
                List<SysDeptListVo> deptListByIds = sysDeptService.getDeptListByIds(deptIds);
                deptNames.addAll(deptListByIds.stream().map(SysDeptListVo::getDeptName).toList());
            }
            mainNames.addAll(mainUserNames);
            mainNames.addAll(postNames);
            mainNames.addAll(deptNames);
        } else if (Objects.equals(pageReqVo.getMainType(), CommonConstants.EMPTY_ID.intValue())) {
            mainNames.add(CommonConstants.EMPTY_NAME);
        }
        result.setMainFunnel(mainNames);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 标签漏斗
     *
     * @param pageReqVo 请求参数
     * @return {@link BaseResult }<{@link CoTaskManageFunnelRespVo }>
     */
    public BaseResult<CoTaskManageFunnelRespVo> tagFunnel(CoTaskTemplatePageReqVo pageReqVo) {
        CoTaskManageFunnelRespVo result = new CoTaskManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        List<String> tagsName = baseMapper.tagFunnel(pageReqVo);
        if (CollUtil.isNotEmpty(tagsName)) {
            // 找到tagName为空的元素并交换到首位
            for (int i = 0; i < tagsName.size(); i++) {
                if (CommonConstants.EMPTY_NAME.equals(tagsName.get(i))) {
                    Collections.swap(tagsName, 0, i);
                    break;
                }
            }
        }
        result.setTagFunnel(tagsName);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 自动生成任务（给事件监听使用）
     *
     * @param templateId 模板id
     */
    public void generateTask(Long templateId) {
        CoTaskTemplate template = baseMapper.getTemplateById(templateId);
        if (EnableDisableEnum.DISABLE.getValue() == template.getEnable()) {
            return;
        }
        Set<Long> addUserIds = new HashSet<>();
        // 负责人
        List<CoTaskTemplateParticipant> templateParticipants = templateParticipantService
                .selectListByTemplateIds(Lists.newArrayList(templateId), ParticipantTypeEnum.ALL.getValue(), template.getOrgId());
        Map<Integer, List<CoTaskTemplateParticipant>> templateParticipantMap = templateParticipants.stream()
                .collect(Collectors.groupingBy(CoTaskTemplateParticipant::getType));
        List<Long> mainIds = templateParticipantMap.get(ParticipantTypeEnum.MAIN.getValue()).stream().map(CoTaskTemplateParticipant::getUserId).toList();
        // 参与人+抄送人
        List<CoTaskTemplateParticipant> otherTemplateParticipants = new ArrayList<>();
        if (templateParticipantMap.containsKey(ParticipantTypeEnum.JOIN.getValue())) {
            otherTemplateParticipants.addAll(templateParticipantMap.get(ParticipantTypeEnum.JOIN.getValue()));
        }
        if (templateParticipantMap.containsKey(ParticipantTypeEnum.REMIND.getValue())) {
            otherTemplateParticipants.addAll(templateParticipantMap.get(ParticipantTypeEnum.REMIND.getValue()));
        }
        if (TaskMainTypeEnum.EMPLOYEE.getValue().equals(templateParticipants.get(0).getMainType())) {
            // 员工
            addUserIds.addAll(mainIds);
        } else if (TaskMainTypeEnum.POST.getValue().equals(templateParticipants.get(0).getMainType())) {
            // 岗位
            List<Long> postUserIds = sysPostService.getUserByPostIdsNoTenantId(mainIds);
            addUserIds.addAll(postUserIds);
        } else if (TaskMainTypeEnum.DEPARTMENT.getValue().equals(templateParticipants.get(0).getMainType())) {
            // 部门
            List<Long> deptUserIds = sysDeptService.getUserIdsByDeptIdsNoTenantId(mainIds);
            addUserIds.addAll(deptUserIds);
        }
        // 组装下发数据
        Date now = new Date();
        List<CoTaskManage> saveSnapshotList = new ArrayList<>();
        List<CoTaskParticipant> participants = new ArrayList<>();
        List<CoTaskTagReference> coTaskTagReferences = new ArrayList<>();
        List<CoTaskTagReferenceVo> tagReferenceVos = coTaskTagService.getTagByTaskIds(Lists.newArrayList(templateId));
        List<CoTaskComment> taskComments = new ArrayList<>();
        List<CoTaskStateLog> taskStateLogs = new ArrayList<>();
        Long createBy = template.getCreateBy();
        Long orgId = template.getOrgId();
        Long tenantId = template.getTenantId();
        if (CollUtil.isNotEmpty(addUserIds)) {
            for (Long addUserId : addUserIds) {
                //新增一条记录数据
                CoTaskManage snapshot = buildTask(template, now);
                long newTaskId = snapshot.getTaskId();
                // 是否可更新
                taskManageService.checkIsUpdate(snapshot, template.getCreateBy(), addUserId);
                saveSnapshotList.add(snapshot);
                // 参与人处理
                List<CoTaskParticipant> coTaskParticipants = buildTaskParticipants(template, newTaskId, addUserId, otherTemplateParticipants);
                participants.addAll(coTaskParticipants);
                // 标签
                if (CollUtil.isNotEmpty(tagReferenceVos)) {
                    coTaskTagReferences.addAll(tagReferenceVos.stream().map(t -> {
                        CoTaskTagReference coTaskTagReference = new CoTaskTagReference();
                        coTaskTagReference.setId(IdWorker.getId());
                        coTaskTagReference.setTaskId(newTaskId);
                        coTaskTagReference.setTagId(t.getTagId());
                        coTaskTagReference.setOrgId(orgId);
                        coTaskTagReference.setTenantId(tenantId);
                        return coTaskTagReference;
                    }).toList());
                }
                // 状态变更
                CoTaskStateLog coTaskStateLog = new CoTaskStateLog();
                coTaskStateLog.setId(IdWorker.getId());
                coTaskStateLog.setTaskId(newTaskId);
                coTaskStateLog.setTaskState(TaskStateEnum.PENDING.getValue());
                coTaskStateLog.setCreateBy(createBy);
                coTaskStateLog.setStartTime(now);
                coTaskStateLog.setOrgId(orgId);
                coTaskStateLog.setTenantId(tenantId);
                taskStateLogs.add(coTaskStateLog);
                // 动态
                CoTaskComment createComment = new CoTaskComment();
                createComment.setId(IdWorker.getId());
                createComment.setTaskId(newTaskId);
                createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
                createComment.setContent(StrFormatter.format(i18nConverter.convertConstant(TaskConstants.FIRST_TASK_DYNAMIC, UserLocaleContextHolder.getLocale()), template.getCreateName()));
                createComment.setContentI18n(taskManageService.getTaskCommentCreateContent(template.getCreateName()));
                createComment.setCreateTime(now);
                createComment.setCreateBy(createBy);
                createComment.setTenantId(tenantId);
                createComment.setUserIds(Lists.newArrayList(createBy));
                taskComments.add(createComment);
            }
        }
        //批量保存新增数据
        if (CollUtil.isNotEmpty(saveSnapshotList)) {
            taskManageService.getBaseMapper().saveBatchSql(saveSnapshotList);
            // 发送新任务消息
            List<CoTaskParticipant> mainAndJoinParticipants = participants.stream()
                    .filter(t -> ParticipantTypeEnum.MAIN.getValue().equals(t.getType()) || ParticipantTypeEnum.JOIN.getValue().equals(t.getType()))
                    .collect(Collectors.toList());
            taskManageService.sendNewTaskMessage(saveSnapshotList, mainAndJoinParticipants);
            // 保存任务过期提醒任务
            taskManageService.saveTaskExpireJob(saveSnapshotList, now);
        }
        if (CollUtil.isNotEmpty(participants)) {
            taskParticipantService.getBaseMapper().saveBatchSql(participants);
        }
        if (CollUtil.isNotEmpty(coTaskTagReferences)) {
            tagReferenceService.saveAll(coTaskTagReferences);
        }
        if (CollUtil.isNotEmpty(taskStateLogs)) {
            coTaskStateLogService.saveBatch(taskStateLogs);
        }
        if (CollUtil.isNotEmpty(taskComments)) {
            taskManageService.insertComments(taskComments);
        }
        // 更新最后生成时间
        template.setLastGenerateTime(now);
        baseMapper.updateTimeById(template);
    }

    /**
     * 构建任务
     *
     * @param template 模板
     * @param now      当前时间
     * @return {@link CoTaskManage }
     */
    public CoTaskManage buildTask(CoTaskTemplate template, Date now) {
        CoTaskManage snapshot = new CoTaskManage();
        snapshot.setTaskId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TASK_MANAGE, BizSourceBillTypeEnum.TASK,
                snapshot.getTaskId(), snapshot.getTaskCode(), template.getOrgId(), template.getTenantId());
        snapshot.setTaskCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        snapshot.setTitle(template.getTitle());
        snapshot.setContent(template.getContent());
        snapshot.setTaskType(template.getTaskType());
        snapshot.setTaskLevel(template.getTaskLevel());
        snapshot.setPriorityLevelId(template.getPriorityLevelId());
        snapshot.setState(TaskStateEnum.PENDING.getValue());
        snapshot.setProgress(NumberConstants.ZERO);
        snapshot.setIssue(Boolean.FALSE);
        snapshot.setSource(TaskSourceEnum.ISSUE.getValue());
        snapshot.setSubTaskCount(NumberConstants.ZERO);
        snapshot.setTemplateId(template.getTemplateId());
        snapshot.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        snapshot.setCreateBy(template.getCreateBy());
        snapshot.setCreateTime(now);
        snapshot.setUpdateBy(template.getCreateBy());
        snapshot.setUpdateTime(now);
        snapshot.setOrgId(template.getOrgId());
        snapshot.setTenantId(template.getTenantId());
        return snapshot;
    }

    /**
     * 组装参与人信息
     *
     * @param template                  模板
     * @param taskId                    任务id
     * @param mainUserId                负责人
     * @param otherTemplateParticipants 参与人+抄送人
     * @return {@link List }<{@link CoTaskParticipant }>
     */
    public List<CoTaskParticipant> buildTaskParticipants(CoTaskTemplate template, Long taskId, Long mainUserId,
                                                         List<CoTaskTemplateParticipant> otherTemplateParticipants) {
        List<CoTaskParticipant> coTaskParticipantList = new ArrayList<>();
        CoTaskParticipant mainTaskParticipant = new CoTaskParticipant();
        mainTaskParticipant.setId(IdWorker.getId());
        mainTaskParticipant.setTaskId(taskId);
        mainTaskParticipant.setUserId(mainUserId);
        mainTaskParticipant.setType(ParticipantTypeEnum.MAIN.getValue());
        mainTaskParticipant.setIsRead(false);
        mainTaskParticipant.setOrgId(template.getOrgId());
        mainTaskParticipant.setTenantId(template.getTenantId());
        coTaskParticipantList.add(mainTaskParticipant);
        if (CollUtil.isNotEmpty(otherTemplateParticipants)) {
            for (CoTaskTemplateParticipant otherTemplateParticipant : otherTemplateParticipants) {
                CoTaskParticipant coTaskParticipant = new CoTaskParticipant();
                coTaskParticipant.setId(IdWorker.getId());
                coTaskParticipant.setTaskId(taskId);
                coTaskParticipant.setUserId(otherTemplateParticipant.getUserId());
                coTaskParticipant.setType(otherTemplateParticipant.getType());
                coTaskParticipant.setIsRead(false);
                coTaskParticipant.setOrgId(template.getOrgId());
                coTaskParticipant.setTenantId(template.getTenantId());
                coTaskParticipantList.add(coTaskParticipant);
            }
        }
        return coTaskParticipantList;
    }

    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<CoTaskTemplate> taskTemplates = this.list(new LambdaQueryWrapper<CoTaskTemplate>()
                .in(CoTaskTemplate::getTemplateId, ids));
        for (CoTaskTemplate template : taskTemplates) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(template.getTemplateCode());
            model.setObjId(template.getTemplateId());
            codes.add(model);
        }
        return codes;
    }
}
