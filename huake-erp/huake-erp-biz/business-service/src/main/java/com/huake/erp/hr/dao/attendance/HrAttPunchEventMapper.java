package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchEventRespVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchRecordPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRecordPageRespVo;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 当前打卡及假勤事件 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttPunchEventMapper extends BaseMapper<HrAttPunchEvent> {
    List<HrAttPunchEventRespVo> selectByEmployeeDate(@Param("employeeId") Long employeeId,
                                                      @Param("attendanceDate") Date attendanceDate,
                                                      @Param("orgId") Long orgId);

    /**
     * 分页查询当前用户打卡事实。
     *
     * @param page 分页参数
     * @param reqVo 查询条件
     * @param userId 当前用户ID
     * @param orgId 组织ID
     * @return 打卡事实分页
     */
    Page<HrAttPunchRecordPageRespVo> selectAppPage(Page<HrAttPunchRecordPageRespVo> page,
                                                    @Param("reqVo") HrAttPunchRecordPageReqVo reqVo,
                                                    @Param("userId") Long userId,
                                                    @Param("orgId") Long orgId);
}
