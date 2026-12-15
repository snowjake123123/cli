package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeStandardItemLibMapper;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeLibLevel;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import com.huake.erp.hr.entity.HrGradeStandardItemLib;
import com.huake.erp.hr.entity.MGradeStandardItemLib;
import com.huake.erp.hr.enums.HrGradeLibTypeEnum;
import com.huake.erp.hr.vo.req.HrGradeStandardItemLibReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardItemLibSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardItemLibRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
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
 * 入围标准库 服务实现类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Service
public class HrGradeStandardItemLibService extends ServiceImpl<HrGradeStandardItemLibMapper, HrGradeStandardItemLib> {

    @Resource
    private HrGradeLibLevelService hrGradeLibLevelService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrGradeStandardItemService standardItemService;

    @Resource
    private MGradeStandardItemLibService mGradeStandardItemLibService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    public BaseResult<Page<HrGradeStandardItemLibRespVo>> getPage(HrGradeStandardItemLibReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeStandardItemLibRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeStandardItemLibRespVo> result = baseMapper.getPage(page, reqVo);
        fillLevelInfos(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<HrGradeStandardItemLibRespVo>> getList(HrGradeStandardItemLibReqVo reqVo) {
        buildPageReq(reqVo);
        List<HrGradeStandardItemLibRespVo> result = baseMapper.getList(reqVo);
        fillLevelInfos(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批量填充适用职级信息
     *
     * @param records 标准库记录列表
     */
    private void fillLevelInfos(List<HrGradeStandardItemLibRespVo> records) {
        if (CollectionUtils.isEmpty(records)) {
            return;
        }
        List<Long> libIds = records.stream()
                .map(HrGradeStandardItemLibRespVo::getId)
                .collect(Collectors.toList());

        // 查询关联表获取 libId -> levelId 映射
        Map<Long, List<Long>> libToLevelIds = hrGradeLibLevelService.getLibLevelIdMap(libIds, HrGradeLibTypeEnum.ITEM_LIB.getVal());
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

        for (HrGradeStandardItemLibRespVo record : records) {
            List<Long> levelIds = libToLevelIds.getOrDefault(record.getId(), new ArrayList<>());
            record.setLevels(levelIds.stream().map(levelMap::get).filter(Objects::nonNull).collect(Collectors.toList()));
        }
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeStandardItemLibReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(List<HrGradeStandardItemLibSaveVo> items) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();
        if (CollUtil.isEmpty(items)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 1. 删除当前组织下所有关联表记录
        hrGradeLibLevelService.remove(new LambdaUpdateWrapper<HrGradeLibLevel>()
                .eq(HrGradeLibLevel::getType, HrGradeLibTypeEnum.ITEM_LIB.getVal())
                .eq(HrGradeLibLevel::getTenantId, tenantId));
        // 3. 处理主表数据：有id的更新，无id的新增
        List<HrGradeStandardItemLib> gradeStandardItemLibs = new ArrayList<>();
        List<HrGradeLibLevel> allLevelRelations = new ArrayList<>();
        for (HrGradeStandardItemLibSaveVo vo : items) {
            HrGradeStandardItemLib entity = new HrGradeStandardItemLib();
            entity.setId(Objects.isNull(vo.getId()) ? IdWorker.getId() : vo.getId());
            entity.setItemName(vo.getItemName());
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
            gradeStandardItemLibs.add(entity);
            if (CollUtil.isNotEmpty(vo.getLevelIds())) {
                for (Long levelId : vo.getLevelIds()) {
                    HrGradeLibLevel relation = new HrGradeLibLevel();
                    relation.setId(IdWorker.getId());
                    relation.setLibId(entity.getId());
                    relation.setLevelId(levelId);
                    relation.setType(HrGradeLibTypeEnum.ITEM_LIB.getVal());
                    relation.setTenantId(tenantId);
                    allLevelRelations.add(relation);
                }
            }
        }
        if (CollUtil.isNotEmpty(gradeStandardItemLibs)) {
            saveOrUpdateBatch(gradeStandardItemLibs);
        }
        // 4. 全量插入关联表
        if (CollUtil.isNotEmpty(allLevelRelations)) {
            hrGradeLibLevelService.getBaseMapper().insertBatch(allLevelRelations);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 将系统预置入围标准库数据拷贝到所有组织
     *
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> copyPresetData() {
        // 1. 获取所有有效的预置入围标准数据
        List<MGradeStandardItemLib> presetList = mGradeStandardItemLibService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 获取所有组织
        List<SysOrganization> allOrgs = sysOrganizationService.getAllOrganization();
        if (CollUtil.isEmpty(allOrgs)) {
            return BaseResult.ofSuccess(true);
        }

        // 3. 为每个组织组装数据并批量插入
        List<HrGradeStandardItemLib> batchInsertList = new ArrayList<>();
        Date now = new Date();
        for (SysOrganization org : allOrgs) {
            for (MGradeStandardItemLib preset : presetList) {
                HrGradeStandardItemLib entity = new HrGradeStandardItemLib();
                entity.setId(IdWorker.getId());
                entity.setItemName(preset.getItemName());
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
        return BaseResult.ofSuccess(true);
    }

    private void buildPageReq(HrGradeStandardItemLibReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
    }

    /**
     * 通过职级ID查询启用的入围标准库列表
     *
     * @param levelId 职级ID
     * @return 启用的入围标准库列表
     */
    public List<HrGradeStandardItemLib> selectEnabledByLevelId(Long levelId) {
        return baseMapper.selectByLevelId(levelId);
    }

    /**
     * 校验入围标准项是否可删除（检查通用标准引用）
     *
     * @param id 入围标准库项ID
     * @return true=被引用, false=未引用
     */
    public BaseResult<Boolean> checkDelete(Long id) {
        HrGradeStandardItemLib libItem = getById(id);
        if (libItem == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 校验通用标准引用（入围标准库不存在岗位标准引用）
        long standardCount = standardItemService.count(new LambdaQueryWrapper<HrGradeStandardItem>()
                .eq(HrGradeStandardItem::getItemLibId, id));
        return BaseResult.ofSuccess(standardCount > 0);
    }

    /**
     * 删除入围标准项（先解除通用标准关联，再删除库中项）
     *
     * @param id 入围标准库项ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(Long id) {
        // 解除通用标准中的关联关系
        standardItemService.remove(new LambdaQueryWrapper<HrGradeStandardItem>()
                .eq(HrGradeStandardItem::getItemLibId, id));
        // 删除关联表中的记录
        hrGradeLibLevelService.remove(new LambdaQueryWrapper<HrGradeLibLevel>()
                .eq(HrGradeLibLevel::getLibId, id));
        // 删除库中项
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    @ReflectionMethod
    public BaseResult<Object> initData(Long tenantId, Long orgId) {
        // 1. 获取所有有效的预置入围标准数据
        List<MGradeStandardItemLib> presetList = mGradeStandardItemLibService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }
        // 3. 为每个组织组装数据并批量插入
        List<HrGradeStandardItemLib> batchInsertList = new ArrayList<>();
        Date now = new Date();
        for (MGradeStandardItemLib preset : presetList) {
            HrGradeStandardItemLib entity = new HrGradeStandardItemLib();
            entity.setId(IdWorker.getId());
            entity.setItemName(preset.getItemName());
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
