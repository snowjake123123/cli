package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.vo.req.attendance.HrAttOperationLogReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行政考勤操作日志 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttOperationLogMapper extends BaseMapper<HrAttOperationLog> {

    /**
     * 分页查询操作日志。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttOperationLogRespVo> selectLogPage(Page<HrAttOperationLogRespVo> page,
                                                @Param("reqVo") HrAttOperationLogReqVo reqVo);

    /**
     * 幂等写入消费者处理的操作日志。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertLogIfAbsent(HrAttOperationLog record);
}
