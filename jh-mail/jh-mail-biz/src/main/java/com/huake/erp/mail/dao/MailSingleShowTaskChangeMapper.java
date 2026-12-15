package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSingleShowTaskChange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MailSingleShowTaskChangeMapper extends BaseMapper<MailSingleShowTaskChange> {
    @Select("SELECT * FROM mail_single_show_task_change WHERE task_id=#{taskId} " +
            "AND operation_id=#{operationId} FOR UPDATE")
    MailSingleShowTaskChange selectByOperationForUpdate(@Param("taskId") Long taskId,
                                                        @Param("operationId") String operationId);
}
