package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysDingTalkMember;
import com.huake.erp.user.vo.req.SysDingTalkMemberPageReqVo;
import com.huake.erp.user.vo.resp.SysDingTalkAutoMatchDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 钉钉成员快照表 Mapper
 *
 * @author lwk
 * @since 2026-07-22
 */
@Mapper
public interface SysDingTalkMemberMapper extends BaseMapper<SysDingTalkMember> {

    /**
     * 分页查询成员（关联绑定状态和久火用户信息）
     *
     * @param page  分页对象
     * @param reqVo 查询参数
     * @return 成员分页结果
     */
    Page<SysDingTalkMemberPageRespVo> selectMemberPage(Page<SysDingTalkMemberPageRespVo> page, @Param("reqVo") SysDingTalkMemberPageReqVo reqVo);

    /**
     * 动态漏斗-钉钉用户姓名
     *
     * @param page  分页对象
     * @param reqVo 查询参数
     * @return 钉钉用户姓名漏斗选项
     */
    Page<DownListVo> funnelDingTalkName(Page<DownListVo> page, @Param("reqVo") SysDingTalkMemberPageReqVo reqVo);

    /**
     * 动态漏斗-久火用户姓名
     *
     * @param page  分页对象
     * @param reqVo 查询参数
     * @return 久火用户姓名漏斗选项
     */
    Page<DownListVo> funnelErpUserName(Page<DownListVo> page, @Param("reqVo") SysDingTalkMemberPageReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    int batchUpsert(@Param("items") List<SysDingTalkMember> items);

    @InterceptorIgnore(tenantLine = "true")
    List<SysDingTalkMember> selectByScope(@Param("tenantId") Long tenantId,
                                          @Param("orgId") Long orgId,
                                          @Param("dingOrgId") Long dingOrgId);

    @InterceptorIgnore(tenantLine = "true")
    SysDingTalkMember selectByIdInScope(@Param("id") Long id,
                                        @Param("tenantId") Long tenantId,
                                        @Param("orgId") Long orgId,
                                        @Param("dingOrgId") Long dingOrgId);

    @InterceptorIgnore(tenantLine = "true")
    int updateTimeByIdsInScope(@Param("tenantId") Long tenantId,
                               @Param("orgId") Long orgId,
                               @Param("dingOrgId") Long dingOrgId,
                               @Param("memberIds") List<Long> memberIds,
                               @Param("updateTime") Date updateTime,
                               @Param("operatorId") Long operatorId);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectMissingIds(@Param("tenantId") Long tenantId,
                                @Param("orgId") Long orgId,
                                @Param("dingOrgId") Long dingOrgId,
                                @Param("dingUserIds") List<String> dingUserIds);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByIdsInScope(@Param("tenantId") Long tenantId,
                           @Param("orgId") Long orgId,
                           @Param("dingOrgId") Long dingOrgId,
                           @Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    int deleteAllByOrg(@Param("tenantId") Long tenantId,
                       @Param("orgId") Long orgId,
                       @Param("dingOrgId") Long dingOrgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysDingTalkAutoMatchDto> selectAutoMatchCandidates(@Param("tenantId") Long tenantId,
                                                            @Param("orgId") Long orgId,
                                                            @Param("dingOrgId") Long dingOrgId);

}
