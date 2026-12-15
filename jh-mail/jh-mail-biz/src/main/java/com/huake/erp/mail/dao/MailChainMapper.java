package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailChain;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 邮件链路-数据访问层
 */
@Mapper
public interface MailChainMapper extends BaseMapper<MailChain> {


    int saveChainRecord(@Param("chain") MailChain chain);
}

