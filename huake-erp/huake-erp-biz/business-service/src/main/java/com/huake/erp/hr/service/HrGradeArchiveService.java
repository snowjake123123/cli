package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeArchiveLevelMapper;
import com.huake.erp.hr.dao.HrGradeArchiveMapper;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.HrGradeArchive;
import com.huake.erp.hr.entity.HrGradeArchiveLevel;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.enums.HrGradeChannelCategoryEnum;
import com.huake.erp.hr.enums.HrGradeSettingTypeEnum;
import com.huake.erp.hr.enums.HrGradeSnapshotSourceEnum;
import com.huake.erp.hr.util.WorkAgeCalcUtil;
import com.huake.erp.hr.vo.dto.HrGradeApplicationBasisSettingDto;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.req.HrGradeArchiveReqVo;
import com.huake.erp.hr.vo.req.HrGradeArchiveSaveVo;
import com.huake.erp.hr.vo.req.HrGradePostLevelDimensionReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationStandardVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelInfo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveTimelineVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelMappingRespVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 职级档案 服务实现类（主表 hr_grade_archive + 从表 hr_grade_archive_level）
 *
 * @author lwk
 * @since 2026-06-24
 */
@Service
public class HrGradeArchiveService extends ServiceImpl<HrGradeArchiveMapper, HrGradeArchive> {

    @Resource
    private HrGradeArchiveLevelMapper archiveLevelMapper;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private HrGradeStandardItemService standardItemService;

    @Resource
    private HrGradeStandardDimensionService standardDimensionService;

    @Resource
    private HrGradePostStandardDimensionService postStandardDimensionService;

    @Resource
    private HrGradeStandardService hrGradeStandardService;

    @Resource
    private HrEmployeeFileService hrEmployeeFileService;

    @Resource
    private HrGradePostStandardService hrGradePostStandardService;

    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;

    @Resource
    private HrEmployeeParamSettingService paramSettingService;

    @Resource
    private HrEmployeeJobHistoryService jobHistoryService;

    @Resource
    private HrGradeSettingService hrGradeSettingService;

    @Resource
    private HrGradeLevelMappingService hrGradeLevelMappingService;

    @Resource
    private HrGradeLevelChangeService hrGradeLevelChangeService;

    public BaseResult<Page<HrGradeArchiveRespVo>> getPage(HrGradeArchiveReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeArchiveRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeArchiveRespVo> result = baseMapper.getPage(page, reqVo);

        // 二次查询填充四个等级
        if (CollectionUtils.isNotEmpty(result.getRecords())) {
            List<Long> archiveIds = result.getRecords().stream()
                    .map(HrGradeArchiveRespVo::getArchiveId)
                    .collect(Collectors.toList());
            List<HrGradeArchiveLevelInfo> levelInfos = baseMapper.selectLevelsByArchiveIds(archiveIds);

            // 按 archiveId 分组
            Map<Long, List<HrGradeArchiveLevelInfo>> map = levelInfos.stream()
                    .collect(Collectors.groupingBy(HrGradeArchiveLevelInfo::getArchiveId));

            for (HrGradeArchiveRespVo vo : result.getRecords()) {
                if (!map.containsKey(vo.getArchiveId())) {
                    continue;
                }
                List<HrGradeArchiveLevelInfo> levels = map.get(vo.getArchiveId());
                // 设置主职级
                vo.setPrimaryLevelName(levels.stream().filter(HrGradeArchiveLevelInfo::getIsPrimary).map(HrGradeArchiveLevelInfo::getLevelFullMark).findFirst().orElse(null));
                Map<Integer, HrGradeArchiveLevelInfo> channelMap = levels.stream().filter(l -> Objects.nonNull(l.getChannelCategory()))
                        .collect(Collectors.toMap(HrGradeArchiveLevelInfo::getChannelCategory, l -> l, (a, b) -> a));
                channelMap.forEach((channelCategory, l) -> {
                    HrGradeChannelCategoryEnum channelMark = HrGradeChannelCategoryEnum.getChannelCategoryByValue(channelCategory);
                    if (channelMark == null) {
                        return;
                    }
                    switch (channelMark) {
                        case PROFESSIONAL -> vo.setProfessionalLevelName(l.getLevelFullMark());
                        case MANAGEMENT -> vo.setManagerLevelName(l.getLevelFullMark());
                        case TECHNICAL -> vo.setTechnicalLevelName(l.getLevelFullMark());
                        case PARTNER -> vo.setPartnerLevelName(l.getLevelFullMark());
                        default -> {
                        }
                    }
                });
            }
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeArchiveReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelUpdateBy(HrGradeArchiveReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelUpdateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelDept(HrGradeArchiveReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelDept(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelPost(HrGradeArchiveReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelPost(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询有职级档案的未离职员工（含员工信息和职级关联信息）
     *
     * @return 有档案的员工列表
     */
    public BaseResult<List<HrGradeArchiveDetailRespVo>> listEmployeesWithArchive() {
        SecurityUserInfo user = SecurityUtil.getUser();
        PermissionParamVo reqVo = new PermissionParamVo();
        // 数据权限过滤
        List<HrGradeArchiveDetailRespVo> result = baseMapper.listEmployeesWithArchive(reqVo, user.getOrgId());
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<Long> archiveIds = result.stream().map(HrGradeArchiveDetailRespVo::getArchiveId).collect(Collectors.toList());

        // 填充职级关联信息（简化版：只填充levelId和isPrimary）
        List<HrGradeArchiveLevelInfo> levelInfos = baseMapper.selectLevelsByArchiveIds(archiveIds);

        // 按 archiveId 分组
        Map<Long, List<HrGradeArchiveLevelInfo>> map = levelInfos.stream()
                .collect(Collectors.groupingBy(HrGradeArchiveLevelInfo::getArchiveId));
        // 填充司龄
        for (HrGradeArchiveDetailRespVo vo : result) {
            if (map.containsKey(vo.getArchiveId())) {
                List<HrGradeArchiveLevelInfo> hrGradeArchiveLevelInfos = map.get(vo.getArchiveId());
                List<HrGradeArchiveLevelVo> hrGradeArchiveLevelVos = BeanUtil.copyToList(hrGradeArchiveLevelInfos, HrGradeArchiveLevelVo.class);
                vo.setLevels(hrGradeArchiveLevelVos);
            }
            BaseResult<String> serviceYearsResult = hrEmployeeFileService.serviceYears(vo.getEmployeeId());
            if (serviceYearsResult.isSuccess()) {
                vo.setServiceYears(serviceYearsResult.getData());
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询职级档案关联的职级列表
     *
     * @param archiveId 档案ID
     * @return 该档案关联的所有职级信息
     */
    public BaseResult<List<HrGradeArchiveLevelVo>> getLevels(Long archiveId) {
        return BaseResult.ofSuccess(baseMapper.getDetailByArchiveId(archiveId));
    }

    /**
     * 通过岗位ID和职级ID查询通用标准关键维度与岗位标准关键维度
     * postId为null时不查询岗位标准维度
     *
     * @param reqVo 请求VO（postId可选，levelId必填）
     * @return 关键维度列表（source区分来源）
     */
    public BaseResult<List<HrGradeApplicationStandardVo>> getPostLevelDimensions(HrGradePostLevelDimensionReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<HrGradeApplicationStandardVo> result = new ArrayList<>();
        HrGradeApplicationBasisSettingDto settingDto = hrGradeSettingService.getSettingDtoByTypeAndOrgId(HrGradeSettingTypeEnum.APPLICATION_BASIS.getVal(), user.getOrgId());

        if (settingDto.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal())) {
            // 查询启用的通用标准关键维度
            HrGradeStandard universalStd = hrGradeStandardService.getOne(
                    Wrappers.<HrGradeStandard>lambdaQuery()
                            .eq(HrGradeStandard::getLevelId, reqVo.getLevelId())
                            .eq(HrGradeStandard::getStatus, 0)
                            .eq(HrGradeStandard::getDeleteFlag, 0)
                            .last("LIMIT 1"));
            if (universalStd != null) {
                List<HrGradeStandardDimension> dimensions = standardDimensionService.listByStandardId(universalStd.getId());
                for (HrGradeStandardDimension dim : dimensions) {
                    HrGradeApplicationStandardVo vo = new HrGradeApplicationStandardVo();
                    vo.setName(dim.getDimensionName());
                    vo.setDescription(dim.getDescription());
                    vo.setWeight(dim.getWeight());
                    vo.setSource(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal());
                    vo.setItemId(dim.getId());
                    vo.setStandardId(universalStd.getId());
                    vo.setLibId(dim.getDimensionLibId());
                    result.add(vo);
                }
            }
        } else if (settingDto.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.POST.getVal())) {
            // postId不为null时，查询启用的岗位标准关键维度
            if (reqVo.getPostId() != null) {
                HrGradePostStandard postStd = hrGradePostStandardService.getOne(
                        Wrappers.<HrGradePostStandard>lambdaQuery()
                                .eq(HrGradePostStandard::getPostId, reqVo.getPostId())
                                .eq(HrGradePostStandard::getLevelId, reqVo.getLevelId())
                                .eq(HrGradePostStandard::getStatus, 0)
                                .eq(HrGradePostStandard::getDeleteFlag, 0)
                                .last("LIMIT 1"));
                if (postStd != null) {
                    List<HrGradePostStandardDimension> postDimensions = postStandardDimensionService.listByStandardId(postStd.getId());
                    for (HrGradePostStandardDimension dim : postDimensions) {
                        HrGradeApplicationStandardVo vo = new HrGradeApplicationStandardVo();
                        vo.setName(dim.getDimensionName());
                        vo.setDescription(dim.getDescription());
                        vo.setWeight(dim.getWeight());
                        vo.setSource(HrGradeSnapshotSourceEnum.POST.getVal());
                        vo.setItemId(dim.getId());
                        vo.setStandardId(postStd.getId());
                        vo.setLibId(dim.getDimensionLibId());
                        result.add(vo);
                    }
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询职级档案详情
     *
     * @param archiveId 档案主表ID
     * @return 档案详情（含员工信息 + 职级标准数据）
     */
    public BaseResult<HrGradeArchiveDetailRespVo> detail(Long archiveId) {
        // 查询档案主表+员工信息
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradeArchiveDetailRespVo detailVo = baseMapper.getArchiveInfo(archiveId, SecurityUtil.getUser().getOrgId());
        if (detailVo == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 查询从表（职级关联记录）
        List<HrGradeArchiveLevelVo> levelVoList = baseMapper.getDetailByArchiveId(archiveId);
        if (CollUtil.isEmpty(levelVoList)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 设置主职级
        detailVo.setPrimaryLevelName(levelVoList.stream().filter(HrGradeArchiveLevelVo::getIsPrimary).map(HrGradeArchiveLevelVo::getLevelFullMark).findFirst().orElse(null));
        // 补充标准子表数据
        fillStandardInfo(levelVoList);
        detailVo.setLevels(levelVoList);

        // 查询职级动态时间线
        List<HrGradeArchiveTimelineVo> timeline = getTimeLine(archiveId);
        detailVo.setTimeline(timeline);

        // 获取计算司龄规则
        BaseResult<String> serviceYearsResult = hrEmployeeFileService.serviceYears(detailVo.getEmployeeId());
        if (serviceYearsResult.isSuccess()) {
            detailVo.setServiceYears(serviceYearsResult.getData());
        }
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 补充职级关联的标准子表数据（启用的通用标准入围标准项、通用标准关键维度、启用的岗位标准关键维度）
     *
     * @param voList 职级关联信息
     */
    private void fillStandardInfo(List<HrGradeArchiveLevelVo> voList) {
        List<Long> levelIds = voList.stream().map(HrGradeArchiveLevelVo::getLevelId).collect(Collectors.toList());
        Map<Long, HrGradeArchiveLevelVo> levelMap = voList.stream()
                .collect(Collectors.toMap(HrGradeArchiveLevelVo::getLevelId, l -> l, (a, b) -> a));

        // 1. 启用的通用标准 → 入围标准项 + 关键维度
        List<HrGradeStandard> universalStdList = hrGradeStandardService.list(Wrappers.<HrGradeStandard>lambdaQuery()
                .in(HrGradeStandard::getLevelId, levelIds)
                .eq(HrGradeStandard::getStatus, 0)
                .eq(HrGradeStandard::getDeleteFlag, 0));
        if (CollUtil.isNotEmpty(universalStdList)) {
            for (HrGradeStandard std : universalStdList) {
                HrGradeArchiveLevelVo vo = levelMap.get(std.getLevelId());
                if (vo != null) {
                    vo.setUniversalStandardItems(standardItemService.listByStandardId(std.getId()));
                    vo.setUniversalStandardDimensions(standardDimensionService.listByStandardId(std.getId()));
                }
            }
        }

        // 2. 启用的岗位标准 → 关键维度
        List<HrGradePostStandard> postStdList = hrGradePostStandardService.list(Wrappers.<HrGradePostStandard>lambdaQuery()
                .in(HrGradePostStandard::getLevelId, levelIds)
                .eq(HrGradePostStandard::getStatus, 0)
                .eq(HrGradePostStandard::getDeleteFlag, 0));
        if (CollUtil.isNotEmpty(postStdList)) {
            for (HrGradePostStandard std : postStdList) {
                HrGradeArchiveLevelVo vo = levelMap.get(std.getLevelId());
                if (vo != null) {
                    vo.setPostStandardDimensions(postStandardDimensionService.listByStandardId(std.getId()));
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrGradeArchiveSaveVo saveVo) {
        List<HrGradeArchiveLevelVo> levelVos = saveVo.getLevelVos();
        if (CollUtil.isEmpty(levelVos)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_ARCHIVE_NO_LEVELS);
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        if (saveVo.getId() == null) {
            // === 新增 ===
            long existCount = count(Wrappers.<HrGradeArchive>lambdaQuery()
                    .eq(HrGradeArchive::getEmployeeId, saveVo.getEmployeeId())
                    .eq(HrGradeArchive::getDeleteFlag, 0));
            if (existCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_ARCHIVE_EMPLOYEE_EXISTS);
            }
            // 插入主表
            HrGradeArchive archive = new HrGradeArchive();
            archive.setEmployeeId(saveVo.getEmployeeId());
            archive.setId(IdWorker.getId());
            // 生成档案编号
            String archiveCode = codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.RANK_FILES, BizSourceBillTypeEnum.RANK_FILES, archive.getId(), saveVo.getArchiveCode(), user.getOrgId(), user.getTenantId()));
            archive.setArchiveCode(archiveCode);
            archive.setOrgId(user.getOrgId());
            save(archive);

            // 批量插入从表
            List<HrGradeArchiveLevel> entityList = buildLevelEntities(levelVos, archive.getId(), user);
            archiveLevelMapper.insert(entityList);

            // 保存初始职级变更记录（changeType 为 null 表示初始职级）
            hrGradeLevelChangeService.saveBatchChanges(archive.getId(), entityList, 1, null, user);

            // 计算主职级
            updatePrimaryLevel(archive.getId());

            return BaseResult.ofSuccess(archive.getId());
        } else {
            // === 编辑 ===
            HrGradeArchive archive = getById(saveVo.getId());
            if (archive == null || archive.getDeleteFlag() == 1) {
                return BaseResult.ofFail(HrErrorCode.E72406);
            }
            // 更新主表
            archive.setEmployeeId(saveVo.getEmployeeId());
            archive.setUpdateBy(SecurityUtil.getCurrentUserId());
            updateById(archive);

            // 新增或更新从表记录
            for (HrGradeArchiveLevelVo levelVo : levelVos) {
                HrGradeArchiveLevel newLevel = new HrGradeArchiveLevel();
                if (levelVo.getId() != null) {
                    // 更新已有记录
                    newLevel.setId(levelVo.getId());
                    newLevel.setLevelId(levelVo.getLevelId());
                    newLevel.setEffectiveDate(levelVo.getEffectiveDate());
                    newLevel.setSortOrder(levelVo.getSortOrder());
                    archiveLevelMapper.updateById(newLevel);
                    // 更新职级变更记录
                    hrGradeLevelChangeService.updateChange(archive.getId(), levelVo, user);
                } else {
                    // 新增记录
                    newLevel.setId(IdWorker.getId());
                    newLevel.setArchiveId(archive.getId());
                    newLevel.setLevelId(levelVo.getLevelId());
                    newLevel.setEffectiveDate(levelVo.getEffectiveDate());
                    newLevel.setSortOrder(levelVo.getSortOrder());
                    newLevel.setOrgId(user.getOrgId());
                    newLevel.setTenantId(user.getTenantId());
                    archiveLevelMapper.insert(newLevel);
                    // 新增资级变更记录（changeType 为 null 表示初始职级）
                    hrGradeLevelChangeService.saveChange(archive.getId(), levelVo.getLevelId(),  levelVo.getId(), levelVo.getEffectiveDate(), 1, null, levelVo.getSortOrder(), user);
                }
            }
            // 计算主职级
            updatePrimaryLevel(archive.getId());
            return BaseResult.ofSuccess(archive.getId());
        }
    }

    /**
     * 构建从表实体列表
     */
    private List<HrGradeArchiveLevel> buildLevelEntities(List<HrGradeArchiveLevelVo> levelVos, Long archiveId, SecurityUserInfo user) {
        List<HrGradeArchiveLevel> entityList = new ArrayList<>();
        for (HrGradeArchiveLevelVo levelVo : levelVos) {
            HrGradeArchiveLevel entity = new HrGradeArchiveLevel();
            entity.setId(IdWorker.getId());
            entity.setArchiveId(archiveId);
            entity.setLevelId(levelVo.getLevelId());
            entity.setEffectiveDate(levelVo.getEffectiveDate());
            entity.setSortOrder(levelVo.getSortOrder());
            entity.setOrgId(user.getOrgId());
            entity.setTenantId(user.getTenantId());
            entityList.add(entity);
        }
        return entityList;
    }

    /**
     * 根据等级映射规则更新主职级
     * 比较档案中所有职级的比较分值，分值最高的为主职级
     *
     * @param archiveId 档案ID
     */
    public void updatePrimaryLevel(Long archiveId) {
        // 查询档案中所有职级
        List<HrGradeArchiveLevel> levels = archiveLevelMapper.selectList(
                new LambdaQueryWrapper<HrGradeArchiveLevel>()
                        .eq(HrGradeArchiveLevel::getArchiveId, archiveId));
        if (CollUtil.isEmpty(levels)) {
            return;
        }
        Long primaryLevelId = null;
        if (levels.size() == 1) {
            primaryLevelId = levels.get(0).getLevelId();
        } else {
            // 收集levelId，按需查询映射
            List<Long> levelIds = levels.stream()
                    .map(HrGradeArchiveLevel::getLevelId)
                    .collect(Collectors.toList());

            // 通过levelIds查询映射
            List<HrGradeLevelMappingRespVo> mappings = hrGradeLevelMappingService.listByLevelIds(levelIds);
            if (CollUtil.isEmpty(mappings)) {
                return;
            }

            // 构建 levelId -> compareScore 映射
            Map<Long, Integer> levelScoreMap = new HashMap<>();
            for (HrGradeLevelMappingRespVo mapping : mappings) {
                levelScoreMap.put(mapping.getLevelId(), mapping.getCompareScore());
            }

            // 找出比较分值最高的职级作为主职级
            int maxScore = Integer.MIN_VALUE;
            for (HrGradeArchiveLevel level : levels) {
                Integer score = levelScoreMap.get(level.getLevelId());
                if (score != null && score > maxScore) {
                    maxScore = score;
                    primaryLevelId = level.getLevelId();
                }
            }
        }

        // 更新主职级标记
        if (primaryLevelId != null) {
            for (HrGradeArchiveLevel level : levels) {
                int isPrimary = level.getLevelId().equals(primaryLevelId)
                        ? NumberConstants.INTEGER_ONE : NumberConstants.INTEGER_ZERO;
                if (level.getIsPrimary() == null || level.getIsPrimary() != isPrimary) {
                    level.setIsPrimary(isPrimary);
                    archiveLevelMapper.updateById(level);
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.E72412);
        }
        // 物理删除关联从表
        archiveLevelMapper.delete(new LambdaQueryWrapper<HrGradeArchiveLevel>()
                .in(HrGradeArchiveLevel::getArchiveId, ids));

        // 逻辑删除主表
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<HrGradeArchiveLevelVo> getGradeStandard(Long archiveId) {
        List<HrGradeArchiveLevelVo> levelVoList = baseMapper.getDetailByArchiveId(archiveId);
        if (CollUtil.isEmpty(levelVoList)) {
            return BaseResult.ofSuccess();
        }
        fillStandardInfo(levelVoList);
        return BaseResult.ofSuccess(levelVoList.get(0));
    }

    /**
     * 查询当前用户的职级档案详情
     *
     * @return 当前用户的档案详情
     */
    public BaseResult<HrGradeArchiveDetailRespVo> detailByCurrentUser() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long employeeId = hrEmployeePermissionService.getEmployeeIdByUserId(user.getUserId());
        if (employeeId == null) {
            return BaseResult.ofSuccess();
        }
        HrGradeArchive archive = getOne(new LambdaQueryWrapper<HrGradeArchive>()
                .eq(HrGradeArchive::getEmployeeId, employeeId)
                .eq(HrGradeArchive::getDeleteFlag, 0));
        if (archive == null) {
            return BaseResult.ofSuccess();
        }
        return detail(archive.getId());
    }

    /**
     * 查询所有无职级档案的未离职员工信息
     *
     * @return 无档案的员工列表
     */
    public BaseResult<List<HrEmployeeFileSelectRespVo>> listEmployeesWithoutArchive() {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrEmployeeFileSelectReqVo reqVo = new HrEmployeeFileSelectReqVo();
        reqVo.setOrgId(user.getOrgId());
        // 查询所有无职级档案的未离职员工信息
        List<HrEmployeeFileSelectRespVo> hrEmployeeFileSelectRespVos = selectEmployeesWithoutArchive(reqVo, user);
        // 计算司龄
        if (CollUtil.isEmpty(hrEmployeeFileSelectRespVos)) {
            return BaseResult.ofSuccess(hrEmployeeFileSelectRespVos);
        }
        List<Long> employeeIds = hrEmployeeFileSelectRespVos.stream().map(HrEmployeeFileSelectRespVo::getId).collect(Collectors.toList());
        // 查询员工的任职履历
        List<HrEmployeeJobHistory> jobHistoryList = jobHistoryService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<>(HrEmployeeJobHistory.class)
                        .in(HrEmployeeJobHistory::getEmployeeId, employeeIds));
        Map<Long, List<HrEmployeeJobHistory>> employeeJobHistoriesMap = jobHistoryList.stream().collect(Collectors.groupingBy(HrEmployeeJobHistory::getEmployeeId));
        // 获取计算司龄规则
        List<HrParamSettingRespVo> settingsResp = paramSettingService.getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue()));
        if (CollUtil.isNotEmpty(settingsResp)) {
            HrParamSettingRespVo hrParamSettingRespVo = settingsResp.get(0);
            // 计算司龄
            Date nowDate = new Date();
            for (HrEmployeeFileSelectRespVo record : hrEmployeeFileSelectRespVos) {
                if (employeeJobHistoriesMap.containsKey(record.getId())) {
                    List<HrEmployeeJobHistory> employeeJobHistories = employeeJobHistoriesMap.get(record.getId());
                    String serviceYears = WorkAgeCalcUtil.calcWorkAge(
                            nowDate,
                            Integer.valueOf(hrParamSettingRespVo.getParamValue()),
                            employeeJobHistories
                    );
                    record.setServiceYears(serviceYears);
                }
            }
        }
        return BaseResult.ofSuccess(hrEmployeeFileSelectRespVos);
    }

    /**
     * 查询所有无职级档案的未离职员工信息
     *
     * @param reqVo 查询Vo
     * @param user  当前登录用户
     * @return {@link List }<{@link HrEmployeeFileSelectRespVo }>
     */
    public List<HrEmployeeFileSelectRespVo> selectEmployeesWithoutArchive(HrEmployeeFileSelectReqVo reqVo, SecurityUserInfo user) {
        // 数据权限过滤
        hrEmployeePermissionService.applyPermissionForSelect(reqVo, user);
        return baseMapper.selectEmployeesWithoutArchive(reqVo);
    }

    private void buildPageReq(HrGradeArchiveReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
    }

    /**
     * 查询职级档案动态时间线
     * 从职级变更表查询
     *
     * @param archiveId 档案ID
     * @return 时间线列表（按时间倒序）
     */
    public List<HrGradeArchiveTimelineVo> getTimeLine(Long archiveId) {
        return baseMapper.getLevelChangeTimeline(archiveId);
    }
}
