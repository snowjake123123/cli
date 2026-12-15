package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportMapping;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.req.attendance.HrAttImportEmployeePageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportEmployeePageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考勤导入人员映射 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttImportMappingMapper extends BaseMapper<HrAttImportMapping> {
    /**
     * 一条多值INSERT保存一片人员映射，保留预生成的来源行关联ID。
     *
     * @param list 人员映射集合
     * @return 新增行数
     */
    int insertMappings(@Param("list") List<HrAttImportMapping> list);

    /**
     * 与原生提交使用同一用户行锁，但历史导入不按账号停用或软删状态过滤。
     *
     * @param orgId  组织ID
     * @param userId 员工档案保留的历史用户ID
     * @return 用户ID；物理行已不存在时为空
     */
    Long lockHistoricalUser(@Param("orgId") Long orgId, @Param("userId") Long userId);

    List<HrAttEmployeeMatchDto> selectEmployeesByName(@Param("employeeName") String employeeName,
                                                      @Param("orgId") Long orgId);

    /**
     * 按名称集合批量匹配，包含在职和离职同名人员。
     *
     * @param employeeNames 姓名集合
     * @param orgId         组织ID
     * @return 候选员工
     */
    List<HrAttEmployeeMatchDto> selectEmployeesByNames(@Param("employeeNames") List<String> employeeNames,
                                                       @Param("orgId") Long orgId);

    /**
     * 批量复核手动选择的员工归属。
     *
     * @param employeeIds 员工档案ID集合
     * @param orgId       组织ID
     * @return 当前组织员工
     */
    List<HrAttEmployeeMatchDto> selectEmployeesByIds(@Param("employeeIds") List<Long> employeeIds,
                                                     @Param("orgId") Long orgId);

    /**
     * 显式批量写入映射，允许忽略时清空关联字段。
     *
     * @param mappings 当前批次已校验的映射
     * @return 更新行数
     */
    int updateMappings(@Param("mappings") List<HrAttImportMapping> mappings);

    HrAttEmployeeMatchDto selectEmployeeById(@Param("employeeId") Long employeeId,
                                             @Param("orgId") Long orgId);

    /**
     * 按页面要求返回组织内全部候选，保留姓名/工号筛选，不传分页对象。
     *
     * @param reqVo 后端补齐当前组织的查询条件
     * @return 符合条件的在职及离职员工列表
     */
    List<HrAttImportEmployeePageRespVo> selectEmployees(@Param("reqVo") HrAttImportEmployeePageReqVo reqVo);
}
