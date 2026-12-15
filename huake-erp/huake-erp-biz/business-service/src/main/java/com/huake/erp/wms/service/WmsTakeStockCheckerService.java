package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.wms.dao.WmsTakeStockCheckerMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 盘点单盘点人信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Service
public class WmsTakeStockCheckerService extends ServiceImpl<WmsTakeStockCheckerMapper, WmsInventoryCheckerRelation> {

    @Resource
    private WmsTakeStockCheckerMapper checkerMapper;

    /**
     * 批量新增盘点人信息
     *
     * @param id           盘点计划单id
     * @param checkerInfos 盘点人信息集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchInsert(Long id, List<WmsInventoryCheckerRelation> checkerInfos) {
        if (CollUtil.isNotEmpty(checkerInfos)) {
            Long orgId = SecurityUtil.getUser().getOrgId();
            checkerInfos.forEach(e -> {
                e.setPlanId(id);
                e.setOrgId(orgId);
            });
            saveBatch(checkerInfos);
        }
    }

    /**
     * 拼接盘点人姓名
     *
     * @param id 计划单id
     * @return 拼接后的盘点人姓名
     */
    public String jointCheckNameByPlanId(Long id) {
        List<WmsInventoryCheckerRelation> checkerList = checkerMapper
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                        .eq(WmsInventoryCheckerRelation::getPlanId, id));
        List<String> checkerNames =
                checkerList.stream().map(WmsInventoryCheckerRelation::getCheckerName).toList();
        return String.join(",", checkerNames);
    }

}
