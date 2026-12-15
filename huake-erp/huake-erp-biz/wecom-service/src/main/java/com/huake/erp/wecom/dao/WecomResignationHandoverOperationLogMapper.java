package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverOperationLog;
import com.huake.erp.wecom.vo.req.ResignationHandoverOperationLogPageReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 企微离职客户继承不可变操作日志数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomResignationHandoverOperationLogMapper
        extends JhBaseMapper<WecomResignationHandoverOperationLog> {

    /**
     * 仅新增操作日志；业务代码不提供更新与删除方法。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertOperationLog(
            @Param("log") WecomResignationHandoverOperationLog operationLog);

    /**
     * 分页查询组织绑定下的不可变离职继承操作日志。
     */
    Page<WecomResignationHandoverOperationLog> selectPageByOrgBind(
            Page<WecomResignationHandoverOperationLog> page,
            @Param("req") ResignationHandoverOperationLogPageReqVo req,
            @Param("tenantId") Long tenantId,
            @Param("systemOperatorMatched") boolean systemOperatorMatched);
}
