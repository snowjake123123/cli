package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.req.CrmAttachmentPageReqVo;
import com.huake.erp.crm.vo.resp.CrmAttachmentPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author heyangyang
 * @since 2024-04-24
 */
@Mapper
public interface CrmAttachmentAllMapper {

    /**
     * 分页查询客户附件
     *
     * @param page
     * @param attachmentPageReqVo
     * @return
     */
    Page<CrmAttachmentPageRespVo> page(@Param("page") Page<CrmAttachmentPageRespVo> page,
                                                   @Param("selVo") CrmAttachmentPageReqVo attachmentPageReqVo);
}
