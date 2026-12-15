package com.huake.erp.hr.dao.attendance;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordExportReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 考勤导出专用批量查询，复用列表权限与业务日资格。
 *
 * @author lwk
 * @since 2026-10-18
 */
@Mapper
public interface HrAttRecordExportMapper {
    /**
     * 统计合格人员日。
     * @param reqVo 可信查询
     * @return 行数
     */
    long countDays(@Param("reqVo") HrAttRecordExportReqVo reqVo);

    /**
     * 按日期倒序、姓名和ID正序读取一批人员日。
     * @param reqVo 可信查询
     * @param after 上批末行，可空
     * @param limit 服务端批量大小
     * @return 当前批
     */
    List<HrAttDayResult> selectDays(@Param("reqVo") HrAttRecordExportReqVo reqVo,
                                  @Param("after") HrAttDayResult after, @Param("limit") int limit);

    /**
     * 读取当前已授权批次的全部有效实际节点。
     * @param orgId 可信组织
     * @param ids 日结果ID
     * @return 实际节点
     */
    List<HrAttDayNode> selectNodes(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    /**
     * 批量读取已计算快照身份，不读取大JSON。
     * @param orgId 可信组织
     * @param ids 日结果ID
     * @return 版本元数据
     */
    List<HrAttGroupVersion> selectVersions(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    /**
     * 分批读取申请候选所关联的合格人员日，精确业务边界在冻结配置内判定。
     * @param reqVo 可信查询
     * @param applications 本批申请候选
     * @param after 人员日游标
     * @param limit 分批大小
     * @return 合格人员日
     */
    List<HrAttDayResult> selectApplicationDays(@Param("reqVo") HrAttRecordExportReqVo reqVo,
            @Param("applications") List<Map<String, Object>> applications,
            @Param("after") HrAttDayResult after, @Param("limit") int limit);

    /**
     * 整单申请游标批量读取，内部投影不直接返回接口。
     * @param reqVo 可信查询
     * @param applyType 申请类型
     * @param after 上批末行，可空
     * @param limit 服务端批量大小
     * @return 已授权整单及副表展示快照
     */
    List<Map<String, Object>> selectApplications(@Param("reqVo") HrAttRecordExportReqVo reqVo,
            @Param("applyType") int applyType, @Param("after") Map<String, Object> after, @Param("limit") int limit);

    /**
     * 当前批人员日匹配的整单时长文本。
     * @param orgId 可信组织
     * @param rows 授权行及冻结业务日区间
     * @return 日结果、申请ID及文本
     */
    List<Map<String, Object>> selectDayDurations(@Param("orgId") Long orgId,
                                               @Param("rows") List<HrAttRecordPageRespVo> rows);

    /**
     * 按本批申请ID读取交接、行程、同行人与对象等原始明细，避免JOIN放大。
     * @param orgId 可信组织
     * @param ids 已授权申请ID
     * @param applyType 申请类型
     * @return 带kind分类的明细
     */
    List<Map<String, Object>> selectDetails(@Param("orgId") Long orgId, @Param("ids") List<Long> ids,
                                           @Param("applyType") int applyType);

    /**
     * 下载前用最新员工权限复核已经写入临时文件的人员。
     * @param reqVo 最新可信权限
     * @param employeeIds 本批已导出员工ID
     * @return 有权查看的员工数
     */
    long countVisibleEmployees(@Param("reqVo") HrAttRecordExportReqVo reqVo,
                               @Param("employeeIds") List<Long> employeeIds);
}
