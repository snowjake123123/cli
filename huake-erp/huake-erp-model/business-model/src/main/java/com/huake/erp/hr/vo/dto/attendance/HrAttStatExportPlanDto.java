package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.vo.req.attendance.HrAttStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptPageRespVo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 单次统计导出的轻量计划，共用部门范围和行数，不能跨请求缓存权限条件。
 *
 * @author sunxk
 * @since 2026-11-23
 */
@Getter
public class HrAttStatExportPlanDto {
    /** 数据库树序的部门摘要，不保存人员日明细。 */
    private final List<HrAttStatDeptPageRespVo> departments = new ArrayList<>();
    /** 已展开且已鉴权的逐部门查询范围。 */
    private final Map<Long, HrAttStatQueryReqVo> queries = new HashMap<>();
    /** 每个部门明细总行数，预检、ZIP分片及写入共用。 */
    private final Map<Long, Long> rowCounts = new HashMap<>();
}
