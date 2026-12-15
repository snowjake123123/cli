package com.huake.erp.crm.dao.app;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.req.app.EmailCrmArchivesCountReqVo;
import com.huake.erp.crm.vo.req.app.EmailCrmContactReqVo;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.req.app.EmailReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmInfoRespVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmMenuRespVo;
import com.huake.erp.crm.vo.resp.app.EmailFrequentContactsRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 移动端email客户mapper
 *
 * @author heyangyang
 * @since 2024-01-23
 */

@Mapper
public interface EmailCommonAppMapper {

    /**
     * 获取常用联系人
     *
     * @param reqVo 常用联系人请求参数
     * @return 常用联系人
     */
    @DataScope(tableAlias = "chargeUser", tableColumn = "user_id")
    List<EmailFrequentContactsRespVo> getFrequentContacts(@Param("reqVo") EmailFrequentContactsReqVo reqVo);

    /**
     * 获取邮件
     *
     * @param reqVo 邮件请求参数
     * @return 邮件
     */
    List<String> getMail(@Param("reqVo") EmailReqVo reqVo);

    /**
     * 获取所有用户
     *
     * @param reqVo 常用联系人请求参数
     * @return 常用联系人
     */
    @DataScope(tableAlias = "chargeUser", tableColumn = "user_id")
    List<EmailFrequentContactsRespVo> getAllUser(@Param("reqVo") EmailFrequentContactsReqVo reqVo);

    /**
     * 分页获取所有客户
     *
     * @param page  分页
     * @param reqVo 请求参数
     * @return 分页的数据
     */
    @DataScope(tableAlias = "chargeUser", tableColumn = "user_id")
    Page<EmailFrequentContactsRespVo> getAllUserPage(@Param("page") Page<CrmCustomerListVo> page,
                                                     @Param("reqVo") EmailFrequentContactsReqVo reqVo);

    @DataScope(tableAlias = "ccu", tableColumn = "user_id")
    List<EmailCrmMenuRespVo> getCrmArchivesCount(@Param("reqVo") EmailCrmArchivesCountReqVo emailCrmArchivesCountReqVo);

    @DataScope(tableAlias = "ccu", tableColumn = "user_id")
    Page<EmailCrmInfoRespVo> listCustomer(Page<EmailCrmInfoRespVo> page, @Param("reqVo") EmailCrmContactReqVo reqVo);

    Page<EmailCrmInfoRespVo> listCrmPublicPool(Page<EmailCrmInfoRespVo> page, @Param("reqVo") EmailCrmContactReqVo reqVo);

    List<EmailCrmInfoRespVo> listCrmPublicPool(@Param("reqVo") EmailCrmContactReqVo reqVo);

    @DataScope(tableAlias = "ccu", tableColumn = "user_id")
    Set<EmailCrmInfoRespVo> listCustomer(@Param("reqVo") EmailCrmContactReqVo reqVo);
}
