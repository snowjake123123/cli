package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeLevelMapper;
import com.huake.erp.hr.dao.HrGradeLevelMappingMapper;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeLevelMapping;
import com.huake.erp.hr.entity.MGradeLevelMapping;
import com.huake.erp.hr.vo.resp.HrGradeLevelMappingRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 职级等级映射 服务实现类
 * 管理比较分值与通道职级的对应关系
 *
 * @author lwk
 * @since 2026-07-03
 */
@Slf4j
@Service
public class HrGradeLevelMappingService extends ServiceImpl<HrGradeLevelMappingMapper, HrGradeLevelMapping> {

    @Resource
    private MGradeLevelMappingService mGradeLevelMappingService;
    @Resource
    private HrGradeLevelMapper hrGradeLevelMapper;

    /**
     * 查询全部等级映射（关联查询通道名称，按比较分值倒序）
     */
    public BaseResult<List<HrGradeLevelMappingRespVo>> listAll() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<HrGradeLevelMappingRespVo> list = baseMapper.listAllWithChannelName(user.getOrgId());
        return BaseResult.ofSuccess(list);
    }

    /**
     * 根据多个职级ID查询等级映射
     *
     * @param levelIds 职级ID列表
     * @return 等级映射列表
     */
    public List<HrGradeLevelMappingRespVo> listByLevelIds(List<Long> levelIds) {
        if (CollUtil.isEmpty(levelIds)) {
            return new ArrayList<>();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.listByLevelIds(user.getOrgId(), levelIds);
    }

    /**
     * 全量保存等级映射：先删后插
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> save(List<HrGradeLevelMapping> mappings) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除原有配置
        remove(new LambdaQueryWrapper<HrGradeLevelMapping>()
                .eq(HrGradeLevelMapping::getOrgId, user.getOrgId()));
        // 插入新配置
        if (CollUtil.isNotEmpty(mappings)) {
            for (HrGradeLevelMapping m : mappings) {
                m.setOrgId(user.getOrgId());
                m.setTenantId(user.getTenantId());
            }
            saveBatch(mappings);
        }
        return BaseResult.ofSuccess(true);
    }

    /**
     * 复制预置等级映射数据到所有组织
     * 查询 T/M/H/P 通道下的所有职级，通过 level_full_mark 匹配预置数据
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> copyPresetData() {
        // 1. 查询预置映射数据（直接含 level_full_mark）
        List<MGradeLevelMapping> presetList = mGradeLevelMappingService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 查询 T/M/H/P 通道下的所有职级（忽略租户）
        List<String> channelMarks = Arrays.asList("T", "M", "H", "P");
        List<HrGradeLevel> allLevels = hrGradeLevelMapper.listByChannelMarks(channelMarks);
        if (CollUtil.isEmpty(allLevels)) {
            return BaseResult.ofSuccess(true);
        }

        // 3. 按 (orgId, levelFullMark) 分组，用于匹配各组织的职级
        Map<String, List<HrGradeLevel>> orgMarkLevelsMap = allLevels.stream()
                .collect(Collectors.groupingBy(l -> l.getOrgId() + ":" + l.getLevelFullMark()));

        // 4. 获取所有组织ID及其租户ID
        Map<Long, Long> orgTenantMap = allLevels.stream()
                .collect(Collectors.toMap(HrGradeLevel::getOrgId, HrGradeLevel::getTenantId, (v1, v2) -> v1));

        // 5. 为每个组织复制预置数据
        int totalInserted = 0;
        for (Map.Entry<Long, Long> entry : orgTenantMap.entrySet()) {
            Long orgId = entry.getKey();
            Long tenantId = entry.getValue();
            List<HrGradeLevelMapping> batchList = new ArrayList<>();
            for (MGradeLevelMapping preset : presetList) {
                String key = orgId + ":" + preset.getLevelFullMark();
                List<HrGradeLevel> matchedLevels = orgMarkLevelsMap.get(key);
                if (CollUtil.isEmpty(matchedLevels)) {
                    continue;
                }
                Long orgLevelId = matchedLevels.get(0).getId();

                HrGradeLevelMapping mapping = new HrGradeLevelMapping();
                mapping.setId(IdWorker.getId());
                mapping.setCompareScore(preset.getCompareScore());
                mapping.setLevelId(orgLevelId);
                mapping.setOrgId(orgId);
                mapping.setTenantId(tenantId);
                batchList.add(mapping);
            }

            if (CollUtil.isNotEmpty(batchList)) {
                Lists.partition(batchList, 1000).forEach(baseMapper::insertBatch);
                totalInserted += batchList.size();
            }
        }
        log.info("复制职级等级映射预置数据完成，组织数：{}，总插入数：{}", orgTenantMap.size(), totalInserted);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 为单个组织初始化等级映射数据
     * 查询 T/M/H/P 通道下的职级，通过 level_full_mark 匹配预置数据
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    public BaseResult<Object> initData(Long tenantId, Long orgId) {
        // 1. 查询预置映射数据（直接含 level_full_mark）
        List<MGradeLevelMapping> presetList = mGradeLevelMappingService.list();
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 查询该组织 T/M/H/P 通道下的职级
        List<String> channelMarks = Arrays.asList("T", "M", "H", "P");
        List<HrGradeLevel> orgLevels = hrGradeLevelMapper.listByChannelMarks(channelMarks);
        orgLevels = orgLevels.stream()
                .filter(l -> orgId.equals(l.getOrgId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(orgLevels)) {
            return BaseResult.ofSuccess(true);
        }

        // 3. 构建 levelFullMark → levelId 映射
        Map<String, Long> markToLevelId = orgLevels.stream()
                .collect(Collectors.toMap(HrGradeLevel::getLevelFullMark, HrGradeLevel::getId, (v1, v2) -> v1));

        // 4. 组装数据
        List<HrGradeLevelMapping> batchList = new ArrayList<>();
        for (MGradeLevelMapping preset : presetList) {
            Long orgLevelId = markToLevelId.get(preset.getLevelFullMark());
            if (orgLevelId == null) {
                continue;
            }

            HrGradeLevelMapping mapping = new HrGradeLevelMapping();
            mapping.setId(IdWorker.getId());
            mapping.setCompareScore(preset.getCompareScore());
            mapping.setLevelId(orgLevelId);
            mapping.setOrgId(orgId);
            mapping.setTenantId(tenantId);
            batchList.add(mapping);
        }

        // 5. 分批批量插入
        if (CollUtil.isNotEmpty(batchList)) {
            Lists.partition(batchList, 1000).forEach(baseMapper::insertBatch);
            log.info("初始化职级等级映射数据完成，组织：{}，数量：{}", orgId, batchList.size());
        }
        return BaseResult.ofSuccess();
    }
}
