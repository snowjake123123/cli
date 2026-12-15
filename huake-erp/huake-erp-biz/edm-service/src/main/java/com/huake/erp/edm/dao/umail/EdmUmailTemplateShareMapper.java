package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateShare;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail模板共享关系 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailTemplateShareMapper extends BaseMapper<EdmUmailTemplateShare> {

    void insertBatch(List<EdmUmailTemplateShare> shares);

    List<UserIdName> selectByTemplateId(@Param("templateId") Long templateId);
}
