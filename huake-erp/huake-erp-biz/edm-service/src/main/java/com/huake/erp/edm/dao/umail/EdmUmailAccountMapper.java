package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailAccount;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAccountPageReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail账号 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailAccountMapper extends BaseMapper<EdmUmailAccount> {

    /**
     * 分页查询账号列表
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 账号分页结果
     */
    Page<EdmUmailAccount> getPage(Page<EdmUmailAccount> page, @Param("req") EdmUmailAccountPageReq req);

    List<EdmUmailAccount> getPage(@Param("req") EdmUmailAccountPageReq req);
}
