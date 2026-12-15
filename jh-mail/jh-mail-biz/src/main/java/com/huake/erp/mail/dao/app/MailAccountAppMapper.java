package com.huake.erp.mail.dao.app;

import com.huake.erp.mail.vo.app.resp.AccountDistributeAppRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮箱信息配置表(MailAccountInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2022-12-01
 */

@Mapper
public interface MailAccountAppMapper {

    /**
     * 分页获取所有可用邮箱
     *
     * @param orgId 组织id
     * @return 可用邮箱
     */
    List<AccountDistributeAppRespVo> distribute(@Param("orgId") Long orgId);
}
