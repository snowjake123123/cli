package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeStandardDimensionLibMapper;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeLibLevel;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import com.huake.erp.hr.entity.MGradeStandardDimensionLib;
import com.huake.erp.hr.enums.HrGradeLibTypeEnum;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionLibReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionLibSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardDimensionLibRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 关键维度库 服务实现类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Service
public class HrGradeStandardDimensionLibService extends ServiceImpl<HrGradeStandardDimensionLibMapper, HrGradeStandardDimensionLib> {

    @Resource
    private HrGradeLibLevelService hrGradeLibLevelService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrGradeStandardDimensionService standardDimensionService;

    @Resource
    private HrGradePostStandardDimensionService postStandardDimensionService;

    @Resource
    private MGradeStandardDimensionLibService mGradeStandardDimensionLibService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    public BaseResult<Page<HrGradeStandardDimensionLibRespVo>> getPage(HrGradeStandardDimensionLibReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeStandardDimensionLibRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeStandardDimensionLibRespVo> result = baseMapper.getPage(page, reqVo);
        fillLevelInfos(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<HrGradeStandardDimensionLibRespVo>> getList(HrGradeStandardDimensionLibReqVo reqVo) {
        buildPageReq(reqVo);
        List<HrGradeStandardDimensionLibRespVo> result = baseMapper.getList(reqVo);
        fillLevelInfos(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批量填充适用职级信息
     *
     * @param records 维度库记录列表
     */
    private void fillLevelInfos(List<HrGradeStandardDimensionLibRespVo> records) {
        if (CollectionUtils.isEmpty(records)) {
            return;
        }
        List<Long> libIds = records.stream()
                .map(HrGradeStandardDimensionLibRespVo::getId)
                .collect(Collectors.toList());

        // 查询关联表获取 libId -> levelId 映射
        Map<Long, List<Long>> libToLevelIds = hrGradeLibLevelService.getLibLevelIdMap(libIds, HrGradeLibTypeEnum.DIMENSION_LIB.getVal());
        if (libToLevelIds.isEmpty()) {
            return;
        }

        // 收集所有 levelId 并查询职级实体
        List<Long> allLevelIds = libToLevelIds.values().stream().flatMap(List::stream).distinct().collect(Collectors.toList());
        List<HrGradeLevel> allLevels = hrGradeLevelService.getEnableByIds(allLevelIds);
        if (CollectionUtils.isEmpty(allLevels)) {
            return;
        }
        Map<Long, HrGradeLevel> levelMap = allLevels.stream()
                .collect(Collectors.toMap(HrGradeLevel::getId, l -> l));

        for (HrGradeStandardDimensionLibRespVo record : records) {
            List<Long> levelIds = libToLevelIds.getOrDefault(record.getId(), new ArrayList<>());
            record.setLevels(levelIds.stream().map(levelMap::get).filter(Objects::nonNull).collect(Collectors.toList()));
        }
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeStandardDimensionLibReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(List<HrGradeStandardDimensionLibSaveVo> items) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();
        if (CollUtil.isEmpty(items)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Map<String, Long> countMap = items.stream().collect(Collectors.groupingBy(HrGradeStandardDimensionLibSaveVo::getDimensionName, Collectors.counting()));
        boolean hasDuplicate = countMap.entrySet().stream().anyMatch(e -> e.getValue() > 1);
        if (hasDuplicate) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_ALREADY_PUBLISHED);
        }
        // 1. 删除当前组织下所有关联表记录
        hrGradeLibLevelService.remove(new LambdaUpdateWrapper<HrGradeLibLevel>()
                .eq(HrGradeLibLevel::getType, HrGradeLibTypeEnum.DIMENSION_LIB.getVal())
                .eq(HrGradeLibLevel::getTenantId, tenantId));

        // 3. 处理主表数据：有id的更新，无id的新增
        List<HrGradeStandardDimensionLib> gradeStandardDimensionLibs = new ArrayList<>();
        List<HrGradeLibLevel> allLevelRelations = new ArrayList<>();
        for (HrGradeStandardDimensionLibSaveVo vo : items) {
            HrGradeStandardDimensionLib entity = new HrGradeStandardDimensionLib();
            // 无id：新增记录
            entity.setId(Objects.isNull(vo.getId()) ? IdWorker.getId() : vo.getId());
            entity.setDimensionName(vo.getDimensionName());
            entity.setEnable(vo.getEnable() != null ? vo.getEnable() : EnableDisableEnum.ENABLE.getValue());
            entity.setSortOrder(vo.getSortOrder() != null ? vo.getSortOrder() : 0);
            entity.setOrgId(orgId);
            entity.setTenantId(tenantId);
            entity.setCreateBy(userId);
            Date now = new Date();
            entity.setCreateTime(now);
            entity.setUpdateBy(userId);
            entity.setUpdateTime(now);
            entity.setDeleteFlag(0);
            gradeStandardDimensionLibs.add(entity);
            if (CollUtil.isNotEmpty(vo.getLevelIds())) {
                for (Long levelId : vo.getLevelIds()) {
                    HrGradeLibLevel relation = new HrGradeLibLevel();
                    relation.setId(IdWorker.getId());
                    relation.setLibId(entity.getId());
                    relation.setLevelId(levelId);
                    relation.setType(HrGradeLibTypeEnum.DIMENSION_LIB.getVal());
                    relation.setTenantId(tenantId);
                    allLevelRelations.add(relation);
                }
            }
        }
        if (CollUtil.isNotEmpty(gradeStandardDimensionLibs)) {
            saveOrUpdateBatch(gradeStandardDimensionLibs);
        }

        // 4. 全量插入关联表
        if (CollUtil.isNotEmpty(allLevelRelations)) {
            hrGradeLibLevelService.getBaseMapper().insertBatch(allLevelRelations);
        }
        return BaseResult.ofSuccess();
    }

    public List<Long> getLevelIdsByLibId(Long libId) {
        return hrGradeLibLevelService.getBaseMapper().selectLevelIdsByLibId(libId, HrGradeLibTypeEnum.DIMENSION_LIB.getVal());
    }

    /**
     * 将系统预置关键维度库数据拷贝到所有组织
     *
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> copyPresetData() {
        // 1. 获取所有有效的预置关键维度数据
        List<MGradeStandardDimensionLib> presetList = mGradeStandardDimensionLibService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess();
        }

        // 2. 获取所有组织
        List<SysOrganization> allOrgs = sysOrganizationService.getAllOrganization();
        if (CollUtil.isEmpty(allOrgs)) {
            return BaseResult.ofSuccess();
        }

        // 3. 为每个组织组装数据并批量插入
        List<HrGradeStandardDimensionLib> batchInsertList = new ArrayList<>();
        Date now = new Date();
        for (SysOrganization org : allOrgs) {
            for (MGradeStandardDimensionLib preset : presetList) {
                HrGradeStandardDimensionLib entity = new HrGradeStandardDimensionLib();
                entity.setId(IdWorker.getId());
                entity.setDimensionName(preset.getDimensionName());
                entity.setEnable(preset.getEnable());
                entity.setSortOrder(preset.getSortOrder());
                entity.setOrgId(org.getOrgId());
                entity.setTenantId(org.getTenantId());
                entity.setCreateBy(-1L);
                entity.setCreateTime(now);
                entity.setUpdateBy(-1L);
                entity.setUpdateTime(now);
                entity.setDeleteFlag(0);
                batchInsertList.add(entity);
            }
        }

        // 4. 分批批量插入
        if (CollUtil.isNotEmpty(batchInsertList)) {
            Lists.partition(batchInsertList, 1000).forEach(baseMapper::insertBatch);
        }
        return BaseResult.ofSuccess();
    }


    private void buildPageReq(HrGradeStandardDimensionLibReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
    }

    /**
     * 通过职级ID查询启用的关键维度库列表
     *
     * @param levelId 职级ID
     * @return 启用的关键维度库列表
     */
    public List<HrGradeStandardDimensionLib> selectEnabledByLevelId(Long levelId) {
        return baseMapper.selectByLevelId(levelId);
    }

    /**
     * 校验关键维度是否可删除（检查通用标准和岗位标准引用）
     *
     * @param id 关键维度库项ID
     * @return true=被引用, false=未引用
     */
    public BaseResult<Boolean> checkDelete(Long id) {
        HrGradeStandardDimensionLib libItem = getById(id);
        if (libItem == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 校验通用标准引用
        long standardCount = standardDimensionService.count(new LambdaQueryWrapper<HrGradeStandardDimension>()
                .eq(HrGradeStandardDimension::getDimensionLibId, id));
        if (standardCount > 0) {
            return BaseResult.ofSuccess(true);
        }
        // 校验岗位标准引用
        long postStandardCount = postStandardDimensionService.count(new LambdaQueryWrapper<HrGradePostStandardDimension>()
                .eq(HrGradePostStandardDimension::getDimensionLibId, id));
        return BaseResult.ofSuccess(postStandardCount > 0);
    }

    /**
     * 删除关键维度项（先解除通用标准和岗位标准关联，再删除库中项）
     *
     * @param id 关键维度库项ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(Long id) {
        // 解除通用标准中的关联关系
        standardDimensionService.remove(new LambdaQueryWrapper<HrGradeStandardDimension>()
                .eq(HrGradeStandardDimension::getDimensionLibId, id));
        // 解除岗位标准中的关联关系
        postStandardDimensionService.remove(new LambdaQueryWrapper<HrGradePostStandardDimension>()
                .eq(HrGradePostStandardDimension::getDimensionLibId, id));
        // 删除关联表中的记录
        hrGradeLibLevelService.remove(new LambdaQueryWrapper<HrGradeLibLevel>()
                .eq(HrGradeLibLevel::getLibId, id));
        // 删除库中项
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    @ReflectionMethod
    public BaseResult<Object> initData(Long tenantId, Long orgId) {
        // 1. 获取所有有效的预置关键维度数据
        List<MGradeStandardDimensionLib> presetList = mGradeStandardDimensionLibService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess();
        }
        // 3. 为每个组织组装数据并批量插入
        List<HrGradeStandardDimensionLib> batchInsertList = new ArrayList<>();
        Date now = new Date();
        for (MGradeStandardDimensionLib preset : presetList) {
            HrGradeStandardDimensionLib entity = new HrGradeStandardDimensionLib();
            entity.setId(IdWorker.getId());
            entity.setDimensionName(preset.getDimensionName());
            entity.setEnable(preset.getEnable());
            entity.setSortOrder(preset.getSortOrder());
            entity.setOrgId(orgId);
            entity.setTenantId(tenantId);
            entity.setCreateBy(-1L);
            entity.setCreateTime(now);
            entity.setUpdateBy(-1L);
            entity.setUpdateTime(now);
            entity.setDeleteFlag(0);
            batchInsertList.add(entity);
        }
        // 4. 分批批量插入
        if (CollUtil.isNotEmpty(batchInsertList)) {
            Lists.partition(batchInsertList, 1000).forEach(baseMapper::insertBatch);
        }
        return BaseResult.ofSuccess();
    }
}
