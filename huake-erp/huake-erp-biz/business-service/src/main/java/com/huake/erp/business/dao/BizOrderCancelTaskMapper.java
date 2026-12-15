package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.cancel.BizOrderCancelTask;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelCheckSearchVo;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskDetailVO;
import com.huake.erp.business.vo.resp.cancel.BizOrderCancelTaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单作废任务表(BizOrderCancelTask)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Mapper
public interface BizOrderCancelTaskMapper extends BaseMapper<BizOrderCancelTask> {

    int insertBatch(@Param("list") List<BizOrderCancelTask> taskList);

    Page<BizOrderCancelTaskVO> getTaskPage(Page<BizOrderCancelTaskVO> page, @Param("createBy") Long createBy);

    BizOrderCancelTaskDetailVO getTaskDetail(@Param("taskId") Long taskId, @Param("orgId") Long orgId);

    Page<BizOrderCancelTaskDetailVO> getFlowTaskRecord(Page<BizOrderCancelTaskVO> page, @Param("condition") BizOrderCancelCheckSearchVo searchVo);

    List<BizOrderCancelTask> getAllTaskByFlowId(@Param("flowId") Long flowId);
}

