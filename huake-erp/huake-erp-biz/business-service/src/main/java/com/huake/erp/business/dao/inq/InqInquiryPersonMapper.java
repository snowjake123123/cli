package com.huake.erp.business.dao.inq;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售、采购询价单参与人、采购负责人关联表(InqInquiryPerson)表实体类(InqInquiryPerson)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-07
 */
@Mapper
public interface InqInquiryPersonMapper extends JhBaseMapper<InqInquiryPerson> {

    List<InqInquiryPerson> purParticipants(@Param("ids") List<Long> ids);
}

