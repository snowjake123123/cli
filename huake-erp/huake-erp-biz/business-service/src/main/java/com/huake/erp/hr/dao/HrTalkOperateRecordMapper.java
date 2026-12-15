package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrTalkOperateRecord;
import com.huake.erp.hr.vo.req.HrTalkOperateRecordPageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkOperateRecordPageRespVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 面谈任务操作记录 Mapper（GGXM-2771 重构 R-08）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Mapper
public interface HrTalkOperateRecordMapper extends BaseMapper<HrTalkOperateRecord> {

    /**
     * 分页查询操作记录（TD-12 可见性：任务存在且按任务可见 OR 操作人=本人 OR 任务已删且全量例外权限）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（含 Service 组装的权限集合）
     * @return 操作记录分页数据
     */
    Page<HrTalkOperateRecordPageRespVo> page(Page<HrTalkOperateRecordPageRespVo> page,
                                             @Param("reqVo") HrTalkOperateRecordPageReqVo reqVo);

    /**
     * 物理删除指定任务的操作记录（留存清理时一并删除，B11）
     *
     * @param talkIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteByTalkIds(@Param("talkIds") List<Long> talkIds);
}
