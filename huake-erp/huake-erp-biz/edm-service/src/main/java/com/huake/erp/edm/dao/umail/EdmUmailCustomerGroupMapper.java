package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCluePageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupPageResp;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail客群 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCustomerGroupMapper extends BaseMapper<EdmUmailCustomerGroup> {

    /**
     * 查询所有列表（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param wrapper 查询条件
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCustomerGroup> selectListWithoutTenant(@Param("ew") Wrapper<EdmUmailCustomerGroup> wrapper);

    /**
     * 分页查询客群列表
     *
     * @param req 查询条件
     * @return 客群列表
     */
    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<EdmUmailCustomerGroupPageResp> getPage(Page<EdmUmailCustomerGroupPageResp> edmUmailCustomerGroupPage, @Param("req") EdmUmailCustomerGroupPageReq req);

    /**
     * 分页查询符合筛选条件的线索
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 线索分页结果
     */
    Page<EdmUmailCustomerGroupMember> getCluesPage(Page<EdmUmailCustomerGroupMember> page, @Param("req") EdmUmailCluePageReq req);

    List<EdmUmailCustomerGroupMember> getCluesPage(@Param("req") EdmUmailCluePageReq req);

    Long getCluesCount(@Param("req") EdmUmailCluePageReq req);

    /**
     * 获取创建人动态漏斗 (支持数据权限隔离与分页及直属搜索)
     */
    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("req") EdmUmailCustomerGroupPageReq req);

    /**
     * 获取更新人动态漏斗
     */
    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<DownListVo> funnelUpdateBy(Page<DownListVo> page, @Param("req") EdmUmailCustomerGroupPageReq req);

    /**
     * 获取分享人动态漏斗
     */
    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<DownListVo> funnelShareUser(Page<DownListVo> page, @Param("req") EdmUmailCustomerGroupPageReq req);

    /**
     * 活动分页获取客群
     *
     * @param edmUmailCustomerGroupPage
     * @param req                       查询条件
     * @return {@link Page }<{@link DownListVo }>
     */
    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<EdmUmailCustomerGroupDownListVo> getCampaignGroupPage(Page<EdmUmailCustomerGroupDownListVo> edmUmailCustomerGroupPage, @Param("req") EdmUmailCustomerGroupPageReq req);

    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    boolean isPanoramaPermission(@Param("req") EdmUmailCustomerGroupPageReq req);
}
