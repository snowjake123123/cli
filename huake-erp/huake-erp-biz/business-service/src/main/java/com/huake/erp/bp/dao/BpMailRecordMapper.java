package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.req.BpFollowUpRecordReqVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-06
 */
@Mapper
public interface BpMailRecordMapper {

    /**
     * 分页查询跟进记录列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 跟进记录列表
     */
    Page<BpFollowUpRecordRespVo> findList(Page<BpFollowUpRecordRespVo> page,
                                          @Param("reqVo") BpFollowUpRecordReqVo reqVo);

    /**
     * 分页查询邮件记录列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 邮件记录列表
     */
    Page<BpFollowUpRecordRespVo> findMailRecordList(Page<BpFollowUpRecordRespVo> page, @Param("reqVo") BpFollowUpRecordReqVo reqVo);
}
