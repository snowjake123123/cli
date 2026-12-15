package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcelGroup;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingParcelGroupUpsertVo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-23
 */
@Mapper
public interface PmOutsourcingPackingParcelGroupMapper extends BaseMapper<PmOutsourcingPackingParcelGroup> {
    List<PmOutsourcingPackingParcelGroupUpsertVo> getParcelGroupsByPackingId(Long orderId);
}
