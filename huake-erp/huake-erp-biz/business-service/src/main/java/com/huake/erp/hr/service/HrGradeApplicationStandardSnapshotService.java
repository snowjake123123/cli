package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeApplicationStandardSnapshotMapper;
import com.huake.erp.hr.dao.HrGradePostStandardDimensionMapper;
import com.huake.erp.hr.dao.HrGradeStandardMapper;
import com.huake.erp.hr.entity.HrGradeApplicationStandardSnapshot;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.enums.HrGradeSnapshotSourceEnum;
import com.huake.erp.hr.vo.resp.HrGradeApplicationStandardVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 职级申请标准快照 服务实现类
 * 提供快照转换和三路分流的公共方法
 *
 * @author lwk
 * @since 2026-07-12
 */
@Service
public class HrGradeApplicationStandardSnapshotService
        extends ServiceImpl<HrGradeApplicationStandardSnapshotMapper, HrGradeApplicationStandardSnapshot> {

    @Resource
    private HrGradeStandardMapper hrGradeStandardMapper;

    @Resource
    private HrGradeStandardDimensionService hrGradeStandardDimensionService;

    @Resource
    private HrGradePostStandardService hrGradePostStandardService;

    @Resource
    private HrGradePostStandardDimensionMapper postStandardDimensionMapper;

    /**
     * 快照实体转VO
     */
    public HrGradeApplicationStandardVo convertSnapshot(HrGradeApplicationStandardSnapshot s) {
        HrGradeApplicationStandardVo vo = new HrGradeApplicationStandardVo();
        vo.setId(s.getId());
        vo.setName(s.getItemName());
        vo.setDescription(s.getDescription());
        vo.setWeight(s.getWeight());
        vo.setCaseDescription(s.getCaseDescription());
        vo.setSource(s.getSource());
        vo.setItemId(s.getItemId());
        vo.setStandardId(s.getStandardId());
        vo.setLibId(s.getLibId());
        return vo;
    }

    /**
     * 从快照列表中按source分流：通用标准关键维度、岗位标准关键维度
     *
     * @param snapshots 快照列表
     * @param standardDimensions 通用标准关键维度（source=1）
     * @param postStandardDimensions 岗位标准关键维度（source=2）
     */
    public void splitSnapshots(List<HrGradeApplicationStandardSnapshot> snapshots,
                               List<HrGradeApplicationStandardVo> standardDimensions,
                               List<HrGradeApplicationStandardVo> postStandardDimensions) {
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        standardDimensions.addAll(snapshots.stream()
                .filter(s -> s.getSource() != null && s.getSource().equals(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal()))
                .map(this::convertSnapshot)
                .collect(Collectors.toList()));
        postStandardDimensions.addAll(snapshots.stream()
                .filter(s -> s.getSource() != null && s.getSource().equals(HrGradeSnapshotSourceEnum.POST.getVal()))
                .map(this::convertSnapshot)
                .collect(Collectors.toList()));
    }

    /**
     * 保存申请标准快照（关键维度）
     * 根据申请依据设置决定保存哪种标准的关键维度
     * applicationBasis=1：只保存通用标准关键维度
     * applicationBasis=2：只保存岗位标准关键维度
     *
     * @param applicationId 申请ID
     * @param targetLevelId 目标职级ID
     * @param applicationBasis 申请依据类型：1-通用标准，2-岗位标准（对应HrGradeSnapshotSourceEnum）
     */
    public void saveSnapshots(Long applicationId, Long targetLevelId, Integer applicationBasis) {
        // 删除原有快照
        baseMapper.delete(new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                .eq(HrGradeApplicationStandardSnapshot::getApplicationId, applicationId));

        SecurityUserInfo user = SecurityUtil.getUser();
        List<HrGradeApplicationStandardSnapshot> allSnapshots = new ArrayList<>();

        // 根据申请依据类型决定保存哪种标准的关键维度
        if (applicationBasis == null || applicationBasis.equals(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal())) {
            // 通用标准：保存通用标准关键维度
            HrGradeStandard standard = hrGradeStandardMapper.selectEnableByLevelId(targetLevelId);
            if (standard != null) {
                List<HrGradeStandardDimension> dimensions = hrGradeStandardDimensionService.listByStandardId(standard.getId());
                if (CollUtil.isNotEmpty(dimensions)) {
                    for (int i = 0; i < dimensions.size(); i++) {
                        HrGradeStandardDimension dim = dimensions.get(i);
                        HrGradeApplicationStandardSnapshot snapshot = new HrGradeApplicationStandardSnapshot();
                        snapshot.setApplicationId(applicationId);
                        snapshot.setSource(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal());
                        snapshot.setItemId(dim.getId());
                        snapshot.setStandardId(standard.getId());
                        snapshot.setLibId(dim.getDimensionLibId());
                        snapshot.setItemName(dim.getDimensionName());
                        snapshot.setDescription(dim.getDescription());
                        snapshot.setWeight(dim.getWeight());
                        snapshot.setSortOrder(i);
                        snapshot.setTenantId(user.getTenantId());
                        snapshot.setOrgId(user.getOrgId());
                        allSnapshots.add(snapshot);
                    }
                }
            }
        }

        if (applicationBasis != null && applicationBasis.equals(HrGradeSnapshotSourceEnum.POST.getVal())) {
            // 岗位标准：保存岗位标准关键维度
            HrGradePostStandard postStandard = hrGradePostStandardService.getOne(
                    new LambdaQueryWrapper<HrGradePostStandard>()
                            .eq(HrGradePostStandard::getLevelId, targetLevelId)
                            .eq(HrGradePostStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                            .eq(HrGradePostStandard::getStatus, NumberConstants.INTEGER_ONE)
                            .orderByDesc(HrGradePostStandard::getVersionCode)
                            .last("LIMIT 1"));
            if (postStandard != null) {
                List<HrGradePostStandardDimension> postDimensions = postStandardDimensionMapper.selectList(
                        new LambdaQueryWrapper<HrGradePostStandardDimension>()
                                .eq(HrGradePostStandardDimension::getStandardId, postStandard.getId())
                                .orderByAsc(HrGradePostStandardDimension::getSortOrder));
                if (CollUtil.isNotEmpty(postDimensions)) {
                    for (int i = 0; i < postDimensions.size(); i++) {
                        HrGradePostStandardDimension dim = postDimensions.get(i);
                        HrGradeApplicationStandardSnapshot snapshot = new HrGradeApplicationStandardSnapshot();
                        snapshot.setApplicationId(applicationId);
                        snapshot.setSource(HrGradeSnapshotSourceEnum.POST.getVal());
                        snapshot.setItemId(dim.getId());
                        snapshot.setStandardId(postStandard.getId());
                        snapshot.setLibId(dim.getDimensionLibId());
                        snapshot.setItemName(dim.getDimensionName());
                        snapshot.setDescription(dim.getDescription());
                        snapshot.setWeight(dim.getWeight());
                        snapshot.setSortOrder(i);
                        snapshot.setTenantId(user.getTenantId());
                        snapshot.setOrgId(user.getOrgId());
                        allSnapshots.add(snapshot);
                    }
                }
            }
        }

        if (CollUtil.isNotEmpty(allSnapshots)) {
            baseMapper.insertBatch(allSnapshots);
        }
    }

    /**
     * 从前端传入的关键维度列表保存快照
     *
     * @param applicationId 申请ID
     * @param dimensions 关键维度列表
     */
    public void saveSnapshotsFromVo(Long applicationId, List<HrGradeApplicationStandardVo> dimensions) {
        // 删除原有快照
        baseMapper.delete(new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                .eq(HrGradeApplicationStandardSnapshot::getApplicationId, applicationId));

        if (CollUtil.isEmpty(dimensions)) {
            return;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        List<HrGradeApplicationStandardSnapshot> allSnapshots = new ArrayList<>();
        for (int i = 0; i < dimensions.size(); i++) {
            HrGradeApplicationStandardVo dim = dimensions.get(i);
            HrGradeApplicationStandardSnapshot snapshot = new HrGradeApplicationStandardSnapshot();
            snapshot.setApplicationId(applicationId);
            snapshot.setSource(dim.getSource());
            snapshot.setItemId(dim.getItemId());
            snapshot.setStandardId(dim.getStandardId());
            snapshot.setLibId(dim.getLibId());
            snapshot.setItemName(dim.getName());
            snapshot.setDescription(dim.getDescription());
            snapshot.setWeight(dim.getWeight());
            snapshot.setCaseDescription(dim.getCaseDescription());
            snapshot.setSortOrder(i);
            snapshot.setTenantId(user.getTenantId());
            snapshot.setOrgId(user.getOrgId());
            allSnapshots.add(snapshot);
        }
        baseMapper.insertBatch(allSnapshots);
    }

    /**
     * 校验申请快照中关键维度的权重合计是否等于100
     *
     * @param applicationId 申请ID
     * @return 校验结果：通过返回true，不通过返回错误码
     */
    public BaseResult<Object> validateWeightTotal(Long applicationId) {
        List<HrGradeApplicationStandardSnapshot> snapshots = baseMapper.selectList(
                new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                        .eq(HrGradeApplicationStandardSnapshot::getApplicationId, applicationId));
        if (CollUtil.isEmpty(snapshots)) {
            return BaseResult.ofSuccess();
        }
        int totalWeight = 0;
        for (HrGradeApplicationStandardSnapshot snapshot : snapshots) {
            if (snapshot.getWeight() != null) {
                totalWeight += snapshot.getWeight();
            }
        }
        if (totalWeight != NumberConstants.ONE_HUNDRED) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_WEIGHT_NOT_100);
        }
        return BaseResult.ofSuccess();
    }
}
