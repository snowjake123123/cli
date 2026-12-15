package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.resp.ContactMailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 客户联系人信息表(SysCustomerContact)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-29
 */
@Mapper
public interface SysContactSpecialMapper extends JhBaseMapper<SysContact> {

    /**
     * 根据发件id查找对应的收件人匹配联系人信息并获取联系人姓名
     *
     * @param orgId   组织id
     * @param mailIds 发邮件id集合
     * @return 联系人信息
     */
    List<ContactMailRespVo> selectContactBySendMailIds(@Param("orgId") Long orgId, @Param("mailIds") Set<Long> mailIds);
}

