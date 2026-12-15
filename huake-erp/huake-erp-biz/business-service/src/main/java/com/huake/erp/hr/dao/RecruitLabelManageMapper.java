package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.interview.RecruitLabelManage;
import com.huake.erp.hr.vo.req.interview.RecruitLabelManageReqVo;
import com.huake.erp.hr.vo.resp.interview.RecruitLabelManagePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Mapper
public interface RecruitLabelManageMapper extends BaseMapper<RecruitLabelManage> {
    List<RecruitLabelManage> listByInterviewId(@Param("id") Long id);

    Page<RecruitLabelManagePageVo> findList(Page<RecruitLabelManagePageVo> page,
                                            @Param("reqVo") RecruitLabelManageReqVo reqVo);
}
