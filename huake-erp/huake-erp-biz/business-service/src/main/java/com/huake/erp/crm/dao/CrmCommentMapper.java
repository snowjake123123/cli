package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmComment;
import com.huake.erp.crm.vo.req.CrmCommentReqVo;
import com.huake.erp.crm.vo.resp.CrmCommentPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @since 2022-11-29
 */
@Mapper
public interface CrmCommentMapper extends BaseMapper<CrmComment> {


    /**
     * 分页查询客户点评信息
     *
     * @param page            分页模型
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评信息
     */
    Page<CrmCommentPageVo> page(Page<CrmCommentPageVo> page, @Param("comment") CrmCommentReqVo crmCommentReqVo);

    /**
     * 查询全部客户点评信息
     *
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评信息
     */
    List<CrmCommentPageVo> findAll(@Param("comment") CrmCommentReqVo crmCommentReqVo);

    /**
     * 根据id查询客户点评信息
     *
     * @param id 点评id
     * @return 客户点评信息
     */
    CrmCommentPageVo findById(@Param("id") String id);

    /**
     * 根据客户ids批量删除客户相关点评
     *
     * @param customerIds 客户ids
     */
    void batchDeleteByCustomerId(@Param("customerIds") List<Long> customerIds);
}
