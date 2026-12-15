package com.huake.erp.pm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外发料单-物料信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Mapper
public interface PmOutsourcingIssueMaterialMapper extends JhBaseMapper<PmOutsourcingIssueMaterial> {

    /**
     * 根据委外发料单ID查询物料信息
     *
     * @param issueId
     * @return
     */
    List<PmOutsourcingIssueMaterialRespVo> listMaterialByIssueId(Long issueId);

    /**
     * 查询物料发料数量
     *
     * @param orderId 委外订单订单ID
     * @return 委外发料单-物料信息
     */
    List<PmOutsourcingIssueMaterial> materialIssueMaterialQuantity(@Param("orderId") Long orderId);
}
