package com.huake.erp.bp.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpCategoryCorrelationMapper;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-10
 */
@Service
public class BpCategoryCorrelationService extends ServiceImpl<BpCategoryCorrelationMapper, BpCategoryCorrelation> {

    @Resource
    private BpCategoryCorrelationMapper categoryCorrelationMapper;

    /**
     * 批量添加 供货商/承运商/服务商 的分类信息
     *
     * @param categoryIds 分类id集合
     * @param objId       相关类型id
     * @param objType     相关类型
     * @return 是否成功
     */
    public BaseResult<Integer> insertBatch(List<Long> categoryIds, Long objId, Integer objType) {
        List<BpCategoryCorrelation> categoryCorrelationList = new ArrayList<>();
        for (Long categoryId : categoryIds) {
            BpCategoryCorrelation categoryCorrelation = new BpCategoryCorrelation();
            categoryCorrelation.setId(IdWorker.getId());
            categoryCorrelation.setObjType(objType);
            categoryCorrelation.setObjId(objId);
            categoryCorrelation.setCategoryId(categoryId);
            categoryCorrelationList.add(categoryCorrelation);
        }
        categoryCorrelationMapper.insertBatch(categoryCorrelationList);
        return BaseResult.ofSuccess();
    }

}
