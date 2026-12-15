package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizTodoInquiryPurPrepared;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BizTodoInquiryPurPreparedMapper extends BaseMapper<BizTodoInquiryPurPrepared> {
    List<BizTodoInquiryPurPrepared> listBySaleInquiryProductIds(@Param("ids") List<Long> ids);
}
