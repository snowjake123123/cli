package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpDealingsArchivesDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Mapper
public interface BpDealingsArchivesDetailsMapper extends BaseMapper<BpDealingsArchivesDetails> {

    /**
     * 批量删除服务商
     *
     * @param ids 服务商id
     * @return 成功删除数量
     */
    int updateBatchIds(@Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    long getCertificatesNo(@Param("certificatesNo") String certificatesNo,
                           @Param("orgId") Long orgId,
                           @Param("id") Long id);
}
