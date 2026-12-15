package com.huake.erp.business.dao;

import com.huake.erp.business.vo.resp.BizOrderStatusRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 冻结mapper
 *
 * @author heyangyang
 * @since 2024-11-18
 */
@Mapper
public interface FreezeDataVerificationMapper {

    Integer countFreeze(@Param("orderIdList") List<Long> orderIdList,
                        @Param("tableName") String tableName,
                        @Param("columnName") String columnName,
                        @Param("statusColumn") String statusColumn);

    List<BizOrderStatusRespVo> getOrderStatusMap(@Param("orderIdList") List<Long> orderIdList,
                                                 @Param("tableName") String tableName,
                                                 @Param("primaryKeyName") String primaryKeyName,
                                                 @Param("statusColumn") String statusColumn,
                                                 @Param("codeColumn") String codeColumn);

}
