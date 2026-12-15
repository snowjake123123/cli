package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailServerAvailability;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮箱服务器可用性Mapper
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Mapper
public interface MailServerAvailabilityMapper extends BaseMapper<MailServerAvailability> {

    /**
     * 查询指定品牌和测试类型的最新N条记录
     *
     * @param mailBrandId 邮箱品牌ID
     * @param testType    测试类型
     * @param limit       限制条数
     * @return 可用性记录列表
     */
    List<MailServerAvailability> selectLatestRecords(@Param("mailBrandId") Long mailBrandId, 
                                                      @Param("testType") String testType, 
                                                      @Param("limit") Integer limit);

    /**
     * 删除指定品牌和测试类型的最早记录，保留指定条数
     *
     * @param mailBrandId 邮箱品牌ID
     * @param testType    测试类型
     * @param keepCount   保留条数
     * @return 删除条数
     */
    int deleteOldestRecords(@Param("mailBrandId") Long mailBrandId, 
                           @Param("testType") String testType, 
                           @Param("keepCount") Integer keepCount);

    /**
     * 获取下一个测试序号
     *
     * @param mailBrandId 邮箱品牌ID
     * @param testType    测试类型
     * @return 下一个测试序号
     */
    Integer getNextTestSequence(@Param("mailBrandId") Long mailBrandId, 
                               @Param("testType") String testType);
}