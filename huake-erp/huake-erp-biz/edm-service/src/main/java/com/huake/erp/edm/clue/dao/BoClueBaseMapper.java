package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.bo.vo.BoClueBasePageResVo;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @Author: rex
 * @Description: Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoClueBaseMapper extends BaseMapper<BoClueBase> {

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    Page<BoClueBaseVo> selectPageList(Page<BoClueOperateRecord> page, @Param("reqDto") BoClueBasePageReqDto reqDto);

    /**
     * 公海列表
     *
     * @param page
     * @param reqDto
     * @param mark   该参数只是为了重载该方法，没有使用
     * @return
     */
    Page<BoClueBaseVo> selectPageList(Page<BoClueOperateRecord> page, @Param("reqDto") BoClueBasePageReqDto reqDto, Integer mark);

    @InterceptorIgnore(tenantLine = "true")
    List<BoClueBase> selectClueList(@Param("reqDto") BoClueBasePageReqDto reqDto);

    int batchInsert(@Param("baseList") List<BoClueBase> baseList);

    /**
     * 批量更新线索为公海线索
     *
     * @param clueIds  线索id
     * @param now      当前时间
     * @param orgId    组织id
     * @param tenantId 租户id
     */
    @InterceptorIgnore(tenantLine = "true")
    void releaseOpenClue(@Param("clueIds") List<Long> clueIds, @Param("now") Date now,
                         @Param("userId") Long userId,
                         @Param("orgId") Long orgId,
                         @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<BoClueBase> getReleaseClueIds(@Param("releaseType") Integer releaseType,
                                       @Param("queryDate") Date queryDate,
                                       @Param("privateSource") List<Integer> privateSource,
                                       @Param("orgId") Long orgId,
                                       @Param("tenantId") Long tenantId);

    /**
     * 查询私海线索中未跟进的线索
     *
     * @param orgId     组织id
     * @param tenantId  租户id
     * @param queryDate 查询日期
     * @return {@link List }<{@link Long }>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectReceiveNoFollow(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId, @Param("queryDate") Date queryDate);

    /**
     * 相关线索查询
     *
     * @param page   分页
     * @param reqDto 查询条件
     * @return {@link Page }<{@link BoClueBasePageResVo }>
     */
    Page<BoClueBasePageResVo> relationList(Page<BoClueBasePageResVo> page, @Param("reqDto") BoClueBasePageReqDto reqDto);

    List<DownListVo> relationFunnelOwner(@Param("reqDto") BoClueBasePageReqDto reqDto);

    List<DownListVo> relationFunnelAllot(@Param("reqDto") BoClueBasePageReqDto reqDto);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> relationFunnelOwner(@Param("reqDto") BoClueBasePageReqDto reqDto, Integer type);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> relationFunnelAllot(@Param("reqDto") BoClueBasePageReqDto reqDto, Integer type);

    Long relationClueCount(@Param("reqDto") BoClueBasePageReqDto reqDto);

    List<BoClueBase> checkDuplicate(@Param("reqDto") BoClueBaseDto clueBaseDto, @Param("orgId") Long orgId);

    /**
     * 批量更新线索分配人所属人
     *
     * @param clueInfo
     */
    void batchUpdateOwner(@Param("clueIds") List<Long> clueIds,
                          @Param("clueInfo") BoClueBase clueInfo);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> getClueFunnelCreate(@Param("reqDto") BoClueBasePageReqDto reqDto);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> getClueSourceType(@Param("reqDto") BoClueBasePageReqDto reqDto);

    /**
     * 公海线索来源类型漏斗
     *
     * @param reqDto
     * @param mark   该参数只是为了重载该方法，没有使用
     * @return
     */
    List<DownListVo> getClueSourceType(@Param("reqDto") BoClueBasePageReqDto reqDto, Integer mark);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    @MapKey("traceStatus")
    Map<Integer, Object> traceCount(@Param("reqDto") BoClueBasePageReqDto reqDto);

    /**
     * 批量更新线索是否生效状态
     */
    void batchDeleteFlag(@Param("clueIds") List<Long> clueIds, @Param("clueInfo") BoClueBase clueInfo);

    /**
     * 只更新必填的
     *
     * @param base 线索
     * @return int
     */
    int updateByPrimaryKeySelective(@Param("reqDto") BoClueBase base);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<BoClueBaseVo> selectPageList(@Param("reqDto") BoClueBasePageReqDto reqDto);

    Page<BoClueBaseVo> customerPage(Page<BoClueOperateRecord> page, @Param("reqDto") BoClueBasePageReqDto reqDto);

    List<DownListVo> customerFunnelOwner(@Param("reqDto") BoClueBasePageReqDto reqDto);

    List<DownListVo> customerFunnelSource(@Param("reqDto") BoClueBasePageReqDto reqDto);

    /**
     * 私海线索是否有权限
     *
     * @param reqDto 查询条件
     * @return 是否有我的线索权限
     */
    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    boolean isPanoramaPermission(@Param("reqDto") BoClueBasePageReqDto reqDto);
}
