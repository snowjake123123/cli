package com.huake.erp.workbenches.dao;

import cn.hutool.core.date.DateTime;
import com.huake.erp.workbenches.vo.resp.StatMonthOrderCollectionTopVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 月收款信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Mapper
public interface StatMonthOrderCollectionMapper {

    /**
     * 获取组织的top数据
     *
     * @param orgId 组织id
     * @return 组织top数据
     */
    List<StatMonthOrderCollectionTopVo> top(@Param("orgId") Long orgId, @Param("dateTime") DateTime beginOfMonth);

    List<StatMonthOrderCollectionTopVo> saleTop(@Param("orgId") Long orgId,
                                                @Param("dateTime") DateTime beginOfMonth);
}
