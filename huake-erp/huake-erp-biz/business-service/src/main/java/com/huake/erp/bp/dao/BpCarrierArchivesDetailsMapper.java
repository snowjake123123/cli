package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Mapper
public interface BpCarrierArchivesDetailsMapper extends BaseMapper<BpCarrierArchivesDetails> {

    /**
     * 批量删除承运商
     *
     * @param ids 承运商id
     * @return 成功删除数量
     */
    int updateBatchIds(@Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    long getCertificatesNo(@Param("certificatesNo") String certificatesNo,
                           @Param("orgId") Long orgId,
                           @Param("id") Long id);
}
