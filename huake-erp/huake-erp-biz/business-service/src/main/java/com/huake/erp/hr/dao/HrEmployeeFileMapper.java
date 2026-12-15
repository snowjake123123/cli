package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFilePageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeStatisticCardVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Mapper
public interface HrEmployeeFileMapper extends BaseMapper<HrEmployeeFileBase> {

    HrEmployeeStatisticCardVo getStatisticsCard(@Param("reqVo") HrEmployeeFilePageReqVo reqVo);

    Page<HrEmployeeFilePageRespVo> getEmployeeFilePage(Page<HrEmployeeFilePageRespVo> page,
                                                       @Param("reqVo") HrEmployeeFilePageReqVo reqVo);

    /**
     * 所属部门漏斗（主部门维度，筛选条件与列表查询一致）
     */
    Page<DownListVo> getDeptFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeFilePageReqVo reqVo);

    /**
     * 岗位名称漏斗（主岗位维度，筛选条件与列表查询一致）
     */
    Page<DownListVo> getPostFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeFilePageReqVo reqVo);


    @InterceptorIgnore(tenantLine = "true")
    List<Long> getMyAllSubordinates(@Param("currentEmployeeId") Long currentEmployeeId,
                                    @Param("currentOrgId") Long currentOrgId);

    /**
     * 面谈跑批：按规则适用范围联查员工档案（主岗部门/岗位 + 任职信息），排除离职
     *
     * <p>跑批无登录上下文，忽略租户拦截；规则的组织维度由调用方逐租户处理。
     * 范围口径：显式员工 id 直接收录；部门/岗位按主岗 is_main=1 匹配（Service 内存过滤）。
     *
     * @param employeeIds 显式员工档案 id 集合（全部规则员工型 scope 的并集）
     * @param orgIds      规则所属组织 id 集合（限制联查范围）
     * @return 员工档案集合（含跑批附加字段：entryDate/regularDate/employeeStatus/deptId/deptName/postId/directManagerId）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeFileBase> listTalkScopeEmployees(@Param("employeeIds") List<Long> employeeIds,
                                                    @Param("orgIds") List<Long> orgIds);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> getEmployeeUserIds();

    @InterceptorIgnore(tenantLine = "true")
    Long countEmployeeByUserId(@Param("userId") Long userId,
                               @Param("orgId") Long orgId,
                               @Param("tenantId") Long tenantId);

    List<HrEmployeeFileSelectRespVo> getEmployeeFileSelect(@Param("reqVo") HrEmployeeFileSelectReqVo reqVo);

    List<HrEmployeeFileSelectRespVo> getEmployeeFileForRelationSelect(@Param("reqVo") HrEmployeeFileSelectReqVo reqVo);

    /**
     * 校验入职信息是否重复（只校验在职员工）
     */
    Map<String, Long> checkOnboardRepeat(@Param("orgId") Long orgId,
                                         @Param("phone") String phone,
                                         @Param("email") String email,
                                         @Param("idType") Integer idType,
                                         @Param("idNo") String idNo);

    @InterceptorIgnore(tenantLine = "true")
    HrEmployeeFileBase getByEmployeeId(@Param("employeeId") Long employeeId);

    @InterceptorIgnore(tenantLine = "true")
    int updateForImport(@Param("entitys") List<HrEmployeeFileBase> entitys);
}
