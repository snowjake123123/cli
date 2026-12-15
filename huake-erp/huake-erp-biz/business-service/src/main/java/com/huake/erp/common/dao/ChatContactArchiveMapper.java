package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.api.dto.ArchiveRelationArchiveInfoDto;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.business.api.dto.ChatContactQueryReqDto;
import com.huake.erp.business.api.dto.ArchiveRelationStatusDto;
import com.huake.erp.chat.vo.resp.AssociatedCustomerInfo;
import com.huake.erp.chat.vo.resp.AssociatedOtherArchiveInfo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Mapper
public interface ChatContactArchiveMapper {
    /**
     * 获取WhatsApp联系人档案关联状态
     *
     * @param reqVo
     * @return
     */
    List<ArchiveRelationStatusDto> getChatContactArchiveStatus(@Param("reqVo") ChatContactQueryReqDto reqVo);

    ArchiveRelationArchiveInfoDto getChatContactArchiveCompany(@Param("whatsAppContactId") Long whatsAppContactId, @Param("orgId")  Long orgId);


    /**
     * 获取WhatsApp联系人档案关联客户列表
     *
     * @param reqVo
     * @param page
     * @return
     */
    Page<PrimaryAssociatedArchiveContactInfo> getContactListWithKeyword(@Param("reqVo") AssociatedContactReqVo reqVo,
                                                                        @Param("page") Page<PrimaryAssociatedArchiveContactInfo> page);

    /**
     * 获取主关联客户信息
     *
     * @param whatsAppContactId
     * @return
     */
    List<AssociatedCustomerInfo> getAllAssociatedCustomerInfo(@Param("whatsAppContactId") Long whatsAppContactId, @Param("orgId") Long orgId);

    /**
     * 获取主关联供应商信息
     *
     * @param whatsAppContactId
     * @return
     */
    List<AssociatedOtherArchiveInfo> getAllAssociatedSupplierInfo(@Param("whatsAppContactId") Long whatsAppContactId, @Param("orgId") Long orgId);


    /**
     * 获取主关联承运商信息
     *
     * @param whatsAppContactId
     * @return
     */
    List<AssociatedOtherArchiveInfo> getAllAssociatedCarrierInfo(@Param("whatsAppContactId") Long whatsAppContactId, @Param("orgId") Long orgId);


    /**
     * 获取主关联服务商信息
     *
     * @param whatsAppContactId
     * @return
     */
    List<AssociatedOtherArchiveInfo> getAllAssociatedDealingsInfo(@Param("whatsAppContactId") Long whatsAppContactId, @Param("orgId") Long orgId);

}
