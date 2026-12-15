package com.huake.erp.flashnote.dao;

import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * AI 云记关联对象查询：每类业务一条，关键字可空（空时取最近的），{@code objectIds} 非空时只查指定的对象
 * （关联前用同一条带数据权限的查询反查，取权威名称），{@code scope} 是按该业务菜单算出的数据权限条件
 * （由 FlashNoteRelationService 生成，形如 {@code and (x.user_id in (1,2))}，全部可见时为空串）。
 *
 * <p>objectName 是认得出这个对象的名称（会存成关联快照）：没有自然名称的单据用「名称 + 单号」；
 * extra 只放名称里没有的补充信息；业务类型由界面标签展示，名称里不拼类型。</p>
 *
 * @author kian
 * @since 2026-11-19
 */
@Mapper
public interface FlashNoteRelationTargetMapper {
    String ID_LIST = "<foreach collection='objectIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>";

    /**
     * 客户：负责人在数据权限范围内（与私海客户列表一致）。
     *
     * @param keyword 搜索关键词
     * @param scope 该菜单的角色数据权限 SQL
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @param selectableOnly 是否仅查询可新建关联的正常状态
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.customer_id AS objectId, b.customer_name AS objectName, b.customer_code AS extra "
            + "FROM crm_customer_base b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "AND EXISTS (SELECT 1 FROM crm_charge_user us WHERE us.customer_id = b.customer_id AND us.delete_flag = 0 ${scope}) "
            + "<if test='selectableOnly'>AND b.recycle_type = 0 </if>"
            + "<if test='objectIds != null'>AND b.customer_id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.customer_name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.customer_code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.update_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> customers(@Param("keyword") String keyword, @Param("scope") String scope, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId, @Param("selectableOnly") boolean selectableOnly);

    /**
     * 供货商：负责人在数据权限范围内。
     *
     * @param keyword 搜索关键词
     * @param scope 该菜单的角色数据权限 SQL
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @param selectableOnly 是否仅查询可新建关联的正常状态
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.supplier_id AS objectId, b.supplier_name AS objectName, b.supplier_code AS extra "
            + "FROM bp_supplier_archives_base b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "AND EXISTS (SELECT 1 FROM bp_charge_user bcu WHERE bcu.obj_id = b.supplier_id AND bcu.obj_type = 0 ${scope}) "
            + "<if test='selectableOnly'>AND b.status = 0 </if>"
            + "<if test='objectIds != null'>AND b.supplier_id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.supplier_name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.supplier_code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.update_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> suppliers(@Param("keyword") String keyword, @Param("scope") String scope, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId, @Param("selectableOnly") boolean selectableOnly);

    /**
     * 承运商：负责人在数据权限范围内。
     *
     * @param keyword 搜索关键词
     * @param scope 该菜单的角色数据权限 SQL
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @param selectableOnly 是否仅查询可新建关联的正常状态
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.carrier_id AS objectId, b.carrier_name AS objectName, b.carrier_code AS extra "
            + "FROM bp_carrier_archives_base b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "AND EXISTS (SELECT 1 FROM bp_charge_user bcu WHERE bcu.obj_id = b.carrier_id AND bcu.obj_type = 1 ${scope}) "
            + "<if test='selectableOnly'>AND b.status = 0 </if>"
            + "<if test='objectIds != null'>AND b.carrier_id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.carrier_name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.carrier_code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.update_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> carriers(@Param("keyword") String keyword, @Param("scope") String scope, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId, @Param("selectableOnly") boolean selectableOnly);

    /**
     * 服务商：该模块没有按人的数据权限，有菜单权限即可见。
     *
     * @param keyword 搜索关键词
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.dealings_id AS objectId, b.dealings_name AS objectName, b.dealings_code AS extra "
            + "FROM bp_dealings_company_base b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "<if test='objectIds != null'>AND b.dealings_id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.dealings_name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.dealings_code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.update_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> serviceProviders(@Param("keyword") String keyword, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 会议预约：自己创建或参加的会议（全部可见时不限）。
     *
     * @param keyword 搜索关键词
     * @param userId 当前用户 ID，全部可见时为空
     * @param deptIds 会议邀请涉及的部门及上级部门 ID
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.id AS objectId, b.conference_theme AS objectName, b.code AS extra "
            + "FROM co_conference_base_info b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "<if test='userId != null'>AND (b.create_by = #{userId} OR b.moderator_id = #{userId} OR EXISTS (SELECT 1 FROM co_conference_user_dept u "
            + "WHERE u.conference_id = b.id AND ((u.dept_or_usr_type = 1 AND u.dept_or_usr_id = #{userId}) "
            + "<if test='deptIds != null and deptIds.size() > 0'> OR (u.dept_or_usr_type = 0 AND u.dept_or_usr_id IN "
            + "<foreach collection='deptIds' item='dept' open='(' separator=',' close=')'>#{dept}</foreach>)</if>))) </if>"
            + "<if test='objectIds != null'>AND b.id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.conference_theme LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.create_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> meetings(@Param("keyword") String keyword, @Param("userId") Long userId,
            @Param("deptIds") List<Long> deptIds, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 面谈任务：自己是面谈人或创建人（全部可见时不限）。
     *
     * @param keyword 搜索关键词
     * @param userId 当前用户 ID，全部可见时为空
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.id AS objectId, CONCAT_WS(' ', NULLIF(TRIM(b.interviewee_name), ''), b.code) AS objectName, NULL AS extra "
            + "FROM hr_talk_task b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} "
            + "<if test='userId != null'>AND (b.interviewer_id = #{userId} OR b.create_by = #{userId}) </if>"
            + "<if test='objectIds != null'>AND b.id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.interviewee_name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.code LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.create_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> talks(@Param("keyword") String keyword, @Param("userId") Long userId, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 售后服务单：创建人在数据权限范围内。
     *
     * @param keyword 搜索关键词
     * @param scope 该菜单的角色数据权限 SQL
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.id AS objectId, CONCAT_WS(' ', NULLIF(TRIM(b.customer_name), ''), b.bill_code) AS objectName, "
            + "NULL AS extra FROM biz_after_sales_order b WHERE b.delete_flag = 0 "
            + "AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} ${scope} "
            + "<if test='objectIds != null'>AND b.id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (b.bill_code LIKE CONCAT('%', #{keyword}, '%') "
            + "OR b.customer_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.create_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> afterSales(@Param("keyword") String keyword, @Param("scope") String scope, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 展会拜访记录：创建人在数据权限范围内。
     *
     * @param keyword 搜索关键词
     * @param scope 该菜单的角色数据权限 SQL
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT b.id AS objectId, IFNULL(b.company_name, '') AS objectName, "
            + "DATE_FORMAT(b.visit_time, '%Y-%m-%d') AS extra FROM marketing_exhibition_visit_record b "
            + "WHERE b.delete_flag = 0 AND b.tenant_id = #{tenantId} AND b.org_id = #{orgId} ${scope} "
            + "<if test='objectIds != null'>AND b.id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND b.company_name LIKE CONCAT('%', #{keyword}, '%') </if>"
            + "ORDER BY b.visit_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> exhibitionVisits(@Param("keyword") String keyword, @Param("scope") String scope,
                                               @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 面试：自己是面试官或创建人（全部可见时不限）。
     *
     * @param keyword 搜索关键词
     * @param userId 当前用户 ID，全部可见时为空
     * @param limit 最多返回条数
     * @param objectIds 限定的对象 ID，空引用表示不限定
     * @param orgId 当前组织
     * @param tenantId 当前租户
     * @return 当前账号可访问的业务对象
     */
    @Select("<script>SELECT i.id AS objectId, CONCAT_WS(' ', NULLIF(TRIM(r.name), ''), i.code) AS objectName, r.post_name AS extra "
            + "FROM recruit_interview_management i "
            + "LEFT JOIN recruit_resume_manage r ON r.id = i.resume_id AND r.tenant_id = i.tenant_id AND r.org_id = i.org_id AND r.delete_flag = 0 WHERE i.delete_flag = 0 "
            + "AND i.tenant_id = #{tenantId} AND i.org_id = #{orgId} "
            + "<if test='userId != null'>AND (i.interviewer_id = #{userId} OR i.create_by = #{userId}) </if>"
            + "<if test='objectIds != null'>AND i.id IN " + ID_LIST + " </if>"
            + "<if test='keyword != null'>AND (i.code LIKE CONCAT('%', #{keyword}, '%') OR r.name LIKE CONCAT('%', #{keyword}, '%') "
            + "OR r.post_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY i.create_time DESC LIMIT #{limit}</script>")
    List<FlashNoteTargetResp> interviews(@Param("keyword") String keyword, @Param("userId") Long userId, @Param("limit") int limit,
            @Param("objectIds") Collection<Long> objectIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);
}
