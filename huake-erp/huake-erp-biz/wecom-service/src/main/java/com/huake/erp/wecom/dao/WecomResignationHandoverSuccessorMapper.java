package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverSuccessor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 企微离职客户继承接替人数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomResignationHandoverSuccessorMapper
        extends JhBaseMapper<WecomResignationHandoverSuccessor> {

    /**
     * 写入接替人快照。
     */
    int insertSuccessor(@Param("successor") WecomResignationHandoverSuccessor successor);

    /**
     * 批量插入离职交接接替人快照。
     */
    int insertSuccessorBatch(@Param("successors") List<WecomResignationHandoverSuccessor> successors);

    /**
     * 查询任务全部接替人快照。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverSuccessor> selectByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);
}
