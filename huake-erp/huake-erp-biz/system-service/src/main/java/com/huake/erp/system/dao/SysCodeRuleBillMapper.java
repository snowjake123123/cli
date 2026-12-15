package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysCodeRuleSegment;
import com.huake.erp.model.system.vo.req.SysCodeRuleQueryVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_code_rule_module_bill(模板单据信息表)】的数据库操作Mapper
 *
 * @author Liuzy
 * @since 2023-02-21
 */
@Mapper
public interface SysCodeRuleBillMapper extends JhBaseMapper<SysCodeRuleBill> {

    /**
     * 根据模板id查询编码规则的分页列表
     *
     * @param reqVo 查询参数
     * @param page  分页对象
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<SysCodeRuleBill> codeRuleList(@Param("reqVo") SysCodeRuleQueryVo reqVo, Page<SysCodeRuleBill> page);

    /**
     * 查询内置的编码规则
     *
     * @param reqVo 查询参数
     * @return 对象详情
     */
    List<SysCodeRuleBill> selectBuildInCodeRuleBill(@Param("reqVo") SysCodeRuleQueryVo reqVo);

    /**
     * 获取详情
     *
     * @param billId 主键id
     * @return 对象详情
     */
    SysCodeRuleBill getDetail(@Param("billId") Long billId, @Param("orgId") Long orgId);

    /**
     * 获取编码最大值
     *
     * @param tableName 表名
     * @param objType   类型
     * @param orgId     组织id
     * @return 编码
     */
    String getMaxCode(@Param("tableName") String tableName,
                      @Param("objType") Integer objType,
                      @Param("orgId") Long orgId);


    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleBill> selectEnableRuleBillWithOrgId(@Param("sysBillId") Long sysBillId,
                                                        @Param("orgId") Long orgId,
                                                        @Param("reqVo") SysCodeRuleQueryVo queryVo);

    /**
     * 校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param billCode       单据编码
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    int validCodeRepeatWithBillType(@Param("tableName") String tableName,
                                    @Param("codeColumnName") String codeColumnName,
                                    @Param("billCode") String billCode,
                                    @Param("typeColumnName") String typeColumnName,
                                    @Param("billType") Integer billType,
                                    @Param("tenantId") Long tenantId,
                                    @Param("orgId") Long orgId);

    /**
     * 校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<String> getBillCodeSetWithBillType(@Param("tableName") String tableName,
                                           @Param("codeColumnName") String codeColumnName,
                                           @Param("typeColumnName") String typeColumnName,
                                           @Param("billType") Integer billType,
                                           @Param("tenantId") Long tenantId,
                                           @Param("orgId") Long orgId);

    /**
     * 校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param billCode       单据编码
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    int validCodeRepeat(@Param("tableName") String tableName,
                        @Param("codeColumnName") String codeColumnName,
                        @Param("billCode") String billCode,
                        @Param("tenantId") Long tenantId,
                        @Param("orgId") Long orgId);

    /**
     * 校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<String> getBillCodeSet(@Param("tableName") String tableName,
                               @Param("codeColumnName") String codeColumnName,
                               @Param("tenantId") Long tenantId,
                               @Param("orgId") Long orgId);

    /**
     * 批量校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param billCodes      单据编码
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchValidCodeRepeatWithBillType(@Param("tableName") String tableName,
                                         @Param("codeColumnName") String codeColumnName,
                                         @Param("billCodes") Set<String> billCodes,
                                         @Param("typeColumnName") String typeColumnName,
                                         @Param("billType") Integer billType,
                                         @Param("tenantId") Long tenantId,
                                         @Param("orgId") Long orgId);

    /**
     * 批量校验自定义编号是否存在
     *
     * @param tableName      表名
     * @param codeColumnName 列名
     * @param billCodes      单据编码
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchValidCodeRepeat(@Param("tableName") String tableName,
                             @Param("codeColumnName") String codeColumnName,
                             @Param("billCodes") Set<String> billCodes,
                             @Param("tenantId") Long tenantId,
                             @Param("orgId") Long orgId);

    int updateEnableCodeRule(@Param("billId") Long billId, @Param("sysBillId") Long sysBillId, @Param("orgId") Long orgId, @Param("isEnabled") Integer isEnabled);

    int getEnableCodeRuleCount(@Param("reqVo") SysCodeRuleQueryVo queryVo);

    int checkUniqueKey(@Param("reqVo") SysCodeRuleQueryVo queryVo);

    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleBill> getAllCodeRule();

    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleBill> getAllBuildInCodeRule();

    /**
     * 查询编码规则主表数据（用于分页）
     *
     * @param reqVo 查询参数
     * @param page  分页对象
     * @return 分页结果
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<SysCodeRuleBill> codeRuleListMain(@Param("reqVo") SysCodeRuleQueryVo reqVo, Page<SysCodeRuleBill> page);

    /**
     * 根据billId列表查询分段数据
     *
     * @param billIds  billId列表
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 分段数据列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysCodeRuleSegment> selectSegmentsByBillIds(@Param("billIds") List<Long> billIds,
                                                     @Param("orgId") Long orgId,
                                                     @Param("tenantId") Long tenantId);


    @InterceptorIgnore(tenantLine = "true")
    void setUniqueSegmentKey(@Param("records") List<SysCodeRuleSegment> codeRuleSegments);
}




