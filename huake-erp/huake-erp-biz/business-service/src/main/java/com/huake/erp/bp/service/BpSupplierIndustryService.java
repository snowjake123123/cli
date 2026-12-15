package com.huake.erp.bp.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.bp.dao.BpSupplierIndustryMapper;
import com.huake.erp.bp.entity.BpSupplierIndustry;
import com.huake.erp.bp.vo.resp.BpSupplierIndustryRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 供货商关联主营行业服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-16
 */
@Service
public class BpSupplierIndustryService {

    @Resource
    private BpSupplierIndustryMapper supplierIndustryMapper;

    /**
     * 批量添加供货商关联主营行业信息
     *
     * @param industryIds 主营行业id
     * @param objId       供货商id
     */
    public void insertBatch(List<Long> industryIds, Long objId) {
        List<BpSupplierIndustry> industryList = new ArrayList<>();
        for (Long industryId : industryIds) {
            BpSupplierIndustry bpSupplierIndustry = new BpSupplierIndustry();
            bpSupplierIndustry.setId(IdWorker.getId());
            bpSupplierIndustry.setSupplierId(objId);
            bpSupplierIndustry.setIndustryId(industryId);
            industryList.add(bpSupplierIndustry);
        }
        supplierIndustryMapper.insertBatch(industryList);
    }

    /**
     * 查询供货商关联主营行业信息
     *
     * @param supplierId 供货商id
     * @return 主营行业集合
     */
    public List<BpSupplierIndustryRespVo> findBySupplierId(Long supplierId) {
        return supplierIndustryMapper.findBySupplierId(supplierId);
    }

}
