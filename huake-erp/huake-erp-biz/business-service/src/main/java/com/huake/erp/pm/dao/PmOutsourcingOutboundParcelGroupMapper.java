package com.huake.erp.pm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcelGroup;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundParcelGroupRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外出库单包裹组信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Mapper
public interface PmOutsourcingOutboundParcelGroupMapper extends JhBaseMapper<PmOutsourcingOutboundParcelGroup> {

    /**
     * 根据委外出库单id查询委外出库单包裹组信息
     *
     * @param outboundId 委外出库单id
     * @return 委外出库单包裹组信息
     */
    List<PmOutsourcingOutboundParcelGroupRespVo> selectByOutboundId(@Param("outboundId") Long outboundId);
}
