package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.BizPurInquiryReceiveRelate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购询价单接收人关联信息Mapper 接口
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Mapper
public interface BizPurInquiryReceiveRelateMapper extends BaseMapper<BizPurInquiryReceiveRelate> {

    /**
     * 批量存储询价单接收人关联信息
     *
     * @param receiveRelates 询价单接收人关联信息
     * @return 成功条数
     */
    int insertReceiveBatch(@Param("receiveRelates") List<BizPurInquiryReceiveRelate> receiveRelates);

    /**
     * 根据询价单id删除关联信息
     *
     * @param id 询价单id
     * @return 成功条数
     */
    int removeByInquiryId(@Param("id") Long id);

    /**
     * 根据接收人id删除接收人
     *
     * @param inquiryId       询价单id
     * @param delReceivedList 需要删除的接收人
     */
    void deleteByUserId(@Param("inquiryId") Long inquiryId, @Param("delReceivedList") List<Long> delReceivedList);
}
