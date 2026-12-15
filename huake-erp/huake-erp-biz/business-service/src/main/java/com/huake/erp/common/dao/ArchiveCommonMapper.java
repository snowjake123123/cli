package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.common.vo.ArchiveCommonQueryVo;
import com.huake.erp.common.vo.ArchiveContactQueryVo;
import com.huake.erp.model.system.vo.resp.SysContactWhatsAppVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 档案公共查询信息
 *
 * @author heyangyang
 * @since 2025-11-24
 */
@Mapper
public interface ArchiveCommonMapper {

    /**
     * 获取客户联系人列表
     *
     * @param queryVo 查询参数
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactWhatsAppVo> getCustomerContactList(@Param("queryVo") ArchiveCommonQueryVo queryVo);

    /**
     * 获取供应商联系人列表
     *
     * @param queryVo 联系人查询参数
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactWhatsAppVo> getSupplierContactList(@Param("queryVo") ArchiveCommonQueryVo queryVo);

    /**
     * 获取物流联系人列表
     *
     * @param queryVo 联系人查询参数
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactWhatsAppVo> getCarrierContactList(@Param("queryVo") ArchiveCommonQueryVo queryVo);

    /**
     * 获取服务联系人列表
     *
     * @param queryVo 联系人查询参数
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactWhatsAppVo> getDealingsCompanyContactList(@Param("queryVo") ArchiveCommonQueryVo queryVo);

    /**
     * 获取档案联系人列表
     *
     * @param queryVo 联系人查询参数
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactWhatsAppVo> getArchiveContactList(@Param("queryVo") ArchiveContactQueryVo queryVo);
}
