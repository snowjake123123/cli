package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizSaleInquiryReceiveRelate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-07
 */
@Mapper
public interface BizSaleInquiryReceiveRelateMapper extends BaseMapper<BizSaleInquiryReceiveRelate> {

    /**
     * 批量存储询价单接收人关联信息
     *
     * @param receiveRelates 询价单接收人关联信息
     * @return 成功条数
     */
    int insertReceiveBatch(@Param("receiveRelates") List<BizSaleInquiryReceiveRelate> receiveRelates);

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

    List<Long> listReceiveUserIdByInquiryId(@Param("saleInquiryId") Long saleInquiryId);

    List<BizSaleInquiryReceiveRelate> listByInquiryIds(@Param("saleInquiryIds") List<Long> saleInquiryIds);
}
