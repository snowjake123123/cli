package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrGradePostStandardDimensionMapper;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionSaveVo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 岗位标准关键维度 服务实现类
 *
 * @author lwk
 * @since 2026-06-23
 */
@Service
public class HrGradePostStandardDimensionService extends ServiceImpl<HrGradePostStandardDimensionMapper, HrGradePostStandardDimension> {

    /**
     * 批量保存岗位标准关键维度（先删后插）
     *
     * @param standardId 岗位标准主表ID
     * @param dimensions 前端提交的关键维度列表
     * @param orgId      组织ID
     * @param tenantId   租户ID
     */
    public void batchSave(Long standardId, List<HrGradeStandardDimensionSaveVo> dimensions, Long orgId, Long tenantId) {
        // 删除该标准下所有旧关键维度
        remove(new LambdaQueryWrapper<HrGradePostStandardDimension>().eq(HrGradePostStandardDimension::getStandardId, standardId));
        // 批量插入新记录
        List<HrGradePostStandardDimension> entities = dimensions.stream().map(vo -> {
            HrGradePostStandardDimension e = new HrGradePostStandardDimension();
            e.setId(IdWorker.getId());
            e.setStandardId(standardId);
            e.setDimensionLibId(vo.getDimensionLibId());
            e.setWeight(vo.getWeight());
            e.setDescription(vo.getDescription());
            e.setSortOrder(vo.getSortOrder());
            e.setOrgId(orgId);
            e.setTenantId(tenantId);
            return e;
        }).collect(Collectors.toList());
        saveBatch(entities);
    }

    /**
     * 根据岗位标准ID查询关键维度列表
     *
     * @param standardId 岗位标准ID
     * @return 关键维度列表
     */
    public List<HrGradePostStandardDimension> listByStandardId(Long standardId) {
        return baseMapper.selectByStandardId(standardId);
    }
}
