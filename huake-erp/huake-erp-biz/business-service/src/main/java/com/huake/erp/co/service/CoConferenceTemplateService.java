package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.co.dao.CoConferenceTemplateMapper;
import com.huake.erp.co.entity.CoConferenceTemplate;
import com.huake.erp.co.entity.CoConferenceTemplateUserDept;
import com.huake.erp.co.entity.CoConferenceTemplateVisible;
import com.huake.erp.co.vo.req.CoConferenceBaseInfoVo;
import com.huake.erp.co.vo.req.CoConferenceTemplatePageReqVo;
import com.huake.erp.co.vo.req.CoConferenceUpsertVo;
import com.huake.erp.co.vo.resp.CoConferenceManageFunnelRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateCountVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateFunnelSelectVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplatePageRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.service.SecurityUserInfoService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.CurrUserPostRespVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import jodd.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


/**
 * 会议管理表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.CONFERENCE_RESOLUTION_FILE})
public class CoConferenceTemplateService extends ServiceImpl<CoConferenceTemplateMapper, CoConferenceTemplate> implements IFileObjService {

    private static final ZoneId TARGET_ZONE = ZoneId.of("Asia/Shanghai");
    @Resource
    private CoConferenceTemplateUserDeptService templateUserDeptService;
    @Resource
    private CoConferenceMgtService conferenceMgtService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private CoConferenceTemplateVisibleService templateVisibleService;
    @Resource
    private SysScheduleRuleService sysScheduleRuleService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserDeptService userDeptService;
    @Resource
    private SecurityUserInfoService securityUserInfoService;
    @Value("${huake.erp.conference.template.common.query.days:180}")
    private Integer commonDays;
    @Resource
    private MessageSource messageSource;

    /**
     * 将两个Date对象组合为一个新的Date对象。
     * 新的Date对象包含date1的日期部分和date2的时间部分。
     *
     * @param date1 第一个Date对象（提供日期部分）
     * @param date2 第二个Date对象（提供时间部分）
     * @return 组合后的新Date对象
     */
    public static Date combineDateParts(Date date1, Date date2) {
        // 将Date对象转换为LocalDateTime，并指定为东八区
        LocalDateTime localDateTime1 = LocalDateTime.ofInstant(date1.toInstant(), TARGET_ZONE);
        LocalDateTime localDateTime2 = LocalDateTime.ofInstant(date2.toInstant(), TARGET_ZONE);

        // 获取date1的日期部分和date2的时间部分
        LocalDate dateOnly = localDateTime1.toLocalDate();
        LocalTime timeOnly = localDateTime2.toLocalTime();

        // 组合成新的LocalDateTime对象
        LocalDateTime combinedDateTime = LocalDateTime.of(dateOnly, timeOnly);

        // 将新的LocalDateTime对象转换回Date格式
        ZonedDateTime zonedDateTime = combinedDateTime.atZone(TARGET_ZONE);
        return Date.from(zonedDateTime.toInstant());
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

    /**
     * 模板分类数量统计
     *
     * @return {@link BaseResult }<{@link CoConferenceTemplateCountVo }>
     */
    public BaseResult<CoConferenceTemplateCountVo> templateCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoConferenceTemplateCountVo coConferenceTemplateCountVo = new CoConferenceTemplateCountVo();
        CoConferenceTemplatePageReqVo pageReqVo = new CoConferenceTemplatePageReqVo();
        pageReqVo.setCategory(0);
        handlePageReqVo(pageReqVo, user);
        coConferenceTemplateCountVo.setTotal(baseMapper.templateTotalCount(pageReqVo));
        pageReqVo.setCategory(1);
        handlePageReqVo(pageReqVo, user);
        coConferenceTemplateCountVo.setLatestNum(baseMapper.templateLastCount(pageReqVo));
        return BaseResult.ofSuccess(coConferenceTemplateCountVo);
    }

    /**
     * 获取分类分页信息
     *
     * @param pageReqVo 请求参数
     * @return 分页的分类数据
     */
    public BaseResult<Page<CoConferenceTemplatePageRespVo>> page(CoConferenceTemplatePageReqVo pageReqVo) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        Page<CoConferenceTemplatePageRespVo> result = getCoConferenceTemplatePageRespVoPage(pageReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 会议新增接口
     * 1.保存会议基础信息
     * 2.保存参会人员
     * 3.保存创建人操作记录
     *
     * @param coConferenceTemplateVo 会议详情信息
     * @return 会议详情信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoConferenceTemplateVo> insert(CoConferenceTemplateVo coConferenceTemplateVo) {
        BaseResult<CoConferenceTemplateVo> baseResult = checkData(coConferenceTemplateVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 会议保存
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        CoConferenceTemplateVo saveConferenceTemplateEditVo = doSave(coConferenceTemplateVo, user);
        return BaseResult.ofSuccess(saveConferenceTemplateEditVo);
    }

    /**
     * 执行保存操作
     *
     * @param coConferenceTemplateVo 会议详情信息
     * @return 会议详情信息
     */
    private CoConferenceTemplateVo doSave(CoConferenceTemplateVo coConferenceTemplateVo, SecurityUserInfo user) {
        if (Objects.isNull(coConferenceTemplateVo.getTemplateId())) {
            coConferenceTemplateVo.setTemplateId(IdWorker.getId());
        }
        //保存主表数据
        CoConferenceTemplate coConferenceTemplate = new CoConferenceTemplate();
        BeanUtils.copyProperties(coConferenceTemplateVo, coConferenceTemplate);
        coConferenceTemplate.setTemplateId(IdWorker.getId());
        coConferenceTemplate.setEnable(EnableDisableEnum.ENABLE.getValue());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CONFERENCE_TEMPLATE, BizSourceBillTypeEnum.CONFERENCE_TEMPLATE,
                coConferenceTemplate.getTemplateId(), coConferenceTemplateVo.getTemplateCode(), user.getOrgId(), user.getTenantId());
        coConferenceTemplate.setTemplateCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        coConferenceTemplate.setOrgId(user.getOrgId());
        this.save(coConferenceTemplate);
        coConferenceTemplateVo.setTemplateId(coConferenceTemplate.getTemplateId());
        // 保存参会人信息
        templateUserDeptService.saveParticipant(coConferenceTemplateVo.getTemplateUserDepts(), coConferenceTemplate.getTemplateId(), user);
        // 保存可见范围
        templateVisibleService.saveVisibles(coConferenceTemplateVo.getTemplateVisibles(), coConferenceTemplate.getTemplateId(), user);
        // 保存周期
        if (coConferenceTemplateVo.getAuto()) {
            SysScheduleRule scheduleRule = coConferenceTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coConferenceTemplate.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.CONFERENCE_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
        }
        // 保存文件关联关系
        sysFileService.updateFileRelated(coConferenceTemplateVo.getFileReq(), coConferenceTemplateVo.getTemplateId());
        return coConferenceTemplateVo;
    }

    /**
     * 会议的校验逻辑
     *
     * @param coConferenceTemplateVo 会议详情信息
     */
    private BaseResult<CoConferenceTemplateVo> checkData(CoConferenceTemplateVo coConferenceTemplateVo) {
        if (Boolean.TRUE.equals(coConferenceTemplateVo.getAuto())) {
            if (BizCommonCheckUtils.isNewOrder(coConferenceTemplateVo.getModeratorId())) {
                return BaseResult.ofFail(CoErrorCode.MT_MODERATOR_INFO_CANNOT_BE_EMPTY);
            }
            List<CoConferenceTemplateUserDept> templateParticipants = coConferenceTemplateVo.getTemplateUserDepts();
            if (CollUtil.isEmpty(templateParticipants)) {
                return BaseResult.ofFail(CoErrorCode.PARTICIPANTS_CANNOT_EMPTY);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 会议详情页接口
     *
     * @param templateId 会议id
     * @return 会议详情对象
     */
    public BaseResult<CoConferenceTemplateRespVo> detail(Long templateId) {
        CoConferenceTemplate coConferenceTemplate = baseMapper.selectById(templateId);
        if (Objects.isNull(coConferenceTemplate)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoConferenceTemplateRespVo detailRespVo = new CoConferenceTemplateRespVo();
        BeanUtils.copyProperties(coConferenceTemplate, detailRespVo);
        // 所有模板的参会人
        List<CoConferenceTemplateUserDept> templateUserDepts = templateUserDeptService.selectListByTemplateIds(Lists.newArrayList(templateId), user.getOrgId());
        if (CollUtil.isNotEmpty(templateUserDepts)) {
            detailRespVo.setTemplateUserDepts(templateUserDepts);
        }
        // 查询可见范围
        List<CoConferenceTemplateVisible> coConferenceTemplateVisibles = templateVisibleService.selectListByTemplateIds(Lists.newArrayList(templateId), user.getOrgId());
        if (CollUtil.isNotEmpty(coConferenceTemplateVisibles)) {
            detailRespVo.setTemplateVisibles(coConferenceTemplateVisibles);
        }
        // 查询周期
        if (coConferenceTemplate.getAuto()) {
            List<SysScheduleRule> sysScheduleRules = sysScheduleRuleService.getByObjectId(templateId, user.getOrgId());
            if (CollUtil.isNotEmpty(sysScheduleRules)) {
                detailRespVo.setScheduleRule(sysScheduleRules.get(0));
            }
        }
        // 文件
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjIdAndObjType(templateId, FileObjTypeEnum.CONFERENCE_RESOLUTION_FILE.getObjType());
        detailRespVo.setFiles(files);
        // 是否有编辑权限
        // 权限校验，仅主持人和创建人的数据权限允许
        Set<Long> currentUserAuthScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(SecurityUtil.getUser());
        if (currentUserAuthScopeUserIds.contains(coConferenceTemplate.getModeratorId()) || currentUserAuthScopeUserIds.contains(coConferenceTemplate.getCreateBy())) {
            detailRespVo.setEditPermission(Boolean.TRUE);
        } else {
            detailRespVo.setEditPermission(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 会议编辑接口
     *
     * @param coConferenceTemplateVo 会议编辑对象
     * @return 会议编辑对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoConferenceTemplateVo> update(CoConferenceTemplateVo coConferenceTemplateVo) {
        //会议的校验逻辑
        CoConferenceTemplate coConferenceTemplateOld = this.getById(coConferenceTemplateVo.getTemplateId());
        if (Objects.isNull(coConferenceTemplateOld)) {
            return BaseResult.ofFail(CoErrorCode.TASK_TEMPLATE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<CoConferenceTemplateVo> baseResult = checkData(coConferenceTemplateVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 查询原来的会议参会人
        doEdit(coConferenceTemplateVo, user);
        // 修改周期
        // 修改
        if (coConferenceTemplateOld.getAuto() && coConferenceTemplateVo.getAuto()) {
            SysScheduleRule scheduleRule = coConferenceTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coConferenceTemplateVo.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.CONFERENCE_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.updateSysScheduleRuleById(scheduleRule);
        } else if (coConferenceTemplateOld.getAuto()) {
            // 删除
            sysScheduleRuleService.deleteByObjectIds(Lists.newArrayList(coConferenceTemplateVo.getTemplateId()), user.getOrgId());
        } else if (coConferenceTemplateVo.getAuto()) {
            // 新增
            SysScheduleRule scheduleRule = coConferenceTemplateVo.getScheduleRule();
            scheduleRule.setObjectId(coConferenceTemplateVo.getTemplateId());
            scheduleRule.setObjectType(ScheduleObjTypeEnum.CONFERENCE_TEMPLATE_SCHEDULE.getObjType());
            sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
        }
        return BaseResult.ofSuccess(coConferenceTemplateVo);
    }

    /**
     * 执行修改操作
     *
     * @param coConferenceTemplateVo 会议编辑对象
     * @param user                   用户信息
     * @return 会议编辑对象
     */
    private CoConferenceTemplateVo doEdit(CoConferenceTemplateVo coConferenceTemplateVo, SecurityUserInfo user) {
        //保存会议基本信息
        CoConferenceTemplate coConferenceTemplate = new CoConferenceTemplate();
        BeanUtil.copyProperties(coConferenceTemplateVo, coConferenceTemplate);
        if (StringUtil.isBlank(coConferenceTemplate.getModeratorName())) {
            coConferenceTemplate.setModeratorId(null);
        }
        baseMapper.updateById(coConferenceTemplate);
        //删除原联系人新增新的联系人
        templateUserDeptService.remove(new LambdaQueryWrapper<CoConferenceTemplateUserDept>()
                .eq(CoConferenceTemplateUserDept::getTemplateId, coConferenceTemplateVo.getTemplateId()));
        //保存新关联信息
        templateUserDeptService.saveParticipant(coConferenceTemplateVo.getTemplateUserDepts(), coConferenceTemplateVo.getTemplateId(), user);
        // 删除关联可见范围
        templateVisibleService.remove(new LambdaQueryWrapper<CoConferenceTemplateVisible>().eq(CoConferenceTemplateVisible::getTemplateId, coConferenceTemplateVo.getTemplateId()));
        //保存新关联可见范围
        templateVisibleService.saveVisibles(coConferenceTemplateVo.getTemplateVisibles(), coConferenceTemplateVo.getTemplateId(), user);
        // 保存文件关联关系
        if (ObjectUtil.isNotNull(coConferenceTemplateVo.getFileReq())) {
            List<BizFileReq> fileReqList = coConferenceTemplateVo.getFileReq();
            for (BizFileReq fileReq : fileReqList) {
                fileReq.setObjId(coConferenceTemplateVo.getTemplateId());
            }
            sysFileService.updateFileRelated(fileReqList, coConferenceTemplateVo.getTemplateId());
        }
        return coConferenceTemplateVo;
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
            Set<Long> currentUserAuthScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
            List<CoConferenceTemplate> taskTemplates = baseMapper.selectList(new LambdaQueryWrapper<CoConferenceTemplate>()
                    .in(CoConferenceTemplate::getTemplateId, templateIds)
                    .eq(CoConferenceTemplate::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(CoConferenceTemplate::getOrgId, orgId)
                    .and(w -> w.in(CoConferenceTemplate::getModeratorId, currentUserAuthScopeUserIds)
                            .or().in(CoConferenceTemplate::getCreateBy, currentUserAuthScopeUserIds)));
            if (templateIds.size() != taskTemplates.size()) {
                return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_DELETE);
            }
        }
        // 删除关联参会人
        templateUserDeptService.deleteByTemplateIds(templateIds, orgId);
        // 删除关联的可见人
        templateVisibleService.deleteByTemplateIds(templateIds, orgId);
        //删除会议基本信息
        baseMapper.removeConferenceDatas(templateIds);
        // 删除会议附件关系表信息
        sysFileService.deleteFileByObjIds(templateIds);
        // 删除周期
        sysScheduleRuleService.deleteByObjectIds(templateIds, orgId);
        return BaseResult.ofSuccess();
    }

    public List<Long> getVisibleIdsPermission(SecurityUserInfo userInfo) {
        List<Long> visibleIds = new ArrayList<>();
        // 如果是总经理权限 直接返回最大权限标识0
        if (userInfo.isOrgGeneralManager()) {
            return visibleIds;
        }
        visibleIds.add(userInfo.getUserId());
        List<CurrUserDeptRespVo> deptList = userInfo.getDeptList();
        if (CollUtil.isNotEmpty(deptList)) {
            List<Long> deptIds = deptList.stream().map(CurrUserDeptRespVo::getDeptId).toList();
            visibleIds.addAll(deptIds);
        }
        List<CurrUserPostRespVo> postList = userInfo.getPostList();
        if (CollUtil.isNotEmpty(postList)) {
            List<Long> postIds = postList.stream().map(CurrUserPostRespVo::getPostId).toList();
            visibleIds.addAll(postIds);
        }
        return visibleIds;
    }

    /**
     * 会议模板列表分页查询
     *
     * @param pageReqVo 分页查询接口
     * @return 会议数据
     */
    private Page<CoConferenceTemplatePageRespVo> getCoConferenceTemplatePageRespVoPage(CoConferenceTemplatePageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        Page<CoConferenceTemplatePageRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<CoConferenceTemplatePageRespVo> result = baseMapper.page(page, pageReqVo);
        handlePageResult(result.getRecords(), user);
        return result;
    }

    public void handlePageResult(List<CoConferenceTemplatePageRespVo> respVo, SecurityUserInfo user) {
        if (CollUtil.isEmpty(respVo)) {
            return;
        }
        // 查询参会人员
        List<Long> templateIds = respVo.stream().map(CoConferenceTemplatePageRespVo::getTemplateId).collect(Collectors.toList());
        List<CoConferenceTemplateUserDept> templateUserDepts = templateUserDeptService.selectListByTemplateIds(templateIds, user.getOrgId());
        if (CollUtil.isEmpty(templateUserDepts)) {
            return;
        }
        // 查询参会人员部门
        Set<Long> userIds = templateUserDepts.stream().map(CoConferenceTemplateUserDept::getUserId).collect(Collectors.toSet());
        List<SysUserDeptRespVo> deptRespVos = deptService.getUserDeptByUserIds(user.getOrgId(), userIds);
        Map<Long, List<String>> userIdDeptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(deptRespVos)) {
            userIdDeptMap = deptRespVos.stream().collect(Collectors.toMap(
                    SysUserDeptRespVo::getUserId,
                    vo -> CollUtil.isEmpty(vo.getDepts()) ? Collections.emptyList() :
                            vo.getDepts().stream().map(SysDept::getDeptName).collect(Collectors.toList()),
                    (existing, replacement) -> existing
            ));
        }
        Map<Long, List<CoConferenceTemplateUserDept>> templateUserDeptMap = templateUserDepts.stream().collect(Collectors.groupingBy(CoConferenceTemplateUserDept::getTemplateId));
        for (CoConferenceTemplatePageRespVo templatePageRespVo : respVo) {
            if (templateUserDeptMap.containsKey(templatePageRespVo.getTemplateId())) {
                List<CoConferenceTemplateUserDept> userDepts = templateUserDeptMap.get(templatePageRespVo.getTemplateId());
                String userNames = userDepts.stream().map(CoConferenceTemplateUserDept::getUserName).distinct().collect(Collectors.joining(","));
                Set<String> deptNames = new HashSet<>();
                for (CoConferenceTemplateUserDept userDept : userDepts) {
                    if (userIdDeptMap.containsKey(userDept.getUserId()) && CollUtil.isNotEmpty(userIdDeptMap.get(userDept.getUserId()))) {
                        deptNames.addAll(userIdDeptMap.get(userDept.getUserId()));
                    }
                }
                templatePageRespVo.setConfereeDept(String.join(",", deptNames));
                templatePageRespVo.setConfereeName(userNames);
                templatePageRespVo.setTemplateUserDepts(userDepts.stream().map(CoConferenceTemplateUserDept::getUserId).collect(Collectors.toList()));
            }
        }
    }

    public void handlePageReqVo(CoConferenceTemplatePageReqVo pageReqVo, SecurityUserInfo user) {
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setCurrentUserId(user.getUserId());
        if (pageReqVo.getCategory().equals(1)) {
            // 设置常用模板时间
            pageReqVo.setCommonTemplateDate(DateUtil.offsetDay(new Date(), -commonDays));
        }
        pageReqVo.setVisibleIds(getVisibleIdsPermission(user));
    }

    /**
     * 获取会议漏斗数据
     *
     * @param pageReqVo 查询参数
     * @return 漏斗数据
     */
    public BaseResult<CoConferenceManageFunnelRespVo> funnel(CoConferenceTemplatePageReqVo pageReqVo) {
        CoConferenceManageFunnelRespVo result = new CoConferenceManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        handlePageReqVo(pageReqVo, user);
        // 查询所有的参会人
        List<CoConferenceTemplateFunnelSelectVo> templateUserDepts = baseMapper.templateParticipantFunnel(pageReqVo);
        List<Long> deptUserIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(templateUserDepts)) {
            List<DownListVo> typeList = generateDownList(
                    templateUserDepts,
                    CoConferenceTemplateFunnelSelectVo::getConferenceType,
                    CoConferenceTemplateFunnelSelectVo::getConferenceTypeName);
            result.setTypeFunnel(typeList);

            List<DownListVo> moderatorList = generateDownList(
                    templateUserDepts,
                    CoConferenceTemplateFunnelSelectVo::getModeratorId,
                    CoConferenceTemplateFunnelSelectVo::getModeratorName);
            result.setModeratorFunnel(moderatorList);

            List<DownListVo> creatorList = generateDownList(
                    templateUserDepts,
                    CoConferenceTemplateFunnelSelectVo::getCreateBy,
                    CoConferenceTemplateFunnelSelectVo::getCreateName);
            result.setCreatorFunnel(creatorList);
            List<DownListVo> confereeList = generateDownList(
                    templateUserDepts,
                    CoConferenceTemplateFunnelSelectVo::getUserId,
                    CoConferenceTemplateFunnelSelectVo::getUserName);
            result.setConfereeFunnel(confereeList);
            // 查询参会人员部门
            deptUserIds = templateUserDepts.stream().map(CoConferenceTemplateFunnelSelectVo::getUserId).collect(Collectors.toList());
            List<SysDept> sysDepts = deptService.getDeptByUserIds(user.getOrgId(), deptUserIds);
            if (CollUtil.isNotEmpty(sysDepts)) {
                List<DownListVo> deptList = sysDepts.stream().distinct().map(d -> new DownListVo(d.getDeptId(), d.getDeptName())).collect(Collectors.toList());
                result.setDeptFunnel(deptList);
            }
            if (templateUserDepts.stream().anyMatch(t -> t.getUserId().equals(NumberConstants.LONG_MINUS_ONE))) {
                DownListVo emptyDownListVo = new DownListVo(CommonConstants.EMPTY_ID, "空");
                List<DownListVo> deptList = CollUtil.isEmpty(result.getDeptFunnel()) ? new ArrayList<DownListVo>() : result.getDeptFunnel();
                deptList.add(emptyDownListVo);
            }
        }

        //添加漏洞过滤的空值
        addEmptyValue(result, deptUserIds);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 添加给漏洞的空值
     *
     * @param result      result
     * @param deptUserIds
     * @return result
     */
    private CoConferenceManageFunnelRespVo addEmptyValue(CoConferenceManageFunnelRespVo result, List<Long> deptUserIds) {
        Locale locale = UserLocaleContextHolder.getLocale();
        DownListVo emptyDownListVo = new DownListVo(CommonConstants.EMPTY_ID, messageSource.getMessage(CommonConstants.EMPTY, null, CommonConstants.EMPTY_NAME, locale), null);

        List<DownListVo> typeFunnel = result.getTypeFunnel();
        if (CollUtil.isNotEmpty(typeFunnel)) {
            for (int i = 0; i < typeFunnel.size(); i++) {
                if (Objects.equals(typeFunnel.get(i).getId(), CommonConstants.EMPTY_ID)) {
                    typeFunnel.set(i, emptyDownListVo);
                    Collections.swap(typeFunnel, 0, i);
                    break;
                }
            }
        }

        List<DownListVo> moderatorFunnel = result.getModeratorFunnel();

        if (CollUtil.isNotEmpty(moderatorFunnel)) {
            for (int i = 0; i < moderatorFunnel.size(); i++) {
                if (Objects.equals(moderatorFunnel.get(i).getId(), CommonConstants.EMPTY_ID)) {
                    moderatorFunnel.set(i, emptyDownListVo);
                    Collections.swap(moderatorFunnel, 0, i);
                    break;
                }
            }
        }

        List<DownListVo> confereeFunnel = result.getConfereeFunnel();
        if (CollUtil.contains(deptUserIds, CommonConstants.EMPTY_ID)) {
            for (int i = 0; i < confereeFunnel.size(); i++) {
                if (Objects.equals(confereeFunnel.get(i).getId(), CommonConstants.EMPTY_ID)) {
                    confereeFunnel.set(i, emptyDownListVo);
                    Collections.swap(confereeFunnel, 0, i);
                    break;
                }
            }
            List<DownListVo> deptFunnel = result.getDeptFunnel();
            if (CollUtil.isNotEmpty(deptFunnel)) {
                for (int i = 0; i < deptFunnel.size(); i++) {
                    if (Objects.equals(deptFunnel.get(i).getId(), CommonConstants.EMPTY_ID)) {
                        deptFunnel.set(i, emptyDownListVo);
                        Collections.swap(deptFunnel, 0, i);
                        break;
                    }
                }
            }
        }
        return result;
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
        LambdaUpdateWrapper<CoConferenceTemplate> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.set(CoConferenceTemplate::getEnable, enable)
                .eq(CoConferenceTemplate::getTemplateId, templateId)
                .eq(CoConferenceTemplate::getOrgId, user.getOrgId());
        this.update(lambdaUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 自动生成会议（给事件监听使用）
     *
     * @param templateId 模板id
     */
    public void generateConference(Long templateId, Date triggerTime) {
        // 获取模板信息
        CoConferenceTemplate template = baseMapper.selectByTemplateId(templateId);
        if (Objects.isNull(template)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (EnableDisableEnum.DISABLE.getValue() == template.getEnable()) {
            return;
        }
        // 获取模板的参会人员
        List<CoConferenceTemplateUserDept> templateUserDepts = templateUserDeptService.selectListByTemplateIds(Lists.newArrayList(templateId), template.getOrgId());
        // 生成会议
        List<SecurityUserInfo> securityUserInfos = securityUserInfoService.getSecurityUserByUserIds(CollUtil.newHashSet(template.getCreateBy()));
        Map<Long, SecurityUserInfo> userInfoMap = securityUserInfos.stream().collect(Collectors.toMap(SecurityUserInfo::getUserId, Function.identity()));
        autoGenerateConference(templateId, triggerTime, template, templateUserDepts, userInfoMap);
        Date now = new Date();
        // 更新最后生成时间
        template.setLastGenerateTime(now);
        baseMapper.updateTimeById(template);
    }

    private void autoGenerateConference(Long templateId,
                                        Date triggerTime,
                                        CoConferenceTemplate template,
                                        List<CoConferenceTemplateUserDept> templateUserDepts,
                                        Map<Long, SecurityUserInfo> userInfoMap) {
        SecurityUserInfo userInfo = userInfoMap.get(template.getCreateBy());
        userInfo.setOrgId(template.getOrgId());
        userInfo.setOriginalUser(userInfo);
        try {
            HuakeSecurityContextHolder.setContext(userInfo);

            Date actualStartTime = combineDateParts(triggerTime, template.getAppointmentStartTime());
            Date actualEndTime = combineDateParts(triggerTime, template.getAppointmentEndTime());
            CoConferenceUpsertVo insertVo = new CoConferenceUpsertVo();
            CoConferenceBaseInfoVo baseInfo = new CoConferenceBaseInfoVo();
            baseInfo.setConferenceType(template.getConferenceType());
            baseInfo.setConferenceTypeName(template.getConferenceTypeName());
            baseInfo.setConferenceLevel(template.getConferenceLevel());
            baseInfo.setConferenceTheme(template.getConferenceTheme());
            baseInfo.setConferencePlace(template.getConferencePlace());
            baseInfo.setConferencePlaceName(template.getConferencePlaceName());
            baseInfo.setEarlyRemindMinute(15);
            baseInfo.setConferenceAgenda(template.getConferenceAgenda());
            baseInfo.setModeratorId(template.getModeratorId());
            baseInfo.setModeratorName(template.getModeratorName());
            baseInfo.setAppointmentStartTime(actualStartTime);
            baseInfo.setAppointmentEndTime(actualEndTime);
            baseInfo.setSource(1);
            baseInfo.setTemplateId(templateId);
            insertVo.setConferenceBaseInfoVo(baseInfo);

            Set<Long> userIds = templateUserDepts.stream().map(CoConferenceTemplateUserDept::getUserId).collect(Collectors.toSet());
            Set<SysDept> depts = userDeptService.getDeptByUserIds(userIds);

            CoConferenceUpsertVo.Conferee conferee = new CoConferenceUpsertVo.Conferee();
            List<CoConferenceUpsertVo.ConfereeInfo> addList = new ArrayList<>(templateUserDepts.size());
            for (CoConferenceTemplateUserDept templateUserDept : templateUserDepts) {
                CoConferenceUpsertVo.ConfereeInfo confereeInfo = new CoConferenceUpsertVo.ConfereeInfo();
                confereeInfo.setUserId(templateUserDept.getUserId());
                confereeInfo.setRealName(templateUserDept.getUserName());
                addList.add(confereeInfo);
            }
            conferee.setAddUserInfos(addList);
            insertVo.setConfereeInfos(conferee);

            CoConferenceUpsertVo.ParticipatingDept participatingDept = new CoConferenceUpsertVo.ParticipatingDept();
            participatingDept.setAddDeptIds(depts.stream().map(SysDept::getDeptId).toList());
            insertVo.setParticipatingDepts(participatingDept);
            conferenceMgtService.insert(insertVo);
        } catch (Exception e) {
            log.error("meeting template generate conference execute exception! templateInfo = {}, triggerTime = {}",
                    template, triggerTime, e);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<CoConferenceTemplate> taskTemplates = this.list(new LambdaQueryWrapper<CoConferenceTemplate>()
                .in(CoConferenceTemplate::getTemplateId, ids));
        for (CoConferenceTemplate template : taskTemplates) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(template.getTemplateCode());
            model.setObjId(template.getTemplateId());
            codes.add(model);
        }
        return codes;
    }
}
