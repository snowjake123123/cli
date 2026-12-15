package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Mapper
public interface BpSupplierArchivesDetailsMapper extends BaseMapper<BpSupplierArchivesDetails> {

    /**
     * 批量删除供货商档案详细信息
     *
     * @param ids 供货商id
     * @return 成功删除条数
     */
    int updateBatchIds(@Param("ids") List<Long> ids);

    /**
     * 清空导入批次数据
     *
     * @param ids 批次档案id集合
     */
    void emptyImportBatch(@Param("ids") List<Long> ids);

    /**
     * 批量保存
     *
     * @param supplierArchivesDetails 供货商详情信息集合
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchSave(@Param("details") List<BpSupplierArchivesDetails> supplierArchivesDetails);
}
