package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.hr.vo.resp.HrTalkApplySourceVo;
import com.huake.erp.hr.vo.resp.HrTalkEmployeeScopeVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 面谈触发光源 Mapper（GGXM-2771 重构 4a：4 类申请单"提交成功"状态集扫描 + 员工档案预载）
 *
 * <p>跑批无登录上下文，全部忽略租户拦截，租户/组织条件由 SQL 显式传入。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Mapper
public interface HrTalkApplySourceMapper {

    /**
     * 扫描入职申请单（提交成功状态集 flow_status IN (0,1,6)；带回档案匹配键，employee_id 由调用方匹配回填）
     *
     * @param tenantId 租户id
     * @param applyId 申请单id；跑批传空，提交事件传当前申请单
     * @param ruleIds 当前申请类型的启用规则id集合
     * @return 尚有可生成规则的申请单扫描行集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkApplySourceVo> listOnboardApplies(@Param("tenantId") Long tenantId,
                                                 @Param("applyId") Long applyId,
                                                 @Param("ruleIds") List<Long> ruleIds);

    /**
     * 扫描转正申请单（提交成功状态集）
     *
     * @param tenantId 租户id
     * @param applyId 申请单id；跑批传空，提交事件传当前申请单
     * @param ruleIds 当前申请类型的启用规则id集合
     * @return 尚有可生成规则的申请单扫描行集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkApplySourceVo> listRegularApplies(@Param("tenantId") Long tenantId,
                                                 @Param("applyId") Long applyId,
                                                 @Param("ruleIds") List<Long> ruleIds);

    /**
     * 扫描调动申请单（调岗/晋升/降级全部触发，不区分 transfer_type）
     *
     * @param tenantId 租户id
     * @param applyId 申请单id；跑批传空，提交事件传当前申请单
     * @param ruleIds 当前申请类型的启用规则id集合
     * @return 尚有可生成规则的申请单扫描行集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkApplySourceVo> listTransferApplies(@Param("tenantId") Long tenantId,
                                                  @Param("applyId") Long applyId,
                                                  @Param("ruleIds") List<Long> ruleIds);

    /**
     * 扫描离职申请单（提交成功状态集）
     *
     * @param tenantId 租户id
     * @param applyId 申请单id；跑批传空，提交事件传当前申请单
     * @param ruleIds 当前申请类型的启用规则id集合
     * @return 尚有可生成规则的申请单扫描行集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkApplySourceVo> listLeaveApplies(@Param("tenantId") Long tenantId,
                                               @Param("applyId") Long applyId,
                                               @Param("ruleIds") List<Long> ruleIds);

    /**
     * 入职申请单档案匹配（TD-3：phone/personalEmail/idType+idNo 任一命中，不限制员工状态）
     *
     * @param orgIds   组织集合
     * @param phones   手机号集合
     * @param emails   邮箱集合
     * @param idNos    证件号集合
     * @return 员工匹配行（employeeId + 各匹配键值，调用方内存比对）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkApplySourceVo> matchOnboardEmployees(@Param("orgIds") List<Long> orgIds,
                                                    @Param("phones") List<String> phones,
                                                    @Param("emails") List<String> emails,
                                                    @Param("idNos") List<String> idNos);

    /**
     * 预载员工范围匹配行（员工档案 join 工作信息 join 全部部门岗位行，每部门一行；不限制员工状态，缺少工作信息仍返回档案部门）
     *
     * @param employeeIds 员工档案id集合
     * @return 员工 × 部门行集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkEmployeeScopeVo> listEmployeeScopes(@Param("employeeIds") List<Long> employeeIds);
}
