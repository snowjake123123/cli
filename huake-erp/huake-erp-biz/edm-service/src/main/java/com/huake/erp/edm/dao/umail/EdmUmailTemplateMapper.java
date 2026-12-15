package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplate;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplatePageResp;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * UMail模板 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailTemplateMapper extends BaseMapper<EdmUmailTemplate> {

    /**
     * 分页查询模板列表
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 模板分页结果
     */
    @AccessControl()
    Page<EdmUmailTemplatePageResp> getPage(Page<EdmUmailTemplatePageResp> page, @Param("req") EdmUmailTemplatePageReq req);

    /**
     * 检查模板是否是全景模板
     *
     * @param req 权限VO
     * @return 是否是全景模板
     */
    boolean isPanoramaPermission(@Param("req") EdmUmailTemplatePageReq req);
}
