package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.buildin.MLogisticsCompanyInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Mapper
public interface MLogisticsCompanyMapper {
    Page<MLogisticsCompanyInfo> queryBuiltInCompanyName(@Param("reqVO") PageVO reqVo,
                                                        @Param("page") Page<MLogisticsCompanyInfo> page);
}
