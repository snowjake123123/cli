package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateBuildIn;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplatePageResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * UMail推荐模板 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailTemplateBuildInMapper extends BaseMapper<EdmUmailTemplateBuildIn> {

    /**
     * 分页查询模板列表
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 模板分页结果
     */
    Page<EdmUmailTemplatePageResp> getPage(Page<EdmUmailTemplatePageResp> page, @Param("req") EdmUmailTemplatePageReq req);
}
