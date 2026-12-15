package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.vo.dto.PcsFormStateVo;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitFlowStateParam;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordResp;
import com.huake.erp.model.workflow.vo.resp.PcsDoneListResp;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.model.workflow.vo.resp.PcsSourceBillTypeResp;
import com.huake.erp.model.workflow.vo.resp.PcsTodoListResp;
import com.huake.erp.model.workflow.vo.resp.PcsTodoTaskAssigneeResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsHiExecutionMapper extends BaseMapper<PcsHiExecution> {

    /**
     * 查询表单流程状态
     *
     * @param formIdList 表单ID集合
     * @return 结果
     */
    List<PcsFormStateVo> listFormState(@Param("formIdList") List<Long> formIdList);

    /**
     * 查询操作权限
     *
     * @param formId 表单ID
     * @param userId 用户ID
     * @return 权限
     */
    PcsOperationVo getOperation(@Param("formId") Long formId, @Param("userId") Long userId);

    /**
     * 查询待办任务列表
     *
     * @param req  查询条件
     * @param page 分页参数
     * @return 查询结果
     */
    Page<PcsTodoListResp> listTodo(@Param("req") PcsTodoListReq req,
                                   Page<PcsTodoListResp> page);

    /**
     * 查询待办任务的单据类型
     *
     * @param req 查询条件
     * @return 单据类型
     */
    List<PcsSourceBillTypeResp> listTodoBillType(@Param("req") PcsTodoListReq req);


    /**
     * 查询已办任务列表
     *
     * @param req  查询条件
     * @param page 分页参数
     * @return 查询结果
     */
    Page<PcsDoneListResp> listDone(@Param("req") PcsDoneListReq req,
                                   Page<PcsDoneListResp> page);

    /**
     * 查询已办任务的单据类型
     *
     * @param req 查询条件
     * @return 单据类型
     */
    List<PcsSourceBillTypeResp> listDoneBillType(@Param("req") PcsDoneListReq req);

    /**
     * 查询我的申请列表
     *
     * @param req  查询条件
     * @param page 分页参数
     * @return 查询结果
     */
    Page<PcsMyApplyListResp> listMyApply(@Param("req") PcsMyApplyListReq req,
                                         Page<PcsMyApplyListResp> page);

    /**
     * 查询我的申请的单据类型
     *
     * @param req 查询条件
     * @return 单据类型
     */
    List<PcsSourceBillTypeResp> listMyApplyBillType(@Param("req") PcsMyApplyListReq req);

    /**
     * 查询待办节点用户
     *
     * @param formId 单据编号
     * @return 待办节点用户
     */
    List<PcsTodoTaskAssigneeResp> listTodoTaskAssignee(@Param("formId") Long formId);

    /**
     * 查询所有历史审核记录
     *
     * @param formId 表单ID
     * @return 查询结果
     */
    List<PcsAppRecordResp> getAllAppRecords(@Param("formId") Long formId,
                                            @Param("employee") String employee);


    /**
     * 更新业务表单的流程状态
     *
     * @param param 参数
     * @return count
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateBizFlowState(@Param("param") PcsSubmitFlowStateParam param);

}

