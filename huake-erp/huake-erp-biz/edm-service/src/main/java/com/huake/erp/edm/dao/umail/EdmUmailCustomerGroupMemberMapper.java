package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupMemberPageReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail客群联系人 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCustomerGroupMemberMapper extends BaseMapper<EdmUmailCustomerGroupMember> {

    void insertAllBatch(List<EdmUmailCustomerGroupMember> list);

    List<EdmUmailCustomerGroupMember> getImportList(@Param("groupId") Long groupId,
                                                    @Param("source") Integer source);

    Page<EdmUmailCustomerGroupMember> getGroupMemberList(Page<EdmUmailCustomerGroupMember> page,
                                              @Param("req") EdmUmailCustomerGroupMemberPageReq req);
}
