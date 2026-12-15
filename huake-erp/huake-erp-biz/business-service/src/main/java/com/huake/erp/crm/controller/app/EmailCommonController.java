package com.huake.erp.crm.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.app.EmailCommonAppService;
import com.huake.erp.crm.vo.req.app.EmailCrmContactReqVo;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.req.app.EmailReqVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmArchivesRespVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmInfoRespVo;
import com.huake.erp.crm.vo.resp.app.EmailFrequentAllContactsRespVo;
import com.huake.erp.crm.vo.resp.app.EmailFrequentContactsRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 移动端邮件数据获取
 *
 * @author heyangyang
 * @since 2024-01-17
 */

@RestController
@Api(tags = "移动端邮件获取信息")
@RequestMapping(ApiUrlConstant.CRM_APP + "mail")
public class EmailCommonController {

    @Resource
    private EmailCommonAppService emailCommonAppService;

    /**
     * 常用联系人 ： 最近联系的10个档案(客户、往来单外、供货商、承运商)
     * 客户、服务商、供应商、承运商  属于动态权限
     *
     * @param reqVo 请求参数
     * @return 常用联系人数据
     */
    @PostMapping("/frequent/contacts")
    @ApiOperation("常用联系人")
    public BaseResult<List<EmailFrequentContactsRespVo>> getFrequentContacts(
            @RequestBody EmailFrequentContactsReqVo reqVo) {
        return emailCommonAppService.getFrequentContacts(reqVo);
    }

    /**
     * 根据条件获取所有邮件
     */
    @PostMapping("/mail")
    @ApiOperation("根据条件获取所有邮件")
    public BaseResult<List<String>> getMail(@RequestBody EmailReqVo reqVo) {
        return emailCommonAppService.getMail(reqVo);
    }

    /**
     * 全部用戶
     */
    @PostMapping("/all/user")
    @ApiOperation("全部用戶")
    public BaseResult<Map<String, List<EmailFrequentAllContactsRespVo>>> getAllUser(
            @RequestBody EmailFrequentContactsReqVo reqVo) {
        return emailCommonAppService.getAllUser(reqVo);
    }

    /**
     * 分页获取全部用户
     */
    @PostMapping("/all/user/page")
    @ApiOperation("全部用戶 分页搜索")
    public BaseResult<Page<EmailFrequentContactsRespVo>> allUserPage(@RequestBody EmailFrequentContactsReqVo reqVo) {
        return emailCommonAppService.getAllUserPage(reqVo);
    }

    /**
     * app端获取客户档案信息
     *
     * @return 菜单及数量
     */
    @PostMapping("/list/crm/archives/menu")
    @ApiOperation("app端获取客户档案信息")
    public BaseResult<List<EmailCrmArchivesRespVo>> listCrmArchives() {
        return emailCommonAppService.listCrmArchives();
    }

    /**
     * app端获取客户档案联系人邮箱信息
     *
     * @param reqVo 请求参数
     * @return 联系人邮箱信息
     */
    @PostMapping("/list/crm/archives/contact")
    @ApiOperation("app端获取客户档案联系人邮箱信息")
    public BaseResult<Page<EmailCrmInfoRespVo>> listCrmContact(@RequestBody EmailCrmContactReqVo reqVo) {
        return emailCommonAppService.listCrmContact(reqVo);
    }

    /**
     * app端获取客户档案联系人邮箱信息
     *
     * @param reqVo 请求参数
     * @return 联系人邮箱信息
     */
    @PostMapping("/all/crm/archives/contact")
    @ApiOperation("app端获取客户档案联系人邮箱信息")
    public BaseResult<Set<EmailCrmInfoRespVo>> allCrmContact(@RequestBody EmailCrmContactReqVo reqVo) {
        return emailCommonAppService.allCrmContact(reqVo);
    }

}
