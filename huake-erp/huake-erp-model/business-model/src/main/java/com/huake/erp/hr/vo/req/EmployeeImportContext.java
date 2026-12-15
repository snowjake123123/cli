package com.huake.erp.hr.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2026-04-30
 */
@Getter
@Setter
public class EmployeeImportContext {

    /**
     * 重复部门名称
     */
    private List<String> duplicateDeptNames;

    /**
     * 部门名称 -> 部门ID
     */
    private Map<String, Long> deptNameMap;

    /**
     * 重复岗位名称
     */
    private List<String> duplicatePostName;

    /**
     * 岗位名称 -> 岗位ID
     */
    private Map<String, Long> postNameMap;

    /**
     * 部门ID -> 岗位ID列表
     */
    private Map<Long, List<Long>> deptPostMap;

    /**
     * 岗位ID -> 岗位名称（仅含名称唯一的岗位，用于日志输出该部门已配置的岗位）
     */
    private Map<Long, String> postIdToNameMap;

    /**
     * 员工姓名 -> 员工ID
     */
    private Map<String, Long> employeeNameMap;

    /**
     * 性别名称 -> 性别值
     */
    private Map<String, String> sexNameMap;

    /**
     * 银行名称 -> 银行ID
     */
    private Map<Object, String> bankNameMap;

    /**
     * 合同类型 -> 合同类型ID
     */
    private Map<String, Long> contractTypeMap;

    /**
     * 数据库已存在手机号-> 手机号
     */
    private Set<String> dbPhoneSet;

    /**
     * 姓名_手机号 -> 员工Base
     */
    private Map<String, Long> dbNamePhoneMap;

}
