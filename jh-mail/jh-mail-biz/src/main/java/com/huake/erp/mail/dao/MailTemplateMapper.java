package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.entity.MailTemplate;
import com.huake.erp.mail.vo.MailCommonSortVo;
import com.huake.erp.mail.vo.MailTemplateReqVo;
import com.huake.erp.mail.vo.MailTemplateVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件模板信息表(MailTemplate)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-07
 */
@Mapper
public interface MailTemplateMapper extends BaseMapper<MailTemplate> {

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    MailTemplateVo queryById(@Param("templateId") Long templateId);

    /**
     * 查询分页数据
     *
     * @param reqVo 查询条件
     * @param page  分页对象
     * @return 对象列表
     */
    Page<MailTemplateVo> getList(Page<MailTemplateVo> page, @Param("condition") MailTemplateReqVo reqVo);

    /**
     * 查询分页数据
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    List<MailTemplateVo> getList(@Param("condition") MailTemplateReqVo reqVo);

    /**
     * 设置默认邮箱模板
     *
     * @param templateId 邮箱模板id
     * @param orgId      组织id
     * @return int
     */
    int updateDefaultMailTemplate(@Param("templateId") Long templateId, @Param("orgId") Long orgId);

    /**
     * 邮箱模板排序
     *
     * @param sortVos
     * @return
     */
    int sortTemplate(@Param("sortVos") List<MailCommonSortVo> sortVos);

    /**
     * 获取邮箱模板最大排序号
     *
     * @param accountId    账号id
     * @param templateType 模板类型
     * @param orgId        组织id
     * @return
     */
    Integer getMaxSort(@Param("accountId") Long accountId, @Param("templateType") Integer templateType, @Param("orgId") Long orgId);
}

