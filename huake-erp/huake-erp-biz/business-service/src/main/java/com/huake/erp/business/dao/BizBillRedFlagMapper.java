package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizBillRedFlag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 单据红旗标通用表(BizBillRedFlag)表数据库访问层
 *
 * @author xiaokang
 * @since 2026-01-10
 */
@Mapper
public interface BizBillRedFlagMapper extends BaseMapper<BizBillRedFlag> {

    /**
     * 插入或更新红旗标记（使用 ON DUPLICATE KEY UPDATE）
     *
     * @param redFlag 红旗标记实体
     * @return 影响的行数
     */
    int saveOrUpdate(@Param("redFlag") BizBillRedFlag redFlag);

    /**
     * 根据单据类型和单据ID删除红旗标记
     *
     * @param billType 单据类型
     * @param billId   单据ID
     * @param userId   用户ID
     * @return 删除的行数
     */
    int deleteByBillTypeAndBillIdAndUserId(@Param("billType") Integer billType,
                                           @Param("billId") Long billId,
                                           @Param("userId") Long userId);
}
