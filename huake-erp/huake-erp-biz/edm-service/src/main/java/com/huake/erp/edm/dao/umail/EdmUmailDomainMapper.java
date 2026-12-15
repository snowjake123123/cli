package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailDomainPageReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail域名 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailDomainMapper extends BaseMapper<EdmUmailDomain> {

    /**
     * 分页查询域名列表
     *
     * @param req 查询条件
     * @return 域名列表
     */
    Page<EdmUmailDomain> getPage(Page<EdmUmailDomain> edmUmailDomainPage, @Param("req") EdmUmailDomainPageReq req);

    List<EdmUmailDomain> getPage(@Param("req") EdmUmailDomainPageReq req);

    /**
     * 查询域名总数
     *
     * @param req 查询条件
     * @return 总数
     */
    Long selectPageCount(@Param("req") EdmUmailDomainPageReq req);

    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailDomain> selectSysDomains();
}
