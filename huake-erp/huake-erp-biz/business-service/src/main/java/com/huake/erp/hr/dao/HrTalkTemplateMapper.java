package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrTalkTemplate;
import com.huake.erp.hr.vo.req.HrTalkTemplatePageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkTemplatePageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

/**
 * 面谈模板 Mapper
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Mapper
public interface HrTalkTemplateMapper extends BaseMapper<HrTalkTemplate> {

    /**
     * 分页查询面谈模板（默认启用在前，再按更新时间倒序）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 模板分页数据
     */
    Page<HrTalkTemplatePageRespVo> page(Page<HrTalkTemplatePageRespVo> page, @Param("reqVo") HrTalkTemplatePageReqVo reqVo);

    /**
     * 分页查询创建人漏斗候选（保持列表普通查询口径，不含漏斗筛选，展示名取当前用户）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 创建人候选分页
     */
    Page<DownListVo> funnelCreator(Page<DownListVo> page, @Param("reqVo") HrTalkTemplatePageReqVo reqVo);
}
