package com.huake.erp.bp.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpSupplierArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-10
 */
@Service
public class BpSupplierArchivesDetailsService
        extends ServiceImpl<BpSupplierArchivesDetailsMapper, BpSupplierArchivesDetails> {

    @Resource
    private BpSupplierArchivesDetailsMapper detailsMapper;

    /**
     * 批量保存
     *
     * @param supplierArchivesDetails 供货商详情信息集合
     */
    public void batchSave(List<BpSupplierArchivesDetails> supplierArchivesDetails) {
        detailsMapper.batchSave(supplierArchivesDetails);
    }

}
