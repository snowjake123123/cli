package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrGradeStandardItemMapper;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import com.huake.erp.hr.vo.req.HrGradeStandardItemSaveVo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 通用标准入围标准项 服务实现类
 *
 * @author lwk
 * @since 2026-06-23
 */
@Service
public class HrGradeStandardItemService extends ServiceImpl<HrGradeStandardItemMapper, HrGradeStandardItem> {

    /**
     * 批量保存通用标准入围标准项（先删后插）
     *
     * @param standardId 标准主表ID
     * @param items      前端提交的入围标准项列
     * @param orgId      组织ID
     * @param tenantId   租户ID
     */
    public void batchSave(Long standardId, List<HrGradeStandardItemSaveVo> items, Long orgId, Long tenantId) {
        // 删除该标准下所有旧入围标准项
        remove(new LambdaQueryWrapper<HrGradeStandardItem>().eq(HrGradeStandardItem::getStandardId, standardId));
        // 批量插入新记录
        List<HrGradeStandardItem> entities = items.stream().map(vo -> {
            HrGradeStandardItem e = new HrGradeStandardItem();
            e.setId(IdWorker.getId());
            e.setStandardId(standardId);
            e.setItemLibId(vo.getItemLibId());
            e.setItemName(vo.getItemName());
            e.setDescription(vo.getDescription());
            e.setSortOrder(vo.getSortOrder());
            e.setOrgId(orgId);
            e.setTenantId(tenantId);
            return e;
        }).collect(Collectors.toList());
        saveBatch(entities);
    }

    /**
     * 根据标准ID查询入围标准项列表
     *
     * @param standardId 标准ID
     * @return 入围标准项列表
     */
    public List<HrGradeStandardItem> listByStandardId(Long standardId) {
        return baseMapper.selectByStandardId(standardId);
    }
}
