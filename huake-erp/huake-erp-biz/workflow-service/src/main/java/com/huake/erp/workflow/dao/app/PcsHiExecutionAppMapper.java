package com.huake.erp.workflow.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * app端流程实例
 *
 * @author heyangyang
 * @since 2025-01-09
 */
@Mapper
public interface PcsHiExecutionAppMapper extends BaseMapper<PcsHiExecution> {

    /**
     * 查询操作权限
     *
     * @param formId 表单ID
     * @param userId 用户ID
     * @return 权限
     */
    PcsOperationVo getOperation(@Param("formId") Long formId, @Param("userId") Long userId);

    /**
     * 根据表单ID查询流程实例
     *
     * @param formId 表单ID
     * @return 流程实例
     */
    PcsMyApplyListResp getByFormId(@Param("formId") Long formId);
}
