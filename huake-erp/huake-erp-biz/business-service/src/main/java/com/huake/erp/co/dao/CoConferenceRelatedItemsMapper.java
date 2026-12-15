package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoConferenceRelatedItems;
import com.huake.erp.co.vo.resp.CoConferenceRelationListVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Mapper
public interface CoConferenceRelatedItemsMapper extends BaseMapper<CoConferenceRelatedItems> {

    /**
     * 会议关联项查询列表
     *
     * @param id   会议id
     * @param type 类型 CoConferenceRelatedDocTypeEnum
     * @return 列表
     */
    List<CoConferenceRelatedItems> listMeetingRelatedItems(@Param("id") Long id, @Param("type") Integer type);

    /**
     * 会议关联项数量查询
     *
     * @param id 会议id
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    long countMeetingRelatedItems(@Param("id") Long id);

    /**
     * 纪要、决议、复盘数量
     *
     * @param id 会议id
     * @return 数量map
     */
    List<DownListVo> countEachItem(@Param("id") Long id);

    /**
     * 纪要、决议、复盘关联项列表
     *
     * @param id    纪要、决议、复盘id
     * @param orgId 组织id
     * @return 关联项列表
     */
    List<CoConferenceRelationListVo> listRelatedItems(@Param("id") Long id,
                                                      @Param("orgId") Long orgId);

    /**
     * 漏斗数据 会议类型
     *
     * @param docType 类型
     * @param orgId   组织id
     * @param paramVo 权限校验参数
     * @return 会议类型
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    List<DownListVo> listMeetingTypeMap(@Param("docType") Integer docType,
                                        @Param("orgId") Long orgId,
                                        @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 漏斗数据 主持人
     *
     * @param docType 类型
     * @param orgId   组织id
     * @param paramVo 权限校验参数
     * @return 主持人
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    List<DownListVo> listEmceeMap(@Param("docType") Integer docType,
                                  @Param("orgId") Long orgId,
                                  @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 漏斗数据 部门
     *
     * @param docType 类型
     * @param orgId   组织id
     * @param paramVo 权限校验参数
     * @return 主持人
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    List<DownListVo> listDeptMap(@Param("docType") Integer docType,
                                 @Param("orgId") Long orgId,
                                 @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 漏斗数据 签发人
     *
     * @param docType 类型
     * @param orgId   组织id
     * @param paramVo 权限校验参数
     * @return 主持人
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    List<DownListVo> listSignerList(@Param("docType") Integer docType,
                                    @Param("orgId") Long orgId,
                                    @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 漏斗数据 创建人
     *
     * @param docType 类型
     * @param orgId   组织id
     * @param paramVo 权限校验参数
     * @return 主持人
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    List<DownListVo> listCreateList(@Param("docType") Integer docType,
                                    @Param("orgId") Long orgId,
                                    @Param("paramVo") PermissionParamVo paramVo);
}
